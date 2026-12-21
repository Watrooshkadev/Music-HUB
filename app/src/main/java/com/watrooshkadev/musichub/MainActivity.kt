package com.watrooshkadev.musichub

import android.content.ComponentName
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import com.watrooshkadev.musichub.core.player.MusicPlaybackService
import com.watrooshkadev.musichub.integrations.youtube.YouTubeMusicRepository
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import com.watrooshkadev.musichub.ui.theme.MusicHubTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MusicHubTheme { MusicHubApp() } }
    }
}

@androidx.compose.runtime.Composable
private fun MusicHubApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { YouTubeMusicRepository() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var popularTracks by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var suggestions by remember { mutableStateOf(emptyList<String>()) }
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
    var showFullPlayer by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    var seekPosition by remember { mutableStateOf(0f) }
    var isSeeking by remember { mutableStateOf(false) }
    var fallbackMediaItem by remember { mutableStateOf<MediaItem?>(null) }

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

    LaunchedEffect(query) {
        val searchQuery = query.trim()
        if (searchQuery.length < 2) {
            results = emptyList()
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(350)
        if (query.trim() != searchQuery) return@LaunchedEffect
        runCatching { repository.getSuggestions(searchQuery) }.onSuccess {
            if (query.trim() == searchQuery) suggestions = it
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
        while (true) {
            val player = controller
            if (player != null) {
                currentPosition = player.currentPosition.coerceAtLeast(0L)
                duration = player.duration.takeIf { it > 0L && it != androidx.media3.common.C.TIME_UNSET } ?: 0L
            }
            delay(500)
        }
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
                currentPosition = 0L
            }
        }
        mediaController?.addListener(listener)
        onDispose { mediaController?.removeListener(listener) }
    }

    fun performSearch() {
        val term = query.trim()
        if (term.length < 2 || isSearching) return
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

    fun startTrack(track: YouTubeTrack, queue: List<YouTubeTrack>, index: Int) {
        scope.launch {
            resolvingTrackId = track.id
            fallbackMediaItem = null
            status = "Получаем аудиопоток: ${track.title}"
            try {
                val audioStream = repository.resolveAudioStream(track.pageUrl, lowDataMode = true)
                val metadata = MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setArtworkUri(track.thumbnailUrl?.let(android.net.Uri::parse))
                    .build()
                val mediaItemBuilder = MediaItem.Builder()
                    .setUri(audioStream.url)
                    .setMediaMetadata(metadata)
                audioStream.manifestMimeType?.let(mediaItemBuilder::setMimeType)
                val mediaItem = mediaItemBuilder.build()
                fallbackMediaItem = audioStream.fallbackUrl?.let { fallbackUrl ->
                    MediaItem.Builder().setUri(fallbackUrl).setMediaMetadata(metadata).build()
                }
                val activeController = controller ?: error("Плеер ещё подключается. Повтори попытку.")
                activeController.setMediaItem(mediaItem)
                activeController.prepare()
                activeController.play()
                playbackQueue = queue
                queueIndex = index
                status = "Подключаем аудиопоток: ${track.title}"
            } catch (error: Throwable) {
                status = error.message ?: "Не удалось запустить воспроизведение."
            } finally {
                resolvingTrackId = null
            }
        }
    }

    fun playQueueOffset(offset: Int) {
        val nextIndex = queueIndex + offset
        val nextTrack = playbackQueue.getOrNull(nextIndex) ?: return
        startTrack(nextTrack, playbackQueue, nextIndex)
    }

    BackHandler(showFullPlayer) { showFullPlayer = false }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (currentTitle.isNotBlank()) {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showFullPlayer = true }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(model = currentArtwork, contentDescription = null, modifier = Modifier.size(46.dp))
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(currentTitle, maxLines = 1, fontWeight = FontWeight.SemiBold)
                            Text(currentArtist.ifBlank { "YouTube Music" }, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        IconButton(onClick = { playQueueOffset(-1) }, enabled = queueIndex > 0 && resolvingTrackId == null) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Предыдущий трек")
                        }
                        IconButton(onClick = { if (controller?.isPlaying == true) controller?.pause() else controller?.play() }) {
                            Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Пауза" else "Продолжить")
                        }
                        IconButton(onClick = { playQueueOffset(1) },
                            enabled = queueIndex >= 0 && queueIndex < playbackQueue.lastIndex && resolvingTrackId == null) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Следующий трек")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            Spacer(Modifier.size(24.dp))
            Text("MUSIC HUB", color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text("Музыка без границ", style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp, bottom = 18.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it; if (it.trim().length < 2) suggestions = emptyList() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                label = { Text("Трек, исполнитель или альбом") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { performSearch() })
            )

            if (suggestions.isNotEmpty() && query.trim().length >= 2) {
                Card(Modifier.fillMaxWidth().padding(top = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        suggestions.forEach { suggestion ->
                            Text(suggestion, modifier = Modifier.fillMaxWidth().clickable {
                                query = suggestion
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

            Text(status, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
            Text(if (query.trim().length >= 2) "Результаты поиска" else "Популярное сейчас",
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 10.dp))

            val displayedTracks = if (query.trim().length >= 2) results else popularTracks
            if (displayedTracks.isNotEmpty()) {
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
                        Modifier.fillMaxWidth().clickable(enabled = resolvingTrackId == null) {
                            startTrack(track, displayedTracks, index)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(9.dp)) {
                            Box(
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = track.thumbnailUrl,
                                    contentDescription = "Обложка ${track.title}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                                if (resolvingTrackId == track.id) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        CircularProgressIndicator(
                                            Modifier.padding(12.dp).size(28.dp),
                                            strokeWidth = 2.5.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                            Text(
                                track.title,
                                modifier = Modifier.padding(top = 9.dp),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                track.artist,
                                modifier = Modifier.padding(top = 3.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFullPlayer && currentTitle.isNotBlank()) {
        Dialog(onDismissRequest = { showFullPlayer = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showFullPlayer = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть плеер")
                        }
                        Spacer(Modifier.weight(1f))
                        Text("СЕЙЧАС ИГРАЕТ", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.size(48.dp))
                    }
                    Spacer(Modifier.weight(0.7f))
                    AsyncImage(model = currentArtwork, contentDescription = "Обложка композиции",
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(horizontal = 8.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    Spacer(Modifier.weight(0.7f))
                    Column(Modifier.fillMaxWidth()) {
                        Text(currentTitle, style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, maxLines = 2)
                        Text(currentArtist, style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Spacer(Modifier.height(20.dp))
                    Slider(value = if (duration > 0) (if (isSeeking) seekPosition.toLong() else currentPosition).coerceIn(0L, duration).toFloat() else 0f,
                        onValueChange = { seekPosition = it; isSeeking = true },
                        onValueChangeFinished = { controller?.seekTo(seekPosition.toLong()); isSeeking = false },
                        valueRange = 0f..(duration.coerceAtLeast(1L).toFloat()),
                        enabled = duration > 0)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatDuration(currentPosition / 1000), style = MaterialTheme.typography.labelSmall)
                        Text(formatDuration((duration - currentPosition).coerceAtLeast(0L) / 1000),
                            style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.height(22.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { playQueueOffset(-1) },
                            enabled = queueIndex > 0 && resolvingTrackId == null, modifier = Modifier.size(58.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Предыдущий трек",
                                modifier = Modifier.size(36.dp))
                        }
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary) {
                            IconButton(onClick = { if (controller?.isPlaying == true) controller?.pause() else controller?.play() },
                                modifier = Modifier.size(76.dp)) {
                                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Пауза" else "Продолжить",
                                    tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(42.dp))
                            }
                        }
                        IconButton(onClick = { playQueueOffset(1) },
                            enabled = queueIndex >= 0 && queueIndex < playbackQueue.lastIndex && resolvingTrackId == null,
                            modifier = Modifier.size(58.dp)) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Следующий трек",
                                modifier = Modifier.size(36.dp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text("Очередь · ${if (queueIndex >= 0) queueIndex + 1 else 0} / ${playbackQueue.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
    }
}

private fun formatDuration(seconds: Long): String {
    if (seconds < 0) return "—:—"
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
