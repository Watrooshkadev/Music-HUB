package com.watrooshkadev.musichub

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackControlsTest {
    @Test fun repeatCyclesThroughTrackAndQueue() {
        assertEquals(TrackRepeat.ONE, TrackRepeat.OFF.next(false))
        assertEquals(TrackRepeat.ALL, TrackRepeat.ONE.next(false))
        assertEquals(TrackRepeat.OFF, TrackRepeat.ALL.next(false))
    }

    @Test fun flowNeverWrapsItsTemporaryWindow() {
        assertEquals(TrackRepeat.ONE, TrackRepeat.OFF.next(true))
        assertEquals(TrackRepeat.OFF, TrackRepeat.ONE.next(true))
        assertNull(TrackRepeat.ALL.offsetIndex(23, 24, 1, flow = true))
        assertNull(TrackRepeat.ALL.offsetIndex(0, 24, -1, flow = true))
    }

    @Test fun repeatAllUsesBothEndsOfTheFullQueue() {
        assertEquals(50, TrackRepeat.ALL.offsetIndex(49, 500, 1, false))
        assertEquals(0, TrackRepeat.ALL.offsetIndex(499, 500, 1, false))
        assertEquals(499, TrackRepeat.ALL.offsetIndex(0, 500, -1, false))
        assertEquals(0, TrackRepeat.ALL.offsetIndex(0, 1, 1, false))
    }

    @Test fun manualSkipStillWorksOnRepeatOne() {
        assertEquals(7, TrackRepeat.ONE.offsetIndex(6, 8, 1, false))
        assertNull(TrackRepeat.ONE.offsetIndex(7, 8, 1, false))
        assertNull(TrackRepeat.OFF.offsetIndex(7, 8, 1, false))
    }

    @Test fun emptyOrStaleQueueHasNoTarget() {
        assertNull(TrackRepeat.ALL.offsetIndex(-1, 0, 1, false))
        assertNull(TrackRepeat.ALL.offsetIndex(2, 2, -1, false))
    }
}
