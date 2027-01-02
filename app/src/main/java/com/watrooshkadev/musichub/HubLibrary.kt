package com.watrooshkadev.musichub

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import coil.compose.AsyncImage
import androidx.activity.compose.BackHandler
import com.music.spotify.models.SpotifyTrack
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal data class HubSong(
    val title: String, val artist: String, val seconds: Long, val source: String,
    val direct: YouTubeTrack? = null, val spotify: SpotifyTrack? = null, val yandex: YandexTrack? = null
) {
    constructor(track: YouTubeTrack, source: String) :
        this(track.title, track.artist, track.durationSeconds, source, direct = track)
}

internal fun hubSongs(local: List<YouTubeTrack>, offline: List<YouTubeTrack>, favorites: List<YouTubeTrack>,
                      saved: List<SpotifyTrack>, library: YandexLibrary?): List<HubSong> {
    val seen = mutableMapOf<String, HubSong>()
    val songs = buildList<HubSong> {
        local.forEach { add(HubSong(it, "Устройство")) }
        offline.forEach { add(HubSong(it, "Загружено")) }
        favorites.forEach { add(HubSong(it, "YouTube Music")) }
        saved.forEach { song ->
            add(HubSong(song.name, song.artists.joinToString(", ") { it.name },
                song.durationMs / 1000L, "Spotify", spotify = song))
        }
        // An album may identify an episode even when its playlist entry lacks metadata.
        val collections = library?.collections.orEmpty()
        val episodes = collections.asSequence().flatMap { it.tracks.asSequence() }
            .filter { it.podcast == true }.map { it.id.substringBefore(':') }.toSet()
        for (group in collections) {
            for (track in group.tracks) {
                if (track.id.substringBefore(':') in episodes) continue
                add(HubSong(track.title, track.artist, track.seconds, "Яндекс Музыка", yandex = track))
            }
        }
    }
    val keys = mutableMapOf<String, String>()
    for (song in songs) {
        val id = song.direct?.id ?: "${song.source}:${song.spotify?.id ?: song.yandex?.id}"
        val key = keys.getOrPut(id) {
            if (song.seconds <= 0 || song.artist.isBlank()) id
            else "${normalized(song.title)}|${normalized(song.artist)}|${song.seconds}"
        }
        val original = seen[key]
        // Keep the first playable copy (local, then offline) and all searchable source labels.
        if (original == null) seen[key] = song
        else if (song.source !in original.source.split(" · ")) {
            seen[key] = original.copy(source = original.source + " · " + song.source)
        }
    }
    return seen.values.sortedBy { it.title.lowercase() }
}


internal enum class LibrarySection(val label: String) {
    ALL("Все треки"), PLAYLISTS("Плейлисты"), SOURCES("Сервисы"), HISTORY("История"), STATS("Статистика")
}

@Composable
internal fun LibrarySections(selected: LibrarySection, ink: Color, accent: Color, select: (LibrarySection) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
        LibrarySection.entries.forEach { section ->
            val active = section == selected
            Column(Modifier.width(108.dp).selectable(active, role = Role.Tab) { select(section) },
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(section.label, Modifier.padding(vertical = 12.dp), maxLines = 1,
                    color = if (active) accent else ink.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.labelLarge)
                Box(Modifier.fillMaxWidth().height(2.dp).background(if (active) accent else ink.copy(alpha = 0.12f)))
            }
        }
    }
}

@Composable
internal fun HubLibraryContent(
    songs: List<HubSong>, ink: Color, accent: Color, clear: (() -> Unit)?,
    cached: (HubSong) -> YouTubeTrack?,
    resolve: suspend (HubSong) -> YouTubeTrack?,
    search: suspend (String) -> List<YouTubeTrack>,
    save: (HubSong, YouTubeTrack) -> Unit,
    play: (YouTubeTrack, List<YouTubeTrack>) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<HubSong?>(null) }
    var options by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    val visible = remember(songs, query) {
        songs.filter { "${it.title} ${it.artist} ${it.source}".contains(query.trim(), ignoreCase = true) }
    }
    fun runAction(block: suspend () -> Unit) {
        busy = true
        message = ""
        scope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { message = "Ошибка поиска. Проверьте подключение и повторите." }
            finally { busy = false }
        }
    }
    fun start(song: HubSong, track: YouTubeTrack) {
        // Keep playback immediate without launching network searches for an entire library.
        val queue = if (clear != null) visible.mapNotNull { it.direct } else {
            val following = visible.asSequence().drop(visible.indexOf(song) + 1).take(100)
                .mapNotNull { it.direct ?: cached(it) }
            (sequenceOf(track) + following).distinctBy { it.id }.take(50).toList()
        }
        play(track, queue)
        editing = null
    }
    BackHandler(editing != null) { editing = null }
    CompositionLocalProvider(LocalContentColor provides ink) {
        Column(Modifier.fillMaxSize()) {
            val target = editing
            if (target == null) {
                OutlinedTextField(query, { query = it }, singleLine = true,
                    label = { Text("Трек, исполнитель или сервис") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = ink, unfocusedTextColor = ink,
                        unfocusedLabelColor = ink.copy(alpha = 0.7f), focusedLabelColor = accent,
                        focusedBorderColor = accent, unfocusedBorderColor = ink.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth())
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { editing = null }) { Text("Назад", color = accent) }
                Text("Выберите версию · ${target.title}", maxLines = 1)
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.error)
            LazyColumn(Modifier.weight(1f)) {
                if (target == null) {
                    if (visible.isEmpty()) item { Text("Нет треков", Modifier.padding(vertical = 16.dp)) }
                    items(visible) { song ->
                        Row(Modifier.fillMaxWidth().clickable(enabled = !busy) {
                            runAction {
                                val track = song.direct ?: resolve(song)
                                if (track == null) message = "Совпадение не найдено. Нажмите «Версия»."
                                else start(song, track)
                            }
                        }, verticalAlignment = Alignment.CenterVertically) {
                            val cover = song.direct?.thumbnailUrl ?: song.spotify?.album?.images?.firstOrNull()?.url ?: song.yandex?.cover
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(ink.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center) {
                                if (cover.isNullOrBlank()) Text("♫", color = accent)
                                else AsyncImage(cover, null, Modifier.fillMaxSize())
                            }
                            Column(Modifier.weight(1f).padding(start = 10.dp, top = 10.dp, bottom = 10.dp)) {
                                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(listOf(song.artist, song.source).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            AddSongButton(ink) { song.direct ?: resolve(song) }
                            if (song.direct == null) TextButton(enabled = !busy, onClick = {
                                runAction {
                                    options = search("${song.title} ${song.artist}")
                                    if (options.isEmpty()) message = "Других версий не найдено"
                                    else editing = song
                                }
                            }) { Text("Версия", color = accent) }
                        }
                    }
                } else {
                    items(options) { track ->
                        Text("${track.title}\n${track.artist} · ${track.durationSeconds / 60}:${(track.durationSeconds % 60).toString().padStart(2, '0')}",
                            Modifier.fillMaxWidth().clickable {
                                save(target, track)
                                start(target, track)
                            }.padding(vertical = 12.dp))
                    }
                }
            }
            if (clear != null && songs.isNotEmpty()) TextButton(onClick = {
                if (confirm) { clear(); confirm = false } else confirm = true
            }) { Text(if (confirm) "Удалить всё?" else "Очистить") }
        }
    }
}
