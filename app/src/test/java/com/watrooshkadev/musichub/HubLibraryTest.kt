package com.watrooshkadev.musichub

import com.music.spotify.models.SpotifySimpleArtist
import com.music.spotify.models.SpotifyTrack
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import org.junit.Assert.*
import org.junit.Test

class HubLibraryTest {
    private val local = YouTubeTrack("local:1", "Море", "Группа", 180L, null, "content://1")

    @Test fun prefersLocalAndKeepsSourceLabels() {
        val online = local.copy(id = "yt")
        val spotify = SpotifyTrack("s", "Море", listOf(SpotifySimpleArtist(name = "Группа")), durationMs = 180000)
        val song = hubSongs(listOf(local), listOf(online), listOf(online), listOf(spotify), null).single()
        assertEquals(local, song.direct)
        assertEquals("Устройство · Загружено · YouTube Music · Spotify", song.source)
    }

    @Test fun repeatedYandexTracksAppearOnceAndDistinctVersionsRemain() {
        val track = YandexTrack("123", "Море (Live)", "Группа", 200, null)
        val group = YandexCollection("group", "Название", "playlist", null, listOf(track))
        val library = YandexLibrary("user", listOf(group, group))
        val songs = hubSongs(listOf(local), emptyList(), emptyList(), emptyList(), library)
        assertEquals(2, songs.size)
        assertEquals(track, songs.last().yandex)
    }

    @Test fun excludesPodcastAcrossCollectionsWithoutFilteringMusicByTitle() {
        val song = YandexTrack("12", "Подкаст", "Группа", 3000, null)
        val episode = YandexTrack("34", "Выпуск", "Автор", 180, null)
        val liked = YandexCollection("likes", "Любимые", "Плейлист", null, listOf(song, episode))
        val podcast = YandexCollection("album:1", "Шоу", "Альбом", null,
            listOf(episode.copy(id = "34:1", podcast = true)))
        val library = YandexLibrary("user", listOf(liked, podcast))
        assertEquals(song, hubSongs(emptyList(), emptyList(), emptyList(), emptyList(), library).single().yandex)
        assertEquals(2, liked.tracks.size)
    }
}
