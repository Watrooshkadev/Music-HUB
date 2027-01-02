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
data class YouTubeMusicCategoryPlaylist(val id: String, val title: String, val subtitle: String, val thumbnailUrl: String?, val browseId: String, val params: String = "", val isFolder: Boolean = false)

data class ResolvedAudioStream(
    val url: String,
    val manifestMimeType: String? = null,
    val fallbackManifestUrl: String? = null,
    val fallbackManifestMimeType: String? = null,
    val fallbackUrl: String? = null,
    val videoUrl: String? = null
)

class YouTubeMusicRepository {

    @Volatile
    private var cachedVisitorData: String? = null

    suspend fun getMoodAndGenreCategories(regionCode: String? = null): List<YouTubeMusicCategory> = withContext(Dispatchers.IO) {
        fun parseCategories(response: JSONObject): List<YouTubeMusicCategory> {
            val shelves = findObjects(response, "musicCarouselShelfRenderer")
            val preferred = shelves.firstOrNull { shelf ->
                val header = shelf.optJSONObject("header")?.toString()?.lowercase().orEmpty()
                header.contains("mood") || header.contains("genre") ||
                    shelf.toString().lowercase().contains("moods & genres")
            }
            val candidates = (preferred?.let(::listOf) ?: shelves).flatMap { shelf ->
                findObjects(shelf, "musicNavigationButtonRenderer")
            }
            val navigationItems = candidates.mapNotNull { renderer ->
                val title = rendererText(renderer.opt("buttonText"))
                val command = renderer.optJSONObject("clickCommand")
                    ?: renderer.optJSONObject("navigationEndpoint")
                val params = command?.optJSONObject("browseEndpoint")?.optString("params").orEmpty()
                if (title.isBlank() || params.isBlank()) null else YouTubeMusicCategory(title, params)
            }
            if (navigationItems.isNotEmpty()) return navigationItems.distinctBy { it.params }

            return findObjects(response, "musicTwoRowItemRenderer").mapNotNull { renderer ->
                val title = rendererText(renderer.opt("title"))
                val params = findObjects(renderer, "browseEndpoint").firstOrNull()?.optString("params").orEmpty()
                if (title.isBlank() || params.isBlank()) null else YouTubeMusicCategory(title, params)
            }.distinctBy { it.params }
        }

        // Use the same Explore response as the official website so its region
        // context is respected. The dedicated moods page is a compatibility
        // fallback for responses where Explore omits the category carousel.
        val explore = browsePublic("FEmusic_explore", regionCode = regionCode)
        val exploreCategories = parseCategories(explore)
        if (exploreCategories.isNotEmpty()) return@withContext exploreCategories.take(40)

        val moods = browsePublic("FEmusic_moods_and_genres", regionCode = regionCode)
        parseCategories(moods).take(40)
    }
    suspend fun getCategoryPlaylists(category: YouTubeMusicCategory, regionCode: String? = null): List<YouTubeMusicCategoryPlaylist> =
        getCategoryPlaylists("FEmusic_moods_and_genres_category", category.params, regionCode)

    suspend fun getCategoryPlaylists(browseId: String, params: String = "", regionCode: String? = null): List<YouTubeMusicCategoryPlaylist> =
        withContext(Dispatchers.IO) {
            val response = browsePublic(browseId, params.takeIf { it.isNotBlank() }, regionCode)
            findObjects(response, "musicTwoRowItemRenderer").mapNotNull { renderer ->
                val title = rendererText(renderer.opt("title"))
                val subtitle = rendererText(renderer.opt("subtitle"))
                val endpoint = findObjects(renderer, "browseEndpoint").firstOrNull()
                val itemBrowseId = endpoint?.optString("browseId").orEmpty()
                val itemParams = endpoint?.optString("params").orEmpty()
                if (title.isBlank() || itemBrowseId.isBlank()) return@mapNotNull null
                val thumbnail = extractThumbnailUrl(renderer)
                YouTubeMusicCategoryPlaylist(
                    id = itemBrowseId,
                    title = title,
                    subtitle = subtitle,
                    thumbnailUrl = thumbnail?.let(::upgradeThumbnailUrl),
                    browseId = itemBrowseId,
                    params = itemParams,
                    isFolder = itemBrowseId.startsWith("FEmusic") || itemParams.isNotBlank()
                )
            }.distinctBy { it.browseId + it.params }.take(30)
        }

