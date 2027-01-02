package com.watrooshkadev.musichub.core.player

sealed interface SleepTimer {
    data object Off : SleepTimer
    data object EndOfTrack : SleepTimer

    /** Deadline uses elapsed realtime, so changing the wall clock cannot extend the timer. */
    data class Deadline(val elapsedMs: Long) : SleepTimer {
        fun remainingMs(nowMs: Long): Long = (elapsedMs - nowMs).coerceAtLeast(0L)

        fun gain(nowMs: Long): Float = (remainingMs(nowMs) / 10_000f).coerceAtMost(1f)
    }
}
