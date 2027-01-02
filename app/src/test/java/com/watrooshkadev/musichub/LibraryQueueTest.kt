package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import org.junit.Assert.*
import org.junit.Test

class LibraryQueueTest {
    private val original = YouTubeTrack("local:1", "Море", "Группа", 180L, null, "content://1")

    @Test fun mergesSlightLengthDifferencesAndRetainsVersions() {
        val copy = original.copy(id = "youtube", title = "МОРЕ (Official Audio)", artist = "Группа - Topic", durationSeconds = 184)
        val versions = listOf(copy, original.copy(id = "live", title = "Море (Live)"),
            original.copy(id = "remix", title = "Море (Remix)"), original.copy(id = "long", durationSeconds = 220))
        val songs = hubSongs(listOf(original), emptyList(), versions, emptyList(), null)
        assertEquals(4, songs.size)
        assertEquals("Устройство · YouTube Music", songs.first { it.direct == original }.source)
    }

    @Test fun combinesFeaturedArtistAcrossTitleAndCredits() {
        val a = original.copy(title = "Море (feat. Гость)")
        val b = original.copy(id = "other", artist = "Гость, Группа")
        assertEquals(a, hubSongs(listOf(a), listOf(b), emptyList(), emptyList(), null).single().direct)
    }

    @Test fun keepsAllRowsBeforeAndAfterSelectionWithoutNetwork() {
        val songs = (0 until 1200).map { i ->
            val t = YandexTrack("$i", "Song $i", "Artist", 180, null)
            HubSong(t.title, t.artist, t.seconds, "Яндекс Музыка", yandex = t)
        }
        val queue = libraryQueue(songs, songs[672], original) { null }
        assertEquals(1200, queue.size)
        assertEquals(original, queue[672])
        assertEquals("Song 0", queue.first().title)
        assertEquals("Song 1199", queue.last().title)
        assertTrue(queue.last().pendingMatch())
        assertEquals(1200, queue.distinctBy { it.id }.size)
    }

    @Test fun removesRepeatedCachedIds() {
        val first = HubSong(original, "Устройство")
        val second = HubSong("Another", "Artist", 120, "Яндекс Музыка",
            yandex = YandexTrack("123", "Another", "Artist", 120, null))
        assertEquals(1, mergeRecordings(listOf(first, second)) { original }.size)
        assertEquals(listOf(original), libraryQueue(listOf(first, second), first, original) { original })
    }
}
