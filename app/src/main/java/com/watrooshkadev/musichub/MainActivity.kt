package com.watrooshkadev.musichub

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Delete
   import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.imageLoader
import com.watrooshkadev.musichub.core.player.MusicPlaybackService
import com.watrooshkadev.musichub.integrations.youtube.YouTubeMusicRepository
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import com.watrooshkadev.musichub.ui.theme.MusicHubTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class PlaybackSnapshot(val queue: List<YouTubeTrack>, val queueIndex: Int, val positionMs: Long, val playWhenReady: Boolean)

private fun loadPlaybackSnapshot(prefs: android.content.SharedPreferences): PlaybackSnapshot? = runCatching {
    val raw = prefs.getString("queue", null) ?: return null
    val array = JSONArray(raw)
    val tracks = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("id")
            val pageUrl = item.optString("pageUrl")
            if (id.isBlank() || pageUrl.isBlank()) continue
            add(YouTubeTrack(id, item.optString("title"), item.optString("artist"),
                item.optLong("durationSeconds", 0L),
                item.optString("thumbnailUrl").takeIf { it.isNotBlank() && it != "null" }, pageUrl))
        }
    }
    if (tracks.isEmpty()) return null
    PlaybackSnapshot(tracks, prefs.getInt("queue_index", 0).coerceIn(0, tracks.lastIndex),
        prefs.getLong("position_ms", 0L).coerceAtLeast(0L), prefs.getBoolean("play_when_ready", false))
}.getOrNull()

