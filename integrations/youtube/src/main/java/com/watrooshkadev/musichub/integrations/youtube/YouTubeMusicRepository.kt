package com.watrooshkadev.musichub.integrations.youtube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.time.Year
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.atomic.AtomicBoolean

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
            .distinct()
            .take(6)
    }

    /**
     * Prefer a modest audio bitrate for mobile networks to reduce startup
     * delay and buffering on weak connections.
     */
    suspend fun resolveAudioUrl(trackUrl: String, lowDataMode: Boolean = true): String = withContext(Dispatchers.IO) {
        initializeExtractor()
        val extractor = ServiceList.YouTube.getStreamExtractor(trackUrl)
        extractor.fetchPage()
        val playableStreams = extractor.audioStreams.filter { it.isUrl && it.content.isNotBlank() }
        val selected = if (lowDataMode) {
            playableStreams.sortedWith(
                compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                    it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
                }.thenBy {
                    if (it.averageBitrate <= 96) 96 - it.averageBitrate else 1000 + it.averageBitrate
                }
            ).firstOrNull()
        } else {
            playableStreams.sortedWith(
                compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                    it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
                }.thenByDescending { it.averageBitrate }
            ).firstOrNull()
        }
        selected?.url?.takeIf(String::isNotBlank)
            ?: error("YouTube не предоставил совместимый аудиопоток. Попробуй другую композицию или повтори позже.")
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
                            }?.url ?: item.thumbnails.lastOrNull()?.url,
                        pageUrl = url
                    )
                }.getOrNull()
            }
            .distinctBy { it.id }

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
        val initialized = AtomicBoolean(false)
        val VIDEO_ID = Regex("(?:v=|youtu\\.be/)([A-Za-z0-9_-]{11})")
    }
}
