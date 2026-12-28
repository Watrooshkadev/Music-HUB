package com.watrooshkadev.musichub.core.player

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicIntegerArray
import kotlin.math.sqrt

// Each player has its own timeline, including the incoming player during crossfade.
@UnstableApi
internal class PlaybackWaveform(context: Context) : DefaultRenderersFactory(context), Player.Listener {
    private class Timeline(val id: String, val durationMs: Long) {
        val levels = AtomicIntegerArray(256)
    }

    @Volatile private var timeline: Timeline? = null

    override fun onEvents(player: Player, events: Player.Events) {
        val id = player.currentMediaItem?.mediaId
        val duration = player.duration
        if (id == null || duration <= 0) {
            timeline = null
        } else if (timeline?.id != id || timeline?.durationMs != duration) {
            timeline = Timeline(id, duration)
        }
    }

    fun snapshot(id: String): IntArray? {
        val data = timeline?.takeIf { it.id == id } ?: return null
        return IntArray(data.levels.length()) { data.levels.get(it) }
    }

    override fun buildAudioSink(
        context: Context, enableFloatOutput: Boolean, enableAudioOutputPlaybackParams: Boolean
    ): AudioSink? {
        val sink = super.buildAudioSink(context, enableFloatOutput, enableAudioOutputPlaybackParams) ?: return null
        return object : ForwardingAudioSink(sink) {
            private var offsetUs = 0L
            private var encoding = C.ENCODING_INVALID

            override fun configure(audioSinkConfig: AudioSink.AudioSinkConfig) {
                super.configure(audioSinkConfig)
                encoding = audioSinkConfig.format.pcmEncoding
            }

            override fun setOutputStreamOffsetUs(outputStreamOffsetUs: Long) {
                super.setOutputStreamOffsetUs(outputStreamOffsetUs)
                offsetUs = outputStreamOffsetUs
            }

            override fun handleBuffer(buffer: ByteBuffer, presentationTimeUs: Long, encodedAccessUnitCount: Int): Boolean {
                // Absolute reads leave the original buffer and its cursor intact.
                val data = timeline
                if (data != null && encoding == C.ENCODING_PCM_16BIT && buffer.order() == ByteOrder.LITTLE_ENDIAN) {
                    val ms = (presentationTimeUs - offsetUs) / 1000L
                    if (ms in 0 until data.durationMs) {
                        val index = (ms * data.levels.length() / data.durationMs).toInt()
                        val level = pcmLevel(buffer)
                        if (level > data.levels.get(index)) data.levels.set(index, level)
                    }
                }
                return super.handleBuffer(buffer, presentationTimeUs, encodedAccessUnitCount)
            }
        }
    }
}

// Sample every seventh PCM value to cover both stereo channels without copying audio.
internal fun pcmLevel(buffer: ByteBuffer): Int {
    var sum = 0.0
    var count = 0
    var i = buffer.position()
    while (i + 1 < buffer.limit()) {
        val value = buffer.getShort(i).toDouble() / 32768.0
        sum += value * value
        count++
        i += 14
    }
    return if (count == 0) 0 else (100 * sqrt(sqrt(sum / count))).toInt()
}
