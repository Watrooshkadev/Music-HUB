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
        val songs = mix(FlowMode.PERSONAL)
        assertEquals(24, songs.size)
        assertEquals(12, songs.count { it in saved })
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
        assertEquals(24, songs.size)
        assertTrue(songs.all { it in fresh })
    }
}
