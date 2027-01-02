package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.core.player.ListeningClock
import com.watrooshkadev.musichub.core.player.ListeningDelta
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import org.junit.Assert.*
import org.junit.Test

class PersonalLibraryTest {
    private val a = YouTubeTrack("a", "One", "Artist", 12L, null, "url")
    private val b = a.copy(id = "local:b", pageUrl = "content://b")

    @Test fun playlistKeepsOrderAndRejectsDuplicateIds() {
        val songs = appendUnique(listOf(a), b)
        assertEquals(listOf(a, b), appendUnique(songs, a.copy(title = "Duplicate")))
    }

    @Test fun continuationExcludesLastTrackAndDuplicates() {
        assertEquals(listOf(b), continuation(a.id, listOf(a, b, b, a)))
        assertTrue(continuation(a.id, listOf(a)).isEmpty())
    }

    @Test fun continuationBoundsTheQueue() {
        assertEquals(30, continuation(a.id, (1..80).map { a.copy(id = it.toString()) }).size)
    }

    @Test fun pausesAndCheckpointsDoNotInflatePlays() {
        val clock = ListeningClock()
        assertNull(clock.tick(100, "a", true))
        assertEquals(ListeningDelta("a", 900, 1), clock.tick(1000, "a", true))
        assertEquals(ListeningDelta("a", 200, 0), clock.tick(1200, "a", false))
        assertNull(clock.tick(9000, "a", true))
        assertEquals(ListeningDelta("a", 50, 0), clock.tick(9050, "a", false))
    }

    @Test fun transitionsAndShutdownCreditThePreviousTrack() {
        val clock = ListeningClock()
        clock.tick(0, "a", true)
        assertEquals(ListeningDelta("a", 250, 1), clock.tick(250, "b", true))
        assertEquals(ListeningDelta("b", 100, 1), clock.tick(350, null, false))
    }
}
