package com.watrooshkadev.musichub.integrations.youtube

import android.os.SystemClock
import android.text.Html
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import java.io.IOException
import java.time.Year
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONArray
import org.json.JSONObject
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfoItem

data class YouTubeMusicCategory(val title: String, val params: String)
data class YouTubeMusicCategoryPlaylist(val id: String, val title: String, val subtitle: String, val thumbnailUrl: String?, val browseId: String)

data class ResolvedAudioStream(
    val url: String,
    val manifestMimeType: String? = null,
    val fallbackManifestUrl: String? = null,
    val fallbackManifestMimeType: String? = null,
    val fallbackUrl: String? = null,
    val videoUrl: String? = null
)

class YouTubeMusicRepository {

    suspend fun searchSongs(query: String): List<YouTubeTrack> = withContext(Dispatchers.IO) {
        require(query.trim().length >= 2) { "Введите минимум два символа" }
        initializeExtractor()

        val service = ServiceList.YouTube
        val queryHandler = service.searchQHFactory.fromQuery(
            query.trim(),
            listOf("music_songs"),
            ""
        )
        val extractor = service.getSearchExtractor(queryHandler)
        extractor.fetchPage()
        extractor.initialPage.items.toTracks()
    }

    /**
     * Real YouTube Music chart feed instead of pretending that a generic
     * search query is a "popular" list.
     */
    suspend fun getTrendingMusic(): List<YouTubeTrack> = withContext(Dispatchers.IO) {
        initializeExtractor()
        val chartTracks = runCatching {
            val extractor = ServiceList.YouTube.kioskList.getExtractorById("trending_music", null)
            extractor.fetchPage()
            extractor.initialPage.items.toTracks()
        }.getOrDefault(emptyList())

        if (chartTracks.size >= 8) return@withContext chartTracks.take(30)

        // YouTube periodically changes or disables public kiosk feeds.
        // Fall back to music-chart searches so Home is not left empty.
        val year = Year.now().value
        val fallbackTracks = coroutineScope {
            listOf("top songs $year", "global hit songs $year")
                .map { term -> async(Dispatchers.IO) { runCatching { searchSongs(term) }.getOrDefault(emptyList()) } }
                .flatMap { it.await() }
        }
        (chartTracks + fallbackTracks).distinctBy { it.id }.take(30)
    }