    suspend fun getPublicPlaylistTracks(browseId: String, regionCode: String? = null): List<YouTubeTrack> = withContext(Dispatchers.IO) {
        val normalized = if (browseId.startsWith("VL") || browseId.startsWith("MPRE") || browseId.startsWith("FEmusic")) browseId else "VL$browseId"
        val response = browsePublic(normalized, regionCode = regionCode)
        val rows = findObjects(response, "musicResponsiveListItemRenderer")
        if (rows.isNotEmpty()) {
            val sample = rows.first()
            Log.i(TAG, "Playlist row sample browseId=$normalized keys=${sample.keys().asSequence().toList()} json=${sample.toString().take(3500)}")
        }
        rows.mapNotNull { renderer ->
            val videoId = renderer.optJSONObject("playlistItemData")?.optString("videoId").orEmpty()
                .ifBlank {
                    renderer.optJSONObject("overlay")
                        ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                        ?.optJSONObject("content")
                        ?.optJSONObject("musicPlayButtonRenderer")
                        ?.optJSONObject("playNavigationEndpoint")
                        ?.optJSONObject("watchEndpoint")
                        ?.optString("videoId").orEmpty()
                }
                .ifBlank {
                    findObjects(renderer, "watchEndpoint")
                        .firstNotNullOfOrNull { it.optString("videoId").takeIf(String::isNotBlank) }
                        .orEmpty()
                }
            if (videoId.isBlank()) return@mapNotNull null
            val columns = renderer.optJSONArray("flexColumns")
            val title = columns?.optJSONObject(0)
                ?.let { findObjects(it, "text").firstOrNull() }
                ?.let(::rendererText).orEmpty()
            val artist = columns?.optJSONObject(1)
                ?.let { findObjects(it, "text").firstOrNull() }
                ?.let(::rendererText).orEmpty().ifBlank { "YouTube Music" }
            val thumbnail = extractThumbnailUrl(renderer)
            if (title.isBlank()) return@mapNotNull null
            YouTubeTrack(
                id = videoId,
                title = title,
                artist = artist,
                durationSeconds = 0L,
                thumbnailUrl = thumbnail?.let(::upgradeThumbnailUrl),
                pageUrl = "https://music.youtube.com/watch?v=$videoId"
            )
        }.distinctBy { it.id }.take(100)
    }

