package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class FlowTest {
    private fun song(n: Int) = YouTubeTrack("$n", "Track $n", "Artist $n", 180L, null, "url$n")
    private val saved = (1..30).map(::song)
    private val fresh = (31..60).map(::song)
    private fun mix(mode: FlowMode, percent: Int = 50, blocked: Set<String> = emptySet()) =
        flowMix(FlowOptions(mode, percent, blocked), saved, saved, fresh + saved,
            mapOf("2" to 300000L, "31" to 3000L), mapOf("3" to 4), "1", Random(42))

    @Test fun personalBalancesAndRanks() {
        val songs = mix(FlowMode.PERSONAL).take(10)
        assertEquals(10, songs.size)
        assertEquals(5, songs.count { it in saved })
        assertEquals(song(2), songs.first { it in saved })
        assertFalse(song(3) in songs)
        assertFalse(song(31) in songs)
    }

    @Test fun sliderEndpoints() {
        assertTrue(mix(FlowMode.PERSONAL, 0).all { it in saved })
        assertTrue(mix(FlowMode.PERSONAL, 100).all { it in fresh })
    }

    @Test fun artistBlockAndCurrentApplyToEveryMode() {
        FlowMode.entries.forEach { mode ->
            val songs = mix(mode, blocked = setOf("ARTIST 2", "artist 32"))
            assertTrue(songs.isNotEmpty())
            assertFalse(songs.any { it.id in setOf("1", "2", "32") })
        }
    }

    @Test fun discoveryExcludesFamiliarArtistsAndPreviouslyHeardTracks() {
        val songs = flowMix(FlowOptions(FlowMode.DISCOVER, 50, emptySet()), saved, emptyList(),
            listOf(song(31).copy(artist = song(2).artist), song(32), song(33), song(33)),
            mapOf("32" to 15000L), emptyMap(), null)
        assertEquals(listOf(song(33)), songs)
    }

    @Test fun nostalgiaUsesOldestHistory() {
        val songs = flowMix(FlowOptions(FlowMode.MEMORY, 0, emptySet()), emptyList(),
            saved + fresh, emptyList(), emptyMap(), emptyMap(), null)
        assertEquals(30, songs.size)
        assertTrue(songs.all { it in fresh })
    }

    @Test fun rollingWaveContinuesAcrossHundredsOfTransitions() {
        var queue = saved.take(4)
        var index = 0
        val heard = mutableListOf<YouTubeTrack>()
        repeat(300) {
            val current = queue[index]
            assertFalse(current in heard.takeLast(15))
            heard.add(current)
            if (queue.lastIndex - index < 2) {
                val next = queue.getOrNull(index + 1)
                val result = extendFlow(queue, index, saved + fresh, heard.asReversed())
                queue = result.tracks
                index = result.index
                assertEquals(current, queue[index])
                assertEquals(next, queue[index + 1])
                assertEquals(3, queue.lastIndex - index)
                assertTrue(queue.size <= 14)
                assertEquals(queue.size, queue.distinctBy { it.id }.size)
            }
            index++
        }
    }

    @Test fun emptySearchReusesOlderPicksAfterTheLastTrack() {
        val refill = extendFlow(saved.take(3), 2, emptyList(), emptyList())
        assertEquals(song(3), refill.tracks[refill.index])
        assertEquals(song(1), refill.tracks[refill.index + 1])
    }

    @Test fun smallPoolDoesNotDuplicateCurrentOrPreloadedSong() {
        val refill = extendFlow(saved.take(2), 0, saved.take(2), emptyList())
        assertEquals(saved.take(2), refill.tracks)
        val next = extendFlow(refill.tracks, 1, saved.take(2), emptyList())
        assertEquals(listOf(song(2), song(1)), next.tracks)
    }
}
