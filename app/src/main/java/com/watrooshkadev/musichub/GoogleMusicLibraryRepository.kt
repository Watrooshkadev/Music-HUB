package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Duration

data class GoogleMusicProfile(
    val name: String,
    val email: String,
    val photoUrl: String?
)

class GoogleMusicLibraryRepository {

    suspend fun loadProfile(accessToken: String): GoogleMusicProfile = withContext(Dispatchers.IO) {
        val json = requestJson(
            url = "https://www.googleapis.com/oauth2/v2/userinfo",
            accessToken = accessToken
        )
        GoogleMusicProfile(
            name = json.optString("name").ifBlank { json.optString("email") },
            email = json.optString("email"),
            photoUrl = json.optString("picture").takeIf { it.isNotBlank() }
        )
    }

    suspend fun loadLikedTracks(accessToken: String): List<YouTubeTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<YouTubeTrack>()
        var pageToken: String? = null
        var pages = 0

        do {
            val query = buildString {
                append("https://www.googleapis.com/youtube/v3/videos")
                append("?part=snippet,contentDetails&myRating=like&maxResults=50")
                if (!pageToken.isNullOrBlank()) {
                    append("&pageToken=")
                    append(URLEncoder.encode(pageToken, "UTF-8"))
                }
            }
            val json = requestJson(query, accessToken)
            val items = json.optJSONArray("items")
            if (items != null) {
                for (index in 0 until items.length()) {
                    val item = items.optJSONObject(index) ?: continue
                    val id = item.optString("id")
                    val snippet = item.optJSONObject("snippet") ?: continue
                    if (id.isBlank()) continue
                    val thumbnails = snippet.optJSONObject("thumbnails")
                    val thumbnail = thumbnails?.optJSONObject("high")?.optString("url")
                        ?.takeIf { !it.isNullOrBlank() }
                        ?: thumbnails?.optJSONObject("medium")?.optString("url")
                            ?.takeIf { !it.isNullOrBlank() }
                        ?: thumbnails?.optJSONObject("default")?.optString("url")
                            ?.takeIf { !it.isNullOrBlank() }
                    val durationText = item.optJSONObject("contentDetails")?.optString("duration").orEmpty()
                    val durationSeconds = runCatching { Duration.parse(durationText).seconds }.getOrDefault(0L)
                    tracks += YouTubeTrack(
                        id = id,
                        title = snippet.optString("title").ifBlank { "Без названия" },
                        artist = snippet.optString("channelTitle").ifBlank { "YouTube" },
                        durationSeconds = durationSeconds,
                        thumbnailUrl = thumbnail,
                        pageUrl = "https://www.youtube.com/watch?v=$id"
                    )
                }
            }
            pageToken = json.optString("nextPageToken").takeIf { it.isNotBlank() }
            pages++
        } while (pageToken != null && pages < 5)

        tracks
    }

    suspend fun setLiked(accessToken: String, videoId: String, liked: Boolean) = withContext(Dispatchers.IO) {
        val rating = if (liked) "like" else "none"
        val encodedId = URLEncoder.encode(videoId, "UTF-8")
        val connection = (URL(
            "https://www.googleapis.com/youtube/v3/videos/rate?id=$encodedId&rating=$rating"
        ).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
            doOutput = true
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val errorText = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val message = runCatching {
                    JSONObject(errorText).optJSONObject("error")?.optString("message")
                }.getOrNull()
                throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "Google API вернул ошибку $code")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun requestJson(url: String, accessToken: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull()
                throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "Google API вернул ошибку $code")
            }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