    private fun browsePublic(browseId: String, params: String? = null, regionCode: String? = null): JSONObject {
        val clientVersion = "1.20261220.01.00"
        val client = JSONObject()
            .put("clientName", "WEB_REMIX")
            .put("clientVersion", clientVersion)
            .put("hl", "en")
        regionCode?.takeIf { it.matches(Regex("[A-Z]{2}")) }?.let { client.put("gl", it) }
        // WEB_REMIX responses are degraded and often ignore regional settings
        // without an anonymous visitor identity. Fetch it once and reuse it.
        val visitorData = cachedVisitorData ?: runCatching {
            val visitorContext = JSONObject().put("client", JSONObject()
                .put("clientName", "WEB_REMIX")
                .put("clientVersion", clientVersion)
                .put("hl", "en"))
            val visitorPayload = JSONObject().put("context", visitorContext)
            val visitorRequest = okhttp3.Request.Builder()
                .url("https://music.youtube.com/youtubei/v1/visitor_id?prettyPrint=false")
                .post(visitorPayload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/140.0.0.0 Safari/537.36")
                .header("X-YouTube-Client-Name", "67")
                .header("X-YouTube-Client-Version", clientVersion)
                .build()
            publicClient.newCall(visitorRequest).execute().use { response ->
                if (!response.isSuccessful) error("YouTube Music visitor_id HTTP ${response.code}")
                JSONObject(response.body?.string().orEmpty())
                    .optJSONObject("responseContext")?.optString("visitorData")
                    ?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()?.also { cachedVisitorData = it }

        if (visitorData != null) client.put("visitorData", visitorData)
        val context = JSONObject().put("client", client)
        val payload = JSONObject().put("context", context).put("browseId", browseId)
        if (!params.isNullOrBlank()) payload.put("params", params)
        // Charts require the same explicit country selection as the website.
        if (browseId == "FEmusic_charts" && regionCode != null) {
            payload.put("formData", JSONObject().put("selectedValues", JSONArray().put(regionCode)))
        }
        val requestBuilder = okhttp3.Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/browse?prettyPrint=false")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/140.0.0.0 Safari/537.36")
            .header("X-YouTube-Client-Name", "67")
            .header("X-YouTube-Client-Version", clientVersion)
        if (!visitorData.isNullOrBlank()) requestBuilder.header("X-Goog-Visitor-Id", visitorData)
        val request = requestBuilder.build()
        return publicClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("YouTube Music вернул HTTP ${response.code}")
            val body = JSONObject(response.body?.string().orEmpty())
            body.optJSONObject("responseContext")?.optString("visitorData")
                ?.takeIf { it.isNotBlank() }?.let { cachedVisitorData = it }
            val shelfHeaders = findObjects(body, "musicCarouselShelfBasicHeaderRenderer")
                .map { rendererText(it.opt("title")) }.filter { it.isNotBlank() }.distinct().take(12)
            val navigationCount = findObjects(body, "musicNavigationButtonRenderer").size
            val playlistCount = findObjects(body, "musicTwoRowItemRenderer").size
            val trackRowCount = findObjects(body, "musicResponsiveListItemRenderer").size
            val browseIds = findObjects(body, "browseEndpoint")
                .map { it.optString("browseId") }.filter { it.isNotBlank() }.distinct().take(12)
            Log.i(TAG, "Browse diagnostic id=$browseId region=${regionCode ?: "AUTO"} http=${response.code} bytes=${body.toString().length} shelves=${shelfHeaders.joinToString("|")} nav=$navigationCount playlists=$playlistCount trackRows=$trackRowCount browseIds=${browseIds.joinToString("|")}")
            body
        }
    }

    private fun extractThumbnailUrl(root: JSONObject): String? {
        val thumbnailUrls = mutableListOf<String>()
        fun visit(value: Any?) {
            when (value) {
                is JSONObject -> {
                    val thumbnails = value.optJSONArray("thumbnails")
                    if (thumbnails != null) {
                        for (index in 0 until thumbnails.length()) {
                            val url = thumbnails.optJSONObject(index)?.optString("url").orEmpty()
                            if (url.startsWith("https://")) thumbnailUrls += url
                        }
                    }
                    val keys = value.keys()
                    while (keys.hasNext()) visit(value.opt(keys.next()))
                }
                is JSONArray -> for (index in 0 until value.length()) visit(value.opt(index))
            }
        }
        visit(root)
        return thumbnailUrls.lastOrNull { it.contains("ytimg.com") || it.contains("googleusercontent.com") }
            ?: thumbnailUrls.lastOrNull()
    }

    private fun findObjects(root: Any?, key: String): List<JSONObject> {
        val found = mutableListOf<JSONObject>()
        fun visit(value: Any?) {
            when (value) {
                is JSONObject -> {
                    val child = value.opt(key)
                    if (child is JSONObject) found += child
                    val keys = value.keys()
                    while (keys.hasNext()) visit(value.opt(keys.next()))
                }
                is JSONArray -> for (index in 0 until value.length()) visit(value.opt(index))
            }
        }
        visit(root)
        return found
    }

    private fun rendererText(value: Any?): String {
        if (value is String) return value
        if (value !is JSONObject) return ""
        value.optString("simpleText").takeIf { it.isNotBlank() }?.let { return it }
        val runs = value.optJSONArray("runs") ?: return ""
        return (0 until runs.length()).mapNotNull { runs.optJSONObject(it)?.optString("text") }
            .joinToString("").trim()
    }


    suspend fun recentArtistUploads(artist: String): List<YouTubeTrack> = withContext(Dispatchers.IO) {
        initializeExtractor()
        val name = artist.removeSuffix(" - Topic").trim()
        if (name.length < 2) return@withContext emptyList()
        val service = ServiceList.YouTube
        val query = service.searchQHFactory.fromQuery("$name official music", listOf("videos"), "")
        val extractor = service.getSearchExtractor(query)
        extractor.fetchPage()
        val now = java.time.OffsetDateTime.now()
        val cutoff = now.minusDays(90)
        extractor.initialPage.items.filterIsInstance<StreamInfoItem>().filter { item ->
            val uploaded = item.uploadDate?.offsetDateTime() ?: return@filter false
            val uploader = item.uploaderName.orEmpty()
            val channel = uploader.removeSuffix(" - Topic").removeSuffix("VEVO").trim()
            channel.equals(name, ignoreCase = true) && (item.isUploaderVerified || uploader.endsWith(" - Topic")) &&
                item.duration in 45L..900L && !uploaded.isBefore(cutoff) && !uploaded.isAfter(now)
        }.sortedByDescending { it.uploadDate?.offsetDateTime() }.toTracks().take(6)
    }

    suspend fun relatedSongs(track: YouTubeTrack): List<YouTubeTrack> = withContext(Dispatchers.IO) {
        if (!track.pageUrl.startsWith("https://")) return@withContext emptyList()
        initializeExtractor()
        val extractor = ServiceList.YouTube.getStreamExtractor(track.pageUrl)
        extractor.fetchPage()
        extractor.relatedItems?.items.orEmpty().filterIsInstance<StreamInfoItem>()
            .filter { it.duration in 60L..720L }.toTracks().filterNot { it.id == track.id }
    }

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
    suspend fun getTrendingMusic(regionCode: String? = null): List<YouTubeTrack> = withContext(Dispatchers.IO) {
        initializeExtractor()

        if (regionCode != null) {
            // The public Charts page does not expose Top Songs to anonymous
            // sessions. Explore instead publishes a public VLOLA trending
            // playlist, localized by client.gl.
            val exploreTracks = try {
                val explore = browsePublic("FEmusic_explore", regionCode = regionCode)
                val shelves = findObjects(explore, "musicCarouselShelfRenderer")
                val candidates = shelves.mapNotNull { shelf ->
                    val browseId = findObjects(shelf, "browseEndpoint")
                        .map { it.optString("browseId") }
                        .firstOrNull { it.startsWith("VLOLA") || it.startsWith("VLPL") }
                        .orEmpty()
                    if (browseId.isBlank()) null else {
                        val header = findObjects(shelf, "musicCarouselShelfBasicHeaderRenderer")
                            .firstOrNull()?.let { rendererText(it.opt("title")) }.orEmpty()
                        Triple(browseId, header, shelf)
                    }
                }
                val chosen = candidates.firstOrNull { it.first.startsWith("VLOLA") }
                    ?: candidates.firstOrNull { it.second.contains("trending", ignoreCase = true) }
                    ?: candidates.firstOrNull()
                chosen?.let { getPublicPlaylistTracks(it.first, regionCode) }.orEmpty()
            } catch (error: Exception) {
                Log.w(TAG, "Explore trending request failed for $regionCode", error)
                emptyList()
            }

            if (exploreTracks.isNotEmpty()) {
                Log.i(TAG, "Loaded ${exploreTracks.size} Explore trending tracks for $regionCode")
                return@withContext exploreTracks.take(30)
            }

            // Public charts still provide country-specific video playlists
            // even when the Premium-only Top Songs shelf is absent.
            val chartTracks = try {
                val charts = browsePublic("FEmusic_charts", regionCode = regionCode)
                val playlistIds = findObjects(charts, "musicTwoRowItemRenderer")
                    .flatMap { renderer -> findObjects(renderer, "browseEndpoint") }
                    .map { it.optString("browseId") }
                    .filter { it.startsWith("VL") }
                    .distinct()
                var tracks = emptyList<YouTubeTrack>()
                for (id in playlistIds) {
                    val candidate = try {
                        getPublicPlaylistTracks(id, regionCode)
                    } catch (error: Exception) {
                        Log.w(TAG, "Unable to load regional chart playlist $id", error)
                        emptyList()
                    }
                    if (candidate.isNotEmpty()) {
                        tracks = candidate
                        break
                    }
                }
                tracks
            } catch (error: Exception) {
                Log.w(TAG, "Country charts fallback failed for $regionCode", error)
                emptyList()
            }

            Log.i(TAG, "Loaded ${chartTracks.size} public chart tracks for selected country $regionCode")
            return@withContext chartTracks.take(30)
        }

        val chartTracks = runCatching {
            val extractor = ServiceList.YouTube.kioskList.getExtractorById("trending_music", null)
            extractor.fetchPage()
            extractor.initialPage.items.toTracks()
        }.getOrDefault(emptyList())

        if (chartTracks.size >= 8) return@withContext chartTracks.take(30)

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
