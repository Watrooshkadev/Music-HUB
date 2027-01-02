package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class FlowPersonalizationTest {
    private val first = YouTubeTrack("1", "Море", "Группа", 180, null, "url1")
    private val second = first.copy(id = "2", title = "Ветер", pageUrl = "url2")
    private val other = first.copy(id = "3", title = "Дождь", artist = "Автор", pageUrl = "url3")
    private val defaults = FlowOptions(FlowMode.PERSONAL, 40, emptySet())

    private fun mix(options: FlowOptions, library: List<YouTubeTrack>, fresh: List<YouTubeTrack> = emptyList()) =
        flowMix(options, library, emptyList(), fresh, emptyMap(), emptyMap(), null, Random(12))

    @Test fun artistFeedbackRaisesRelatedSongs() {
        val options = defaults.feedback(first, true)
        assertEquals(first.id, options.likedTrack)
        assertEquals(second, mix(options, listOf(other, second)).first())
    }

    @Test fun hidingSongExcludesOtherIdsWithoutHidingOtherSongs() {
        val hidden = defaults.feedback(first, true).feedback(first, false)
        val duplicate = first.copy(id = "4", title = "МОРЕ!")
        assertNull(hidden.likedTrack)
        assertEquals(listOf(second), mix(hidden, listOf(first, second), listOf(duplicate)))
        assertTrue(hidden.feedback(first, true).accepts(duplicate))
    }

    @Test fun playlistCombinesItsOwnSongsAndDiscoveries() {
        val seeded = defaults.copy(seed = FlowSeed("Сборник", tracks = listOf(first, second)))
        assertEquals(setOf(first, second, other), mix(seeded, emptyList(), listOf(other)).toSet())
        assertFalse(first in mix(seeded.feedback(first, false), emptyList(), listOf(first)))
    }

    @Test fun artistStationUsesLocalCatalogWhenSearchIsEmpty() {
        val byArtist = defaults.copy(seed = FlowSeed("Группа", "Группа"))
        assertEquals(setOf(first, second), mix(byArtist, listOf(first, second, other)).toSet())
    }

    @Test fun queryUsesLanguageAndGenre() {
        assertEquals("Группа Русский Рок", defaults.copy(language = "Русский", genres = setOf("Рок")).query("Группа"))
        assertEquals("Группа", defaults.query("Группа"))
    }

    @Test fun greetingChangesThroughoutDay() {
        assertEquals("Доброй ночи", greeting(1))
        assertEquals("Доброе утро", greeting(5))
        assertEquals("Добрый день", greeting(12))
        assertEquals("Добрый вечер", greeting(18))
        assertEquals("Доброй ночи", greeting(23))
    }

    @Test fun previousPreferencesStillLoad() {
        val options = readFlowPreferences(mapOf("mode" to "CALM", "percent" to 70, "blocked" to setOf("Автор")))
        assertEquals(FlowOptions(FlowMode.CALM, 70, setOf("Автор")), options)
    }

    @Test fun restoredOptionsKeepFeedbackButNotTemporaryWaveSource() {
        val options = readFlowPreferences(mapOf("language" to "Русский", "genres" to setOf("Рок"),
            "hidden" to setOf(first.id), "preferred" to setOf(other.artist), "liked_track" to other.id))
        assertEquals("Русский Рок", options.query(""))
        assertFalse(options.accepts(first))
        assertEquals(other.id, options.likedTrack)
        assertEquals(setOf(other.artist), options.preferred)
        assertNull(options.seed)
    }
}