    suspend fun getSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val normalized = query.trim()
        if (normalized.length < 2) return@withContext emptyList()
        initializeExtractor()
        ServiceList.YouTube.suggestionExtractor
            .suggestionList(normalized)
            .map { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString().trim() }
            .filter(String::isNotBlank)
            .distinct()
            .take(6)
    }

    /**
     * Prefer YouTube's DASH manifest so Media3 can request audio segments and
     * adapt to the available bandwidth. A low-bitrate direct stream is retained
     * as a fallback for devices/videos where the manifest cannot be played.
     */
    suspend fun resolveAudioStream(
        trackUrl: String
    ): ResolvedAudioStream = withContext(Dispatchers.IO) {
        initializeExtractor()
        val startedAt = SystemClock.elapsedRealtime()
        val extractor = retryIo("stream extraction") {
            ServiceList.YouTube.getStreamExtractor(trackUrl).also { it.fetchPage() }
        }
        val extractionMs = SystemClock.elapsedRealtime() - startedAt

        val playableStreams = extractor.audioStreams.filter { it.isUrl && it.content.isNotBlank() }
        // NewPipe's videoStreams contain both picture and sound; videoOnlyStreams do not.
        // Prefer a muxed stream up to 720p to keep clip playback reasonably network-friendly.
        val muxedVideoStreams = runCatching { extractor.videoStreams }
            .getOrDefault(emptyList())
            .filter { it.isUrl && !it.isVideoOnly && it.content.isNotBlank() }
        val preferredVideoStream = muxedVideoStreams
            .filter { it.height in 1..720 }
            .maxByOrNull { it.height }
            ?: muxedVideoStreams.minByOrNull { if (it.height > 0) it.height else Int.MAX_VALUE }
        val videoUrl = preferredVideoStream?.content?.takeIf(String::isNotBlank)
        // Always prefer the highest available audio bitrate.
        val directFallback = playableStreams
            .maxByOrNull { it.averageBitrate }
            ?.content
            ?.takeIf(String::isNotBlank)

        val hlsUrl = runCatching { extractor.hlsUrl }
            .getOrNull()
            ?.takeIf(String::isNotBlank)
        val dashUrl = runCatching { extractor.dashMpdUrl }
            .getOrNull()
            ?.takeIf(String::isNotBlank)

        Log.i(
            TAG,
            "Resolved in ${extractionMs}ms; directStreams=${playableStreams.size}; " +
                "muxedVideoStreams=${muxedVideoStreams.size}; video=${videoUrl != null}; " +
                "HLS=${hlsUrl != null}; DASH=${dashUrl != null}; " +
                "methods=${playableStreams.groupingBy { it.deliveryMethod }.eachCount()}; " +
                "fallbackBitrate=${playableStreams.firstOrNull { it.content == directFallback }?.averageBitrate ?: -1}kbps"
        )

        when {
            // Try DASH first, then HLS, and only then the progressive audio URL.
            dashUrl != null -> ResolvedAudioStream(
                url = dashUrl,
                manifestMimeType = "application/dash+xml",
                fallbackManifestUrl = hlsUrl,
                fallbackManifestMimeType = if (hlsUrl != null) "application/x-mpegURL" else null,
                fallbackUrl = directFallback,
                videoUrl = videoUrl
            )
            hlsUrl != null -> ResolvedAudioStream(
                url = hlsUrl,
                manifestMimeType = "application/x-mpegURL",
                fallbackUrl = directFallback,
                videoUrl = videoUrl
            )
            directFallback != null -> ResolvedAudioStream(
                url = directFallback,
                videoUrl = videoUrl
            )
            else -> error("YouTube не предоставил совместимый аудиопоток. Попробуй другую композицию или повтори позже.")
        }
    }

    private fun List<org.schabi.newpipe.extractor.InfoItem>.toTracks(): List<YouTubeTrack> =
        filterIsInstance<StreamInfoItem>()
            .mapNotNull { item ->
                runCatching {
                    val url = item.url
                    val videoId = VIDEO_ID.find(url)?.groupValues?.getOrNull(1)
                        ?: return@runCatching null
                    YouTubeTrack(
                        id = videoId,
                        title = item.name,
                        artist = item.uploaderName.orEmpty().ifBlank { "YouTube Music" },
                        durationSeconds = item.duration,
                        thumbnailUrl = item.thumbnails
                            .maxByOrNull { image ->
                                val width = image.width.coerceAtLeast(0)
                                val height = image.height.coerceAtLeast(0)
                                width.toLong() * height.toLong()
                            }?.url?.let(::upgradeThumbnailUrl)
                            ?: item.thumbnails.lastOrNull()?.url?.let(::upgradeThumbnailUrl),
                        pageUrl = url
                    )
                }.getOrNull()
            }
            .distinctBy { it.id }

    /**
     * YouTube Music often returns thumbnail URLs with tiny size hints (e.g. 120x120).
     * Keep the original image host/path, but request a larger rendition where supported.
     */
    private fun upgradeThumbnailUrl(url: String): String =
        url.replace(Regex("=w\\d+-h\\d+"), "=w800-h800")
            .replace(Regex("=s\\d+"), "=s800")

    /**
     * Retry only transport-level failures. Extractor/YouTube rejection responses
     * are not retried, to avoid amplifying rate limits or bot checks.
     */
    private suspend fun <T> retryIo(
        operationName: String,
        maxAttempts: Int = 3,
        operation: () -> T
    ): T {
        var lastError: IOException? = null
        repeat(maxAttempts) { attempt ->
            try {
                return operation()
            } catch (error: IOException) {
                lastError = error
                if (attempt < maxAttempts - 1) {
                    val waitMs = 700L * (attempt + 1)
                    Log.w(TAG, "$operationName failed (attempt ${attempt + 1}/$maxAttempts); retrying in ${waitMs}ms", error)
                    delay(waitMs)
                }
            }
        }
        throw IOException(
            "Не удалось получить аудиопоток после $maxAttempts попыток. Проверьте подключение и DNS.",
            lastError
        )
    }

    private fun initializeExtractor() {
        if (initialized.compareAndSet(false, true)) {
            try {
                NewPipe.init(NewPipeDownloader())
            } catch (error: Throwable) {
                initialized.set(false)
                throw error
            }
        }
    }

    private companion object {
        val publicClient = okhttp3.OkHttpClient.Builder()
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(25, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        const val TAG = "MusicHubExtractor"
        val initialized = AtomicBoolean(false)
        val VIDEO_ID = Regex("(?:v=|youtu\\.be/)([A-Za-z0-9_-]{11})")
    }
}
