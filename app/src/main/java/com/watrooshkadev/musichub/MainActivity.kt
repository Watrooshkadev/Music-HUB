package com.watrooshkadev.musichub

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.watrooshkadev.musichub.core.player.MusicPlaybackService
import com.watrooshkadev.musichub.integrations.youtube.YouTubeMusicRepository
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import com.watrooshkadev.musichub.ui.theme.MusicHubTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MusicHubTheme {
                MusicHubApp()
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun MusicHubApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { YouTubeMusicRepository() }

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var popularTracks by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var suggestions by remember { mutableStateOf(emptyList<String>()) }
    var isSearching by remember { mutableStateOf(false) }
    var resolvingTrackId by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Поиск и прослушивание доступны без входа в аккаунт.") }
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentTitle by remember { mutableStateOf("") }
    var currentArtist by remember { mutableStateOf("") }
    var playbackQueue by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var queueIndex by remember { mutableStateOf(-1) }

    val controllerFuture = remember(context) {
        val token = SessionToken(
            context,
            ComponentName(context, MusicPlaybackService::class.java)
        )
        MediaController.Builder(context, token).buildAsync()
    }

    DisposableEffect(controllerFuture) {
        val listener = Runnable {
            controller = runCatching { controllerFuture.get() }.getOrNull()
        }
        controllerFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            MediaController.releaseFuture(controllerFuture)
            controller = null
        }
    }

    LaunchedEffect(Unit) {
        runCatching {
            repository.getTrendingMusic()
        }.onSuccess { tracks ->
            popularTracks = tracks
            if (tracks.isNotEmpty() && query.isBlank()) {
                status = "Популярные треки"
            }
        }.onFailure { error ->
            if (query.isBlank()) status = error.message ?: "Не удалось загрузить популярные треки."
        }
    }

    LaunchedEffect(query) {
        val searchQuery = query.trim()
        if (searchQuery.length < 2) {
            results = emptyList()
            return@LaunchedEffect
        }

        delay(350)
        if (query.trim() != searchQuery) return@LaunchedEffect

        runCatching { repository.getSuggestions(searchQuery) }
            .onSuccess { values ->
                if (query.trim() == searchQuery) suggestions = values
            }

        isSearching = true
        status = "Ищем композиции…"
        try {
            val tracks = repository.searchSongs(searchQuery)
            if (query.trim() == searchQuery) {
                results = tracks
                status = if (tracks.isEmpty()) "Совпадений пока нет." else "Найдено композиций: " + tracks.size
            }
        } catch (error: Throwable) {
            if (query.trim() == searchQuery) {
                status = error.message ?: "Не удалось выполнить поиск."
            }
        } finally {
            isSearching = false
        }
    }

    DisposableEffect(controller) {
        val mediaController = controller
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentTitle = mediaItem?.mediaMetadata?.title?.toString().orEmpty()
                currentArtist = mediaItem?.mediaMetadata?.artist?.toString().orEmpty()
            }
        }
        mediaController?.addListener(listener)
        onDispose { mediaController?.removeListener(listener) }
    }

    fun startTrack(track: YouTubeTrack, queue: List<YouTubeTrack>, index: Int) {
        scope.launch {
            resolvingTrackId = track.id
            status = "Получаем аудиопоток: ${track.title}"
            try {
                val audioUrl = repository.resolveAudioUrl(track.pageUrl)
                val metadata = MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setArtworkUri(track.thumbnailUrl?.let(android.net.Uri::parse))
                    .build()
                val mediaItem = MediaItem.Builder()
                    .setUri(audioUrl)
                    .setMediaMetadata(metadata)
                    .build()

                val activeController = controller
                    ?: error("Плеер ещё подключается. Повтори попытку.")
                activeController.setMediaItem(mediaItem)
                activeController.prepare()
                activeController.play()
                playbackQueue = queue
                queueIndex = index
                status = "Воспроизводится: ${track.title}"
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (currentTitle.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            Text(currentTitle, maxLines = 1, fontWeight = FontWeight.SemiBold)
                            Text(
                                "YouTube Music",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { playQueueOffset(-1) },
                            enabled = queueIndex > 0 && resolvingTrackId == null
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Предыдущий трек")
                        }
                        IconButton(
                            onClick = {
                                if (controller?.isPlaying == true) controller?.pause()
                                else controller?.play()
                            }
                        ) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Пауза" else "Продолжить"
                            )
                        }
                        IconButton(
                            onClick = { playQueueOffset(1) },
                            enabled = queueIndex >= 0 && queueIndex < playbackQueue.lastIndex && resolvingTrackId == null
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Следующий трек")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.size(24.dp))
            Text(
                "MUSIC HUB",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Музыка без границ",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp, bottom = 18.dp)
            )

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.trim().length < 2) suggestions = emptyList()
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                label = { Text("Трек, исполнитель или альбом") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) }
            )

            if (suggestions.isNotEmpty() && query.trim().length >= 2) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        suggestions.forEach { suggestion ->
                            Text(
                                text = suggestion,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        query = suggestion
                                        suggestions = emptyList()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        isSearching = true
                        status = "Ищем музыку…"
                        try {
                            results = repository.searchSongs(query)
                            status = if (results.isEmpty()) {
                                "Ничего не найдено. Попробуй другой запрос."
                            } else {
                                "Найдено: ${results.size}"
                            }
                        } catch (error: Throwable) {
                            status = error.message ?: "Не удалось выполнить поиск."
                        } finally {
                            isSearching = false
                        }
                    }
                },
                enabled = query.trim().length >= 2 && !isSearching,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                if (isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Text("  Поиск…")
                } else {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                    Text("  Найти музыку")
                }
            }

            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Text(
                if (query.trim().length >= 2) "Результаты поиска" else "Популярное сейчас",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            val displayedTracks = if (query.trim().length >= 2) results else popularTracks

            if (displayedTracks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { startTrack(displayedTracks.first(), displayedTracks, 0) },
                        enabled = resolvingTrackId == null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Text("  Слушать всё")
                    }
                    Button(
                        onClick = {
                            val shuffled = displayedTracks.shuffled()
                            startTrack(shuffled.first(), shuffled, 0)
                        },
                        enabled = resolvingTrackId == null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null)
                        Text("  Перемешать")
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(displayedTracks, key = { _, track -> track.pageUrl }) { index, track ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = resolvingTrackId == null) {
                                startTrack(track, displayedTracks, index)
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp)
                            ) {
                                Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                Text(
                                    "${track.artist} · ${formatDuration(track.durationSeconds)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            if (resolvingTrackId == track.id) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Воспроизвести",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDuration(seconds: Long): String {
    if (seconds < 0) return "—:—"
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return "%d:%02d".format(minutes, remainingSeconds)
}
