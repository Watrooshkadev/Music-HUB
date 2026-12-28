package com.watrooshkadev.musichub

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal fun YouTubeTrack.isSoundCloud() = id.startsWith("soundcloud:tracks:")

private object CloudSession {
    var key by mutableStateOf("")
    var code by mutableStateOf("")
    suspend fun request(origin: String, path: String, token: String, post: Boolean = false) =
        withContext(Dispatchers.IO) {
            require(origin.matches(Regex("https://[a-zA-Z0-9.-]+(:[0-9]+)?")))
            val conn = URL(origin + path).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 10000
                conn.readTimeout = 30000
                conn.instanceFollowRedirects = false
                conn.useCaches = false
                conn.requestMethod = if (post) "POST" else "GET"
                conn.setRequestProperty("Authorization", "Bearer $token")
                when (conn.responseCode) {
                    401 -> error("Проверь код или войди заново")
                    404 -> error("Полная версия недоступна")
                    200 -> JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    else -> error("Ошибка сервера SoundCloud")
                }
            } finally { conn.disconnect() }
        }
}

internal suspend fun soundCloudItem(context: android.content.Context, track: YouTubeTrack): MediaItem {
    val key = CloudSession.key
    check(key.isNotEmpty()) { "Войди в SoundCloud в настройках" }
    val result = CloudSession.request(context.getString(R.string.soundcloud_origin).trimEnd('/'),
        "/stream?urn=" + Uri.encode(track.id), key)
    check(key == CloudSession.key)
    val url = result.getString("url")
    require(url.startsWith("https://"))
    return MediaItem.Builder().setMediaId(track.id).setUri(url).setMimeType(MimeTypes.APPLICATION_M3U8)
        .setMediaMetadata(MediaMetadata.Builder().setTitle(track.title)
            .setArtist(track.artist + " · SoundCloud")
            .setArtworkUri(track.thumbnailUrl?.let { Uri.parse(it) }).build()).build()
}

@Composable
internal fun SoundCloudSettings(ink: Color, play: (List<YouTubeTrack>, Int) -> Unit, stop: () -> Unit) {
    val context = LocalContext.current
    val origin = context.getString(R.string.soundcloud_origin).trimEnd('/')
    var open by remember { mutableStateOf(false) }
    val key = CloudSession.key
    Column(Modifier.fillMaxWidth().clickable { open = true }.padding(14.dp)) {
        Text("SoundCloud", color = ink, style = MaterialTheme.typography.titleMedium)
        Text(if (key.isEmpty()) "Подключить аккаунт" else "Открыть библиотеку",
            color = ink.copy(alpha = 0.75f))
    }
    if (!open) return
    val scope = rememberCoroutineScope()
    var uploads by remember { mutableStateOf(true) }
    var rows by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(key, uploads) {
        rows = emptyList()
        if (key.isEmpty()) return@LaunchedEffect
        message = "Загрузка…"
        try {
            val data = CloudSession.request(origin, if (uploads) "/uploads" else "/likes", key)
                .getJSONArray("tracks")
            rows = List(data.length()) { i ->
                val t = data.getJSONObject(i)
                YouTubeTrack(t.getString("urn"), t.optString("title"), t.optString("artist"),
                    t.optLong("duration") / 1000, t.optString("artwork").takeIf { it.startsWith("https://") },
                    t.optString("link"))
            }.distinctBy { it.id }
            message = if (rows.isEmpty()) "Нет доступных треков" else ""
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { message = e.message.orEmpty() }
    }
    AlertDialog(onDismissRequest = { open = false }, title = { Text("SoundCloud") },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Закрыть") } },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp)) {
                if (origin.isBlank()) item {
                    Text("Для подключения нужен адрес сервера SoundCloud в настройках сборки Music HUB.")
                } else if (key.isEmpty()) item {
                    Text("Войди через браузер и вставь одноразовый код.")
                    TextButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$origin/login"))) }
                            .onFailure { message = "Не удалось открыть браузер" }
                    }) { Text("Войти в SoundCloud") }
                    OutlinedTextField(CloudSession.code, { CloudSession.code = it.trim().take(16) },
                        singleLine = true, label = { Text("Код") })
                    Button(enabled = !busy && CloudSession.code.matches(Regex("[a-f0-9]{16}")),
                        onClick = {
                            busy = true
                            scope.launch {
                                try {
                                    val result = CloudSession.request(origin, "/pair", CloudSession.code, true)
                                    CloudSession.key = result.getString("session")
                                    CloudSession.code = ""
                                } catch (e: CancellationException) { throw e }
                                catch (e: Exception) { message = e.message.orEmpty() }
                                finally { busy = false }
                            }
                        }) { Text("Подключить") }
                } else {
                    item {
                        Row {
                            TextButton(enabled = !uploads, onClick = { uploads = true }) { Text("Мои треки") }
                            TextButton(enabled = uploads, onClick = { uploads = false }) { Text("Лайки") }
                        }
                        if (!uploads) Text("Только треки с пометкой No Rights Reserved",
                            style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = {
                            stop()
                            CloudSession.key = ""
                            scope.launch { runCatching { CloudSession.request(origin, "/logout", key, true) } }
                        }) { Text("Выйти") }
                    }
                    itemsIndexed(rows) { i, track ->
                        Column(Modifier.fillMaxWidth().clickable { play(rows, i); open = false }.padding(vertical = 8.dp)) {
                            Text(track.title, style = MaterialTheme.typography.titleSmall)
                            Text(track.artist, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = {
                                if (track.pageUrl.startsWith("https://")) runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(track.pageUrl)))
                                }
                            }) { Text("Открыть в SoundCloud") }
                        }
                    }
                }
                if (message.isNotBlank()) item { Text(message) }
            }
        })
}
