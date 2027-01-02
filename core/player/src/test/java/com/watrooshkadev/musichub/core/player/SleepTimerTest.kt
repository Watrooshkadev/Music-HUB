package com.watrooshkadev.musichub.core.player

import org.junit.Assert.assertEquals
import org.junit.Test

class SleepTimerTest {
    private val timer = SleepTimer.Deadline(301_000L)

    @Test fun fadeOnlyCoversTheLastTenSeconds() {
        assertEquals(1f, timer.gain(1_000L), 0f)
        assertEquals(1f, timer.gain(291_000L), 0f)
        assertEquals(0.5f, timer.gain(296_000L), 0.0001f)
        assertEquals(0f, timer.gain(301_000L), 0f)
    }

    @Test fun delayedTickCannotExtendTheTimerOrProduceNegativeVolume() {
        assertEquals(300_000L, timer.remainingMs(1_000L))
        assertEquals(1L, timer.remainingMs(300_999L))
        assertEquals(0L, timer.remainingMs(309_000L))
        assertEquals(0f, timer.gain(309_000L), 0f)
    }
}
