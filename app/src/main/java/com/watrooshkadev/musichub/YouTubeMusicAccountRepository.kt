package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.Locale

data class YouTubeMusicLibraryItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val playlistId: String? = null,
    val trackCount: Int? = null
)

data class YouTubeMusicAccountData(
    val displayName: String,
    val likedTracks: List<YouTubeTrack>,
    val playlists: List<YouTubeMusicLibraryItem>,
    val albums: List<YouTubeMusicLibraryItem>
)

class YouTubeMusicAccountRepository {
    companion object {
        private const val API = "https://music.youtube.com/youtubei/v1/"
        private const val CLIENT_VERSION = "1.20261115.14.00"
        private const val CLIENT_NAME = "67"
        private const val ORIGIN = "https://music.youtube.com"
    }

    suspend fun validateSession(cookie: String, visitorData: String, dataSyncId: String): String =
        withContext(Dispatchers.IO) {
            require(cookieHasAuth(cookie)) { "Google-сессия не найдена. Войди в аккаунт YouTube Music." }
            val response = post(
                "account/account_menu",
                context(visitorData, dataSyncId),
                cookie
            )
            val activeHeader = findObjects(response, "activeAccountHeaderRenderer").firstOrNull()
            val accountName = activeHeader?.optJSONObject("accountName")
            val title = accountName?.optString("simpleText").orEmpty().ifBlank {
                accountName?.optJSONArray("runs")?.optJSONObject(0)?.optString("text").orEmpty()
            }.ifBlank {
                activeHeader?.optJSONObject("accountPhoto")?.optString("accessibility").orEmpty()
            }
            title.ifBlank { "YouTube Music" }
        }

    suspend fun loadAccountData(cookie: String, visitorData: String, dataSyncId: String): YouTubeMusicAccountData =
        withContext(Dispatchers.IO) {
            val liked = browse("VLLM", cookie, visitorData, dataSyncId)
            val playlists = browse("FEmusic_liked_playlists", cookie, visitorData, dataSyncId)
            val albums = browse("FEmusic_liked_albums", cookie, visitorData, dataSyncId)
            YouTubeMusicAccountData(
                displayName = "YouTube Music",
                likedTracks = parseTracks(liked),
                playlists = parseLibraryItems(playlists, "playlist"),
                albums = parseLibraryItems(albums, "album")
            )
        }

    suspend fun loadPlaylistTracks(
        browseId: String,
        cookie: String,
        visitorData: String,
        dataSyncId: String
    ): List<YouTubeTrack> = withContext(Dispatchers.IO) {
        require(browseId.isNotBlank()) { "Не удалось определить идентификатор плейлиста." }
        parseTracks(browse(browseId, cookie, visitorData, dataSyncId))
    }

    suspend fun setLiked(cookie: String, visitorData: String, dataSyncId: String, videoId: String, liked: Boolean) =
        withContext(Dispatchers.IO) {
            require(cookieHasAuth(cookie)) { "Сначала войди в Google-аккаунт." }
            val target = JSONObject().put("videoId", videoId)
            post(if (liked) "like/like" else "like/removelike",
                context(visitorData, dataSyncId).put("target", target), cookie)
        }

    private suspend fun browse(browseId: String, cookie: String, visitorData: String, dataSyncId: String): JSONObject {
        val body = context(visitorData, dataSyncId).put("browseId", browseId)
        return post("browse", body, cookie)
    }

    private fun context(visitorData: String, dataSyncId: String): JSONObject {
        val client = JSONObject()
            .put("clientName", "WEB_REMIX")
            .put("clientVersion", CLIENT_VERSION)
            .put("hl", Locale.getDefault().language.ifBlank { "en" })
            .put("gl", Locale.getDefault().country.ifBlank { "US" })
        if (visitorData.isNotBlank()) client.put("visitorData", visitorData)
        val user = JSONObject()
        if (dataSyncId.isNotBlank()) user.put("onBehalfOfUser", dataSyncId)
        return JSONObject().put("context", JSONObject().put("client", client).put("user", user))
    }

    private suspend fun post(path: String, body: JSONObject, cookie: String): JSONObject {
        var lastDnsError: UnknownHostException? = null
        repeat(3) { attempt ->
            try {
                return postOnce(path, body, cookie)
            } catch (error: UnknownHostException) {
                lastDnsError = error
                if (attempt < 2) delay(800L * (attempt + 1))
            }
        }
        throw IllegalStateException(
            "DNS: не удалось разрешить адрес music.youtube.com после 3 попыток. Проверьте DNS и подключение к интернету.",
            lastDnsError
        )
    }

