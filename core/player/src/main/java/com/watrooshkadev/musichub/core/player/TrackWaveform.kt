package com.watrooshkadev.musichub.core.player

import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicIntegerArray
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Shared by the seek bar, the decoder and the next player during crossfade. */
class TrackWaveform private constructor(internal val id: String, internal val durationMs: Long) {
    // Zero means unknown. Store measured silence as 1 so the preview never replaces it.
    private val peaks = AtomicIntegerArray(256)
    private val preview by lazy { previewLevels(id, peaks.length()) }
    @Volatile internal var scanned = false

    internal fun record(timeMs: Long, buffer: ByteBuffer) {
        if (timeMs !in 0 until durationMs || buffer.remaining() < 2) return
        val bin = (timeMs * peaks.length() / durationMs).toInt()
        val value = pcmLevel(buffer) + 1
        while (true) {
            val old = peaks.get(bin)
            if (value <= old || peaks.compareAndSet(bin, old, value)) return
        }
    }

    fun snapshot(): IntArray = IntArray(peaks.length()) { i ->
        val value = peaks.get(i)
        if (value == 0) preview[i] else value - 1
    }

    companion object {
        // Keep measured sections on replay without retaining audio, players or URLs.
        private val recent = object : LinkedHashMap<Pair<String, Long>, TrackWaveform>(32, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<String, Long>, TrackWaveform>?) =
                size > 96
        }

        @Synchronized
        fun forTrack(id: String, durationMs: Long): TrackWaveform =
            recent.getOrPut(id to durationMs) { TrackWaveform(id, durationMs) }
    }
}

// Temporary artwork for sections with no decoded samples yet. Keep the contour
// independent of playback position, seek gestures and the width of the display.
private fun previewLevels(id: String, count: Int): IntArray {
    val random = Random(id.hashCode())
    val phase = random.nextDouble(2 * PI)
    val sections = DoubleArray(count / 16 + 1) { random.nextDouble(28.0, 68.0) }
    return IntArray(count) { i ->
        val t = (i % 16) / 16.0
        val blend = t * t * (3 - 2 * t)
        val base = sections[i / 16] * (1 - blend) + sections[i / 16 + 1] * blend
        val edge = minOf(1.0, (i + 4) / 14.0, (count - i + 3) / 14.0)
        ((base + 8 * sin(i * 0.39 + phase) + random.nextDouble(-13.0, 9.0)) * edge)
            .toInt().coerceIn(10, 82)
    }
}
