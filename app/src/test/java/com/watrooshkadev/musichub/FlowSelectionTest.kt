package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import org.junit.Assert.*
import org.junit.Test

class FlowSelectionTest {
    private val ru = FlowOptions(FlowMode.PERSONAL, 100, emptySet(), "Русский", setOf("Рок"))
    private val song = YouTubeTrack("1", "Тёплый ветер", "Artist", 200, null, "url")
    private val duplicate = song.copy(id = "2", title = "Теплый ветер (Official Video)", artist = "Artist - Topic")

    @Test fun languageUsesTitleInsteadOfChannelOrPromoText() {
        assertTrue(ru.accepts(song))
        assertFalse(ru.accepts(song.copy(title = "Night (русский перевод)", artist = "Группа")))
        assertFalse(ru.accepts(song.copy(title = "Исполнитель - Rain")))
        assertFalse(ru.accepts(song.copy(title = "Мрія")))
        assertFalse(ru.accepts(song.copy(title = "123")))
        assertTrue(ru.copy(language = "").accepts(song.copy(title = "Night")))
    }

    @Test fun allFallbackSearchesRetainLanguageAndRequestedStyles() {
        val terms = ru.copy(genres = setOf("Рок", "Инди")).searchTerms("Группа")
        assertTrue(terms.size >= 3)
        assertTrue(terms.all { "Русский" in it && ("Рок" in it || "Инди" in it) })
        assertTrue(terms.take(2).any { "Инди" in it })
        assertTrue(terms.take(2).any { "Рок" in it })
    }

    @Test fun noveltyExcludesAlternateUploadsOfSavedTracks() {
        val next = song.copy(id = "3", title = "Утро")
        val mix = flowMix(ru, listOf(song), emptyList(), listOf(duplicate, next, next.copy(id = "4", title = "Sun")),
            emptyMap(), emptyMap(), null)
        assertEquals(listOf(next), mix)
    }

    @Test fun repeatedUploadsCannotReappearAfterSixSongsOrAfterBackStackTruncation() {
        val queue = (10..16).map { song.copy(id = "$it", title = "Песня $it") }
        val fresh = song.copy(id = "3", title = "Весна")
        val candidates = listOf(duplicate, fresh, fresh.copy(id = "other"))
        for (history in listOf(queue + song, List(29) { queue.first() } + song)) {
            val window = extendFlow(queue, 6, candidates, history)
            assertEquals(listOf(fresh), window.tracks.drop(window.index + 1))
        }
        assertNull(planFlowUpdate(ru, listOf(duplicate), song, true))
    }

    @Test fun committedTracksExcludeAlternativeUploadsDuringRefill() {
        val current = song.copy(id = "0", title = "Зима")
        val queue = listOf(current, song)
        assertEquals(queue, extendFlow(queue, 0, listOf(duplicate), emptyList()).tracks)
    }
}
