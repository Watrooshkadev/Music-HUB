package com.watrooshkadev.musichub.integrations.youtube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler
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

        extractor.initialPage.items
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull { item ->
                runCatching {
                    val url = item.url
                    YouTubeTrack(
                        id = url.substringAfter("v=").substringBefore("&"),
                        title = item.name,
                        artist = item.uploaderName.orEmpty().ifBlank { "YouTube Music" },
                        durationSeconds = item.duration,
                        thumbnailUrl = item.thumbnails.lastOrNull()?.url,
                        pageUrl = url
                    )
                }.getOrNull()
            }
            .distinctBy { it.pageUrl }
    }

    suspend fun resolveAudioUrl(trackUrl: String): String = withContext(Dispatchers.IO) {
        initializeExtractor()

        val service = ServiceList.YouTube
        val linkHandler = service.streamLHFactory.fromUrl(trackUrl)
        val extractor = service.getStreamExtractor(linkHandler)
        extractor.fetchPage()

        extractor.audioStreams
            .firstOrNull()
            ?.content
            ?.takeIf(String::isNotBlank)
            ?: error("YouTube не вернул доступный аудиопоток для этой композиции")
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
        val initialized = AtomicBoolean(false)
    }
}