private fun savePlaybackSnapshot(prefs: android.content.SharedPreferences, queue: List<YouTubeTrack>,
    queueIndex: Int, positionMs: Long, playWhenReady: Boolean) {
    if (queue.isEmpty() || queueIndex !in queue.indices) return
    val array = JSONArray()
    queue.forEach { track -> array.put(JSONObject().apply {
        put("id", track.id); put("title", track.title); put("artist", track.artist)
        put("durationSeconds", track.durationSeconds); put("thumbnailUrl", track.thumbnailUrl)
        put("pageUrl", track.pageUrl)
    }) }
    prefs.edit().putString("queue", array.toString()).putInt("queue_index", queueIndex)
        .putLong("position_ms", positionMs.coerceAtLeast(0L)).putBoolean("play_when_ready", playWhenReady).apply()
}
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContent {
            MusicHubTheme {
                Box(Modifier.fillMaxSize()) {
                    AmbientMusicBackground()
                    MusicHubApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
private fun MusicHubApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { YouTubeMusicRepository() }
    val accountRepository = remember { YouTubeMusicAccountRepository() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var popularTracks by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var suggestions by remember { mutableStateOf(emptyList<String>()) }
    var suppressedSuggestionQuery by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableStateOf(0) }
    var lowDataMode by remember { mutableStateOf(context.getSharedPreferences("music_hub_settings", 0).getBoolean("low_data_mode", true)) }
    var favoriteTracks by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var accountCookie by remember { mutableStateOf("") }
    var accountVisitorData by remember { mutableStateOf("") }
    var accountDataSyncId by remember { mutableStateOf("") }
    var accountDisplayName by remember { mutableStateOf("") }
    var accountPlaylists by remember { mutableStateOf(emptyList<YouTubeMusicLibraryItem>()) }
    var accountAlbums by remember { mutableStateOf(emptyList<YouTubeMusicLibraryItem>()) }
    var selectedLibraryPlaylist by remember { mutableStateOf<YouTubeMusicLibraryItem?>(null) }
    var libraryPlaylistTracks by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var libraryPlaylistLoading by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var accountLoading by remember { mutableStateOf(false) }
    var accountError by remember { mutableStateOf<String?>(null) }
    var showGoogleLogin by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var resolvingTrackId by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Загружаем музыку…") }
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentTitle by remember { mutableStateOf("") }
    var currentArtist by remember { mutableStateOf("") }
    var currentArtwork by remember { mutableStateOf<String?>(null) }
    var playbackQueue by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var queueIndex by remember { mutableStateOf(-1) }
    val playbackPrefs = remember(context) { context.getSharedPreferences("music_hub_playback", 0) }
    var restoredSnapshot by remember { mutableStateOf(loadPlaybackSnapshot(playbackPrefs)) }
    var restorationHandled by remember { mutableStateOf(false) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    var bufferedPosition by remember { mutableStateOf(0L) }
    var cacheProgress by remember { mutableStateOf(0f) }
    var cacheProgressTrackId by remember { mutableStateOf("") }
    var seekPosition by remember { mutableStateOf(0f) }
    var isSeeking by remember { mutableStateOf(false) }
    var fallbackMediaItem by remember { mutableStateOf<MediaItem?>(null) }
    val queueListState = rememberLazyListState()

    val controllerFuture = remember(context) {
        val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        MediaController.Builder(context, token).buildAsync()
    }

    DisposableEffect(controllerFuture) {
        val listener = Runnable { controller = runCatching { controllerFuture.get() }.getOrNull() }
        controllerFuture.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            MediaController.releaseFuture(controllerFuture)
            controller = null
        }
    }

    LaunchedEffect(Unit) {
        runCatching { repository.getTrendingMusic() }
            .onSuccess { tracks ->
                popularTracks = tracks
                status = if (tracks.isEmpty()) "Популярные композиции пока недоступны." else "Популярные треки"
            }
            .onFailure { status = it.message ?: "Не удалось загрузить популярное." }
    }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("youtube_music_account", 0)
        val savedCookie = prefs.getString("cookie", "").orEmpty()
        if (savedCookie.isNotBlank()) {
            accountCookie = savedCookie
            accountVisitorData = prefs.getString("visitor_data", "").orEmpty()
            accountDataSyncId = prefs.getString("data_sync_id", "").orEmpty()
            accountLoading = true
            runCatching {
                val name = accountRepository.validateSession(accountCookie, accountVisitorData, accountDataSyncId)
                val data = accountRepository.loadAccountData(accountCookie, accountVisitorData, accountDataSyncId)
                name to data
            }.onSuccess { (name, data) ->
                accountDisplayName = name
                accountPlaylists = data.playlists
                accountAlbums = data.albums
                favoriteTracks = data.likedTracks
            }.onFailure {
                accountError = it.message ?: "Не удалось восстановить сессию YouTube Music."
            }
            accountLoading = false
        }
    }


    LaunchedEffect(query) {
        val searchQuery = query.trim()
        if (searchQuery.length < 2) {
            results = emptyList()
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(350)
        if (query.trim() != searchQuery) return@LaunchedEffect
        if (suppressedSuggestionQuery == searchQuery) suggestions = emptyList() else {
            runCatching { repository.getSuggestions(searchQuery) }.onSuccess {
                if (query.trim() == searchQuery && suppressedSuggestionQuery != searchQuery) suggestions = it
            }
        }
        isSearching = true
        status = "Ищем композиции…"
        try {
            val tracks = repository.searchSongs(searchQuery)
            if (query.trim() == searchQuery) {
                results = tracks
                status = if (tracks.isEmpty()) "Совпадений пока нет." else "Найдено композиций: ${tracks.size}"
            }
        } catch (error: Throwable) {
            if (query.trim() == searchQuery) status = error.message ?: "Не удалось выполнить поиск."
        } finally {
            isSearching = false
        }
    }

    LaunchedEffect(controller) {
        var lastSnapshotSaveAt = 0L
        while (true) {
            val activePlayer = controller
            if (activePlayer != null) {
                currentPosition = activePlayer.currentPosition.coerceAtLeast(0L)
                duration = activePlayer.duration.takeIf { it > 0L && it != androidx.media3.common.C.TIME_UNSET } ?: 0L
                bufferedPosition = activePlayer.bufferedPosition.coerceAtLeast(0L)
                isPlaying = activePlayer.isPlaying
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - lastSnapshotSaveAt >= 3_000L &&
                    restorationHandled && playbackQueue.isNotEmpty() && queueIndex in playbackQueue.indices &&
                    activePlayer.currentMediaItem?.mediaId == playbackQueue[queueIndex].id
                ) {
                    savePlaybackSnapshot(playbackPrefs, playbackQueue, queueIndex, activePlayer.currentPosition, activePlayer.playWhenReady)
                    lastSnapshotSaveAt = now
                }
            }
            // Update the seek bar frequently; persistence remains throttled to every 3 seconds.
            delay(100)
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: android.content.Context?, intent: Intent?) {
                if (intent?.action != "com.watrooshkadev.musichub.CACHE_PROGRESS") return
                cacheProgressTrackId = intent.getStringExtra("track_id").orEmpty()
                cacheProgress = intent.getFloatExtra("progress", 0f).coerceIn(0f, 1f)
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter("com.watrooshkadev.musichub.CACHE_PROGRESS"),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    DisposableEffect(controller) {
        val mediaController = controller
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> status = "Буферизация аудио…"
                    Player.STATE_READY -> if (mediaController?.playWhenReady == true) {
                        status = "Воспроизводится: $currentTitle"
                    }
                    Player.STATE_ENDED -> status = "Композиция завершена."
                    Player.STATE_IDLE -> if (resolvingTrackId == null) status = "Плеер ожидает композицию."
                }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Log.e("MusicHubPlayer", "Playback failed: code=${error.errorCodeName}, message=${error.message}", error)
                val fallback = fallbackMediaItem
                if (fallback != null && mediaController != null) {
                    fallbackMediaItem = null
                    val resumePosition = mediaController.currentPosition.coerceAtLeast(0L)
                    Log.w("MusicHubPlayer", "Manifest playback failed; retrying with direct audio URL at ${resumePosition}ms")
                    status = "Переключаемся на резервный аудиопоток…"
                    mediaController.setMediaItem(fallback)
                    mediaController.prepare()
                    if (resumePosition > 0L) mediaController.seekTo(resumePosition)
                    mediaController.play()
                } else {
                    status = "Ошибка воспроизведения (${error.errorCodeName}): ${error.message ?: "нет ответа сервера"}"
                }
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentTitle = mediaItem?.mediaMetadata?.title?.toString().orEmpty()
                currentArtist = mediaItem?.mediaMetadata?.artist?.toString().orEmpty()
                currentArtwork = mediaItem?.mediaMetadata?.artworkUri?.toString()
                val videoId = mediaItem?.mediaId.orEmpty()
                if (videoId.isNotBlank()) {
                    val transitionedIndex = playbackQueue.indexOfFirst { it.id == videoId }
                    if (transitionedIndex >= 0) queueIndex = transitionedIndex
                    val nextIndex = if (transitionedIndex >= 0) transitionedIndex + 1 else -1
                    val nextTrack = playbackQueue.getOrNull(nextIndex)
                    if (nextTrack != null && mediaController != null &&
                        mediaController.mediaItemCount <= mediaController.currentMediaItemIndex + 1
                    ) {
                        scope.launch {
                            runCatching { repository.resolveAudioStream(nextTrack.pageUrl, lowDataMode = lowDataMode) }
                                .onSuccess { nextStream ->
                                    val nextMetadata = MediaMetadata.Builder()
                                        .setTitle(nextTrack.title)
                                        .setArtist(nextTrack.artist)
                                        .setArtworkUri(nextTrack.thumbnailUrl?.let(android.net.Uri::parse))
                                        .build()
                                    val nextPreloadUrl = nextStream.fallbackUrl
                                        ?: nextStream.url.takeIf { nextStream.manifestMimeType == null }
                                    val nextTag = nextTrack.durationSeconds to nextPreloadUrl
                                    val builder = MediaItem.Builder()
                                        .setMediaId(nextTrack.id)
                                        .setUri(nextStream.url)
                                        .setMediaMetadata(nextMetadata)
                                        .setTag(nextTag)
                                    nextStream.manifestMimeType?.let(builder::setMimeType)
                                    if (mediaController.mediaItemCount <= mediaController.currentMediaItemIndex + 1) {
                                        mediaController.addMediaItem(builder.build())
                                    }
                                }
                        }
                    }
                }
                suggestions = emptyList()
                currentPosition = 0L
            }
        }
        mediaController?.addListener(listener)
        onDispose { mediaController?.removeListener(listener) }
    }

    fun performSearch() {
        val term = query.trim()
        if (term.length < 2 || isSearching) return
        suggestions = emptyList()
        suppressedSuggestionQuery = term
        keyboard?.hide()
        focusManager.clearFocus()
        scope.launch {
            isSearching = true
            status = "Ищем музыку…"
            try {
                results = repository.searchSongs(term)
                status = if (results.isEmpty()) "Ничего не найдено. Попробуй другой запрос." else "Найдено: ${results.size}"
            } catch (error: Throwable) {
                status = error.message ?: "Не удалось выполнить поиск."
            } finally {
                isSearching = false
            }
        }
    }

    fun startTrack(track: YouTubeTrack, queue: List<YouTubeTrack>, index: Int, shouldPlay: Boolean = true, resumePositionMs: Long = 0L) {
        scope.launch {
            resolvingTrackId = track.id
            fallbackMediaItem = null
            status = "Получаем аудиопоток: ${track.title}"
            try {
                val audioStream = repository.resolveAudioStream(track.pageUrl, lowDataMode = lowDataMode)
                val metadata = MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setArtworkUri(track.thumbnailUrl?.let(android.net.Uri::parse))
                    .build()
                // Keep the original playback path (DASH/HLS first, direct audio as fallback).
                // Full-track preloading runs independently against the direct progressive URL.
                val preloadUrl = audioStream.fallbackUrl
                    ?: audioStream.url.takeIf { audioStream.manifestMimeType == null }
                val preloadInfo = Triple(track.durationSeconds, preloadUrl, track.id)
                // Prefer the progressive audio URL when available: it is fully cacheable and
                // shares a stable per-track cache key with the background full-track preload.
                val playbackUrl = audioStream.fallbackUrl ?: audioStream.url
                val mediaItemBuilder = MediaItem.Builder()
                    .setMediaId(track.id)
                    .setUri(playbackUrl)
                    .setMediaMetadata(metadata)
                    .setCustomCacheKey(track.id)
                    .setTag(preloadInfo)
                if (playbackUrl == audioStream.url) {
                    audioStream.manifestMimeType?.let(mediaItemBuilder::setMimeType)
                }
                val mediaItem = mediaItemBuilder.build()
                fallbackMediaItem = null
                val activeController = controller ?: error("Плеер ещё подключается. Повтори попытку.")
                // Start immediately; the transition listener resolves and appends the next item
                // asynchronously while the current song is already playing.
                playbackQueue = queue
                queueIndex = index
                activeController.setMediaItem(mediaItem, resumePositionMs.coerceAtLeast(0L))
                activeController.prepare()
                if (shouldPlay) activeController.play() else activeController.pause()
                savePlaybackSnapshot(playbackPrefs, queue, index, resumePositionMs, shouldPlay)
                status = "Подключаем аудиопоток: ${track.title}"
            } catch (error: Throwable) {
                status = error.message ?: "Не удалось запустить воспроизведение."
            } finally {
                resolvingTrackId = null
            }
        }
    }

    LaunchedEffect(controller) {
        val activeController = controller ?: return@LaunchedEffect
        if (restorationHandled) return@LaunchedEffect
        val currentItem = activeController.currentMediaItem
        val snapshot = restoredSnapshot
        if (currentItem != null) {
            currentTitle = currentItem.mediaMetadata.title?.toString().orEmpty()
            currentArtist = currentItem.mediaMetadata.artist?.toString().orEmpty()
            currentArtwork = currentItem.mediaMetadata.artworkUri?.toString()
            isPlaying = activeController.isPlaying
            currentPosition = activeController.currentPosition.coerceAtLeast(0L)
            duration = activeController.duration.takeIf { it > 0L && it != androidx.media3.common.C.TIME_UNSET } ?: 0L
            bufferedPosition = activeController.bufferedPosition.coerceAtLeast(0L)
            val activeId = currentItem.mediaId
            val savedIndex = snapshot?.queue?.indexOfFirst { it.id == activeId } ?: -1
            if (snapshot != null && savedIndex >= 0) {
                playbackQueue = snapshot.queue
                queueIndex = savedIndex
            } else if (activeId.isNotBlank()) {
                playbackQueue = listOf(YouTubeTrack(activeId, currentTitle, currentArtist, duration / 1000L, currentArtwork,
                    "https://www.youtube.com/watch?v=$activeId"))
                queueIndex = 0
            }
        } else if (snapshot != null) {
            val track = snapshot.queue[snapshot.queueIndex]
            status = "Восстанавливаем воспроизведение: ${track.title}"
            startTrack(track, snapshot.queue, snapshot.queueIndex, snapshot.playWhenReady, snapshot.positionMs)
        }
        restorationHandled = true
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, controller, restorationHandled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && restorationHandled && playbackQueue.isNotEmpty() &&
                queueIndex in playbackQueue.indices && controller?.currentMediaItem?.mediaId == playbackQueue[queueIndex].id
            ) {
                savePlaybackSnapshot(playbackPrefs, playbackQueue, queueIndex, controller?.currentPosition ?: currentPosition,
                    controller?.playWhenReady ?: isPlaying)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    fun refreshUpcomingQueue() {
        val activeController = controller ?: return
        val currentIndex = activeController.currentMediaItemIndex
        if (currentIndex < 0) return
        if (activeController.mediaItemCount > currentIndex + 1) {
            activeController.removeMediaItems(currentIndex + 1, activeController.mediaItemCount)
        }
        val nextTrack = playbackQueue.getOrNull(queueIndex + 1) ?: return
        scope.launch {
            runCatching { repository.resolveAudioStream(nextTrack.pageUrl, lowDataMode = lowDataMode) }
                .onSuccess { stream ->
                    if (playbackQueue.getOrNull(queueIndex + 1)?.id != nextTrack.id) return@onSuccess
                    val metadata = MediaMetadata.Builder()
                        .setTitle(nextTrack.title)
                        .setArtist(nextTrack.artist)
                        .setArtworkUri(nextTrack.thumbnailUrl?.let(android.net.Uri::parse))
                        .build()
                    val preloadUrl = stream.fallbackUrl ?: stream.url.takeIf { stream.manifestMimeType == null }
                    val builder = MediaItem.Builder()
                        .setMediaId(nextTrack.id)
                        .setUri(stream.url)
                        .setMediaMetadata(metadata)
                        .setTag(nextTrack.durationSeconds to preloadUrl)
                    stream.manifestMimeType?.let(builder::setMimeType)
                    if (activeController.currentMediaItemIndex == currentIndex &&
                        activeController.mediaItemCount <= currentIndex + 1
                    ) activeController.addMediaItem(builder.build())
                }
        }
    }

    fun addTrackToQueue(track: YouTubeTrack) {
        if (playbackQueue.any { it.id == track.id }) {
            Toast.makeText(context, "Композиция уже в очереди", Toast.LENGTH_SHORT).show()
            return
        }
        playbackQueue = playbackQueue + track
        if (queueIndex >= 0) refreshUpcomingQueue()
        savePlaybackSnapshot(playbackPrefs, playbackQueue, queueIndex, controller?.currentPosition ?: currentPosition, controller?.playWhenReady ?: isPlaying)
        Toast.makeText(context, "Добавлено в очередь", Toast.LENGTH_SHORT).show()
    }

    fun moveQueueTrack(from: Int, to: Int, refresh: Boolean = true) {
        if (from <= queueIndex || to <= queueIndex || from !in playbackQueue.indices || to !in playbackQueue.indices) return
        val updated = playbackQueue.toMutableList()
        val moved = updated.removeAt(from)
        updated.add(to, moved)
        playbackQueue = updated
        if (refresh) refreshUpcomingQueue()
        savePlaybackSnapshot(playbackPrefs, playbackQueue, queueIndex, controller?.currentPosition ?: currentPosition, controller?.playWhenReady ?: isPlaying)
    }

    fun removeQueueTrack(index: Int) {
        if (index <= queueIndex || index !in playbackQueue.indices) return
        playbackQueue = playbackQueue.toMutableList().also { it.removeAt(index) }
        refreshUpcomingQueue()
        savePlaybackSnapshot(playbackPrefs, playbackQueue, queueIndex, controller?.currentPosition ?: currentPosition, controller?.playWhenReady ?: isPlaying)
    }

    fun clearUpcomingQueue() {
        playbackQueue = playbackQueue.take((queueIndex + 1).coerceAtLeast(0))
        refreshUpcomingQueue()
    }

    fun playQueueOffset(offset: Int) {
        val nextIndex = queueIndex + offset
        val nextTrack = playbackQueue.getOrNull(nextIndex) ?: return
        val activeController = controller
        if (offset == 1 && activeController != null &&
            activeController.currentMediaItemIndex + 1 < activeController.mediaItemCount &&
            activeController.getMediaItemAt(activeController.currentMediaItemIndex + 1).mediaId == nextTrack.id
        ) {
            activeController.seekToNextMediaItem()
        } else {
            startTrack(nextTrack, playbackQueue, nextIndex)
        }
    }

    BackHandler(showQueueDialog) { showQueueDialog = false }
    BackHandler(showFullPlayer && !showQueueDialog) { showFullPlayer = false }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            Column {
            AnimatedVisibility(
                visible = currentTitle.isNotBlank(),
                enter = slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(320)),
                exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(200))
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(104.dp).padding(horizontal = 12.dp, vertical = 8.dp)
                        .pressClickable(pressedScale = 0.98f, ripple = false) { showFullPlayer = true }
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0xFF111318))
                ) {
                    Crossfade(targetState = currentArtwork, animationSpec = tween(600), label = "mini-backdrop") { art ->
                        AsyncImage(
                            model = art,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().blur(30.dp),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    }
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.56f),
                                    Color.Black.copy(alpha = 0.28f),
                                    Color.Black.copy(alpha = 0.48f)
                                )
                            )
                        )
                    )
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.10f))) {
                                Crossfade(targetState = currentArtwork, animationSpec = tween(450), label = "mini-art") { url ->
                                    AsyncImage(model = url, contentDescription = null, modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                }
                            }
                            AnimatedMiniTrackInfo(currentTitle, currentArtist.ifBlank { "YouTube Music" },
                                Modifier.weight(1f).padding(start = 12.dp))
                            IconButton(
                                onClick = { playQueueOffset(-1) },
                                enabled = queueIndex > 0 && resolvingTrackId == null,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Предыдущий трек",
                                    tint = Color.White, modifier = Modifier.size(23.dp))
                            }
                            IconButton(
                                onClick = { if (controller?.isPlaying == true) controller?.pause() else controller?.play() },
                                modifier = Modifier.size(46.dp)
                            ) {
                                AnimatedPlayPauseIcon(isPlaying, Color.White, 29.dp)
                            }
                            IconButton(
                                onClick = { playQueueOffset(1) },
                                enabled = queueIndex >= 0 && queueIndex < playbackQueue.lastIndex && resolvingTrackId == null,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Следующий трек",
                                    tint = Color.White, modifier = Modifier.size(23.dp))
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(formatDuration(currentPosition / 1000),
                                modifier = Modifier.width(42.dp),
                                color = Color.White.copy(alpha = 0.82f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1)
                            PlaybackProgressBar(
                                progress = if (duration > 0L) ((if (isSeeking) seekPosition.toLong() else currentPosition).toFloat() / duration).coerceIn(0f, 1f) else 0f,
                                buffered = if (cacheProgressTrackId == controller?.currentMediaItem?.mediaId && cacheProgress >= 1f) 1f else if (duration > 0L) (bufferedPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                                onSeek = { fraction ->
                                    if (duration > 0L) {
                                        seekPosition = duration * fraction
                                        isSeeking = true
                                    }
                                },
                                onSeekFinished = {
                                    if (duration > 0L && isSeeking) controller?.seekTo(seekPosition.toLong())
                                    isSeeking = false
                                }
                            )
                            Text(formatDuration((duration - currentPosition).coerceAtLeast(0L) / 1000),
                                modifier = Modifier.width(42.dp),
                                color = Color.White.copy(alpha = 0.82f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1)
                        }
                    }
                }
            }
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { NavIcon(Icons.Rounded.Home, selectedTab == 0) }, label = { Text("Главная") })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { NavIcon(Icons.Rounded.LibraryMusic, selectedTab == 1) }, label = { Text("Библиотека") })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { NavIcon(Icons.Rounded.Favorite, selectedTab == 2) }, label = { Text("Избранное") })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { NavIcon(Icons.Rounded.Settings, selectedTab == 3) }, label = { Text("Настройки") })
            }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AsyncImage(
                model = currentArtwork,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().blur(64.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                alpha = 0.42f
            )
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color(0x88303950), Color(0xAA263244), Color(0xCC202632))
                )
            ))
            Box(Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(Color(0x554C719B), Color(0x334E477F), Color.Transparent),
                    center = Offset(0.15f, 0.12f),
                    radius = 1050f
                )
            ))
            val displayedTracks = when (selectedTab) {
            1 -> libraryPlaylistTracks
            2 -> favoriteTracks
            else -> if (query.trim().length >= 2) results else popularTracks
        }
        // Every tab switch fades the new screen in and lifts it into place.
        val tabEnter = remember { Animatable(1f) }
        LaunchedEffect(selectedTab) {
            tabEnter.snapTo(0f)
            tabEnter.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
        }
        Column(Modifier.fillMaxSize()
            .graphicsLayer {
                alpha = tabEnter.value
                translationY = (1f - tabEnter.value) * 28.dp.toPx()
            }
            .padding(horizontal = 20.dp)) {
            if (selectedTab == 0) {
                Spacer(Modifier.size(24.dp))
                Text("MUSIC HUB", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("Музыка без границ", color = Color.White, style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp, bottom = 18.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; suppressedSuggestionQuery = null; if (it.trim().length < 2) suggestions = emptyList() },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    label = { Text("Трек, исполнитель или альбом") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = {
                                query = ""
                                suppressedSuggestionQuery = null
                                suggestions = emptyList()
                                results = emptyList()
                                keyboard?.hide()
                                focusManager.clearFocus()
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Очистить поиск")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { performSearch() })
                )
                AnimatedVisibility(
                    visible = suggestions.isNotEmpty() && query.trim().length >= 2,
                    enter = fadeIn(tween(200)) + expandVertically(tween(260)),
                    exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
                ) {
                    Card(Modifier.fillMaxWidth().padding(top = 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            suggestions.forEach { suggestion ->
                                Text(suggestion, modifier = Modifier.fillMaxWidth().clickable {
                                    query = suggestion
                                    suppressedSuggestionQuery = suggestion.trim()
                                    suggestions = emptyList()
                                    keyboard?.hide()
                                    focusManager.clearFocus()
                                }.padding(horizontal = 14.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Button(onClick = { performSearch() }, enabled = query.trim().length >= 2 && !isSearching,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    if (isSearching) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Rounded.Search, contentDescription = null)
                    Text(if (isSearching) "  Поиск…" else "  Найти музыку")
                }
                AnimatedContent(
                    targetState = status,
                    modifier = Modifier.padding(vertical = 12.dp),
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
                    label = "status"
                ) { statusText ->
                    Text(statusText, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Crossfade(targetState = query.trim().length >= 2, modifier = Modifier.padding(bottom = 10.dp), label = "heading") { searching ->
                    Text(if (searching) "Результаты поиска" else "Популярное сейчас",
                        color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                AnimatedVisibility(
                    visible = displayedTracks.isNotEmpty(),
                    enter = fadeIn(tween(260)) + expandVertically(tween(300)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
                ) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { startTrack(displayedTracks.first(), displayedTracks, 0) },
                            enabled = resolvingTrackId == null, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null); Text("  Слушать всё")
                        }
                        Button(onClick = {
                            val shuffled = displayedTracks.shuffled()
                            startTrack(shuffled.first(), shuffled, 0)
                        }, enabled = resolvingTrackId == null, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null); Text("  Перемешать")
                        }
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 18.dp)
                ) {
                    itemsIndexed(displayedTracks, key = { _, track -> track.pageUrl }) { index, track ->
                        Card(
                            Modifier.fillMaxWidth().animateItem().fadeInOnAppear(index)
                                .pressClickable(enabled = resolvingTrackId == null) {
                                suggestions = emptyList()
                                suppressedSuggestionQuery = query.trim()
                                keyboard?.hide()
                                focusManager.clearFocus()
                                startTrack(track, displayedTracks, index)
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(9.dp)) {
                                AsyncImage(model = track.thumbnailUrl, contentDescription = "Обложка ${track.title}",
                                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                Text(track.title, modifier = Modifier.padding(top = 9.dp), color = Color.White,
                                    fontWeight = FontWeight.SemiBold, maxLines = 2,
                                    style = MaterialTheme.typography.bodyMedium)
                                Text(track.artist, modifier = Modifier.padding(top = 3.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White, maxLines = 1)
                                val alreadyQueued = playbackQueue.any { it.id == track.id }
                                TextButton(onClick = { addTrackToQueue(track) }, enabled = !alreadyQueued,
                                    modifier = Modifier.padding(top = 2.dp)) {
                                    if (alreadyQueued) {
                                        Icon(Icons.Rounded.Check, contentDescription = null,
                                            modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("В очереди")
                                    } else {
                                        Text("＋ В очередь")
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == 3) {
                SettingsContent(
                    lowDataMode = lowDataMode,
                    youtubeMusicConnected = accountCookie.isNotBlank(),
                    youtubeMusicAccountName = accountDisplayName,
                    accountLoading = accountLoading,
                    accountError = accountError,
                    onConnectYouTubeMusic = { showGoogleLogin = true },
                    onRefreshYouTubeMusic = {
                        scope.launch {
                            accountLoading = true
                            accountError = null
                            runCatching {
                                accountRepository.loadAccountData(accountCookie, accountVisitorData, accountDataSyncId)
                            }.onSuccess { data ->
                                accountPlaylists = data.playlists
                                accountAlbums = data.albums
                                favoriteTracks = data.likedTracks
                            }.onFailure {
                                accountError = it.message ?: "Не удалось обновить библиотеку."
                            }
                            accountLoading = false
                        }
                    },
                    onLogoutYouTubeMusic = {
                        context.getSharedPreferences("youtube_music_account", 0).edit().clear().apply()
                        accountCookie = ""
                        accountVisitorData = ""
                        accountDataSyncId = ""
                        accountDisplayName = ""
                        accountPlaylists = emptyList()
                        accountAlbums = emptyList()
                        selectedLibraryPlaylist = null
                        libraryPlaylistTracks = emptyList()
                        favoriteTracks = emptyList()
                        accountError = null
                    },
                    onLowDataModeChange = { enabled ->
                        lowDataMode = enabled
                        context.getSharedPreferences("music_hub_settings", 0).edit()
                            .putBoolean("low_data_mode", enabled).apply()
                    },
                    onClearCache = {
                        runCatching {
                            context.imageLoader.memoryCache?.clear()
                            context.imageLoader.diskCache?.clear()
                        }.onSuccess {
                            Toast.makeText(context, "Кэш изображений очищен", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(context, "Не удалось очистить кэш", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            } else {
                Spacer(Modifier.size(28.dp))
                Text(if (selectedTab == 1) "МОЯ МУЗЫКА" else "КОЛЛЕКЦИЯ",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(if (selectedTab == 1) "Библиотека" else "Избранное",
                    color = Color.White, style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
                Text(
                    if (selectedTab == 1) "${accountPlaylists.size} плейлистов · ${accountAlbums.size} альбомов"
                    else "${favoriteTracks.size} сохранённых композиций",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 18.dp)
                )
                if (selectedTab == 1) {
                    if (accountCookie.isBlank()) {
                        Button(
                            onClick = { showGoogleLogin = true },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        ) {
                            Text("Войти через Google и загрузить библиотеку")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Google / YouTube Music", color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (accountDisplayName.isBlank()) "Аккаунт подключён" else accountDisplayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    if (accountLoading) {
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("  Синхронизация библиотеки…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    accountError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp))
                    }
                }
                if (displayedTracks.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { startTrack(displayedTracks.first(), displayedTracks, 0) },
                            enabled = resolvingTrackId == null, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Text("  Воспроизвести")
                        }
                        Button(onClick = {
                            val shuffled = displayedTracks.shuffled()
                            startTrack(shuffled.first(), shuffled, 0)
                        }, enabled = resolvingTrackId == null, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null)
                            Text("  Перемешать")
                        }
                    }
                }
                if (displayedTracks.isEmpty() &&
                    (selectedTab != 1 || (accountCookie.isBlank() || (accountPlaylists.isEmpty() && accountAlbums.isEmpty())))) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            if (selectedTab == 1 && accountCookie.isBlank()) "Войдите в YouTube Music, чтобы загрузить свои плейлисты."
                            else if (selectedTab == 1) "В аккаунте пока нет плейлистов или альбомов."
                            else "Здесь появятся треки, добавленные в избранное.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)
                    ) {
                        if (selectedTab == 1 && accountCookie.isNotBlank()) {
                            if (accountPlaylists.isNotEmpty()) {
                                item(key = "account_playlists_header") {
                                    Text("Плейлисты аккаунта · ${accountPlaylists.size}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
                                }
                                items(accountPlaylists, key = { "account_playlist_${it.id}" }) { item ->
                                    Row(
                                        Modifier.fillMaxWidth().animateItem().fadeInOnAppear(0).padding(vertical = 4.dp)
                                            .background(
                                                if (selectedLibraryPlaylist?.id == item.id) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable(enabled = !libraryPlaylistLoading) {
                                                selectedLibraryPlaylist = item
                                                libraryPlaylistTracks = emptyList()
                                                scope.launch {
                                                    libraryPlaylistLoading = true
                                                    accountError = null
                                                    runCatching {
                                                        accountRepository.loadPlaylistTracks(item.id, accountCookie, accountVisitorData, accountDataSyncId)
                                                    }.onSuccess { tracks ->
                                                        libraryPlaylistTracks = tracks
                                                        if (tracks.isEmpty()) accountError = "В плейлисте «${item.title}» не удалось найти композиции."
                                                    }.onFailure { error ->
                                                        accountError = error.message ?: "Не удалось загрузить плейлист."
                                                    }
                                                    libraryPlaylistLoading = false
                                                }
                                            }.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(model = item.thumbnailUrl, contentDescription = null,
                                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(9.dp)),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                            Text(item.title, maxLines = 1, color = Color.White, fontWeight = FontWeight.Medium)
                                            Text(item.subtitle, maxLines = 1, style = MaterialTheme.typography.bodySmall,
                                                color = Color.White)
                                        }
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Открыть плейлист")
                                    }
                                }
                            }
                            if (accountAlbums.isNotEmpty()) {
                                item(key = "account_albums_header") {
                                    Text("Альбомы аккаунта · ${accountAlbums.size}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                                }
                                items(accountAlbums, key = { "account_album_${it.id}" }) { item ->
                                    Row(
                                        Modifier.fillMaxWidth().animateItem().fadeInOnAppear(0).padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(model = item.thumbnailUrl, contentDescription = null,
                                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(9.dp)),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                            Text(item.title, maxLines = 1, color = Color.White, fontWeight = FontWeight.Medium)
                                            Text(item.subtitle, maxLines = 1, style = MaterialTheme.typography.bodySmall,
                                                color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                        if (selectedTab == 1 && selectedLibraryPlaylist != null) {
                            item(key = "selected_playlist_header") {
                                Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
                                    Text(selectedLibraryPlaylist?.title.orEmpty(),
                                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${libraryPlaylistTracks.size} композиций",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (libraryPlaylistLoading) {
                                item(key = "playlist_loading") {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text("  Загружаем композиции…", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        if (displayedTracks.isEmpty() && selectedTab != 1) {
                            item(key = "empty_favorites") {
                                Text("Здесь появятся треки, добавленные в избранное.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 18.dp))
                            }
                        }
                        itemsIndexed(displayedTracks, key = { _, track -> track.pageUrl }) { index, track ->
                            Row(
                                Modifier.fillMaxWidth().animateItem().fadeInOnAppear(index)
                                    .pressClickable(enabled = resolvingTrackId == null, pressedScale = 0.97f) {
                                        startTrack(track, displayedTracks, index)
                                    }
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(model = track.thumbnailUrl, contentDescription = null,
                                    modifier = Modifier.size(58.dp).background(MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(10.dp)),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                    Text(track.title, maxLines = 1, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text(track.artist, maxLines = 1, style = MaterialTheme.typography.bodySmall,
                                        color = Color.White)
                                }
                                val isActiveTrack = playbackQueue.getOrNull(queueIndex)?.id == track.id
                                if (resolvingTrackId == track.id || (isActiveTrack && isPlaying)) {
                                    LightFlowIndicator()
                                } else {
                                    IconButton(onClick = { startTrack(track, displayedTracks, index) },
                                        enabled = resolvingTrackId == null) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Воспроизвести")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showGoogleLogin) {
        YouTubeMusicLoginDialog(
            onDismiss = { showGoogleLogin = false },
            onAuthenticated = { cookie, visitorData, dataSyncId ->
                accountLoading = true
                accountError = null
                try {
                    val displayName = accountRepository.validateSession(cookie, visitorData, dataSyncId)
                    context.getSharedPreferences("youtube_music_account", 0).edit()
                        .putString("cookie", cookie)
                        .putString("visitor_data", visitorData)
                        .putString("data_sync_id", dataSyncId)
                        .apply()
                    accountCookie = cookie
                    accountVisitorData = visitorData
                    accountDataSyncId = dataSyncId
                    accountDisplayName = displayName
                    showGoogleLogin = false
                    scope.launch {
                        try {
                            runCatching {
                                accountRepository.loadAccountData(cookie, visitorData, dataSyncId)
                            }.onSuccess { data ->
                                accountPlaylists = data.playlists
                                accountAlbums = data.albums
                                favoriteTracks = data.likedTracks
                            }.onFailure {
                                accountError = it.message ?: "Аккаунт подключён, но библиотеку пока не удалось загрузить."
                            }
                        } finally {
                            accountLoading = false
                        }
                    }
                } finally {
                    if (showGoogleLogin) accountLoading = false
                }
            }
        )
    }

    if (showQueueDialog) {
        Dialog(onDismissRequest = { showQueueDialog = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.72f),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(Modifier.fillMaxSize().padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Очередь воспроизведения", style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold)
                            Text("${playbackQueue.size} композиций",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                         IconButton(onClick = { showQueueDialog = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                        }
                    }
                    if (playbackQueue.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Очередь пока пуста", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(state = queueListState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(playbackQueue, key = { _, track -> track.id }) { index, track ->
                                Row(
                                    Modifier.fillMaxWidth().animateItem()
                                        .background(
                                            if (index == queueIndex) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable(enabled = resolvingTrackId == null) {
                                            showQueueDialog = false
                                            startTrack(track, playbackQueue, index)
                                        }.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(model = track.thumbnailUrl, contentDescription = null,
                                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                        Text(track.title, maxLines = 1, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text(track.artist, maxLines = 1, style = MaterialTheme.typography.bodySmall,
                                            color = Color.White)
                                    }
                                    if (index == queueIndex) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Сейчас играет")
                                    } else if (index > queueIndex) {
                                        Box(
                                            Modifier.size(width = 34.dp, height = 46.dp)
                                                .pointerInput(track.id, queueIndex) {
                                                    var dragDistance = 0f
                                                    var currentIndex = index
                                                    var didReorder = false
                                                    var autoScrollInProgress = false
                                                    val threshold = 58.dp.toPx()
                                                    detectDragGestures(
                                                        onDragEnd = {
                                                            if (didReorder) refreshUpcomingQueue()
                                                        },
                                                        onDragCancel = {
                                                            if (didReorder) refreshUpcomingQueue()
                                                        },
                                                        onDrag = { change, amount ->
                                                            change.consume()
                                                            dragDistance += amount.y
                                                            while (dragDistance >= threshold && currentIndex + 1 < playbackQueue.size) {
                                                                moveQueueTrack(currentIndex, currentIndex + 1, refresh = false)
                                                                currentIndex++
                                                                dragDistance -= threshold
                                                                didReorder = true
                                                                val lastVisible = queueListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                                                                if (currentIndex >= (lastVisible ?: currentIndex) && !autoScrollInProgress) {
                                                                    autoScrollInProgress = true
                                                                    scope.launch {
                                                                        queueListState.scrollBy(threshold)
                                                                        autoScrollInProgress = false
                                                                    }
                                                                }
                                                            }
                                                            while (dragDistance <= -threshold && currentIndex - 1 > queueIndex) {
                                                                moveQueueTrack(currentIndex, currentIndex - 1, refresh = false)
                                                                currentIndex--
                                                                dragDistance += threshold
                                                                didReorder = true
                                                                val firstVisible = queueListState.layoutInfo.visibleItemsInfo.firstOrNull()?.index
                                                                if (currentIndex <= (firstVisible ?: currentIndex) && !autoScrollInProgress) {
                                                                    autoScrollInProgress = true
                                                                    scope.launch {
                                                                        queueListState.scrollBy(-threshold)
                                                                        autoScrollInProgress = false
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("⠿", color = Color.White.copy(alpha = 0.75f),
                                                style = MaterialTheme.typography.titleLarge)
                                        }
                                        IconButton(onClick = { removeQueueTrack(index) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Удалить из очереди",
                                                tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullPlayer && currentTitle.isNotBlank()) {
        ModalBottomSheet(
            onDismissRequest = { showFullPlayer = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = Color.Transparent,
            dragHandle = { Box(modifier = Modifier.padding(vertical = 8.dp).size(width = 42.dp, height = 5.dp).background(Color.White.copy(alpha = 0.65f), RoundedCornerShape(50))) }
        ) {
            val backdropTransition = rememberInfiniteTransition(label = "backdrop")
            val backdropDrift by backdropTransition.animateFloat(
                initialValue = 1.12f,
                targetValue = 1.34f,
                animationSpec = infiniteRepeatable(tween(16000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "backdrop-drift"
            )
            Box(Modifier.fillMaxWidth().fillMaxHeight()) {
                Box(Modifier.fillMaxSize().background(Color(0xFF09090D)))
                Crossfade(targetState = currentArtwork, animationSpec = tween(700), label = "backdrop-art") { art ->
                    AsyncImage(
                        model = art,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                            .graphicsLayer { scaleX = backdropDrift; scaleY = backdropDrift }
                            .blur(66.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        // Modifier.blur is a no-op below Android 12: keep the sharp picture faint there.
                        alpha = if (android.os.Build.VERSION.SDK_INT >= 31) 0.90f else 0.30f
                    )
                }
                Box(Modifier.fillMaxSize().background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x997D345F), Color(0x55403E83), Color.Transparent),
                        center = Offset(0.18f, 0.22f),
                        radius = 1100f
                    )
                ))
                Box(Modifier.fillMaxSize().background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x7750A6B8), Color(0x33465D9B), Color.Transparent),
                        center = Offset(0.88f, 0.52f),
                        radius = 1050f
                    )
                ))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    listOf(Color(0x55202435), Color(0x7730384B), Color(0xAA11151F), Color(0xDD090B11))
                )))
                Column(Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 24.dp).padding(top = 30.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    StaggerIn(0) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            PlayerIconButton(onClick = { showFullPlayer = false }, size = 44.dp) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Свернуть плеер",
                                    tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text("СЕЙЧАС ИГРАЕТ", style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.78f), fontWeight = FontWeight.Bold)
                            }
                            PlayerIconButton(onClick = { showQueueDialog = true }, size = 44.dp) {
                                Icon(Icons.Rounded.QueueMusic, contentDescription = "Очередь воспроизведения",
                                    tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                        }
                    }
                    // The cover takes whatever height is left, so small screens never overflow.
                    StaggerIn(1, Modifier.weight(1f)) {
                        Box(Modifier.fillMaxSize().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                            PlayerArtwork(currentArtwork, isPlaying)
                        }
                    }
                    StaggerIn(2) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            AnimatedTrackInfo(currentTitle, currentArtist, Modifier.weight(1f))
                            val activeTrack = playbackQueue.getOrNull(queueIndex)
                            val activeIsLiked = activeTrack != null && favoriteTracks.any { it.id == activeTrack.id }
                            LikeButton(liked = activeIsLiked, onClick = {
                            val active = activeTrack ?: return@LikeButton
                            val shouldLike = !activeIsLiked
                            val previousFavorites = favoriteTracks
                            favoriteTracks = if (shouldLike) previousFavorites + active else previousFavorites.filterNot { it.id == active.id }
                            if (accountCookie.isNotBlank()) {
                                scope.launch {
                                    runCatching {
                                        accountRepository.setLiked(
                                            accountCookie, accountVisitorData, accountDataSyncId, active.id, shouldLike
                                        )
                                    }.onFailure {
                                        favoriteTracks = previousFavorites
                                        accountError = it.message ?: "Не удалось обновить отметку «Нравится»."
                                    }
                                }
                            }
                        })
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    StaggerIn(3) {
                        Column(Modifier.fillMaxWidth()) {
                    val playedFraction = if (duration > 0) (if (isSeeking) seekPosition.toLong() else currentPosition).coerceIn(0L, duration).toFloat() / duration else 0f
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(formatDuration((if (isSeeking) seekPosition.toLong() else currentPosition) / 1000),
                            style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                        PlaybackProgressBar(
                            progress = playedFraction,
                            buffered = if (cacheProgressTrackId == controller?.currentMediaItem?.mediaId && cacheProgress >= 1f) 1f else if (duration > 0L) (bufferedPosition.toFloat() / duration).coerceIn(0f, 1f) else playedFraction,
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                            enabled = duration > 0,
                            onSeek = { fraction ->
                                if (duration > 0) {
                                    seekPosition = duration * fraction
                                    isSeeking = true
                                }
                            },
                            onSeekFinished = {
                                if (duration > 0 && isSeeking) controller?.seekTo(seekPosition.toLong())
                                isSeeking = false
                            }
                        )
                        Text(formatDuration((duration - (if (isSeeking) seekPosition.toLong() else currentPosition)).coerceAtLeast(0L) / 1000),
                            style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                    }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    StaggerIn(4) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically) {
                            PlayerIconButton(
                                onClick = { playQueueOffset(-1) },
                                enabled = queueIndex > 0 && resolvingTrackId == null,
                                size = 64.dp
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Предыдущий трек",
                                    tint = Color.White, modifier = Modifier.size(38.dp))
                            }
                            PlayPauseButton(
                                isPlaying = isPlaying,
                                onClick = { if (controller?.isPlaying == true) controller?.pause() else controller?.play() }
                            )
                            PlayerIconButton(
                                onClick = { playQueueOffset(1) },
                                enabled = queueIndex >= 0 && queueIndex < playbackQueue.lastIndex && resolvingTrackId == null,
                                size = 64.dp
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Следующий трек",
                                    tint = Color.White, modifier = Modifier.size(38.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    StaggerIn(5) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("В очереди · ${if (queueIndex >= 0) queueIndex + 1 else 0} / ${playbackQueue.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.72f))
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
    }
}



@androidx.compose.runtime.Composable
private fun SettingsContent(
    lowDataMode: Boolean,
    youtubeMusicConnected: Boolean,
    youtubeMusicAccountName: String,
    accountLoading: Boolean,
    accountError: String?,
    onConnectYouTubeMusic: () -> Unit,
    onRefreshYouTubeMusic: () -> Unit,
    onLogoutYouTubeMusic: () -> Unit,
    onLowDataModeChange: (Boolean) -> Unit,
    onClearCache: () -> Unit
) {
    val context = LocalContext.current
    val services = listOf(
        "Spotify" to "Музыка и плейлисты",
        "Яндекс Музыка" to "Музыка, Моя волна и коллекция",
        "VK Музыка" to "Треки и плейлисты",
        "Apple Music" to "Музыкальная библиотека",
        "Deezer" to "Музыка и рекомендации",
        "SoundCloud" to "Независимая музыка и миксы"
    )
    Column(Modifier.fillMaxSize().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("НАСТРОЙКИ", color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text("Настройки приложения", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            item {
                Text("МУЗЫКАЛЬНЫЕ СЕРВИСЫ", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text("YouTube Music", fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (youtubeMusicConnected) youtubeMusicAccountName.ifBlank { "Аккаунт подключён" }
                                    else "Подключить аккаунт Google",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(if (youtubeMusicConnected) "Подключён" else "Не подключён",
                                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                        if (youtubeMusicConnected) {
                            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = onRefreshYouTubeMusic, enabled = !accountLoading) {
                                    if (accountLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    else Text("Обновить")
                                }
                                TextButton(onClick = onLogoutYouTubeMusic, enabled = !accountLoading) {
                                    Text("Выйти", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        } else {
                            Button(onClick = onConnectYouTubeMusic, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                                Text("Подключить Google")
                            }
                        }
                        accountError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            items(services) { service ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().clickable {
                        Toast.makeText(context, service.first + " появится в будущих обновлениях", Toast.LENGTH_SHORT).show()
                    }) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(26.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(service.first, fontWeight = FontWeight.Medium)
                            Text(service.second, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Скоро", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            item {
                Text("ВОСПРОИЗВЕДЕНИЕ", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Экономия трафика", fontWeight = FontWeight.SemiBold)
                            Text("Использовать более экономный режим получения аудио",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = lowDataMode, onCheckedChange = onLowDataModeChange)
                    }
                }
            }
            item {
                Text("ХРАНИЛИЩЕ", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Кэш обложек", fontWeight = FontWeight.SemiBold)
                            Text("Удалить сохранённые изображения и освободить место",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = onClearCache) { Text("Очистить") }
                    }
                }
            }
            item {
                Text("О ПРИЛОЖЕНИИ", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("Music HUB", fontWeight = FontWeight.SemiBold)
                        Text("Версия 1.0 · Музыка без границ",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun GlassIconControl(
    image: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: androidx.compose.ui.unit.Dp = 54.dp,
    iconSize: androidx.compose.ui.unit.Dp = 28.dp
) {
    Box(Modifier.size(size)) {
        // Soft refracted halo outside the glass surface.
        Box(
            Modifier.fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFFB8E8FF).copy(alpha = 0.34f),
                            Color(0xFF8B9DFF).copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    ),
                    CircleShape
                )
                .blur(16.dp)
        )
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.075f),
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.72f),
                        Color(0xFFB8E8FF).copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.12f)
                    )
                )
            ),
            shadowElevation = 10.dp
        ) {
            Box(Modifier.fillMaxSize()) {
                // Thin specular highlight, like light catching a curved glass edge.
                Box(
                    Modifier.fillMaxWidth().fillMaxHeight(0.48f)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.19f), Color.White.copy(alpha = 0.035f), Color.Transparent)
                            ),
                            CircleShape
                        )
                )
                IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        image,
                        contentDescription = contentDescription,
                        tint = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun LightFlowIndicator() {
    val transition = rememberInfiniteTransition(label = "track-light-flow")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1050), repeatMode = RepeatMode.Restart),
        label = "track-light-phase"
    )
    Canvas(Modifier.size(width = 42.dp, height = 26.dp).blur(5.dp)) {
        val centerY = size.height / 2f
        val streakWidth = size.width * 0.34f
        val startX = phase * (size.width + streakWidth) - streakWidth
        drawLine(
            color = Color.White.copy(alpha = 0.18f),
            start = Offset(2.dp.toPx(), centerY),
            end = Offset(size.width - 2.dp.toPx(), centerY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color(0xFF8CCBFF), Color.White, Color(0xFFB7A2FF), Color.Transparent),
                start = Offset(startX, centerY),
                end = Offset(startX + streakWidth, centerY)
            ),
            start = Offset(startX, centerY),
            end = Offset(startX + streakWidth, centerY),
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@androidx.compose.runtime.Composable
private fun PlaybackProgressBar(
    progress: Float,
    buffered: Float,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit = {}
) {
    val played = progress.coerceIn(0f, 1f)
    val loaded = buffered.coerceIn(played, 1f)
    // Never tween the played position: while dragging, the thumb must be under the finger
    // on the very same frame. Only the buffered edge may ease forward.
    val transition = rememberInfiniteTransition(label = "seek-thumb-glow")
    val glowPhase by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850), repeatMode = RepeatMode.Reverse),
        label = "seek-thumb-pulse"
    )
    val animatedLoaded = loaded
    Canvas(
        modifier = modifier.height(24.dp)
            .pointerInput(enabled) {
                if (enabled) detectTapGestures { offset ->
                    onSeek((offset.x / size.width).coerceIn(0f, 1f))
                    onSeekFinished()
                }
            }
            .pointerInput(enabled) {
                if (enabled) detectDragGestures(
                    onDragStart = { offset -> onSeek((offset.x / size.width).coerceIn(0f, 1f)) },
                    onDragEnd = onSeekFinished,
                    onDragCancel = onSeekFinished,
                    onDrag = { change, _ ->
                        onSeek((change.position.x / size.width).coerceIn(0f, 1f))
                    }
                )
            }
    ) {
        val thickness = 4.dp.toPx()
        val top = (size.height - thickness) / 2f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.20f),
            topLeft = Offset(0f, top),
            size = Size(size.width, thickness),
            cornerRadius = CornerRadius(thickness / 2f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.48f),
            topLeft = Offset(0f, top),
            size = Size(size.width * animatedLoaded, thickness),
            cornerRadius = CornerRadius(thickness / 2f)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(0f, top),
            size = Size(size.width * played, thickness),
            cornerRadius = CornerRadius(thickness / 2f)
        )
        val thumbCenter = Offset(size.width * played, size.height / 2f)
        val thumbRadius = 5.2.dp.toPx()
        // A luminous stream trails the moving glass bead.
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color(0xFF65DFFF).copy(alpha = 0.18f * glowPhase), Color(0xFFB8E8FF).copy(alpha = 0.78f)),
                start = Offset((thumbCenter.x - 30.dp.toPx()).coerceAtLeast(0f), thumbCenter.y),
                end = thumbCenter
            ),
            start = Offset((thumbCenter.x - 30.dp.toPx()).coerceAtLeast(0f), thumbCenter.y),
            end = thumbCenter,
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.82f * glowPhase), Color(0xFF62DFFF).copy(alpha = 0.42f), Color.Transparent),
                center = thumbCenter,
                radius = 17.dp.toPx()
            ),
            radius = 17.dp.toPx(),
            center = thumbCenter
        )
        drawCircle(
            color = Color(0xFF8DEBFF),
            radius = thumbRadius + 1.8.dp.toPx(),
            center = thumbCenter
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White, Color(0xFFE7FAFF), Color(0xFF8CCBFF)),
                center = Offset(thumbCenter.x - 1.dp.toPx(), thumbCenter.y - 1.dp.toPx()),
                radius = thumbRadius * 2.2f
            ),
            radius = thumbRadius,
            center = thumbCenter
        )
    }
}

private fun formatDuration(seconds: Long): String {
    if (seconds < 0) return "—:—"
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@androidx.compose.runtime.Composable
private fun AmbientMusicBackground() {
    Box(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF211C29),
                    Color(0xFF1B2431),
                    Color(0xFF251D2A),
                    Color(0xFF1B2730)
                )
            )
        )
    ) {
        Box(
            Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 72.dp)
                .size(300.dp).background(Color(0xFFB52E55).copy(alpha = 0.48f), CircleShape)
                .blur(105.dp)
        )
        Box(
            Modifier.align(Alignment.TopEnd).padding(end = 4.dp, top = 190.dp)
                .size(270.dp).background(Color(0xFF493C9B).copy(alpha = 0.52f), CircleShape)
                .blur(110.dp)
        )
        Box(
            Modifier.align(Alignment.CenterStart).padding(start = 20.dp)
                .size(250.dp).background(Color(0xFF176B83).copy(alpha = 0.38f), CircleShape)
                .blur(115.dp)
        )
        Box(
            Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 110.dp)
                .size(310.dp).background(Color(0xFF8A315D).copy(alpha = 0.34f), CircleShape)
                .blur(120.dp)
        )
        Box(Modifier.fillMaxSize().background(Color(0x3310141B)))
    }
}
