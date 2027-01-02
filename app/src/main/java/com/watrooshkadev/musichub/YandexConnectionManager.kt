package com.watrooshkadev.musichub

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.util.AtomicFile
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.io.File
import java.util.UUID

internal data class YandexDeviceCode(val code: String, val url: String, val deviceCode: String, val expires: Long, val interval: Long)
internal data class YandexTrack(val id: String, val title: String, val artist: String, val seconds: Long, val cover: String?, val podcast: Boolean? = false)
internal data class YandexCollection(val id: String, val title: String, val type: String, val cover: String?, val tracks: List<YandexTrack>)
internal data class YandexLibrary(val name: String, val collections: List<YandexCollection>, val warnings: List<String> = emptyList())

/** Read-only metadata client. No playback, download-info, or Yandex audio URLs. */
internal object YandexConnectionManager {
    private const val API = "https://api.music.yandex.net"
    private const val OAUTH = "https://oauth.yandex.ru"
    // Public native OAuth client parameters documented by MarshalX/yandex-music-api.
    // Device authorization is explicitly confirmed by the account owner on Yandex.
    private const val CLIENT_ID = "23cabbbdc6cd418abb4b39c32c41195d"
    private const val CLIENT_SECRET = "53bc75238f0c4d08a118e51fe9203300"
    private fun sessionFile(context: Context) = AtomicFile(File(context.noBackupFilesDir, "yandex_music_session.json"))
    private fun libraryFile(context: Context) = AtomicFile(File(context.noBackupFilesDir, "yandex_music_library.json"))
    private fun read(file: AtomicFile): JSONObject? = runCatching { JSONObject(file.readFully().toString(Charsets.UTF_8)) }.getOrNull()
    private fun write(file: AtomicFile, value: JSONObject) {
        val out = file.startWrite()
        try { out.write(value.toString().toByteArray(Charsets.UTF_8)); file.finishWrite(out) }
        catch (error: Exception) { file.failWrite(out); throw error }
    }
    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")
    private fun form(values: Map<String, String>) = values.entries.flatMap { entry ->
        if (entry.key == "track-ids") entry.value.split(",").map { enc(entry.key) + "=" + enc(it) }
        else listOf(enc(entry.key) + "=" + enc(entry.value))
    }.joinToString("&")
    private class ApiError(val status: Int, val code: String) : java.io.IOException("Яндекс Музыка: HTTP $status ($code)")
    private fun request(url: String, token: String? = null, body: Map<String, String>? = null): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "Music HUB")
            if (token != null) connection.setRequestProperty("Authorization", "OAuth $token")
            if (body != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                connection.outputStream.use { it.write(form(body).toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            if (status !in 200..299) {
                val error = runCatching {
                    JSONObject(connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty())
                }.getOrNull()
                throw ApiError(status, error?.optString("error")?.takeIf { it.matches(Regex("[a-zA-Z0-9_ -]{1,80}")) } ?: "request_failed")
            }
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally { connection.disconnect() }
    }

    suspend fun requestCode(context: Context): YandexDeviceCode = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("yandex_music_device", Context.MODE_PRIVATE)
        val device = prefs.getString("id", null) ?: UUID.randomUUID().toString().also { prefs.edit().putString("id", it).apply() }
        val obj = request("$OAUTH/device/code", body = mapOf("client_id" to CLIENT_ID, "device_id" to device, "device_name" to "Music HUB"))
        YandexDeviceCode(obj.getString("user_code"), obj.optString("verification_url", "https://ya.ru/device"),
            obj.getString("device_code"), obj.optLong("expires_in", 300L), obj.optLong("interval", 5L).coerceAtLeast(5L))
    }

    suspend fun authorize(context: Context, code: YandexDeviceCode) = withContext(Dispatchers.IO) {
        val deadline = SystemClock.elapsedRealtime() + code.expires * 1000
        var interval = code.interval
        while (SystemClock.elapsedRealtime() < deadline) {
            delay(interval * 1000)
            try {
                val result = request("$OAUTH/token", body = mapOf("grant_type" to "device_code", "code" to code.deviceCode,
                    "client_id" to CLIENT_ID, "client_secret" to CLIENT_SECRET))
                val token = result.getString("access_token")
                require(token.isNotBlank())
                // Validate music API access before treating the account as connected.
                request("$API/account/status", token)
                write(sessionFile(context), result)
                return@withContext
            } catch (error: ApiError) {
                if (error.code == "slow_down") interval += 5
                else if (error.code != "authorization_pending") throw error
            }
        }
        error("Срок действия кода истёк. Запросите новый.")
    }

    fun connected(context: Context) = !read(sessionFile(context))?.optString("access_token").isNullOrBlank()
    fun disconnect(context: Context) {
        sessionFile(context).delete()
        libraryFile(context).delete()
        context.getSharedPreferences("yandex_music_matches", Context.MODE_PRIVATE).edit().clear().apply()
    }
    private fun objects(value: JSONArray?): List<JSONObject> = if (value == null) emptyList() else
        (0 until value.length()).mapNotNull { value.optJSONObject(it) }
    private fun cover(value: String?): String? = value?.takeIf { it.isNotBlank() && it != "null" }?.replace("%%", "400x400")?.let {
        if (it.startsWith("https://")) it else if (it.startsWith("http://")) it.replaceFirst("http://", "https://") else "https://$it"
    }
    internal fun isPodcast(obj: JSONObject): Boolean {
        fun marked(item: JSONObject): Boolean =
            listOf("type", "trackType", "albumType", "genre").any {
                item.optString(it).lowercase() in setOf("podcast", "podcasts", "podcast-episode", "podcast_episode", "episode")
            } || item.optBoolean("isPodcast") || item.optJSONObject("podcastEpisodeInfo") != null
        return marked(obj) || objects(obj.optJSONArray("albums")).any(::marked)
    }

    private fun track(obj: JSONObject): YandexTrack? {
        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
        val title = obj.optString("title").takeIf { it.isNotBlank() } ?: return null
        val artist = objects(obj.optJSONArray("artists")).map { it.optString("name") }.filter { it.isNotBlank() }.joinToString(", ")
        return YandexTrack(id, title, artist, obj.optLong("durationMs") / 1000, cover(obj.optString("coverUri")), isPodcast(obj))
    }
    private fun serialize(t: YandexTrack) = JSONObject().put("id", t.id).put("title", t.title).put("artist", t.artist).put("seconds", t.seconds).put("cover", t.cover).put("podcast", t.podcast)
    private fun deserialize(obj: JSONObject) = YandexTrack(obj.getString("id"), obj.getString("title"), obj.optString("artist"), obj.optLong("seconds"), obj.optString("cover").takeIf { it.isNotBlank() && it != "null" },
        if (obj.has("podcast")) obj.optBoolean("podcast") else null)
    fun cached(context: Context): YandexLibrary? = runCatching {
        val obj = read(libraryFile(context)) ?: return null
        YandexLibrary(obj.getString("name"), objects(obj.optJSONArray("collections")).map { item ->
            YandexCollection(item.getString("id"), item.getString("title"), item.getString("type"),
                item.optString("cover").takeIf { it.isNotBlank() && it != "null" },
                objects(item.optJSONArray("tracks")).map(::deserialize))
        })
    }.getOrNull()

    suspend fun refresh(context: Context): YandexLibrary = withContext(Dispatchers.IO) {
        val token = read(sessionFile(context))?.optString("access_token")?.takeIf { it.isNotBlank() } ?: error("Подключите Яндекс Музыку")
        fun get(path: String): Any = request("$API$path", token).get("result")
        val account = (get("/account/status") as JSONObject).getJSONObject("account")
        val uid = account.getString("uid")
        val name = account.optString("displayName").ifBlank { account.optString("login").ifBlank { "Яндекс Музыка" } }
        val previous = cached(context)?.collections.orEmpty().associateBy { it.id }
        val warnings = mutableListOf<String>()
        val collections = linkedMapOf<String, YandexCollection>()
        fun guarded(label: String, old: () -> Unit = {}, block: () -> Unit) {
            try { block() } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                warnings.add("$label: ${error.message ?: "ошибка"}")
                old()
            }
        }
        fun hydrate(rows: List<JSONObject>): List<YandexTrack> {
            val parsed = mutableMapOf<String, YandexTrack>()
            val ids = rows.mapNotNull { row ->
                val full = row.optJSONObject("track") ?: row
                val id = full.optString("id").ifBlank { row.optString("trackId") }
                if (id.isBlank()) null else {
                    track(full)?.let { parsed[id.substringBefore(":")] = it }
                    id
                }
            }
            for (chunk in ids.distinct().filterNot { it.substringBefore(":") in parsed }.chunked(50)) {
                val response = request("$API/tracks", token, mapOf("track-ids" to chunk.joinToString(","), "with-positions" to "true"))
                objects(response.optJSONArray("result")).mapNotNull(::track).forEach { parsed[it.id.substringBefore(":")] = it }
            }
            return ids.mapNotNull { parsed[it.substringBefore(":")] }
        }
        fun addPlaylist(item: JSONObject, fallbackOwner: String) {
            val kind = item.optString("kind")
            val uuid = item.optString("playlistUuid").ifBlank { item.optString("uuid") }
            val owner = item.optJSONObject("owner")?.optString("uid")?.takeIf { it.isNotBlank() } ?: fallbackOwner
            val key = if (uuid.isNotBlank()) "playlist:$uuid" else "playlist:$owner:$kind"
            if (key in collections || (kind.isBlank() && uuid.isBlank())) return
            guarded(item.optString("title").ifBlank { "Плейлист" }, { previous[key]?.let { collections[key] = it } }) {
                val legacy = "/users/${enc(owner)}/playlists/${enc(kind)}?richTracks=true"
                val detail = if (uuid.isNotBlank()) {
                    try { get("/playlist/${enc(uuid)}?richTracks=false") as JSONObject }
                    catch (error: ApiError) {
                        if (kind.isBlank() || error.status !in listOf(400, 404)) throw error
                        get(legacy) as JSONObject
                    }
                } else get(legacy) as JSONObject
                val tracks = hydrate(objects(detail.optJSONArray("tracks")))
                val title = detail.optString("title").ifBlank { item.optString("title").ifBlank { "Плейлист" } }
                val image = detail.optJSONObject("cover")?.optString("uri") ?: item.optJSONObject("cover")?.optString("uri")
                collections[key] = YandexCollection(key, title, "Плейлист", cover(image) ?: tracks.firstOrNull()?.cover, tracks)
            }
        }
        guarded("Любимые треки", { previous["likes"]?.let { collections["likes"] = it } }) {
            val result = get("/users/${enc(uid)}/likes/tracks") as JSONObject
            val tracks = hydrate(objects((result.optJSONObject("library") ?: result).optJSONArray("tracks")))
            collections["likes"] = YandexCollection("likes", "Любимые треки", "Плейлист", tracks.firstOrNull()?.cover, tracks)
        }
        guarded("Мои плейлисты", { previous.values.filter { it.type == "Плейлист" }.forEach { collections.putIfAbsent(it.id, it) } }) {
            objects(get("/users/${enc(uid)}/playlists/list") as? JSONArray).forEach { addPlaylist(it, uid) }
        }
        guarded("Сохранённые плейлисты", { previous.values.filter { it.type == "Плейлист" }.forEach { collections.putIfAbsent(it.id, it) } }) {
            objects(get("/users/${enc(uid)}/likes/playlists") as? JSONArray).forEach { addPlaylist(it.optJSONObject("playlist") ?: it, uid) }
        }
        guarded("Альбомы", { previous.values.filter { it.type == "Альбом" }.forEach { collections.putIfAbsent(it.id, it) } }) {
            objects(get("/users/${enc(uid)}/likes/albums?rich=true") as? JSONArray).forEach { row ->
                val album = row.optJSONObject("album") ?: row
                val id = album.optString("id").ifBlank { row.optString("albumId") }
                if (id.isBlank()) return@forEach
                val key = "album:$id"
                guarded(album.optString("title").ifBlank { "Альбом" }, { previous[key]?.let { collections[key] = it } }) {
                    val detail = get("/albums/${enc(id)}/with-tracks") as JSONObject
                    val volumes = detail.optJSONArray("volumes")
                    val rows = if (volumes == null) emptyList() else (0 until volumes.length()).flatMap { objects(volumes.optJSONArray(it)) }
                    val hydrated = hydrate(rows)
                    val tracks = if (isPodcast(detail) || isPodcast(album)) {
                        hydrated.map { it.copy(podcast = true) }
                    } else hydrated
                    collections[key] = YandexCollection(key, detail.optString("title").ifBlank { "Альбом" }, "Альбом", cover(detail.optString("coverUri")), tracks)
                }
            }
        }
        val library = YandexLibrary(name, collections.values.toList(), warnings)
        write(libraryFile(context), JSONObject().put("name", name).put("collections", JSONArray(library.collections.map { item ->
            JSONObject().put("id", item.id).put("title", item.title).put("type", item.type).put("cover", item.cover)
                .put("tracks", JSONArray(item.tracks.map(::serialize)))
        })))
        library
    }
    fun match(context: Context, id: String): YouTubeTrack? = runCatching {
        val raw = context.getSharedPreferences("yandex_music_matches", Context.MODE_PRIVATE).getString(id, null) ?: return null
        val obj = JSONObject(raw)
        YouTubeTrack(obj.getString("id"), obj.getString("title"), obj.getString("artist"), obj.optLong("seconds"),
            obj.optString("cover").takeIf { it.isNotBlank() && it != "null" }, obj.getString("url"))
    }.getOrNull()
    fun saveMatch(context: Context, id: String, track: YouTubeTrack) {
        val raw = JSONObject().put("id", track.id).put("title", track.title).put("artist", track.artist)
            .put("seconds", track.durationSeconds).put("cover", track.thumbnailUrl).put("url", track.pageUrl)
        context.getSharedPreferences("yandex_music_matches", Context.MODE_PRIVATE).edit().putString(id, raw.toString()).apply()
    }
}
