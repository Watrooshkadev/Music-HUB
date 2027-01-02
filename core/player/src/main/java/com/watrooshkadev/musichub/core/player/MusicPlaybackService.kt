package com.watrooshkadev.musichub.core.player

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.media3.common.Player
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
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.util.EventLogger
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.chromium.net.CronetEngine
import java.util.concurrent.Executors
import java.util.concurrent.ConcurrentHashMap

@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private val listening by lazy { ListeningRecorder(this) { player } }
    private var mediaSession: MediaSession? = null
    private var crossfadeController: CrossfadeController? = null

    private var cronetEngine: CronetEngine? = null
    @Volatile private var cache: SimpleCache? = null
    @Volatile private var offlineSourceFactory: CacheDataSource.Factory? = null
    private val activeDownloads = ConcurrentHashMap<String, androidx.media3.exoplayer.offline.Downloader>()
    private val currentSources = ConcurrentHashMap<String, androidx.media3.common.MediaItem>()
    private val preloadProgress = ConcurrentHashMap<String, Float>()
    private val transferLocks = ConcurrentHashMap<String, java.util.concurrent.locks.ReentrantLock>()
    private fun transferLock(id: String) = transferLocks.getOrPut(id) { java.util.concurrent.locks.ReentrantLock() }
    private val savedSources by lazy { getSharedPreferences("hub_offline_sources_v2", MODE_PRIVATE) }

    private val timerHandler = Handler(Looper.getMainLooper())
    private val timerTick = object : Runnable {
        override fun run() {
            val deadline = timerState.value as? SleepTimer.Deadline ?: return
            val now = SystemClock.elapsedRealtime()
            val remaining = deadline.remainingMs(now)
            if (remaining == 0L) {
                finishSleepTimer()
                return
            }
            crossfadeController?.setSleepGain(deadline.gain(now))
            timerHandler.postDelayed(this, minOf(remaining, if (remaining <= 10_000L) 50L else 1_000L))
        }
    }

    private fun updateSleepTimer(timer: SleepTimer) {
        timerHandler.removeCallbacks(timerTick)
        timerState.value = timer
        crossfadeController?.pauseAtTrackEnd(timer == SleepTimer.EndOfTrack)
        crossfadeController?.setSleepGain(1f)
        if (timer is SleepTimer.Deadline) timerTick.run()
    }

    private fun finishSleepTimer() {
        sleepStops++
        player?.pause()
        getSharedPreferences("music_hub_playback", MODE_PRIVATE).edit()
            .putBoolean("play_when_ready", false).apply()
        updateSleepTimer(SleepTimer.Off)
    }

    private fun storedItem(id: String): androidx.media3.common.MediaItem? {
        val raw = savedSources.getString(id, null) ?: return null
        return runCatching {
            val json = org.json.JSONObject(raw)
            val builder = androidx.media3.common.MediaItem.Builder().setMediaId(id).setUri(json.getString("uri"))
            json.optString("mime").takeIf { it.isNotBlank() }?.let { builder.setMimeType(it) }
            json.optString("key").takeIf { it.isNotBlank() }?.let { builder.setCustomCacheKey(it) }
            val keys = json.optJSONArray("keys")
            if (keys != null) builder.setStreamKeys((0 until keys.length()).map { i ->
                val key = keys.getJSONArray(i)
                androidx.media3.common.StreamKey(key.getInt(0), key.getInt(1), key.getInt(2))
            })
            builder.build()
        }.getOrNull()
    }

    private fun persistItem(item: androidx.media3.common.MediaItem) {
        val config = item.localConfiguration ?: error("No audio source")
        val keys = org.json.JSONArray()
        config.streamKeys.forEach { key -> keys.put(org.json.JSONArray().put(key.periodIndex).put(key.groupIndex).put(key.streamIndex)) }
        val json = org.json.JSONObject().put("uri", config.uri.toString())
            .put("mime", config.mimeType.orEmpty()).put("key", config.customCacheKey.orEmpty()).put("keys", keys)
        check(savedSources.edit().putString(item.mediaId, json.toString()).commit()) { "Не удалось сохранить данные загрузки" }
    }

    override fun onCreate() {
        super.onCreate()
        // Balanced buffering: start quickly, then keep a reserve for unstable mobile networks.
        fun newLoadControl() = DefaultLoadControl.Builder()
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
            java.io.File(filesDir, "media_cache_v2"),
            androidx.media3.datasource.cache.NoOpCacheEvictor(),
            StandaloneDatabaseProvider(this)
        )
        cache = audioCache
        val cacheDataSourceFactory = CacheDataSource.Factory()
            .setCache(audioCache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_BLOCK_ON_CACHE)
        offlineSourceFactory = cacheDataSourceFactory
        runningService = this
        // Saved tracks must use their exact downloaded representations and must
        // never try to refresh a signed URL over the network during playback.
        val cacheOnlyFactory = CacheDataSource.Factory()
            .setCache(audioCache)
            .setUpstreamDataSourceFactory {
                object : androidx.media3.datasource.BaseDataSource(false) {
                    override fun open(dataSpec: DataSpec): Long {
                        val key = dataSpec.key ?: dataSpec.uri.toString()
                        val spans = audioCache.getCachedSpans(key)
                        val length = androidx.media3.datasource.cache.ContentMetadata.getContentLength(audioCache.getContentMetadata(key))
                        val cachedBytes = spans.sumOf { it.length }
                        // A read beginning exactly at the verified end of a cached
                        // resource is EOF, not a missing network resource.
                        if (length >= 0L && dataSpec.position == length && dataSpec.length == C.LENGTH_UNSET.toLong()) return 0L
                        val safeKey = java.security.MessageDigest.getInstance("SHA-256")
                            .digest(key.toByteArray()).take(6).joinToString("") { "%02x".format(it.toInt() and 255) }
                        val detail = "Кеш: отсутствует участок (host=${dataSpec.uri.host}, key=$safeKey, position=${dataSpec.position}, length=${dataSpec.length}, cached=$cachedBytes, total=$length, spans=${spans.size})"
                        Log.e("MusicHubOffline", detail)
                        throw java.io.IOException(detail)
                    }
                    override fun read(buffer: ByteArray, offset: Int, length: Int): Int = C.RESULT_END_OF_INPUT
                    override fun getUri(): android.net.Uri? = null
                    override fun close() = Unit
                }
            }
            .setCacheWriteDataSinkFactory(null)
            .setFlags(CacheDataSource.FLAG_BLOCK_ON_CACHE)
        fun playbackSourceFactory(retryCount: Int): MediaSource.Factory {
            val online = DefaultMediaSourceFactory(cacheDataSourceFactory)
                .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(retryCount))
            val offline = DefaultMediaSourceFactory(cacheOnlyFactory)
                .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(0))
            val local = DefaultMediaSourceFactory(DefaultDataSource.Factory(this))
                .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(0))
            return object : MediaSource.Factory by online {
                override fun createMediaSource(mediaItem: MediaItem): MediaSource {
                    val config = mediaItem.localConfiguration
                    if (config?.uri?.scheme == "content" || config?.uri?.scheme == "file") {
                        return local.createMediaSource(mediaItem)
                    }
                    val saved = storedItem(mediaItem.mediaId)?.localConfiguration
                    if (saved != null) {
                        val item = mediaItem.buildUpon()
                            .setUri(saved.uri)
                            .setMimeType(saved.mimeType)
                            .setStreamKeys(saved.streamKeys)
                            .setCustomCacheKey(saved.customCacheKey)
                            .build()
                        Log.i(TAG, "Offline playback: track=${item.mediaId}, mime=${saved.mimeType}, streamKeys=${saved.streamKeys.size}")
                        if (androidx.media3.common.util.Util.inferContentTypeForUriAndMimeType(saved.uri, saved.mimeType) == C.CONTENT_TYPE_HLS && saved.streamKeys.isNotEmpty()) {
                            // HLS playlist tracker requires at least one variant. An audio-only
                            // download may contain renditions but no variants after filtering.
                            // Promote a downloaded audio rendition to a variant, preserving
                            // the original manifest URI, variables and cached segment URLs.
                            val parserFactory = androidx.media3.exoplayer.hls.playlist.DefaultHlsPlaylistParserFactory()
                            val filteredFactory = object : androidx.media3.exoplayer.hls.playlist.HlsPlaylistParserFactory {
                                override fun createPlaylistParser(): androidx.media3.exoplayer.upstream.ParsingLoadable.Parser<androidx.media3.exoplayer.hls.playlist.HlsPlaylist> {
                                    val parser = parserFactory.createPlaylistParser()
                                    return androidx.media3.exoplayer.upstream.ParsingLoadable.Parser { uri, input ->
                                        val playlist = parser.parse(uri, input)
                                        if (playlist is androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist) {
                                            val filtered = playlist.copy(saved.streamKeys)
                                            if (filtered.variants.isNotEmpty()) filtered
                                            else {
                                                val variants = filtered.audios.mapNotNull { audio ->
                                                    audio.url?.let { url ->
                                                        androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist.Variant
                                                            .createMediaPlaylistVariantUrl(url)
                                                            .copyWithFormat(audio.format.buildUpon().setContainerMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8).build())
                                                    }
                                                }
                                                if (variants.isEmpty()) throw java.io.IOException("В сохранённом HLS-манифесте нет аудиодорожек")
                                                Log.i("MusicHubOffline", "Recovered audio-only HLS master: variants=${variants.size}")
                                                androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist(
                                                    filtered.baseUri, filtered.tags, variants, emptyList(), emptyList(),
                                                    emptyList(), emptyList(), null, null, filtered.hasIndependentSegments,
                                                    filtered.variableDefinitions, filtered.sessionKeyDrmInitData, null
                                                )
                                            }
                                        } else playlist
                                    }
                                }

                                override fun createPlaylistParser(
                                    multivariantPlaylist: androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist,
                                    previousMediaPlaylist: androidx.media3.exoplayer.hls.playlist.HlsMediaPlaylist?
                                ) = parserFactory.createPlaylistParser(multivariantPlaylist, previousMediaPlaylist)
                            }
                            // The custom parser already filters the master. Do not apply
                            // the saved indices again inside HlsMediaSource.
                            return androidx.media3.exoplayer.hls.HlsMediaSource.Factory(cacheOnlyFactory)
                                .setPlaylistParserFactory(filteredFactory)
                                .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(0))
                                .createMediaSource(item.buildUpon().setStreamKeys(emptyList()).build())
                        }
                        return offline.createMediaSource(item)
                    }
                    return online.createMediaSource(mediaItem)
                }
            }
        }

        // Music HUB is audio-only. For DASH manifests, do not download video renditions.
        fun newTrackSelector() = DefaultTrackSelector(this).apply {
            setParameters(
                buildUponParameters()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                    .build()
            )
        }

        fun newPlayer(): ExoPlayer {
            val waveform = PlaybackWaveform(this)
            val instance = ExoPlayer.Builder(this, waveform)
                .setTrackSelector(newTrackSelector())
                .setMediaSourceFactory(playbackSourceFactory(6))
                .setLoadControl(newLoadControl())
                .setHandleAudioBecomingNoisy(true)
                .build()
            instance.addListener(waveform)
            return instance
        }

        val sourceListener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM &&
                    timerState.value == SleepTimer.EndOfTrack) finishSleepTimer()
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                val item = mediaItem ?: return
                if (item.localConfiguration != null && storedItem(item.mediaId) == null) currentSources[item.mediaId] = item
                preloadProgress[item.mediaId] = if (storedItem(item.mediaId) != null) 1f else 0f
            }
        }
        val exoPlayer = newPlayer()
        exoPlayer.addAnalyticsListener(EventLogger())
        exoPlayer.addListener(sourceListener)
        exoPlayer.addListener(listening)
        player = exoPlayer
        val session = MediaSession.Builder(this, exoPlayer).build()
        mediaSession = session
        val playbackSettings = getSharedPreferences("music_hub_settings", MODE_PRIVATE)
        crossfadeController = CrossfadeController(
            primary = exoPlayer,
            createIncoming = { newPlayer() },
            promote = { next ->
                session.setPlayer(next)
                player = next
                next.addAnalyticsListener(EventLogger())
                next.addListener(sourceListener)
                next.addListener(listening)
                listening.sample()
                sourceListener.onMediaItemTransition(
                    next.currentMediaItem, androidx.media3.common.Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
                )
            },
            durationSeconds = { playbackSettings.getInt("crossfade_seconds", 0) }
        )
    }

    private fun makeDownloader(item: androidx.media3.common.MediaItem): androidx.media3.exoplayer.offline.Downloader {
        val factory = offlineSourceFactory ?: error("Плеер ещё подключается")
        val config = item.localConfiguration ?: error("Источник недоступен")
        return when (androidx.media3.common.util.Util.inferContentTypeForUriAndMimeType(config.uri, config.mimeType)) {
            C.CONTENT_TYPE_DASH -> androidx.media3.exoplayer.dash.offline.DashDownloader(item, factory, downloadExecutor)
            C.CONTENT_TYPE_HLS -> androidx.media3.exoplayer.hls.offline.HlsDownloader(item, factory, downloadExecutor)
            else -> androidx.media3.exoplayer.offline.ProgressiveDownloader(item, factory, downloadExecutor)
        }
    }

    private fun downloadItem(item: androidx.media3.common.MediaItem): Boolean {
        val id = item.mediaId
        val lock = transferLock(id)
        lock.lockInterruptibly()
        try {
            if (storedItem(id) != null) return true
            val factory = offlineSourceFactory ?: return false
            val config = item.localConfiguration ?: return false
            // Use DownloadHelper to select audio-only representations in adaptive manifests.
            val type = androidx.media3.common.util.Util.inferContentTypeForUriAndMimeType(config.uri, config.mimeType)
            val selectedItem = if (type == C.CONTENT_TYPE_DASH || type == C.CONTENT_TYPE_HLS) {
                selectAudioTracks(item, factory)
            } else item
            val downloader = makeDownloader(selectedItem)
            activeDownloads[id] = downloader
            preloadProgress[id] = 0f
            try {
                downloader.download { _, _, percent ->
                    if (percent >= 0f) preloadProgress[id] = (percent / 100f).coerceIn(0f, 0.99f)
                }
                persistItem(selectedItem)
                preloadProgress[id] = 1f
                Log.i(TAG, "Offline Media3 download verified: track=$id type=$type")
                return true
            } catch (error: Exception) {
                preloadProgress[id] = 0f
                throw error
            } finally { activeDownloads.remove(id, downloader) }
        } finally { lock.unlock() }
    }

    private fun selectAudioTracks(item: androidx.media3.common.MediaItem, factory: CacheDataSource.Factory): androidx.media3.common.MediaItem {
        // DownloadHelper preparation is asynchronous and must run on a looper.
        val latch = java.util.concurrent.CountDownLatch(1)
        val result = java.util.concurrent.atomic.AtomicReference<androidx.media3.common.MediaItem>()
        val failure = java.util.concurrent.atomic.AtomicReference<Throwable>()
        val handler = android.os.Handler(mainLooper)
        val helperRef = java.util.concurrent.atomic.AtomicReference<androidx.media3.exoplayer.offline.DownloadHelper>()
        handler.post {
            try {
                val parameters = androidx.media3.common.TrackSelectionParameters.Builder(this)
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
                val helper = androidx.media3.exoplayer.offline.DownloadHelper.forMediaItem(
                    this, item, androidx.media3.exoplayer.DefaultRenderersFactory(this), factory
                )
                helperRef.set(helper)
                helper.prepare(object : androidx.media3.exoplayer.offline.DownloadHelper.Callback {
                    override fun onPrepared(helper: androidx.media3.exoplayer.offline.DownloadHelper, tracksInfoAvailable: Boolean) {
                        try {
                            for (period in 0 until helper.periodCount) {
                                helper.clearTrackSelections(period)
                                helper.addTrackSelection(period, parameters)
                            }
                            val request = helper.getDownloadRequest(item.mediaId, null)
                            check(request.streamKeys.isNotEmpty()) { "Не найдены аудиодорожки" }
                            result.set(request.toMediaItem())
                        } catch (error: Throwable) { failure.set(error) }
                        finally { latch.countDown() }
                    }
                    override fun onPrepareError(helper: androidx.media3.exoplayer.offline.DownloadHelper, e: java.io.IOException) {
                        failure.set(e)
                        latch.countDown()
                    }
                })
            } catch (error: Throwable) { failure.set(error); latch.countDown() }
        }
        try {
            if (!latch.await(45, java.util.concurrent.TimeUnit.SECONDS)) error("Не удалось подготовить аудиодорожки")
            failure.get()?.let { throw it }
            return result.get() ?: error("Нет аудиодорожек")
        } finally { handler.post { helperRef.get()?.release() } }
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
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        listening.sample(stop = true)
        player?.removeListener(listening)
        timerHandler.removeCallbacks(timerTick)
        if (runningService === this) {
            timerState.value = SleepTimer.Off
            runningService = null
        }
        crossfadeController?.release()
        crossfadeController = null
        offlineSourceFactory = null
        mediaSession?.release()
        mediaSession = null
        activeDownloads.values.forEach { runCatching { it.cancel() } }
        activeDownloads.clear()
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

        private val timerState = MutableStateFlow<SleepTimer>(SleepTimer.Off)
        val sleepTimer = timerState.asStateFlow()
        // Async stream lookups started before a sleep stop must not resume playback.
        var sleepStops = 0L
            private set

        @androidx.annotation.MainThread
        fun setSleepTimer(timer: SleepTimer): Boolean {
            val service = runningService ?: return false
            service.updateSleepTimer(timer)
            return true
        }

        fun savedMediaItem(id: String): androidx.media3.common.MediaItem? = runningService?.storedItem(id)
        fun activeMediaItem(id: String): androidx.media3.common.MediaItem? = runningService?.currentSources?.get(id)
        fun downloadProgress(id: String): Float = runningService?.preloadProgress?.get(id) ?: 0f
        fun downloadAudio(item: androidx.media3.common.MediaItem): Boolean = runningService?.downloadItem(item) ?: false
        fun deleteOfflineAudio(id: String) {
            val service = runningService ?: error("Плеер ещё подключается")
            val lock = service.transferLock(id)
            lock.lockInterruptibly()
            try {
                val item = service.storedItem(id) ?: return
                service.makeDownloader(item).remove()
                service.savedSources.edit().remove(id).commit()
                service.preloadProgress[id] = 0f
            } finally { lock.unlock() }
        }

        const val ACTION_CLEAR_TRACK_CACHE = "com.watrooshkadev.musichub.CLEAR_TRACK_CACHE"
        const val TAG = "MusicHubNetwork"
        const val USER_AGENT = "Music HUB/0.5.1 (Android)"
        val cronetExecutor = Executors.newFixedThreadPool(4) { runnable ->
            Thread(runnable, "MusicHub-Cronet").apply { isDaemon = true }
        }
        val downloadExecutor = Executors.newFixedThreadPool(4) { runnable ->
            Thread(runnable, "MusicHub-FullTrackPreload").apply { isDaemon = true }
        }
    }
}
