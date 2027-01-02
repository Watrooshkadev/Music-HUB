package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import org.junit.Assert.*
import org.junit.Test

class FlowUpdateTest {
    private val current = YouTubeTrack("old", "Море", "Группа", 180L, null, "old")
    private val tracks = (1..6).map { current.copy(id = "$it", title = "Song $it", artist = "Artist $it") }
    private val options = FlowOptions(FlowMode.CALM, 40, emptySet())

    @Test fun homeStartsANewTrackEvenWhenTheModeIsUnchanged() {
        val update = requireNotNull(planFlowUpdate(options, listOf(current) + tracks, current, false))
        assertFalse(update.keepCurrent)
        assertEquals(tracks.take(4), update.tracks)
    }

    @Test fun uninterruptedApplyKeepsOnlyCurrentAndFreshSuggestions() {
        val update = requireNotNull(planFlowUpdate(options, tracks + current, current, true))
        assertTrue(update.keepCurrent)
        assertEquals(listOf(current) + tracks.take(3), update.tracks)
    }

    @Test fun excludingCurrentArtistStartsAnotherRecording() {
        val next = requireNotNull(planFlowUpdate(options.copy(blocked = setOf(current.artist)), tracks, current, true))
        assertFalse(next.keepCurrent)
        assertEquals(tracks.first(), next.tracks.first())
    }

    @Test fun noCandidatesLeaveThePreviousWaveAlone() {
        val hidden = options.feedback(tracks.first(), false)
        assertNull(planFlowUpdate(hidden, emptyList(), current, false))
        assertNull(planFlowUpdate(hidden, listOf(current, tracks.first()), current, true))
    }

    @Test fun excludesTheNewCurrentTrackIfPlaybackAdvancedDuringSearch() {
        val update = requireNotNull(planFlowUpdate(options, tracks + tracks, tracks.first(), true))
        assertEquals(tracks.take(4), update.tracks)
    }
}
