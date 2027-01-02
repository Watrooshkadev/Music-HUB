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
import kotlin.math.cos
import kotlin.math.sin

/**
 * The session player remains authoritative for the queue, position and media controls.
 * A second, silent player prepares the next item and overlaps its opening audio.
 * All player access is confined to the session player's application looper.
 */
@OptIn(UnstableApi::class)
internal class CrossfadeController(
    private var primary: ExoPlayer,
    private val createIncoming: () -> ExoPlayer,
    private val promote: (ExoPlayer) -> Unit,
    private val durationSeconds: () -> Int
) : Player.Listener {
    private val handler = Handler(primary.applicationLooper)
    private var incoming: ExoPlayer? = null
    private var fromItem: MediaItem? = null
    private var nextItem: MediaItem? = null
    private var blockedFrom: MediaItem? = null
    private var blockedNext: MediaItem? = null
    private var fading = false
    private var autoAdvanced = false
    private var fadeStart = 0L
    private var incomingStartTime = 0L
    private var fadeLength = 1L
    private var baseVolume = 1f
    private var closed = false
    private var sleepGain = 1f
    private val effectiveVolume get() = baseVolume * sleepGain

    // Both decoders must follow the timer, including across a player handoff.
    fun setSleepGain(gain: Float) {
        if (gain == sleepGain) return
        if (!fading && sleepGain == 1f) baseVolume = primary.volume
        sleepGain = gain
        if (!fading) primary.volume = effectiveVolume
    }

    fun pauseAtTrackEnd(enabled: Boolean) {
        if (enabled) reset()
        primary.pauseAtEndOfMediaItems = enabled
    }

    private val ticker = object : Runnable {
        override fun run() {
            if (closed) return
            try {
                tick()
            } catch (error: Exception) {
                Log.w(TAG, "Crossfade cancelled", error)
                reset(block = true)
            } finally {
                if (!closed) handler.postDelayed(this, if (fading) 16L else 40L)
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
        if (fading) primary.volume = effectiveVolume
        fading = false
        autoAdvanced = false
        fromItem = null
        nextItem = null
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
        auxiliary.playbackParameters = primary.playbackParameters
        auxiliary.setMediaItem(next)
        auxiliary.prepare()
    }

    private fun tick() {
        val configured = durationSeconds().coerceIn(0, 12) * 1000L
        if (configured == 0L || primary.pauseAtEndOfMediaItems || !primary.playWhenReady ||
            primary.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE) {
            reset()
            return
        }

        if (autoAdvanced) {
            val auxiliary = incoming
            if (auxiliary != null && auxiliary.isPlaying && primary.currentMediaItem == nextItem) {
                transfer(auxiliary, primary.currentMediaItemIndex)
            } else {
                reset()
            }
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
            val angle = fraction * Math.PI / 2
            primary.volume = effectiveVolume * cos(angle).toFloat()
            auxiliary.volume = effectiveVolume * sin(angle).toFloat()
            if (fraction >= 1f) transfer(auxiliary, nextIndex)
            return
        }

        if (remaining <= configured && remaining > MIN_OVERLAP_MS && primary.isPlaying &&
            auxiliary.playbackState == Player.STATE_READY &&
            auxiliary.duration != C.TIME_UNSET && auxiliary.duration > remaining + MIN_OVERLAP_MS) {
            if (sleepGain == 1f) baseVolume = primary.volume
            fadeStart = primary.currentPosition
            fadeLength = remaining - 50L
            fading = true
            incomingStartTime = SystemClock.elapsedRealtime()
            auxiliary.play()
            Log.i(TAG, "Crossfade started: ${current.mediaId} -> ${next.mediaId}, ${fadeLength}ms")
        }
    }

    // Keep the audible decoder running. Inserting items around the current
    // item preserves its MediaPeriod, including buffered audio and position.
    private fun transfer(auxiliary: ExoPlayer, index: Int) {
        val old = primary
        val queue = List(old.mediaItemCount) { old.getMediaItemAt(it) }
        if (queue.getOrNull(index) != nextItem || auxiliary.currentMediaItem != nextItem) {
            reset()
            return
        }
        if (index > 0) auxiliary.addMediaItems(0, queue.take(index))
        if (index < queue.lastIndex) auxiliary.addMediaItems(queue.drop(index + 1))
        auxiliary.repeatMode = old.repeatMode
        auxiliary.shuffleModeEnabled = old.shuffleModeEnabled
        auxiliary.playbackParameters = old.playbackParameters
        auxiliary.volume = effectiveVolume
        old.volume = 0f
        promote(auxiliary)
        old.removeListener(this)
        primary = auxiliary
        incoming = null
        fading = false
        autoAdvanced = false
        fromItem = null
        nextItem = null
        primary.addListener(this)
        old.release()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val auxiliary = incoming ?: return
        if (fading && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
            mediaItem == nextItem && auxiliary.isPlaying) {
            // A delayed ticker may miss the last frame before automatic advance.
            primary.volume = 0f
            auxiliary.volume = effectiveVolume
            autoAdvanced = true
        } else {
            reset()
        }
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int
    ) {
        if (reason != Player.DISCONTINUITY_REASON_SEEK) return
        if (incoming != null) reset()
        blockedFrom = null
        blockedNext = null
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
    }
}
