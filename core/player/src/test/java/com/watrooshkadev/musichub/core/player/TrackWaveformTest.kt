package com.watrooshkadev.musichub.core.player

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class TrackWaveformTest {
    @Test fun previewFillsEntireTrackBeforeDurationOrPcmArrives() {
        val preview = TrackWaveform.forTrack("preview", 0).snapshot()
        assertTrue(preview.all { it in 1..100 })
        assertTrue(preview.distinct().size > 10)
        assertArrayEquals(preview, TrackWaveform.forTrack("preview", 180000).snapshot())
        assertFalse(preview.contentEquals(TrackWaveform.forTrack("other", 180000).snapshot()))
    }

    @Test fun measuredSilenceAndPeaksReplaceOnlyTheirOwnSectionsAndSurviveReplay() {
        val waveform = TrackWaveform.forTrack("pcm", 180000)
        val before = waveform.snapshot()
        val silence = ByteBuffer.allocate(128)
        val loud = ByteBuffer.allocate(128).order(ByteOrder.LITTLE_ENDIAN)
        repeat(64) { loud.putShort(it * 2, Short.MIN_VALUE) }
        loud.position(4)
        waveform.record(0, silence)
        waveform.record(179999, loud)
        waveform.record(179999, silence)
        waveform.record(180000, loud)
        assertEquals(4, loud.position())
        val after = TrackWaveform.forTrack("pcm", 180000).snapshot()
        assertEquals(0, after.first())
        assertEquals(100, after.last())
        for (i in 1 until after.lastIndex) assertEquals(before[i], after[i])
    }
}
