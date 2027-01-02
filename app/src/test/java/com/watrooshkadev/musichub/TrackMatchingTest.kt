package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import org.junit.Assert.*
import org.junit.Test

class TrackMatchingTest {
    private val original = YouTubeTrack("a", "Море", "Группа", 180L, null, "url")
    private fun choose(vararg songs: YouTubeTrack) = bestMatch("Море", "Группа", 180L, songs.toList())

    @Test fun ranksByDurationAndIgnoresCase() {
        val expected = original.copy(title = "МОРЕ!")
        assertEquals(expected, choose(original.copy(durationSeconds = 199), expected))
    }

    @Test fun rejectsWrongVersions() {
        for (edition in listOf("Live", "Remix", "кавер", "Sped Up")) {
            assertNull(choose(original.copy(title = "Море ($edition)")))
        }
        val live = original.copy(title = "Море (Live)")
        assertEquals(live, bestMatch(live.title, live.artist, 180, listOf(original, live)))
    }

    @Test fun rejectsWrongArtistTitleOrDuration() {
        assertNull(choose(original.copy(artist = "Другие"), original.copy(title = "Мореход"),
            original.copy(durationSeconds = 260)))
    }

    @Test fun commonPrefixesDoNotIdentifyTheArtist() {
        val wrong = original.copy(artist = "The Waves")
        assertNull(bestMatch(original.title, "The Sea", 180L, listOf(wrong)))
    }

    @Test fun missingDurationDoesNotBeatExactLength() {
        assertEquals(original, choose(original.copy(durationSeconds = 0), original))
    }

    @Test fun historyMovesRepeatToFrontAndCapsSize() {
        val previous = (1..100).map { original.copy(id = it.toString()) }
        val history = recentTracks(recentTracks(previous, original), previous[30])
        assertEquals(100, history.distinctBy { it.id }.size)
        assertEquals(100, history.size)
        assertEquals(previous[30], history.first())
        assertFalse(previous.last() in history)
    }
}
