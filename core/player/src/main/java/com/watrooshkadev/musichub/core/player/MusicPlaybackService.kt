package com.watrooshkadev.musichub.core.player

import android.util.Log
import android.content.Intent
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cronet.CronetDataSource
import androidx.media3.datasource.cronet.CronetUtil
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.util.EventLogger
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import org.chromium.net.CronetEngine
import java.util.concurrent.Executors
import java.util.concurrent.ConcurrentHashMap

@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var cronetEngine: CronetEngine? = null
    @Volatile private var cache: SimpleCache? = null
    @Volatile private var offlineSourceFactory: CacheDataSource.Factory? = null
    private val activePreloads = ConcurrentHashMap<String, CacheWriter>()
    private val completedLengths = ConcurrentHashMap<String, Long>()
    private val preloadUrls = ConcurrentHashMap<String, String>()
    private val preloadProgress = ConcurrentHashMap<String, Float>()
    private val transferLocks = ConcurrentHashMap<String, java.util.concurrent.locks.ReentrantLock>()
    private fun transferLock(id: String) = transferLocks.getOrPut(id) { java.util.concurrent.locks.ReentrantLock() }
    override fun onCreate() {
        super.onCreate()
        // Balanced buffering: start quickly, then keep a reserve for unstable mobile networks.
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                30_000,
                120_000,
                2_500,
                6_000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val httpDataSourceFactory = createHttpDataSourceFactory()
        val upstreamFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)
        val audioCache = SimpleCache(
            java.io.File(cacheDir, "music_audio_cache"),
            LeastRecentlyUsedCacheEvictor(1024L * 1024L * 1024L),
            StandaloneDatabaseProvider(this)
        )
        cache = audioCache
        val cacheDataSourceFactory = CacheDataSource.Factory()
            .setCache(audioCache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        offlineSourceFactory = cacheDataSourceFactory
        runningService = this
        val dataSourceFactory = cacheDataSourceFactory

        // Music HUB is audio-only. For DASH manifests, do not download video renditions.
        val trackSelector = DefaultTrackSelector(this).apply {
            setParameters(
                buildUponParameters()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                    .build()
            )
        }

        val exoPlayer = ExoPlayer.Builder(this)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(dataSourceFactory)
                    .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(6))
            )
            .setLoadControl(loadControl)
            .setHandleAudioBecomingNoisy(true)
            .build()

        exoPlayer.addAnalyticsListener(EventLogger())
        exoPlayer.addListener(object : androidx.media3.common.Player.Listener {
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                val item = mediaItem ?: return
                val extras = item.mediaMetadata.extras
                val preloadInfo = item.localConfiguration?.tag as? Triple<*, *, *>
                val durationSeconds = extras?.getLong("hub_preload_duration", 0L)?.takeIf { it > 0 } ?: (preloadInfo?.first as? Long) ?: return
                val preloadUrl = extras?.getString("hub_preload_url") ?: (preloadInfo?.second as? String) ?: return
                val trackCacheKey = item.mediaId
                if (durationSeconds !in 1L..1800L || preloadUrl.isBlank() || trackCacheKey.isBlank()) return
                preloadUrls[trackCacheKey] = preloadUrl
                val uri = android.net.Uri.parse(preloadUrl)
                if (activePreloads.containsKey(trackCacheKey)) return
                val existingLength = completeCacheLength(trackCacheKey)
                if (existingLength > 0) {
                    publishCacheProgress(trackCacheKey, 1f, false)
                    return
                }
                var reportedLength = C.LENGTH_UNSET.toLong()
                var reportedBytes = 0L
                val writer = CacheWriter(
                    cacheDataSourceFactory.createDataSource(),
                    DataSpec.Builder()
                        .setUri(uri)
                        .setPosition(0)
                        .setLength(C.LENGTH_UNSET.toLong())
                        .setKey(trackCacheKey)
                        .build(),
                    null,
                    CacheWriter.ProgressListener { requestLength, bytesCached, _ ->
                        reportedLength = requestLength
                        reportedBytes = bytesCached
                        val progress = if (requestLength > 0L && requestLength != C.LENGTH_UNSET.toLong()) {
                            (bytesCached.toFloat() / requestLength.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        publishCacheProgress(trackCacheKey, progress.coerceAtMost(0.99f), true)
                        val total = if (requestLength == C.LENGTH_UNSET.toLong()) "unknown" else requestLength.toString()
                        Log.i(TAG, "Full-track preload progress: " + bytesCached + "/" + total + " bytes")
                    }
                )
                if (activePreloads.putIfAbsent(trackCacheKey, writer) != null) return
                publishCacheProgress(trackCacheKey, 0f, true)
                Log.i(TAG, "Full-track preload started from byte 0 for " + trackCacheKey)
                preloadExecutor.execute {
                    val lock = transferLock(trackCacheKey)
                    lock.lock()
                    try {
                        runCatching { if (completeCacheLength(trackCacheKey) <= 0) writer.cache() }
                            .onSuccess {
                                val metadataLength = androidx.media3.datasource.cache.ContentMetadata.getContentLength(audioCache.getContentMetadata(trackCacheKey))
                                val length = if (metadataLength > 0) metadataLength else if (reportedLength > 0) reportedLength else reportedBytes
                                if (length > 0 && audioCache.isCached(trackCacheKey, 0, length)) {
                                    completedLengths[trackCacheKey] = length
                                    publishCacheProgress(trackCacheKey, 1f, false)
                                    Log.i(TAG, "Full-track preload verified: track=$trackCacheKey bytes=$length")
                                } else {
                                    publishCacheProgress(trackCacheKey, 0f, false)
                                    Log.w(TAG, "Preload finished but complete cache could not be verified: track=$trackCacheKey bytes=$length")
                                }
                            }
                            .onFailure { error ->
                                publishCacheProgress(trackCacheKey, 0f, false)
                                if (error !is java.io.InterruptedIOException) {
                                    Log.w(TAG, "Full-track preload stopped: track=$trackCacheKey, error=${error.javaClass.simpleName}")
                                }
                            }
                    } finally {
                        activePreloads.remove(trackCacheKey, writer)
                        lock.unlock()
                    }
                }
            }
        })
        player = exoPlayer
        mediaSession = MediaSession.Builder(this, exoPlayer).build()
    }

    private fun completeCacheLength(trackId: String): Long {
        val audioCache = cache ?: return -1L
        val metadataLength = androidx.media3.datasource.cache.ContentMetadata.getContentLength(audioCache.getContentMetadata(trackId))
        val length = if (metadataLength > 0) metadataLength else completedLengths[trackId] ?: -1L
        return if (length > 0 && audioCache.isCached(trackId, 0, length)) length else -1L
    }

    private fun exportCachedAudio(trackId: String, url: String?, target: java.io.File): Boolean {
        val lock = transferLock(trackId)
        lock.lockInterruptibly()
        try {
            return exportCachedAudioLocked(trackId, url, target)
        } finally { lock.unlock() }
    }

    private fun exportCachedAudioLocked(trackId: String, url: String?, target: java.io.File): Boolean {
        val audioCache = cache ?: return false
        // Only a contiguous, complete progressive resource can become a standalone file.
        val length = completeCacheLength(trackId)
        val complete = length > 0
        Log.i(TAG, "Offline request: track=$trackId verifiedBytes=$length preloadActive=${activePreloads.containsKey(trackId)}")
        if (complete) {
            val temp = java.io.File(target.parentFile, target.name + ".part")
            try {
                var position = 0L
                temp.outputStream().buffered(128 * 1024).use { output ->
                    for (span in audioCache.getCachedSpans(trackId)) {
                        if (position >= length) break
                        if (span.position + span.length <= position) continue
                        if (span.position > position) error("Пропуск в аудиокеше")
                        val file = span.file ?: error("Файл кеша недоступен")
                        java.io.RandomAccessFile(file, "r").use { input ->
                            input.seek(position - span.position)
                            var remaining = minOf(span.position + span.length, length) - position
                            val buffer = ByteArray(128 * 1024)
                            while (remaining > 0) {
                                if (Thread.currentThread().isInterrupted) throw java.io.InterruptedIOException()
                                val count = input.read(buffer, 0, minOf(remaining, buffer.size.toLong()).toInt())
                                if (count <= 0) error("Неполный файл кеша")
                                output.write(buffer, 0, count)
                                remaining -= count
                                position += count
                            }
                        }
                    }
                }
                if (position != length) error("Неполный аудиокеш")
                if (!temp.renameTo(target)) error("Не удалось сохранить аудио")
                Log.i(TAG, "Offline audio copied directly from cache: bytes=$position")
                return true
            } finally { temp.delete() }
        }
        if (url.isNullOrBlank()) return false
        val factory = offlineSourceFactory ?: return false
        val source = factory.createDataSource()
        publishCacheProgress(trackId, 0f, true)
        val temp = java.io.File(target.parentFile, target.name + ".part")
        val spec = DataSpec.Builder()
            .setUri(android.net.Uri.parse(url))
            .setKey(trackId).setPosition(0).setLength(C.LENGTH_UNSET.toLong()).build()
        try {
            val expected = source.open(spec)
            var copied = 0L
            val deadline = android.os.SystemClock.elapsedRealtime() + 180_000L
            temp.outputStream().use { output ->
                val buffer = ByteArray(128 * 1024)
                while (true) {
                    if (Thread.currentThread().isInterrupted || android.os.SystemClock.elapsedRealtime() > deadline)
                        throw java.io.InterruptedIOException("Время загрузки истекло")
                    val count = source.read(buffer, 0, buffer.size)
                    if (count == C.RESULT_END_OF_INPUT) break
                    if (count > 0) {
                        output.write(buffer, 0, count); copied += count
                        if (expected > 0) publishCacheProgress(trackId, (copied.toFloat() / expected).coerceAtMost(0.99f), true)
                    }
                }
            }
            if (copied <= 0 || (expected > 0 && copied != expected) || (complete && copied != length))
                error("Неполная загрузка аудио")
            if (!temp.renameTo(target)) error("Не удалось сохранить аудио")
            publishCacheProgress(trackId, 1f, false)
            Log.i(TAG, "Offline audio saved: bytes=$copied, cacheOnly=$complete")
            return true
        } catch (error: Exception) {
            publishCacheProgress(trackId, 0f, false)
            throw error
        } finally {
            runCatching { source.close() }
            temp.delete()
        }
    }

    private fun publishCacheProgress(trackId: String, progress: Float, active: Boolean) {
        preloadProgress[trackId] = progress
        sendBroadcast(
            Intent(ACTION_CACHE_PROGRESS)
                .setPackage(packageName)
                .putExtra(EXTRA_TRACK_ID, trackId)
                .putExtra(EXTRA_PROGRESS, progress.coerceIn(0f, 1f))
                .putExtra(EXTRA_ACTIVE, active)
        )
    }

    private fun createHttpDataSourceFactory(): androidx.media3.datasource.DataSource.Factory {
        val engine = runCatching {
            CronetUtil.buildCronetEngine(applicationContext)
        }.onFailure {
            Log.w(TAG, "Cronet initialization failed; using Android HTTP stack", it)
        }.getOrNull()

        if (engine != null) {
            cronetEngine = engine
            Log.i(TAG, "Network stack: Cronet; readTimeout=90000ms; readBuffer=128KiB")
            return CronetDataSource.Factory(engine, cronetExecutor)
                .setUserAgent(USER_AGENT)
                .setConnectionTimeoutMs(15_000)
                .setReadTimeoutMs(90_000)
                .setReadBufferSize(128 * 1024)
        }

        Log.i(TAG, "Network stack: DefaultHttpDataSource fallback")
        return DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(90_000)
            .setAllowCrossProtocolRedirects(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CLEAR_TRACK_CACHE) {
            val trackId = intent.getStringExtra(EXTRA_TRACK_ID).orEmpty()
            if (trackId.isNotBlank()) {
                completedLengths.remove(trackId)
                runCatching { activePreloads.remove(trackId)?.cancel() }
                    .onFailure { Log.w(TAG, "Unable to cancel preload for " + trackId, it) }
                preloadExecutor.execute {
                    runCatching { cache?.removeResource(trackId) }
                        .onSuccess { Log.i(TAG, "Removed cached audio for track " + trackId) }
                        .onFailure { Log.w(TAG, "Unable to remove cached audio for " + trackId, it) }
                    publishCacheProgress(trackId, 0f, false)
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        if (runningService === this) runningService = null
        offlineSourceFactory = null
        mediaSession?.release()
        mediaSession = null
        activePreloads.values.forEach { runCatching { it.cancel() } }
        activePreloads.clear()
        player?.release()
        player = null
        cache?.release()
        cache = null
        runCatching { cronetEngine?.shutdown() }
        cronetEngine = null
        super.onDestroy()
    }

    companion object {
        @Volatile private var runningService: MusicPlaybackService? = null

        fun isPreloading(trackId: String): Boolean = runningService?.activePreloads?.containsKey(trackId) == true
        fun isFullyCached(trackId: String): Boolean = (runningService?.completeCacheLength(trackId) ?: -1L) > 0
        fun knownPreloadUrl(trackId: String): String? = runningService?.preloadUrls?.get(trackId)
        fun downloadProgress(trackId: String): Float = runningService?.preloadProgress?.get(trackId) ?: 0f

        /** Called on an IO thread; null URL means cache-only, without network access. */
        fun saveOfflineAudio(trackId: String, url: String?, target: java.io.File): Boolean =
            runningService?.exportCachedAudio(trackId, url, target) ?: false

        const val ACTION_CACHE_PROGRESS = "com.watrooshkadev.musichub.CACHE_PROGRESS"
        const val ACTION_CLEAR_TRACK_CACHE = "com.watrooshkadev.musichub.CLEAR_TRACK_CACHE"
        const val EXTRA_TRACK_ID = "track_id"
        const val EXTRA_PROGRESS = "progress"
        const val EXTRA_ACTIVE = "active"
        const val TAG = "MusicHubNetwork"
        const val USER_AGENT = "Music HUB/0.3.2 (Android)"
        val cronetExecutor = Executors.newFixedThreadPool(4) { runnable ->
            Thread(runnable, "MusicHub-Cronet").apply { isDaemon = true }
        }
        val preloadExecutor = Executors.newFixedThreadPool(2) { runnable ->
            Thread(runnable, "MusicHub-FullTrackPreload").apply { isDaemon = true }
        }
    }
}