    private fun postOnce(path: String, body: JSONObject, cookie: String): JSONObject {
        val timestamp = System.currentTimeMillis() / 1000
        val sapisid = parseCookies(cookie)["SAPISID"]
            ?: parseCookies(cookie)["__Secure-3PAPISID"]
            ?: parseCookies(cookie)["__Secure-1PAPISID"]
            ?: throw IllegalStateException("В сессии Google отсутствует ключ авторизации SAPISID.")
        val digest = sha1("$timestamp $sapisid $ORIGIN")
        val connection = (URL("$API$path?prettyPrint=false").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Origin", ORIGIN)
            setRequestProperty("Referer", "$ORIGIN/")
            setRequestProperty("X-Origin", ORIGIN)
            setRequestProperty("X-Goog-Api-Format-Version", "1")
            setRequestProperty("X-YouTube-Client-Name", CLIENT_NAME)
            setRequestProperty("X-YouTube-Client-Version", CLIENT_VERSION)
            setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36")
            setRequestProperty("Cookie", cookie)
            setRequestProperty("Authorization", "SAPISIDHASH ${timestamp}_$digest")
            outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(text).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException(detail?.takeIf { it.isNotBlank() } ?: "YouTube Music API: HTTP $code")
            }
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseTracks(root: JSONObject): List<YouTubeTrack> {
        val seen = HashSet<String>()
        return findObjects(root, "musicResponsiveListItemRenderer").mapNotNull { renderer ->
            val playlistData = renderer.optJSONObject("playlistItemData")
            val videoId = playlistData?.optString("videoId").orEmpty().ifBlank {
                findObjects(renderer, "watchEndpoint").firstOrNull()?.optString("videoId").orEmpty()
            }
            if (videoId.isBlank() || !seen.add(videoId)) return@mapNotNull null
            val columns = renderer.optJSONArray("flexColumns")
            val title = columnText(columns, 0).ifBlank { "Без названия" }
            val artist = columnText(columns, 1).ifBlank { "YouTube Music" }
            val thumbnail = firstThumbnail(renderer)
            val duration = columnText(renderer.optJSONArray("fixedColumns"), 0).split(":")
                .mapNotNull { it.toLongOrNull() }.let { parts ->
                    when (parts.size) {
                        2 -> parts[0] * 60 + parts[1]
                        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
                        else -> 0L
                    }
                }
            YouTubeTrack(
                id = videoId,
                title = title,
                artist = artist,
                durationSeconds = duration,
                thumbnailUrl = thumbnail,
                pageUrl = "https://www.youtube.com/watch?v=$videoId"
            )
        }
    }

    private fun parseLibraryItems(root: JSONObject, kind: String): List<YouTubeMusicLibraryItem> {
        val seen = HashSet<String>()
        return findObjects(root, "musicTwoRowItemRenderer").mapNotNull { renderer ->
            val title = renderer.optJSONObject("title")?.let(::runsText).orEmpty().ifBlank { return@mapNotNull null }
            val browseId = renderer.optJSONObject("navigationEndpoint")
                ?.optJSONObject("browseEndpoint")?.optString("browseId").orEmpty()
            if (browseId.isBlank() || !seen.add(browseId)) return@mapNotNull null
            val subtitle = renderer.optJSONObject("subtitle")?.let(::runsText).orEmpty()
            val countMatch = Regex("(\\d+)\\s*(?:songs?|tracks?|песен|композиций)", RegexOption.IGNORE_CASE).find(subtitle)
            val trackCount = countMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
            val playlistId = findObjects(renderer, "watchPlaylistEndpoint").firstOrNull()
                ?.optString("playlistId")?.takeIf { it.isNotBlank() }
                ?: browseId.removePrefix("VL").takeIf { kind == "playlist" }
            if (kind == "playlist" && (playlistId == "LM" || playlistId == "SE")) return@mapNotNull null
            YouTubeMusicLibraryItem(
                id = browseId,
                title = title,
                subtitle = subtitle,
                thumbnailUrl = firstThumbnail(renderer),
                playlistId = playlistId,
                trackCount = trackCount
            )
        }
    }

    private fun columnText(columns: JSONArray?, index: Int): String {
        val renderer = columns?.optJSONObject(index)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?: return ""
        return renderer.optJSONObject("text")?.let(::runsText).orEmpty()
    }

    private fun runsText(value: JSONObject): String {
        value.optString("simpleText").takeIf { it.isNotBlank() }?.let { return it }
        val runs = value.optJSONArray("runs") ?: return ""
        return (0 until runs.length()).joinToString("") { runs.optJSONObject(it)?.optString("text").orEmpty() }
    }

    private fun firstThumbnail(root: JSONObject): String? {
        val candidates = findObjects(root, "musicThumbnailRenderer") + findObjects(root, "thumbnailRenderer")
        val bestThumbnail = candidates
            .flatMap { candidate ->
                val thumbs = candidate.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                    ?: return@flatMap emptyList<JSONObject>()
                (0 until thumbs.length()).mapNotNull { index -> thumbs.optJSONObject(index) }
            }
            .maxByOrNull { thumbnail ->
                thumbnail.optInt("width").coerceAtLeast(0).toLong() *
                    thumbnail.optInt("height").coerceAtLeast(0).toLong()
            }
        val url = bestThumbnail?.optString("url")?.takeIf { it.isNotBlank() } ?: return null
        // Keep artwork quality independent from the audio traffic-saving setting.
        // YouTube Music often supplies small size hints even when larger renditions exist.
        return url.replace(Regex("=w\\d+-h\\d+"), "=w800-h800")
            .replace(Regex("=s\\d+"), "=s800")
    }

    private fun findObjects(value: JSONObject, key: String): List<JSONObject> {
        val found = mutableListOf<JSONObject>()
        fun walk(current: Any?) {
            when (current) {
                is JSONObject -> {
                    val keys = current.keys()
                    while (keys.hasNext()) {
                        val name = keys.next()
                        val child = current.opt(name)
                        if (name == key && child is JSONObject) found += child
                        walk(child)
                    }
                }
                is JSONArray -> for (i in 0 until current.length()) walk(current.opt(i))
            }
        }
        walk(value)
        return found
    }

    private fun parseCookies(cookie: String): Map<String, String> =
        cookie.split(';').mapNotNull { part ->
            val index = part.indexOf('=')
            if (index <= 0) null else part.substring(0, index).trim() to part.substring(index + 1).trim()
        }.toMap()

    private fun cookieHasAuth(cookie: String): Boolean {
        val cookies = parseCookies(cookie)
        return cookies.containsKey("SAPISID") || cookies.containsKey("__Secure-3PAPISID") ||
            cookies.containsKey("__Secure-1PAPISID")
    }

    private fun sha1(value: String): String =
        MessageDigest.getInstance("SHA-1").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
}
