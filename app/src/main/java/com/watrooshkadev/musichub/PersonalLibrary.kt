package com.watrooshkadev.musichub

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import org.json.JSONObject
import kotlinx.coroutines.launch

internal fun appendUnique(tracks: List<YouTubeTrack>, song: YouTubeTrack) =
    if (tracks.any { it.id == song.id }) tracks else tracks + song

internal fun continuation(currentId: String, candidates: List<YouTubeTrack>) =
    candidates.distinctBy { it.id }.filterNot { it.id == currentId }.shuffled().take(30)

@Composable
internal fun observeStore(name: String): Pair<SharedPreferences, Map<String, *>> {
    val context = LocalContext.current
    val prefs = remember(context, name) { context.getSharedPreferences(name, Context.MODE_PRIVATE) }
    var data by remember(prefs) { mutableStateOf(prefs.all) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> data = prefs.all }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return prefs to data
}

@Composable
internal fun AddSongButton(color: Color, resolve: suspend () -> YouTubeTrack?) {
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(Icons.Rounded.PlaylistAdd, "Добавить в плейлист", tint = color)
    }
    if (open) {
        val (prefs, data) = observeStore("hub_playlists")
        var name by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf(false) }
        fun add(key: String) {
            busy = true
            scope.launch {
                try {
                    val song = resolve() ?: error("No match")
                    val current = decodeTracks(prefs.getString(key, "[]") ?: "[]")
                    prefs.edit().putString(key, encodeTracks(appendUnique(current, song))).apply()
                    open = false
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) { error = true }
                finally { busy = false }
            }
        }
        AlertDialog(onDismissRequest = { open = false }, title = { Text("Добавить в плейлист") },
            text = {
                Column {
                    OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Новый плейлист") })
                    if (busy) LinearProgressIndicator()
                    if (error) Text("Не удалось подобрать запись. Попробуйте другую версию.")
                    LazyColumn(Modifier.heightIn(max = 240.dp)) {
                        items(data.keys.sorted()) { key ->
                            Text(key, Modifier.fillMaxWidth().clickable(enabled = !busy) { add(key) }.padding(vertical = 14.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !busy && name.isNotBlank(), onClick = { add(name.trim()) }) { Text("Добавить") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Отмена") } })
    }
}

@Composable
internal fun Playlists(ink: Color, wave: (FlowSeed) -> Unit, play: (List<YouTubeTrack>, Int) -> Unit) {
    val (prefs, data) = observeStore("hub_playlists")
    var selected by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf(false) }
    val key = selected
    BackHandler(key != null) { selected = null }
    CompositionLocalProvider(LocalContentColor provides ink) {
        if (key == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(name, { name = it }, Modifier.weight(1f), singleLine = true,
                    placeholder = { Text("Новый плейлист", color = ink.copy(alpha = 0.6f)) },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = ink, unfocusedTextColor = ink))
                TextButton(enabled = name.isNotBlank() && name.trim() !in data, onClick = {
                    prefs.edit().putString(name.trim(), "[]").apply()
                    name = ""
                }) { Text("Создать") }
            }
            Text("Добавляйте треки из библиотеки или плеера", Modifier.padding(vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall)
            LazyColumn {
                items(data.keys.sorted()) { title ->
                    Text(title, Modifier.fillMaxWidth().clickable { selected = title }.padding(vertical = 16.dp),
                        style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            val tracks = remember(key, data) { decodeTracks(data[key] as? String ?: "[]") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { selected = null }) { Text("Назад") }
                Text(key, Modifier.weight(1f))
                TextButton(onClick = { deleting = true }) { Text("Удалить") }
            }
            if (deleting) AlertDialog(onDismissRequest = { deleting = false },
                title = { Text("Удалить плейлист «$key»?") },
                confirmButton = { TextButton(onClick = {
                    prefs.edit().remove(key).apply()
                    deleting = false
                    selected = null
                }) { Text("Удалить") } },
                dismissButton = { TextButton(onClick = { deleting = false }) { Text("Отмена") } })
            if (tracks.isEmpty()) Text("В плейлисте пока нет треков")
            else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { play(tracks, 0) }) { Text("Слушать · ${tracks.size}") }
                FlowBadge { wave(FlowSeed(key, tracks = tracks)) }
            }
            LazyColumn {
                items(tracks.size) { i ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${tracks[i].title}\n${tracks[i].artist}", Modifier.weight(1f)
                            .clickable { play(tracks, i) }.padding(vertical = 12.dp))
                        TextButton(onClick = {
                            prefs.edit().putString(key, encodeTracks(tracks.filterIndexed { index, _ -> i != index })).apply()
                        }) { Text("Убрать") }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ListeningStats(ink: Color) {
    val (_, data) = observeStore("hub_listening")
    val rows = remember(data) { data.values.mapNotNull { runCatching { JSONObject(it as String) }.getOrNull() } }
    val total = rows.sumOf { it.optLong("ms") } / 1000
    val artists = rows.groupBy { it.optString("artist").ifBlank { "Без исполнителя" } }
        .mapValues { entry -> entry.value.sumOf { it.optLong("ms") } }.entries.sortedByDescending { it.value }
    CompositionLocalProvider(LocalContentColor provides ink) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("${total / 60} мин ${total % 60} с", style = MaterialTheme.typography.headlineMedium)
                Text("Запусков за всё время · ${rows.sumOf { it.optInt("plays") }}")
            }
            if (rows.isEmpty()) item { Text("Статистика появится после начала прослушивания") }
            else {
                item { Text("Исполнители по времени", style = MaterialTheme.typography.titleMedium) }
                items(artists.take(10)) { Text("${it.key} · ${it.value / 60000} мин ${it.value / 1000 % 60} с") }
                item { Text("Треки по числу запусков", style = MaterialTheme.typography.titleMedium) }
                items(rows.sortedByDescending { it.optInt("plays") }.take(10)) {
                    Text("${it.optString("title")} · ${it.optString("artist")} — ${it.optInt("plays")}")
                }
            }
        }
    }
}
