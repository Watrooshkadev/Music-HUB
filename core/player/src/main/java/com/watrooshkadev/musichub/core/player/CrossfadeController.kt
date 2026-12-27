package com.watrooshkadev.musichub.core.player

import android.os.Handler
import android.os.SystemClock
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlin.math.abs

/**
 * The session player remains authoritative for the queue, position and media controls.
 * A second, silent player prepares the next item and overlaps its opening audio.
 * All player access is confined to the session player's application looper.
 */
@OptIn(UnstableApi::class)
internal class CrossfadeController(
    private val primary: ExoPlayer,
    private val createIncoming: () -> ExoPlayer,
    private val durationSeconds: () -> Int
) : Player.Listener {
    private val handler = Handler(primary.applicationLooper)
    private var incoming: ExoPlayer? = null
    private var fromItem: MediaItem? = null
    private var nextItem: MediaItem? = null
    private var blockedFrom: MediaItem? = null
    private var blockedNext: MediaItem? = null
    private var fading = false
    private var handingOff = false
    private var internalSeekPosition: Long? = null
    private var fadeStart = 0L
    private var incomingStartTime = 0L
    private var fadeLength = 1L
    private var handoffStarted = 0L
    private var handoffRampStarted = 0L
    private var resynced = false
    private var baseVolume = 1f
    private var closed = false

    private val ticker = object : Runnable {
        override fun run() {
            if (closed) return
            try {
                tick()
            } catch (error: Exception) {
                Log.w(TAG, "Crossfade cancelled", error)
                reset(block = true)
            } finally {
                if (!closed) handler.postDelayed(this, 40L)
            }
        }
    }

    init {
        primary.addListener(this)
        handler.post(ticker)
    }

    private fun reset(block: Boolean = false) {
        if (block) {
            blockedFrom = fromItem
            blockedNext = nextItem
        }
        val auxiliary = incoming
        incoming = null
        if (fading || handingOff) primary.volume = baseVolume
        fading = false
        handingOff = false
        internalSeekPosition = null
        fromItem = null
        nextItem = null
        handoffRampStarted = 0L
        auxiliary?.release()
    }

    private fun prepare(current: MediaItem, next: MediaItem) {
        reset()
        fromItem = current
        nextItem = next
        val auxiliary = createIncoming()
        incoming = auxiliary
        auxiliary.volume = 0f
        auxiliary.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (incoming !== auxiliary) return
                // Leave the normal session-player fallback path untouched.
                handler.post {
                    if (incoming === auxiliary) {
                        Log.w(TAG, "Incoming track unavailable: ${error.errorCodeName}")
                        reset(block = true)
                    }
                }
            }
        })
        auxiliary.setMediaItem(next)
        auxiliary.prepare()
    }

    private fun tick() {
        val configured = durationSeconds().coerceIn(0, 12) * 1000L
        if (configured == 0L || !primary.playWhenReady ||
            primary.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE) {
            reset()
            return
        }

        if (handingOff) {
            finishHandoff()
            return
        }

        val current = primary.currentMediaItem
        val nextIndex = primary.nextMediaItemIndex
        val next = if (nextIndex in 0 until primary.mediaItemCount &&
            nextIndex != primary.currentMediaItemIndex) primary.getMediaItemAt(nextIndex) else null
        if (current == null || next == null || primary.duration == C.TIME_UNSET ||
            primary.duration <= 0L || primary.repeatMode == Player.REPEAT_MODE_ONE) {
            reset()
            return
        }

        if (blockedFrom != current || blockedNext != next) {
            blockedFrom = null
            blockedNext = null
        }
        if (incoming != null && (fromItem != current || nextItem != next)) reset()
        val remaining = (primary.duration - primary.currentPosition).coerceAtLeast(0L)
        if (remaining > configured + PREPARE_AHEAD_MS) {
            if (incoming != null) reset()
            blockedFrom = null
            blockedNext = null
            return
        }
        if (blockedFrom == current && blockedNext == next) return

        if (incoming == null && remaining > MIN_OVERLAP_MS && primary.isPlaying) {
            prepare(current, next)
        }
        val auxiliary = incoming ?: return

        if (fading) {
            if (!primary.isPlaying) {
                reset(block = true)
                return
            }
            if (!auxiliary.isPlaying) {
                // Give a prepared decoder a moment to begin output after play().
                if (SystemClock.elapsedRealtime() - incomingStartTime > 500L) reset(block = true)
                return
            }
            val fraction = ((primary.currentPosition - fadeStart).toFloat() / fadeLength).coerceIn(0f, 1f)
            primary.volume = baseVolume * (1f - fraction)
            auxiliary.volume = baseVolume * fraction
            return
        }

        if (remaining <= configured && remaining > MIN_OVERLAP_MS && primary.isPlaying &&
            auxiliary.playbackState == Player.STATE_READY &&
            auxiliary.duration != C.TIME_UNSET && auxiliary.duration > remaining + MIN_OVERLAP_MS) {
            baseVolume = primary.volume
            fadeStart = primary.currentPosition
            fadeLength = remaining.coerceAtLeast(1L)
            fading = true
            incomingStartTime = SystemClock.elapsedRealtime()
            auxiliary.play()
            Log.i(TAG, "Crossfade started: ${current.mediaId} -> ${next.mediaId}, ${fadeLength}ms")
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val auxiliary = incoming ?: return
        if (handingOff && mediaItem == nextItem) return
        if (fading && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
            mediaItem == nextItem && auxiliary.isPlaying) {
            // The session has advanced normally. Keep the audible auxiliary playing
            // while positioning the session player at the already-heard opening.
            handingOff = true
            fading = false
            primary.volume = 0f
            auxiliary.volume = baseVolume
            handoffStarted = SystemClock.elapsedRealtime()
            handoffRampStarted = 0L
            resynced = false
            seekForHandoff(auxiliary.currentPosition)
        } else {
            reset()
        }
    }

    private fun seekForHandoff(position: Long) {
        internalSeekPosition = position.coerceAtLeast(0L)
        primary.seekTo(primary.currentMediaItemIndex, internalSeekPosition!!)
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int
    ) {
        if (reason != Player.DISCONTINUITY_REASON_SEEK) return
        val expected = internalSeekPosition
        if (handingOff && expected != null && abs(newPosition.positionMs - expected) < 250L) {
            internalSeekPosition = null
            return
        }
        if (incoming != null) reset()
        blockedFrom = null
        blockedNext = null
    }

    private fun finishHandoff() {
        val auxiliary = incoming ?: run { reset(); return }
        if (primary.currentMediaItem != nextItem || !auxiliary.isPlaying) {
            reset()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - handoffStarted > HANDOFF_TIMEOUT_MS) {
            reset()
            return
        }
        if (!primary.isPlaying) return

        if (handoffRampStarted == 0L) {
            if (!resynced && abs(primary.currentPosition - auxiliary.currentPosition) > 250L) {
                resynced = true
                seekForHandoff(auxiliary.currentPosition)
                return
            }
            handoffRampStarted = now
        }
        val fraction = ((now - handoffRampStarted).toFloat() / HANDOFF_RAMP_MS).coerceIn(0f, 1f)
        primary.volume = baseVolume * fraction
        auxiliary.volume = baseVolume * (1f - fraction)
        if (fraction >= 1f) {
            Log.i(TAG, "Crossfade handoff completed")
            reset()
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (!playWhenReady && incoming != null) reset()
    }

    override fun onPlayerError(error: PlaybackException) {
        reset(block = true)
    }

    fun release() {
        closed = true
        handler.removeCallbacks(ticker)
        primary.removeListener(this)
        reset()
    }

    private companion object {
        const val TAG = "MusicHubCrossfade"
        const val PREPARE_AHEAD_MS = 15_000L
        const val MIN_OVERLAP_MS = 500L
        const val HANDOFF_TIMEOUT_MS = 3_000L
        const val HANDOFF_RAMP_MS = 120L
    }
}
