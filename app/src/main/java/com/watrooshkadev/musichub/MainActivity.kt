package com.watrooshkadev.musichub

import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.core.graphics.get
import androidx.core.net.toUri
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import android.content.ComponentName
import android.content.Intent
import androidx.compose.material3.AlertDialog
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Delete
   import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.imageLoader
import com.watrooshkadev.musichub.core.player.MusicPlaybackService
import com.watrooshkadev.musichub.core.player.SleepTimer
import androidx.compose.runtime.saveable.rememberSaveable
import com.watrooshkadev.musichub.core.player.TrackWaveform
import com.watrooshkadev.musichub.core.player.analyzeLocal
import com.watrooshkadev.musichub.integrations.youtube.YouTubeMusicRepository
import com.watrooshkadev.musichub.integrations.youtube.ResolvedAudioStream
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import com.music.spotify.models.SpotifyAlbum
import com.music.spotify.models.SpotifyTrack
import com.music.spotify.models.SpotifyPlaylist
import com.watrooshkadev.musichub.ui.theme.MusicHubTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@androidx.compose.runtime.Composable
private fun appearanceInk() = if (LocalHubAppearance.current == HubAppearance.PEARL) Color(0xFF151515) else Color.White
@androidx.compose.runtime.Composable
private fun appearanceAccent() = MaterialTheme.colorScheme.primary
private fun offlineCoverFile(context: android.content.Context, id: String): java.io.File {
    val safeId = java.security.MessageDigest.getInstance("SHA-256").digest(id.toByteArray()).joinToString("") { "%02x".format(it.toInt() and 255) }
    return java.io.File(java.io.File(context.filesDir, "offline_cache").apply { mkdirs() }, "$safeId.cover")
}
private fun readOfflineTracks(context: android.content.Context): List<YouTubeTrack> = runCatching {
    val raw = context.getSharedPreferences("offline_library_v2", 0).getString("tracks", "[]") ?: "[]"
    val array = JSONArray(raw)
    buildList {
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val id = item.getString("id")
            
            val cover = offlineCoverFile(context, id)
            add(YouTubeTrack(id, item.optString("title"), item.optString("artist"), item.optLong("durationSeconds"),
                if (cover.isFile) android.net.Uri.fromFile(cover).toString() else null, item.getString("pageUrl")))
        }
    }
}.getOrDefault(emptyList())
private fun writeOfflineTracks(context: android.content.Context, tracks: List<YouTubeTrack>) {
    val array = JSONArray()
    tracks.forEach { track ->
        array.put(JSONObject().put("id", track.id).put("title", track.title).put("artist", track.artist)
            .put("durationSeconds", track.durationSeconds).put("pageUrl", track.pageUrl))
    }
    context.getSharedPreferences("offline_library_v2", 0).edit { putString("tracks", array.toString()) }
}
private fun localAudioPermission(): String =
    if (android.os.Build.VERSION.SDK_INT >= 33) android.Manifest.permission.READ_MEDIA_AUDIO
    else android.Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasLocalAudioPermission(context: android.content.Context): Boolean =
    ContextCompat.checkSelfPermission(context, localAudioPermission()) == android.content.pm.PackageManager.PERMISSION_GRANTED

private fun YouTubeTrack.isLocalAudio(): Boolean = id.startsWith("local:") && pageUrl.startsWith("content://")

private fun readLocalAudioTracks(context: android.content.Context): List<YouTubeTrack> {
    val volumes = if (android.os.Build.VERSION.SDK_INT >= 29) {
        android.provider.MediaStore.getExternalVolumeNames(context).map {
            android.provider.MediaStore.Audio.Media.getContentUri(it)
        }
    } else listOf(android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
    val columns = arrayOf("_id", "title", "artist", "duration", "_display_name")
    return buildList {
        for (collection in volumes) {
            context.contentResolver.query(collection, columns,
                "duration > 0 AND is_ringtone = 0 AND is_alarm = 0 AND is_notification = 0",
                null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val uri = android.content.ContentUris.withAppendedId(collection, cursor.getLong(0)).toString()
                    val title = cursor.getString(1)?.takeIf { it.isNotBlank() }
                        ?: cursor.getString(4)?.substringBeforeLast('.') ?: "Без названия"
                    val artist = cursor.getString(2)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Неизвестный исполнитель"
                    add(YouTubeTrack("local:$uri", title, artist, cursor.getLong(3) / 1000L, null, uri))
                }
            }
        }
    }.distinctBy { it.id }.sortedBy { it.title.lowercase(java.util.Locale.getDefault()) }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private fun offlineMediaItem(context: android.content.Context, track: YouTubeTrack): MediaItem? {
    if (track.isLocalAudio()) {
        if (!hasLocalAudioPermission(context)) return null
        return MediaItem.Builder().setMediaId(track.id).setUri(track.pageUrl.toUri())
            .setMediaMetadata(MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist).build())
            .build()
    }
    val item = MusicPlaybackService.savedMediaItem(track.id) ?: return null
    val cover = offlineCoverFile(context, track.id)
    return item.buildUpon().setMediaMetadata(MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist)
        .setArtworkUri(if (cover.isFile) android.net.Uri.fromFile(cover) else null).build()).build()
}
private data class PlaybackSnapshot(val queue: List<YouTubeTrack>, val queueIndex: Int, val positionMs: Long, val playWhenReady: Boolean)

internal fun decodeTracks(raw: String): List<YouTubeTrack> {
    val array = JSONArray(raw)
    return buildList {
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
}

internal fun encodeTracks(queue: List<YouTubeTrack>): String {
    val array = JSONArray()
    queue.forEach { track -> array.put(JSONObject().apply {
        put("id", track.id); put("title", track.title); put("artist", track.artist)
        put("durationSeconds", track.durationSeconds); put("thumbnailUrl", track.thumbnailUrl)
        put("pageUrl", track.pageUrl)
    }) }
    return array.toString()
}

private fun loadPlaybackSnapshot(prefs: SharedPreferences): PlaybackSnapshot? = runCatching {
    val raw = prefs.getString("queue", null) ?: return null
    val tracks = decodeTracks(raw)
    if (tracks.isEmpty()) return null
    PlaybackSnapshot(tracks, prefs.getInt("queue_index", 0).coerceIn(0, tracks.lastIndex),
        prefs.getLong("position_ms", 0L).coerceAtLeast(0L), prefs.getBoolean("play_when_ready", false))
}.getOrNull()

private fun savePlaybackSnapshot(prefs: SharedPreferences, queue: List<YouTubeTrack>,
    queueIndex: Int, positionMs: Long, playWhenReady: Boolean, saveTracks: Boolean = true) {
    if (queue.isEmpty() || queueIndex !in queue.indices) return
    prefs.edit {
        if (saveTracks) putString("queue", encodeTracks(queue))
        putInt("queue_index", queueIndex)
        putLong("position_ms", positionMs.coerceAtLeast(0L)).putBoolean("play_when_ready", playWhenReady)
    }
}
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContent {
            val prefs = remember { getSharedPreferences("music_hub_settings", 0) }
            var appearance by remember { mutableStateOf(HubAppearance.fromPreference(prefs.getString("appearance", null))) }
            val light = appearance == HubAppearance.PEARL
            var artworkColor by remember { mutableStateOf(Color(0xFF76B7B2)) }
            val dynamicAccent = artworkColor
            androidx.compose.runtime.SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = light
                    isAppearanceLightNavigationBars = light
                }
            }
            MusicHubTheme {
                val original = MaterialTheme.colorScheme
                val palette = when (appearance) {
                    HubAppearance.GLASS -> original
                    HubAppearance.FLOW -> flowPalette
                    HubAppearance.CHAMELEON -> androidx.compose.material3.darkColorScheme(primary = dynamicAccent, onPrimary = Color.Black, secondary = dynamicAccent, background = androidx.compose.ui.graphics.lerp(Color(0xFF09090D), dynamicAccent, 0.13f), surface = androidx.compose.ui.graphics.lerp(Color(0xFF141418), dynamicAccent, 0.18f), onSurface = Color.White, surfaceVariant = androidx.compose.ui.graphics.lerp(Color(0xFF222222), dynamicAccent, 0.22f), onSurfaceVariant = Color(0xFFDDDDDD))
                    HubAppearance.PEARL -> androidx.compose.material3.lightColorScheme(primary = Color(0xFFE50914), onPrimary = Color.White, background = Color(0xFFFAFAFA), surface = Color.White, onSurface = Color(0xFF151515), surfaceVariant = Color(0xFFF2EEEE), onSurfaceVariant = Color(0xFF555555), secondary = Color(0xFFE50914))
                    HubAppearance.OBSIDIAN -> androidx.compose.material3.darkColorScheme(primary = Color(0xFFE50914), onPrimary = Color.White, background = Color.Black, surface = Color(0xFF111111), onSurface = Color.White, surfaceVariant = Color(0xFF222222), onSurfaceVariant = Color(0xFFBBBBBB), secondary = Color(0xFFE50914))
                }
                androidx.compose.runtime.CompositionLocalProvider(LocalHubAppearance provides appearance) {
                    MaterialTheme(colorScheme = palette, typography = MaterialTheme.typography) {
                        Box(Modifier.fillMaxSize()) {
                            when (appearance) {
                                HubAppearance.GLASS -> AmbientMusicBackground()
                                HubAppearance.FLOW -> FlowBackdrop()
                                else -> Box(Modifier.fillMaxSize().background(palette.background))
                            }
                            MusicHubApp(appearance, onArtworkColor = { artworkColor = it }) { next ->
                                appearance = next
                                prefs.edit { putString("appearance", next.name) }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Keep Compose state in one receiver rather than capturing every MutableState
// in the large Scaffold content lambdas. DEX invoke-range has a limited
// argument count; independent state captures can produce invalid bytecode.
private class MusicHubUiState(context: android.content.Context) {
    val libraryDisplayPrefs: SharedPreferences = context.getSharedPreferences("music_hub_settings", 0)
    val playbackPrefs: SharedPreferences = context.getSharedPreferences("music_hub_playback", 0)
    val repository = YouTubeMusicRepository()
    val accountRepository = YouTubeMusicAccountRepository()
    val downloadingTracks = androidx.compose.runtime.mutableStateMapOf<String, Boolean>()
    val offlineProgress = androidx.compose.runtime.mutableStateMapOf<String, Float>()
    val videoUrlsByTrack = androidx.compose.runtime.mutableStateMapOf<String, String>()
    val resolvedStreamsByTrack = mutableMapOf<String, ResolvedAudioStream>()
    val spotifyCollectionIndexJobs = mutableMapOf<String, kotlinx.coroutines.Job>()
    val fallbackItemsByTrack = mutableMapOf<String, List<MediaItem>>()

    var crossfadeSeconds by mutableIntStateOf(libraryDisplayPrefs.getInt("crossfade_seconds", 0).coerceIn(0, 12))
    var query by mutableStateOf("")
    var results by mutableStateOf(emptyList<YouTubeTrack>())
    var popularTracks by mutableStateOf(emptyList<YouTubeTrack>())
    var musicCategories by mutableStateOf(emptyList<com.watrooshkadev.musichub.integrations.youtube.YouTubeMusicCategory>())
    var selectedMusicCategory by mutableStateOf<com.watrooshkadev.musichub.integrations.youtube.YouTubeMusicCategory?>(null)
    var categoryPlaylists by mutableStateOf(emptyList<com.watrooshkadev.musichub.integrations.youtube.YouTubeMusicCategoryPlaylist>())
    var categoryTracks by mutableStateOf(emptyList<YouTubeTrack>())
    var categoryFolderStack by mutableStateOf(emptyList<com.watrooshkadev.musichub.integrations.youtube.YouTubeMusicCategoryPlaylist>())
    var categoryTrackTitle by mutableStateOf("")
    var categoryLoading by mutableStateOf(false)
    var showAllMusicCategories by mutableStateOf(false)
    var suggestions by mutableStateOf(emptyList<String>())
    var suppressedSuggestionQuery by mutableStateOf<String?>(null)
    var selectedTab by mutableIntStateOf(0)
    var youtubeExpanded by mutableStateOf(libraryDisplayPrefs.getBoolean("library_youtube_expanded", true))
    var spotifyExpanded by mutableStateOf(libraryDisplayPrefs.getBoolean("library_spotify_expanded", true))
    var yandexExpanded by mutableStateOf(libraryDisplayPrefs.getBoolean("library_yandex_expanded", true))
    var yandexConnected by mutableStateOf(YandexConnectionManager.connected(context))
    var yandexLibrary by mutableStateOf(YandexConnectionManager.cached(context))
    var selectedYandexCollection by mutableStateOf<YandexCollection?>(null)
    var yandexLoading by mutableStateOf(false)
    var yandexError by mutableStateOf<String?>(null)
    var yandexProgress by mutableStateOf<String?>(null)
    var yandexShowLogin by mutableStateOf(false)
    var yandexCode by mutableStateOf<YandexDeviceCode?>(null)
    var yandexLoginError by mutableStateOf<String?>(null)
    var yandexLoginAttempt by mutableIntStateOf(0)
    var yandexRefreshJob by mutableStateOf<kotlinx.coroutines.Job?>(null)
    var yandexPlaybackJob by mutableStateOf<kotlinx.coroutines.Job?>(null)
    var localExpanded by mutableStateOf(libraryDisplayPrefs.getBoolean("library_local_expanded", true))
    var selectedLocalFiles by mutableStateOf(false)
    var localAudioGranted by mutableStateOf(hasLocalAudioPermission(context))
    var localAudioTracks by mutableStateOf(emptyList<YouTubeTrack>())
    var localAudioLoading by mutableStateOf(false)
    var localAudioError by mutableStateOf<String?>(null)
    var localRefresh by mutableIntStateOf(0)
    var offlineTracks by mutableStateOf(readOfflineTracks(context))
    var offlinePlaybackError by mutableStateOf<String?>(null)
    var favoritesDownloadRunning by mutableStateOf(false)
    var favoritesDownloadTotal by mutableIntStateOf(0)
    var favoritesDownloadProcessed by mutableIntStateOf(0)
    var favoritesDownloadCurrentId by mutableStateOf<String?>(null)
    var favoriteTracks by mutableStateOf(emptyList<YouTubeTrack>())
    var accountCookie by mutableStateOf("")
    var accountVisitorData by mutableStateOf("")
    var accountDataSyncId by mutableStateOf("")
    var accountDisplayName by mutableStateOf("")
    var accountPlaylists by mutableStateOf(emptyList<YouTubeMusicLibraryItem>())
    var accountAlbums by mutableStateOf(emptyList<YouTubeMusicLibraryItem>())
    var selectedSpotifyPlaylist by mutableStateOf<SpotifyPlaylist?>(null)
    var spotifyPlaylistTracks by mutableStateOf(emptyList<SpotifyTrack>())
    var spotifyPlaylistLoading by mutableStateOf(false)
    var selectedLibraryPlaylist by mutableStateOf<YouTubeMusicLibraryItem?>(null)
    var libraryPlaylistTracks by mutableStateOf(emptyList<YouTubeTrack>())
    var libraryPlaylistLoading by mutableStateOf(false)
    var showQueueDialog by mutableStateOf(false)
    var accountLoading by mutableStateOf(false)
    var accountError by mutableStateOf<String?>(null)
    var showGoogleLogin by mutableStateOf(false)
    var showSpotifyLogin by mutableStateOf(false)
    var spotifyAccountName by mutableStateOf("")
    var spotifyPlaylists by mutableStateOf(emptyList<SpotifyPlaylist>())
    var spotifyAlbums by mutableStateOf(emptyList<SpotifyAlbum>())
    var spotifySavedTracks by mutableStateOf(emptyList<SpotifyTrack>())
    var selectedSpotifyAlbum by mutableStateOf<SpotifyAlbum?>(null)
    var selectedSpotifySavedTracks by mutableStateOf(false)
    var activeSpotifyCollectionKey by mutableStateOf<String?>(null)
    var spotifyAlbumTracks by mutableStateOf(emptyList<SpotifyTrack>())
    var spotifyAlbumLoading by mutableStateOf(false)
    var spotifyLikedSongsCount by mutableIntStateOf(0)
    var spotifyLoading by mutableStateOf(false)
    var spotifyIndexingProgress by mutableStateOf<String?>(null)
    var spotifyError by mutableStateOf<String?>(null)
    var isSearching by mutableStateOf(false)
    var resolvingTrackId by mutableStateOf<String?>(null)
    var status by mutableStateOf("Загружаем музыку…")
    var updateInfo by mutableStateOf<AppUpdateInfo?>(null)
    var updateCheckStatus by mutableStateOf("Проверяем при запуске")
    var showUpdateDialog by mutableStateOf(false)
    var updateDownloading by mutableStateOf(false)
    var updateChecking by mutableStateOf(false)
    var updateError by mutableStateOf<String?>(null)
    var controller by mutableStateOf<MediaController?>(null)
    var isPlaying by mutableStateOf(false)
    var currentTitle by mutableStateOf("")
    var currentArtist by mutableStateOf("")
    var currentArtwork by mutableStateOf<String?>(null)
    var currentVideoUrl by mutableStateOf<String?>(null)
    var videoEnabled by mutableStateOf(true)
    var playbackQueue by mutableStateOf(emptyList<YouTubeTrack>())
    var queueIndex by mutableIntStateOf(-1)
    var restoredSnapshot by mutableStateOf(loadPlaybackSnapshot(playbackPrefs))
    var restorationHandled by mutableStateOf(false)
    var showFullPlayer by mutableStateOf(false)
    var currentPosition by mutableLongStateOf(0L)
    var duration by mutableLongStateOf(0L)
    var bufferedPosition by mutableLongStateOf(0L)
    var seekPosition by mutableFloatStateOf(0f)
    var isSeeking by mutableStateOf(false)
    var fallbackMediaItems by mutableStateOf(emptyList<MediaItem>())
    var fallbackTrackId by mutableStateOf("")
}

@androidx.compose.runtime.Composable
private fun MusicHubApp(appearance: HubAppearance, onArtworkColor: (Color) -> Unit, onAppearanceChange: (HubAppearance) -> Unit) {
    val context = LocalContext.current
    val state = remember(context) { MusicHubUiState(context) }
    state.MusicHubAppContent(appearance, onArtworkColor, onAppearanceChange)
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class, coil.annotation.ExperimentalCoilApi::class)
@androidx.compose.runtime.Composable
private fun MusicHubUiState.MusicHubAppContent(appearance: HubAppearance, onArtworkColor: (Color) -> Unit, onAppearanceChange: (HubAppearance) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var section by remember { mutableStateOf(LibrarySection.ALL) }
    val hubOpen = section == LibrarySection.ALL
    val historyOpen = section == LibrarySection.HISTORY
    val unified = selectedTab == 1 && section != LibrarySection.SOURCES
    var continuous by remember { mutableStateOf(libraryDisplayPrefs.getBoolean("continuous", false)) }
    var showFlowInfo by remember { mutableStateOf(false) }
    var activeFlow by remember { mutableStateOf<FlowOptions?>(null) }
    var trackRepeat by rememberSaveable { mutableStateOf(TrackRepeat.OFF) }
    fun queueOffset(offset: Int) = trackRepeat.offsetIndex(queueIndex, playbackQueue.size, offset, activeFlow != null)
    fun setTrackRepeat(mode: TrackRepeat) {
        trackRepeat = mode
        controller?.repeatMode = if (mode == TrackRepeat.ONE) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }
    var flowJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var refillJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var emptyFlowRounds by remember { mutableIntStateOf(0) }
    var skipWaiting by remember { mutableStateOf(false) }
    fun exitFlow() {
        refillJob?.cancel()
        refillJob = null
        skipWaiting = false
        flowJob?.cancel()
        flowJob = null
        showFlowInfo = false
        activeFlow = null
        if (activeSpotifyCollectionKey == "hub-flow") activeSpotifyCollectionKey = null
    }
    val requestId = remember { java.util.concurrent.atomic.AtomicLong() }
    val historyPrefs = remember(context) { context.getSharedPreferences("recent_tracks", 0) }
    var history by remember(historyPrefs) { mutableStateOf(loadPlaybackSnapshot(historyPrefs)?.queue.orEmpty()) }
    var lastHeard by remember { mutableStateOf<String?>(null) }

    val viewKey = if (appearance == HubAppearance.FLOW) "flow_library_list_view" else "library_list_view"
    var listView by remember(viewKey) {
        mutableStateOf(libraryDisplayPrefs.getBoolean(viewKey, libraryDisplayPrefs.getBoolean("library_list_view", false)))
    }
    val libraryListView = appearance.classic || listView
    val ink = appearanceInk()
    val accent = appearanceAccent()
    val panel = MaterialTheme.colorScheme.surface
    val classic = appearance.classic
    val flowTheme = appearance == HubAppearance.FLOW
    val actionGradient = remember(flowTheme) {
        if (flowTheme) flowGradient else Brush.horizontalGradient(listOf(Color(0xFFFF2D55), Color(0xFFFF5277)))
    }
    val selectedTint = if (flowTheme) FlowAqua.copy(alpha = 0.18f) else Color(0x3DFF2D55)
    val playingTint = if (flowTheme) FlowAqua.copy(alpha = 0.18f) else Color(0x35FF2D55)

    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    fun refreshYandex() {
        if (yandexRefreshJob?.isActive == true || !yandexConnected) return
        yandexRefreshJob = scope.launch {
            yandexLoading = true
            yandexError = null
            try {
                val library = YandexConnectionManager.refresh(context)
                yandexLibrary = library
                selectedYandexCollection = selectedYandexCollection?.let { old -> library.collections.firstOrNull { it.id == old.id } }
                yandexError = library.warnings.takeIf { it.isNotEmpty() }?.joinToString("\n")
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                yandexError = error.message ?: "Не удалось обновить Яндекс Музыку"
            } finally { yandexLoading = false }
        }
    }

    LaunchedEffect(yandexConnected) {
        // Older caches lack the content type. Keep them available while refreshing.
        if (yandexConnected && yandexLibrary?.collections?.any { group ->
                group.tracks.any { it.podcast == null }
            } != false) refreshYandex()
    }
    LaunchedEffect(yandexShowLogin, yandexLoginAttempt) {
        if (!yandexShowLogin) return@LaunchedEffect
        yandexCode = null
        yandexLoginError = null
        try {
            val code = YandexConnectionManager.requestCode(context)
            yandexCode = code
            YandexConnectionManager.authorize(context, code)
            yandexConnected = true
            yandexShowLogin = false
            refreshYandex()
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            yandexLoginError = error.message ?: "Ошибка авторизации"
        }
    }

    val localPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        localAudioGranted = granted
        localRefresh++
    }
    val localLibraryLifecycle = LocalLifecycleOwner.current
    DisposableEffect(localLibraryLifecycle, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                localAudioGranted = hasLocalAudioPermission(context)
                localRefresh++
            }
        }
        localLibraryLifecycle.lifecycle.addObserver(observer)
        onDispose { localLibraryLifecycle.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(selectedTab, localExpanded, selectedLocalFiles, localAudioGranted, localRefresh, hubOpen) {
        if (selectedTab != 1 || (!localExpanded && !selectedLocalFiles && !hubOpen)) return@LaunchedEffect
        if (!localAudioGranted) {
            localAudioTracks = emptyList()
            if (!libraryDisplayPrefs.getBoolean("local_audio_permission_requested", false)) {
                libraryDisplayPrefs.edit { putBoolean("local_audio_permission_requested", true) }
                localPermissionLauncher.launch(localAudioPermission())
            }
            return@LaunchedEffect
        }
        localAudioLoading = true
        localAudioError = null
        try {
            localAudioTracks = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { readLocalAudioTracks(context) }
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            localAudioError = error.message ?: "Не удалось прочитать аудиофайлы."
            localAudioTracks = emptyList()
        } finally { localAudioLoading = false }
    }

    val installedVersionCode = remember {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionCode
        }.getOrDefault(0)
    }
    val installedVersionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "—" }
            .getOrDefault("—")
    }

    LaunchedEffect(currentArtwork, appearance) {
        if (appearance != HubAppearance.CHAMELEON) return@LaunchedEffect
        val artwork = currentArtwork
        val extracted = if (artwork.isNullOrBlank()) null else runCatching {
            val request = coil.request.ImageRequest.Builder(context).data(artwork).size(64).allowHardware(false).build()
            val drawable = (context.imageLoader.execute(request) as? coil.request.SuccessResult)?.drawable
            val bitmap = (drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap ?: return@runCatching null
            val hsv = FloatArray(3)
            var best = -1f
            var hue = 180f
            for (y in 0 until bitmap.height step 3) for (x in 0 until bitmap.width step 3) {
                android.graphics.Color.colorToHSV(bitmap[x, y], hsv)
                val score = hsv[1] * hsv[2]
                if (score > best) { best = score; hue = hsv[0] }
            }
            Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.48f, 0.92f)))
        }.getOrNull()
        onArtworkColor(extracted ?: Color(0xFF76B7B2))
    }

    var videoUnavailable by remember(currentVideoUrl) { mutableStateOf(false) }

    val queueListState = rememberLazyListState()
    LaunchedEffect(showQueueDialog) {
        if (showQueueDialog && activeFlow == null && queueIndex in playbackQueue.indices) queueListState.scrollToItem(queueIndex)
    }

    BackHandler(enabled = selectedTab == 0 && (showAllMusicCategories || selectedMusicCategory != null)) {
        if (showAllMusicCategories) {
            showAllMusicCategories = false
        } else if (categoryFolderStack.isNotEmpty()) {
            val parentStack = categoryFolderStack.dropLast(1)
            categoryFolderStack = parentStack
            categoryTracks = emptyList()
            categoryTrackTitle = ""
            categoryLoading = true
            scope.launch {
                val parent = parentStack.lastOrNull()
                runCatching {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        if (parent == null) selectedMusicCategory?.let { repository.getCategoryPlaylists(it, null) }.orEmpty()
                        else repository.getCategoryPlaylists(parent.browseId, parent.params, null)
                    }
                }.onSuccess { categoryPlaylists = it }
                 .onFailure { Log.w("MusicHubCategories", "Failed to return to parent folder", it) }
                categoryLoading = false
            }
        } else {
            selectedMusicCategory = null
            categoryPlaylists = emptyList()
            categoryTracks = emptyList()
            categoryTrackTitle = ""
            showAllMusicCategories = true
        }
    }

    // Audio remains on the session player. This muted player renders the combined audio and video clip
    // only while the expanded player is open, keeping the mini-player artwork-only.
    val clipPlayer = remember(currentVideoUrl, showFullPlayer, videoEnabled, videoUnavailable) {
        if (showFullPlayer && videoEnabled && !videoUnavailable && !currentVideoUrl.isNullOrBlank()) {
            ExoPlayer.Builder(context).build().apply {
                volume = 0f
                setMediaItem(MediaItem.fromUri(currentVideoUrl!!))
                prepare()
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        videoUnavailable = true
                        status = "Клип недоступен — показываем обложку."
                    }
                })
            }
        } else null
    }
    DisposableEffect(clipPlayer) {
        onDispose { clipPlayer?.release() }
    }
    LaunchedEffect(clipPlayer, controller, isPlaying) {
        val clip = clipPlayer ?: return@LaunchedEffect
        val audio = controller ?: return@LaunchedEffect
        clip.seekTo(audio.currentPosition.coerceAtLeast(0L))
        if (audio.isPlaying) clip.play() else clip.pause()
        while (true) {
            val target = audio.currentPosition.coerceAtLeast(0L)
            if (kotlin.math.abs(clip.currentPosition - target) > 900L && clip.playbackState != Player.STATE_BUFFERING) clip.seekTo(target)
            if (audio.isPlaying && !clip.isPlaying) clip.play()
            else if (!audio.isPlaying && clip.isPlaying) clip.pause()
            delay(650.milliseconds)
        }
    }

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
        updateCheckStatus = "Проверяем обновления…"
        runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { fetchAppUpdateInfo() } }
            .onSuccess { info ->
                updateInfo = info
                if (info.versionCode > installedVersionCode) {
                    updateCheckStatus = "Доступна версия " + info.versionName
                    showUpdateDialog = true
                } else updateCheckStatus = "Установлена последняя версия"
            }
            .onFailure {
                updateCheckStatus = "Не удалось проверить обновления"
                Log.w("MusicHubUpdater", "Update check failed", it)
            }
    }
    LaunchedEffect(Unit) {
        runCatching {
            SpotifyConnectionManager.restore(context)
        }.onSuccess { connection ->
            if (connection != null) {
                spotifyAccountName = connection.accountName
                spotifyPlaylists = connection.playlists
                spotifyAlbums = connection.albums
                spotifySavedTracks = connection.savedTracks
                spotifyLikedSongsCount = connection.likedSongsCount
            }
        }.onFailure { error ->
            spotifyError = error.message ?: "Не удалось восстановить Spotify."
            Log.w("MusicHubSpotify", "Spotify session restore failed", error)
        }
    }
    LaunchedEffect(Unit) {
        runCatching { repository.getTrendingMusic(null) }
            .onSuccess { tracks ->
                popularTracks = tracks
                status = if (tracks.isEmpty()) "Популярные композиции пока недоступны." else "Популярные треки"
            }
            .onFailure { status = it.message ?: "Не удалось загрузить популярное." }
    }
    LaunchedEffect(Unit) {
        categoryLoading = true
        runCatching {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                repository.getMoodAndGenreCategories(null)
            }
        }.onSuccess { categories ->
            musicCategories = categories
            if (categories.isEmpty()) {
                Log.w("MusicHubCategories", "YouTube Music returned no mood/genre categories")
            }
        }.onFailure {
            Log.w("MusicHubCategories", "Failed to load mood/genre categories", it)
        }
        categoryLoading = false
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
            }.onSuccess { result ->
                val data = result.second
                accountDisplayName = result.first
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
        delay(350.milliseconds)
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

    fun preloadMetadata(track: YouTubeTrack, url: String?, metadata: MediaMetadata): MediaMetadata = metadata.buildUpon().setExtras(Bundle().apply {
        putLong("hub_preload_duration", track.durationSeconds)
        putString("hub_preload_url", url)
    }).build()

    fun buildPrimaryMediaItem(track: YouTubeTrack, stream: ResolvedAudioStream, metadata: MediaMetadata): MediaItem {
        val preloadUrl = stream.fallbackUrl ?: stream.url.takeIf { stream.manifestMimeType == null }
        val builder = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(stream.url)
            .setMediaMetadata(preloadMetadata(track, preloadUrl, metadata))
            .setTag(Triple(track.durationSeconds, preloadUrl, track.id))
        if (stream.manifestMimeType == null) {
            builder.setCustomCacheKey(track.id)
        } else {
            builder.setMimeType(stream.manifestMimeType)
        }
        return builder.build()
    }

    fun buildFallbackMediaItems(track: YouTubeTrack, stream: ResolvedAudioStream, metadata: MediaMetadata): List<MediaItem> {
        val fallbacks = mutableListOf<MediaItem>()
        val preloadTag = Triple(track.durationSeconds, stream.fallbackUrl, track.id)
        if (!stream.fallbackManifestUrl.isNullOrBlank() &&
            !stream.fallbackManifestMimeType.isNullOrBlank() &&
            stream.fallbackManifestUrl != stream.url
        ) {
            fallbacks += MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(stream.fallbackManifestUrl)
                .setMimeType(stream.fallbackManifestMimeType)
                .setMediaMetadata(preloadMetadata(track, stream.fallbackUrl, metadata))
                .setTag(preloadTag)
                .build()
        }
        if (!stream.fallbackUrl.isNullOrBlank() &&
            stream.fallbackUrl != stream.url &&
            stream.fallbackUrl != stream.fallbackManifestUrl
        ) {
            fallbacks += MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(stream.fallbackUrl)
                .setMediaMetadata(preloadMetadata(track, stream.fallbackUrl, metadata))
                .setCustomCacheKey(track.id)
                .setTag(preloadTag)
                .build()
        }
        return fallbacks
    }

    fun downloadTrack(track: YouTubeTrack, quiet: Boolean = false): kotlinx.coroutines.Job? {
        if (track.isLocalAudio() || downloadingTracks[track.id] == true || offlineTracks.any { it.id == track.id }) return null
        downloadingTracks[track.id] = true
        offlineProgress[track.id] = MusicPlaybackService.downloadProgress(track.id).coerceIn(0f, 0.99f)
        return scope.launch {
            try {
                val metadata = MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist)
                    .setArtworkUri(track.thumbnailUrl?.let(android.net.Uri::parse)).build()
                val activeItem = MusicPlaybackService.activeMediaItem(track.id)
                val candidates = mutableListOf<MediaItem>()
                if (activeItem != null) candidates.add(activeItem)
                if (activeItem == null) {
                    val stream = resolvedStreamsByTrack[track.id] ?: kotlinx.coroutines.withTimeout(45.seconds) {
                        repository.resolveAudioStream(track.pageUrl)
                    }.also { resolvedStreamsByTrack[track.id] = it }
                    candidates.add(buildPrimaryMediaItem(track, stream, metadata))
                    candidates.addAll(buildFallbackMediaItems(track, stream, metadata))
                } else {
                    resolvedStreamsByTrack[track.id]?.let { stream ->
                        candidates.add(buildPrimaryMediaItem(track, stream, metadata))
                        candidates.addAll(buildFallbackMediaItems(track, stream, metadata))
                    }
                }
                var savedSuccessfully = false
                var lastError: Exception? = null
                for (item in candidates.distinctBy { it.localConfiguration?.uri }) {
                    try {
                        savedSuccessfully = kotlinx.coroutines.withTimeout(180.seconds) {
                            kotlinx.coroutines.runInterruptible(kotlinx.coroutines.Dispatchers.IO) {
                                MusicPlaybackService.downloadAudio(item)
                            }
                        }
                        if (savedSuccessfully) break
                    } catch (error: Exception) {
                        if (error is kotlinx.coroutines.CancellationException) throw error
                        lastError = error
                        Log.w("MusicHubOffline", "Download source failed: ${error.javaClass.simpleName}")
                    }
                }
                if (!savedSuccessfully) throw lastError ?: IllegalStateException("Нет доступного источника аудио")
                val cover = offlineCoverFile(context, track.id)
                val saved = YouTubeTrack(track.id, track.title, track.artist, track.durationSeconds,
                    if (cover.isFile) android.net.Uri.fromFile(cover).toString() else track.thumbnailUrl, track.pageUrl)
                offlineTracks = listOf(saved) + offlineTracks.filterNot { it.id == track.id }
                writeOfflineTracks(context, offlineTracks)
                if (!quiet) Toast.makeText(context, "Трек загружен", Toast.LENGTH_SHORT).show()
                downloadingTracks.remove(track.id)
                scope.launch {
                    track.thumbnailUrl?.let { coverUrl ->
                        try {
                            kotlinx.coroutines.withTimeout(8.seconds) {
                                val request = coil.request.ImageRequest.Builder(context).data(coverUrl)
                                    .size(512).allowHardware(false).build()
                                val result = context.imageLoader.execute(request) as? coil.request.SuccessResult
                                val bitmap = (result?.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                                if (bitmap != null) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    offlineCoverFile(context, track.id).outputStream().use {
                                        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it)
                                    }
                                }
                            }
                        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                            Log.w("MusicHubOffline", "Cover download timed out")
                        } catch (error: Exception) {
                            if (error is kotlinx.coroutines.CancellationException) throw error
                            Log.w("MusicHubOffline", "Cover unavailable", error)
                        }
                    }
                        val cover = offlineCoverFile(context, track.id)
                    if (cover.isFile && offlineTracks.any { it.id == track.id }) {
                        offlineTracks = offlineTracks.map {
                            if (it.id == track.id) YouTubeTrack(it.id, it.title, it.artist, it.durationSeconds, android.net.Uri.fromFile(cover).toString(), it.pageUrl) else it
                        }
                    }
                }
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                if (!quiet) Toast.makeText(context, "Время загрузки истекло. Повторите попытку.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                Log.w("MusicHubOffline", "Audio download failed", error)
                if (!quiet) Toast.makeText(context, error.message ?: "Не удалось скачать трек", Toast.LENGTH_LONG).show()
            } finally {
                downloadingTracks.remove(track.id)
                offlineProgress.remove(track.id)
            }
        }
    }

    fun downloadAllFavorites() {
        if (favoritesDownloadRunning || controller == null) return
        val savedIds = offlineTracks.mapTo(mutableSetOf()) { it.id }
        val pending = favoriteTracks.distinctBy { it.id }.filterNot { it.isLocalAudio() || it.id in savedIds }
        if (pending.isEmpty()) return
        favoritesDownloadRunning = true
        favoritesDownloadTotal = pending.size
        favoritesDownloadProcessed = 0
        scope.launch {
            var succeeded = 0
            try {
                for (track in pending) {
                    favoritesDownloadCurrentId = track.id
                    // Reuse the individual download path, including DASH/HLS
                    // selection, metadata, progress and persistent offline storage.
                    // If the user already started this track, wait rather than duplicate it.
                    while (downloadingTracks[track.id] == true) delay(150.milliseconds)
                    if (offlineTracks.none { it.id == track.id }) {
                        downloadTrack(track, quiet = true)?.join()
                    }
                    if (offlineTracks.any { it.id == track.id }) succeeded++
                    favoritesDownloadProcessed++
                }
                val failed = pending.size - succeeded
                Toast.makeText(context,
                    if (failed == 0) "Избранное загружено: $succeeded"
                    else "Загружено: $succeeded из ${pending.size}. Не удалось: $failed",
                    Toast.LENGTH_LONG).show()
            } finally {
                favoritesDownloadCurrentId = null
                favoritesDownloadRunning = false
            }
        }
    }

    suspend fun resolvePlayback(track: YouTubeTrack): ResolvedAudioStream =
        resolveRecording(track, repository::searchSongs, repository::resolveAudioStream)

    suspend fun matchQueueEntry(entry: YouTubeTrack): YouTubeTrack {
        val spotify = entry.id.startsWith("hub:spotify:")
        val id = entry.id.substringAfter("hub:").substringAfter(':')
        val cached = if (spotify) SpotifyConnectionManager.getCachedYouTubeTrack(context, id)
            else YandexConnectionManager.match(context, id)
        if (cached != null) return cached
        val candidates = repository.searchSongs("${entry.title} ${entry.artist}".trim())
        val match = bestMatch(entry.title, entry.artist, entry.durationSeconds, candidates)
            ?: throw RecordingUnavailable(IllegalStateException("No matching recording"))
        if (spotify) SpotifyConnectionManager.saveYouTubeMatch(context, id, match)
        else YandexConnectionManager.saveMatch(context, id, match)
        return match
    }

    suspend fun upcoming(entry: YouTubeTrack): YouTubeTrack? {
        var candidate = entry
        while (candidate.pendingMatch()) {
            val match = try {
                matchQueueEntry(candidate)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { return null }
            val index = queueIndex + 1
            if (playbackQueue.getOrNull(index) != candidate) return null
            val updated = playbackQueue.toMutableList()
            if (updated.any { it.id == match.id }) updated.removeAt(index)
            else updated[index] = match
            playbackQueue = updated
            candidate = updated.getOrNull(index) ?: return null
        }
        return candidate
    }

    fun startTrack(track: YouTubeTrack, queue: List<YouTubeTrack>, index: Int, shouldPlay: Boolean = true, resumePositionMs: Long = 0L, spotifyCollectionKey: String? = null, skipsLeft: Int = 5): kotlinx.coroutines.Job {
        if (spotifyCollectionKey != "hub-flow") exitFlow()
        val request = requestId.incrementAndGet()
        val sleepStops = MusicPlaybackService.sleepStops
        if (spotifyCollectionKey?.startsWith("yandex:") != true) yandexPlaybackJob?.cancel()
        return scope.launch {
            activeSpotifyCollectionKey = spotifyCollectionKey
            resolvingTrackId = track.id
            fallbackMediaItems = emptyList()
            fallbackTrackId = ""
            status = "Получаем аудиопоток: ${track.title}"
            try {
                if (track.pendingMatch()) {
                    val match = matchQueueEntry(track)
                    if (request != requestId.get() || sleepStops != MusicPlaybackService.sleepStops) return@launch
                    val updated = queue.toMutableList().apply { set(index, match) }.distinctBy { it.id }
                    startTrack(match, updated, updated.indexOfFirst { it.id == match.id }, shouldPlay,
                        resumePositionMs, spotifyCollectionKey, skipsLeft)
                    return@launch
                }
                val localItem = offlineMediaItem(context, track)
                if (localItem != null) {
                    val activeController = controller ?: error("Плеер ещё подключается.")
                    currentVideoUrl = null
                    videoUrlsByTrack.remove(track.id)
                    fallbackItemsByTrack.remove(track.id)
                    playbackQueue = queue
                    queueIndex = index
                    activeController.setMediaItem(localItem, resumePositionMs.coerceAtLeast(0L))
                    activeController.prepare()
                    if (shouldPlay) activeController.play() else activeController.pause()
                    savePlaybackSnapshot(playbackPrefs, queue, index, resumePositionMs, shouldPlay)
                    status = if (track.isLocalAudio()) "Локальный файл" else "Воспроизведение из загрузок"
                    return@launch
                }
                if (track.isLocalAudio()) error("Нет доступа к локальному аудиофайлу")
                if (offlineTracks.any { it.id == track.id }) error("Данные сохранённого трека недоступны")
                val audioStream = resolvedStreamsByTrack[track.id]
                    ?: resolvePlayback(track).also { resolvedStreamsByTrack[track.id] = it }
                if (request != requestId.get() || sleepStops != MusicPlaybackService.sleepStops) return@launch
                currentVideoUrl = audioStream.videoUrl
                audioStream.videoUrl?.takeIf { it.isNotBlank() }?.let { videoUrlsByTrack[track.id] = it }
                if (audioStream.videoUrl.isNullOrBlank()) videoUrlsByTrack.remove(track.id)
                val metadata = MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setArtworkUri(track.thumbnailUrl?.let(android.net.Uri::parse))
                    .build()
                // Keep the adaptive manifest as the primary source. Progressive audio is
                // only used after DASH/HLS has failed; CacheWriter still preloads it separately.
                fallbackItemsByTrack[track.id] =
                    buildFallbackMediaItems(track, audioStream, metadata)
                val mediaItem = buildPrimaryMediaItem(track, audioStream, metadata)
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
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (request != requestId.get() || sleepStops != MusicPlaybackService.sleepStops) return@launch
                val following = queue.getOrNull(index + 1)
                if (shouldPlay && error is RecordingUnavailable && following != null && skipsLeft > 0) {
                    status = "Пропускаем недоступную запись: ${track.title}"
                    startTrack(following, queue, index + 1, spotifyCollectionKey = spotifyCollectionKey, skipsLeft = skipsLeft - 1)
                    return@launch
                }
                if (spotifyCollectionKey == "hub-flow") exitFlow()
                status = error.message ?: "Не удалось запустить воспроизведение."
                if (error is RecordingUnavailable || spotifyCollectionKey == "hub-flow") {
                    Toast.makeText(context, status, Toast.LENGTH_LONG).show()
                } else if (track.isLocalAudio() || offlineTracks.any { it.id == track.id }) {
                    Log.w("MusicHubOffline", "Saved track could not start: ${track.id}", error)
                    Toast.makeText(context, status, Toast.LENGTH_LONG).show()
                }
            } finally {
                if (request == requestId.get()) resolvingTrackId = null
            }
        }
    }

    suspend fun findSpotifyYouTubeTrack(track: SpotifyTrack): YouTubeTrack? {
        SpotifyConnectionManager.getCachedYouTubeTrack(context, track.id)?.let { return it }
        val artist = track.artists.joinToString(" ") { it.name }
        val match = try {
            bestMatch(track.name, artist, track.durationMs / 1000L,
                repository.searchSongs("${track.name} $artist".trim()))
        } catch (error: Throwable) {
            // A network/extractor failure is not a genuine "no match" result.
            // Do not cache it: the next attempt must be allowed to search again.
            Log.w("MusicHubSpotify", "YouTube match failed: ${track.name}", error)
            throw error
        }
        if (match != null) SpotifyConnectionManager.saveYouTubeMatch(context, track.id, match)
        return match
    }

    fun playSpotifyCollectionTrack(track: SpotifyTrack, collection: List<SpotifyTrack>, collectionKey: String) {
        if (resolvingTrackId != null) return
        val sleepStops = MusicPlaybackService.sleepStops
        val selectedIndex = collection.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        scope.launch {
            status = "Открываем композицию…"
            try {
                val sameCollection = activeSpotifyCollectionKey == collectionKey
                val cachedMatches = collection.mapNotNull { SpotifyConnectionManager.getCachedYouTubeTrack(context, it.id) }
                val cachedIds = cachedMatches.mapTo(mutableSetOf()) { it.id }
                val currentQueueIds = playbackQueue.mapTo(mutableSetOf()) { it.id }
                val selectedCached = SpotifyConnectionManager.getCachedYouTubeTrack(context, track.id)

                if (sameCollection && selectedCached != null && selectedCached.id in currentQueueIds &&
                    currentQueueIds.all { it in cachedIds }) {
                    val queuePosition = playbackQueue.indexOfFirst { it.id == selectedCached.id }
                    if (queuePosition >= 0) {
                        startTrack(selectedCached, playbackQueue, queuePosition, spotifyCollectionKey = collectionKey)
                        return@launch
                    }
                }

                val orderedTracks = collection.drop(selectedIndex) + collection.take(selectedIndex)
                if (cachedMatches.size == collection.size && selectedCached != null) {
                    val orderedMatches = orderedTracks
                        .mapNotNull { SpotifyConnectionManager.getCachedYouTubeTrack(context, it.id) }
                        .distinctBy { it.id }
                    val queuePosition = orderedMatches.indexOfFirst { it.id == selectedCached.id }
                    startTrack(selectedCached, orderedMatches, queuePosition.coerceAtLeast(0),
                        spotifyCollectionKey = collectionKey)
                    return@launch
                }

                val firstMatch = selectedCached ?: findSpotifyYouTubeTrack(track)
                    ?: throw IllegalStateException("Не удалось найти трек в YouTube Music.")
                if (sleepStops != MusicPlaybackService.sleepStops) return@launch
                activeSpotifyCollectionKey = collectionKey
                startTrack(firstMatch, listOf(firstMatch), 0, spotifyCollectionKey = collectionKey)

                // One indexing job per Spotify collection. Playback changes do not cancel it;
                // every successful match and resolved stream is kept in memory/disk cache.
                if (spotifyCollectionIndexJobs[collectionKey]?.isActive != true) {
                    val indexingJob = scope.launch {
                        try {
                            spotifyIndexingProgress = "Подготавливаем плейлист Spotify…"
                            var processed = 1
                            for (spotifyTrack in orderedTracks.drop(1)) {
                                val match = try {
                                    findSpotifyYouTubeTrack(spotifyTrack)
                                } catch (error: Throwable) {
                                    Log.w("MusicHubSpotify", "Background match failed: ${spotifyTrack.name}", error)
                                    null
                                }
                                if (match == null) {
                                    processed++
                                    spotifyIndexingProgress = "Подготовлено: $processed из ${collection.size}"
                                    continue
                                }

                                val cachedStream = resolvedStreamsByTrack[match.id]
                                val stream = if (cachedStream != null) cachedStream else {
                                    try {
                                        resolvePlayback(match).also {
                                            resolvedStreamsByTrack[match.id] = it
                                        }
                                    } catch (error: Throwable) {
                                        Log.w("MusicHubSpotify", "Background stream resolve failed: ${match.title}", error)
                                        processed++
                                        spotifyIndexingProgress = "Подготовлено: $processed из ${collection.size}"
                                        continue
                                    }
                                }

                                stream.videoUrl?.takeIf { it.isNotBlank() }?.let {
                                    videoUrlsByTrack[match.id] = it
                                }
                                val metadata = MediaMetadata.Builder()
                                    .setTitle(match.title)
                                    .setArtist(match.artist)
                                    .setArtworkUri(match.thumbnailUrl?.let(android.net.Uri::parse))
                                    .build()
                                fallbackItemsByTrack[match.id] = buildFallbackMediaItems(match, stream, metadata)

                                // Only attach items to the live player queue while this collection
                                // is active. The background indexing itself always continues.
                                if (activeSpotifyCollectionKey == collectionKey) {
                                    if (playbackQueue.none { it.id == match.id }) {
                                        playbackQueue = playbackQueue + match
                                        savePlaybackSnapshot(playbackPrefs, playbackQueue, queueIndex,
                                            controller?.currentPosition ?: currentPosition,
                                            controller?.playWhenReady ?: isPlaying)
                                    }
                                    val activeController = controller
                                    if (activeController != null) {
                                        val targetIndex = playbackQueue.indexOfFirst { it.id == match.id }
                                        val distanceFromCurrent = (targetIndex - queueIndex).coerceAtLeast(1)
                                        if (targetIndex >= 0 &&
                                            activeController.mediaItemCount <= activeController.currentMediaItemIndex + distanceFromCurrent
                                        ) {
                                            val item = buildPrimaryMediaItem(match, stream, metadata)
                                            if (activeSpotifyCollectionKey == collectionKey &&
                                                activeController.mediaItemCount <= activeController.currentMediaItemIndex + distanceFromCurrent
                                            ) activeController.addMediaItem(item)
                                        }
                                    }
                                    savePlaybackSnapshot(playbackPrefs, playbackQueue, queueIndex,
                                        controller?.currentPosition ?: currentPosition,
                                        controller?.playWhenReady ?: isPlaying)
                                }
                                processed++
                                spotifyIndexingProgress = "Подготовлено: $processed из ${collection.size}"
                            }
                        } finally {
                            if (spotifyCollectionIndexJobs[collectionKey] === kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]) {
                                spotifyCollectionIndexJobs.remove(collectionKey)
                            }
                            if (activeSpotifyCollectionKey == collectionKey) spotifyIndexingProgress = null
                        }
                    }
                    spotifyCollectionIndexJobs[collectionKey] = indexingJob
                }
            } catch (error: Throwable) {
                if (activeSpotifyCollectionKey == collectionKey) {
                    status = error.message ?: "Не удалось подготовить воспроизведение Spotify."
                }
            }
        }
    }

    suspend fun findYandexMatch(track: YandexTrack): YouTubeTrack? {
        YandexConnectionManager.match(context, track.id)?.let { return it }
        val match = bestMatch(track.title, track.artist, track.seconds,
            repository.searchSongs((track.title + " " + track.artist).trim()))
        if (match != null) YandexConnectionManager.saveMatch(context, track.id, match)
        return match
    }

    fun playYandexTrack(track: YandexTrack, collection: YandexCollection) {
        if (resolvingTrackId != null) return
        yandexPlaybackJob?.cancel()
        val sleepStops = MusicPlaybackService.sleepStops
        yandexPlaybackJob = scope.launch {
            val key = "yandex:${collection.id}"
            val selectedIndex = collection.tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            val ordered = (collection.tracks.drop(selectedIndex) + collection.tracks.take(selectedIndex)).distinctBy { it.id }
            try {
                yandexProgress = "Ищем трек на YouTube Music…"
                val first = findYandexMatch(track) ?: error("Не найдено соответствие на YouTube Music")
                if (sleepStops != MusicPlaybackService.sleepStops) return@launch
                val cached = ordered.drop(1).map { YandexConnectionManager.match(context, it.id) }
                if (cached.all { it != null }) {
                    val queue = (listOf(first) + cached.filterNotNull()).distinctBy { it.id }
                    startTrack(first, queue, 0, spotifyCollectionKey = key)
                    return@launch
                }
                // Wait for the actual startTrack job: checking resolvingTrackId alone
                // can run before that coroutine starts and abandon indexing prematurely.
                startTrack(first, listOf(first), 0, spotifyCollectionKey = key).join()
                if (activeSpotifyCollectionKey != key || playbackQueue.firstOrNull()?.id != first.id ||
                    controller?.currentMediaItem?.mediaId != first.id) return@launch
                var processed = 1
                for (other in ordered.drop(1)) {
                    if (activeSpotifyCollectionKey != key) break
                    val match = try { findYandexMatch(other) } catch (error: Exception) {
                        if (error is kotlinx.coroutines.CancellationException) throw error
                        null
                    }
                    if (match != null && activeSpotifyCollectionKey == key && playbackQueue.none { it.id == match.id }) {
                        playbackQueue = playbackQueue + match
                        val active = controller
                        if (active != null && active.mediaItemCount <= active.currentMediaItemIndex + 1 &&
                            playbackQueue.getOrNull(queueIndex + 1)?.id == match.id) {
                            // Resolve the upcoming stream separately so a slow stream request
                            // cannot block searching the remaining playlist tracks.
                            val expectedCurrentId = active.currentMediaItem?.mediaId
                            launch {
                            try {
                                val local = offlineMediaItem(context, match)
                                val item = local ?: run {
                                    val stream = resolvedStreamsByTrack[match.id] ?: resolvePlayback(match).also { resolvedStreamsByTrack[match.id] = it }
                                    val metadata = MediaMetadata.Builder().setTitle(match.title).setArtist(match.artist)
                                        .setArtworkUri(match.thumbnailUrl?.let(android.net.Uri::parse)).build()
                                    fallbackItemsByTrack[match.id] = buildFallbackMediaItems(match, stream, metadata)
                                    buildPrimaryMediaItem(match, stream, metadata)
                                }
                                if (activeSpotifyCollectionKey == key && active.currentMediaItem?.mediaId == expectedCurrentId &&
                                    active.mediaItemCount <= active.currentMediaItemIndex + 1 &&
                                    playbackQueue.getOrNull(queueIndex + 1)?.id == match.id) active.addMediaItem(item)
                            } catch (error: Exception) {
                                if (error is kotlinx.coroutines.CancellationException) throw error
                                Log.w("MusicHubYandex", "Upcoming track stream preparation failed", error)
                            }
                            }
                        }
                        savePlaybackSnapshot(playbackPrefs, playbackQueue, queueIndex, controller?.currentPosition ?: currentPosition,
                            controller?.playWhenReady ?: isPlaying)
                    }
                    processed++
                    yandexProgress = "Подготовлено: $processed из ${ordered.size}"
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                Toast.makeText(context, error.message ?: "Не удалось найти трек", Toast.LENGTH_LONG).show()
            } finally { yandexProgress = null }
        }
    }

    fun playSpotifyTrack(track: SpotifyTrack) {
        playSpotifyCollectionTrack(track, spotifySavedTracks.toList(), "saved_tracks")
    }

    fun playSpotifyPlaylistTrack(track: SpotifyTrack) {
        playSpotifyCollectionTrack(track, spotifyPlaylistTracks.toList(), "playlist:${selectedSpotifyPlaylist?.id.orEmpty()}")
    }

    fun playSpotifyAlbumTrack(track: SpotifyTrack) {
        playSpotifyCollectionTrack(track, spotifyAlbumTracks.toList(), "album:${selectedSpotifyAlbum?.id.orEmpty()}")
    }

    fun refreshUpcomingQueue() {
        val activeController = controller ?: return
        val currentIndex = activeController.currentMediaItemIndex
        if (currentIndex < 0) return
        if (activeController.mediaItemCount > currentIndex + 1) {
            activeController.removeMediaItems(currentIndex + 1, activeController.mediaItemCount)
        }
        val entry = playbackQueue.getOrNull(queueIndex + 1) ?: return
        scope.launch {
            val nextTrack = upcoming(entry) ?: return@launch
            val localNext = offlineMediaItem(context, nextTrack)
            if (localNext != null) {
                if (activeController.currentMediaItemIndex == currentIndex &&
                    playbackQueue.getOrNull(queueIndex + 1)?.id == nextTrack.id &&
                    activeController.mediaItemCount <= currentIndex + 1) activeController.addMediaItem(localNext)
                return@launch
            }
            if (nextTrack.isLocalAudio() || offlineTracks.any { it.id == nextTrack.id }) return@launch
            runCatching { resolvePlayback(nextTrack) }
                .onSuccess { stream ->
                    stream.videoUrl?.takeIf { it.isNotBlank() }?.let { videoUrlsByTrack[nextTrack.id] = it }
                    if (playbackQueue.getOrNull(queueIndex + 1)?.id != nextTrack.id) return@onSuccess
                    val metadata = MediaMetadata.Builder()
                        .setTitle(nextTrack.title)
                        .setArtist(nextTrack.artist)
                        .setArtworkUri(nextTrack.thumbnailUrl?.let(android.net.Uri::parse))
                        .build()
                    fallbackItemsByTrack[nextTrack.id] =
                        buildFallbackMediaItems(nextTrack, stream, metadata)
                    val nextItem = buildPrimaryMediaItem(nextTrack, stream, metadata)
                    if (activeController.currentMediaItemIndex == currentIndex &&
                        activeController.mediaItemCount <= currentIndex + 1
                    ) activeController.addMediaItem(nextItem)
                }
        }
    }

    suspend fun flowCandidates(options: FlowOptions, current: String?): List<YouTubeTrack> {
        val local = if (localAudioGranted) localAudioTracks else emptyList()
        val downloads = offlineTracks
        val favorites = favoriteTracks
        val spotify = spotifySavedTracks
        val yandex = yandexLibrary
        val (library, signatures) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val songs = hubSongs(local, downloads, favorites, spotify, yandex)
            val playable = songs.mapNotNull { song ->
                song.direct ?: song.spotify?.let { SpotifyConnectionManager.getCachedYouTubeTrack(context, it.id) }
                    ?: song.yandex?.let { YandexConnectionManager.match(context, it.id) }
            }
            playable to songs.mapNotNullTo(mutableSetOf()) { it.signature()?.replace('ё', 'е') }
        }
        return buildFlow(context, options, library, history, popularTracks, current,
            repository::searchSongs, repository::relatedSongs, signatures)
    }

    fun launchFlow(options: FlowOptions, uninterrupted: Boolean = false) {
        if (flowJob != null || resolvingTrackId != null || controller == null) {
            Toast.makeText(context, "Плеер ещё загружается. Попробуйте через секунду.", Toast.LENGTH_SHORT).show()
            return
        }
        refillJob?.cancel()
        refillJob = null
        skipWaiting = false
        val sleepStops = MusicPlaybackService.sleepStops
        val wasActive = activeFlow != null
        flowJob = scope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            try {
                val mix = flowCandidates(options, controller?.currentMediaItem?.mediaId).withoutRecent(history.take(FLOW_GAP))
                if (sleepStops != MusicPlaybackService.sleepStops) return@launch
                val player = controller
                if (player == null || resolvingTrackId != null) {
                    Toast.makeText(context, "Плеер переключает трек. Повторите применение.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                // The song may have changed during the search.
                val current = playbackQueue.getOrNull(queueIndex)?.takeIf { it.id == player.currentMediaItem?.mediaId }
                val update = planFlowUpdate(options, mix, current,
                    uninterrupted && player.playbackState != Player.STATE_ENDED)
                if (update == null) {
                    status = "Нет подходящих треков. Попробуйте другой режим или измените настройки."
                    Toast.makeText(context, status, Toast.LENGTH_LONG).show()
                    return@launch
                }
                showQueueDialog = false
                showFlowInfo = false
                context.saveFlow(options)
                activeFlow = options
                emptyFlowRounds = 0
                if (update.keepCurrent) {
                    playbackQueue = update.tracks
                    queueIndex = 0
                    refreshUpcomingQueue()
                    savePlaybackSnapshot(playbackPrefs, playbackQueue, queueIndex, player.currentPosition, player.playWhenReady)
                    Toast.makeText(context, "Настройки применены со следующего трека", Toast.LENGTH_SHORT).show()
                } else {
                    startTrack(update.tracks.first(), update.tracks, 0,
                        shouldPlay = !uninterrupted || player.playWhenReady, spotifyCollectionKey = "hub-flow").join()
                    if (wasActive && activeFlow == options && player.currentMediaItem?.mediaId != current?.id) {
                        Toast.makeText(context, "Волна обновлена · ${options.label}", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MusicHubFlow", "Could not apply Flow settings", e)
                Toast.makeText(context, "Не удалось обновить волну. Попробуйте ещё раз.", Toast.LENGTH_LONG).show()
            } finally {
                if (flowJob == coroutineContext[kotlinx.coroutines.Job]) flowJob = null
            }
        }
        flowJob?.start()
    }

    fun refillFlow(options: FlowOptions) {
        if (refillJob != null || flowJob != null || resolvingTrackId != null) return
        val player = controller ?: return
        val sleepStops = MusicPlaybackService.sleepStops
        refillJob = scope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            try {
                val mix = flowCandidates(options, player.currentMediaItem?.mediaId)
                if (sleepStops != MusicPlaybackService.sleepStops) {
                    skipWaiting = false
                    return@launch
                }
                if (activeFlow != options || player !== controller || resolvingTrackId != null) return@launch
                val current = playbackQueue.getOrNull(queueIndex) ?: return@launch
                if (current.id != player.currentMediaItem?.mediaId) return@launch
                // Keep Media3's timeline bounded too, including when crossfade is disabled.
                val expired = player.currentMediaItemIndex - 10
                if (expired > 0) player.removeMediaItems(0, expired)
                val hadNext = queueIndex < playbackQueue.lastIndex
                val window = extendFlow(playbackQueue, queueIndex, mix, history)
                playbackQueue = window.tracks
                queueIndex = window.index
                val next = playbackQueue.getOrNull(queueIndex + 1)
                val ended = player.playbackState == Player.STATE_ENDED
                if (next != null) {
                    emptyFlowRounds = 0
                    if (skipWaiting || (ended && player.playWhenReady)) {
                        skipWaiting = false
                        val allowed = playbackQueue.filter(options::accepts)
                        val target = allowed.firstOrNull { it.id == next.id } ?: return@launch
                        startTrack(target, allowed, allowed.indexOf(target), spotifyCollectionKey = "hub-flow")
                    } else if (!hadNext) refreshUpcomingQueue()
                } else if (!options.accepts(current)) {
                    player.pause()
                    exitFlow()
                    Toast.makeText(context, "Подходящих записей больше нет", Toast.LENGTH_SHORT).show()
                } else if (ended && player.playWhenReady) {
                    // Retry with fresh queries without looping a depleted queue.
                    skipWaiting = false
                    emptyFlowRounds++
                    if (emptyFlowRounds >= 3 || !options.usesSearch ||
                        (options.seed == null && options.mode == FlowMode.PERSONAL && options.percent == 0)) {
                        player.pause()
                        status = "Нет новых треков. Измени настройки HUB Flow или попробуй позже."
                        Toast.makeText(context, status, Toast.LENGTH_LONG).show()
                    } else {
                        status = "Ищем новые треки по настройкам волны…"
                        delay(8000.milliseconds)
                    }
                } else if (skipWaiting) {
                    skipWaiting = false
                    Toast.makeText(context, "Других треков пока нет. Продолжаем подбор.", Toast.LENGTH_SHORT).show()
                }
                // A tiny library or a temporarily empty search must not spin.
                if (playbackQueue.lastIndex - queueIndex < 2) {
                    val anchor = player.currentMediaItem?.mediaId
                    repeat(20) {
                        if (player.currentMediaItem?.mediaId != anchor || skipWaiting ||
                            player.playbackState == Player.STATE_ENDED) return@launch
                        delay(500.milliseconds)
                    }
                }
            } finally {
                if (refillJob == coroutineContext[kotlinx.coroutines.Job]) refillJob = null
            }
        }
        refillJob?.start()
    }

    fun applyFlowFeedback(options: FlowOptions) {
        val current = playbackQueue.getOrNull(queueIndex)
        if (activeFlow == null || current == null) {
            context.saveFlow(options)
            launchFlow(options)
            return
        }
        if (flowJob != null || resolvingTrackId != null) return
        val previousSeed = activeFlow?.seed
        context.saveFlow(options)
        refillJob?.cancel()
        refillJob = null
        activeFlow = options
        skipWaiting = false
        // A dislike can advance immediately using an eligible song already in the buffer.
        val next = playbackQueue.drop(queueIndex + 1).firstOrNull(options::accepts)
        if (!options.accepts(current) && next != null && options.seed == previousSeed) {
            startTrack(next, listOf(next), 0, spotifyCollectionKey = "hub-flow")
            return
        }
        // Keep the current song playing while new preferences replace upcoming choices.
        playbackQueue = listOf(current)
        queueIndex = 0
        refreshUpcomingQueue()
        skipWaiting = !options.accepts(current)
        if (skipWaiting) controller?.pause()
        refillFlow(options)
    }

    fun seedFlow(seed: FlowSeed) {
        val settings = context.flowPreferences()
        launchFlow(settings.copy(mode = FlowMode.PERSONAL, seed = seed))
    }

    fun seedCurrent(byTrack: Boolean) {
        val track = playbackQueue.getOrNull(queueIndex) ?: return
        val source = if (byTrack) FlowSeed(track.title, tracks = listOf(track))
            else FlowSeed(track.artist, artist = track.artist)
        showFlowInfo = false
        if (activeFlow != null) launchFlow(context.flowPreferences().copy(mode = FlowMode.PERSONAL, seed = source), uninterrupted = true)
        else seedFlow(source)
    }

    LaunchedEffect(controller) {
        var lastSavedQueue: List<YouTubeTrack>? = null
        var lastSnapshotSaveAt = 0L
        while (true) {
            val activePlayer = controller
            if (activePlayer != null) {
                currentPosition = activePlayer.currentPosition.coerceAtLeast(0L)
                duration = activePlayer.duration.takeIf { it > 0L } ?: 0L
                bufferedPosition = activePlayer.bufferedPosition.coerceAtLeast(0L)
                isPlaying = activePlayer.isPlaying
                if (isPlaying) {
                    val id = activePlayer.currentMediaItem?.mediaId
                    if (id != lastHeard) {
                        playbackQueue.firstOrNull { it.id == id }?.let { heard ->
                            lastHeard = heard.id
                            history = recentTracks(history, heard)
                            savePlaybackSnapshot(historyPrefs, history, 0, 0L, false)
                        }
                    }
                }
                if (activeFlow != null && activePlayer.playWhenReady && queueIndex in playbackQueue.indices &&
                    playbackQueue.lastIndex - queueIndex < 2 && activePlayer.currentMediaItem?.mediaId == playbackQueue[queueIndex].id) {
                    activeFlow?.let { refillFlow(it) }
                }
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - lastSnapshotSaveAt >= 3_000L &&
                    restorationHandled && playbackQueue.isNotEmpty() && queueIndex in playbackQueue.indices &&
                    activePlayer.currentMediaItem?.mediaId == playbackQueue[queueIndex].id
                ) {
                    savePlaybackSnapshot(playbackPrefs, playbackQueue, queueIndex, activePlayer.currentPosition,
                        activePlayer.playWhenReady, saveTracks = lastSavedQueue !== playbackQueue)
                    lastSavedQueue = playbackQueue
                    lastSnapshotSaveAt = now
                }
            }
            for (id in downloadingTracks.keys) {
                offlineProgress[id] = MusicPlaybackService.downloadProgress(id).coerceIn(0f, 0.99f)
            }
            // Update the seek bar frequently; persistence remains throttled to every 3 seconds.
            delay(100.milliseconds)
        }
    }


    DisposableEffect(controller) {
        val mediaController = controller
        if (mediaController?.repeatMode == Player.REPEAT_MODE_ONE) trackRepeat = TrackRepeat.ONE
        else if (trackRepeat == TrackRepeat.ONE) mediaController?.repeatMode = Player.REPEAT_MODE_ONE
        val listener = object : Player.Listener {
            override fun onRepeatModeChanged(repeatMode: Int) {
                if (repeatMode == Player.REPEAT_MODE_ONE) trackRepeat = TrackRepeat.ONE
                else if (trackRepeat == TrackRepeat.ONE) trackRepeat = TrackRepeat.OFF
            }
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> status = "Буферизация аудио…"
                    Player.STATE_READY -> if (mediaController?.playWhenReady == true) {
                        status = "Воспроизводится: $currentTitle"
                    }
                    Player.STATE_ENDED -> {
                        status = "Композиция завершена."
                        val ended = playbackQueue.getOrNull(queueIndex)
                        if (ended != null && mediaController?.currentMediaItem?.mediaId == ended.id &&
                            mediaController.playWhenReady && resolvingTrackId == null) {
                            val next = queueOffset(1)
                            if (next != null) {
                                startTrack(playbackQueue[next], playbackQueue, next, spotifyCollectionKey = activeSpotifyCollectionKey)
                            } else if (activeFlow != null) {
                                activeFlow?.let { refillFlow(it) }
                            } else if (continuous) {
                                val mix = continuation(ended.id, playbackQueue + favoriteTracks + offlineTracks + history)
                                if (mix.isNotEmpty()) startTrack(mix.first(), mix, 0)
                                else startTrack(ended, listOf(ended), 0)
                            }
                        }
                    }
                    Player.STATE_IDLE -> if (resolvingTrackId == null) status = "Плеер ожидает композицию."
                }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Log.e("MusicHubPlayer", "Playback failed: code=${error.errorCodeName}, message=${error.message}", error)
                val failedId = mediaController?.currentMediaItem?.mediaId
                if (failedId != null && (failedId.startsWith("local:") || offlineTracks.any { it.id == failedId })) {
                    status = "Не удалось воспроизвести сохранённый трек: ${error.errorCodeName}"
                    Log.e("MusicHubOffline", "Offline playback failed: track=$failedId code=${error.errorCodeName}", error)
                    val causes = generateSequence<Throwable>(error) { it.cause }.take(8).toList()
                    val savedConfig = MusicPlaybackService.savedMediaItem(failedId)?.localConfiguration
                    offlinePlaybackError = buildString {
                        append(error.errorCodeName)
                        append("\nИсточник: ")
                        append(savedConfig?.mimeType ?: if (failedId.startsWith("local:")) "Локальный файл" else "Direct Audio")
                        append("\nАудиодорожки: ")
                        append(savedConfig?.streamKeys?.joinToString { "${it.periodIndex}/${it.groupIndex}/${it.streamIndex}" } ?: "—")
                        causes.forEach { cause ->
                            append("\n\n")
                            append(cause.javaClass.simpleName)
                            cause.message?.let { append(": "); append(it) }
                        }
                        append("\n\nМесто ошибки:\n")
                        append(causes.last().stackTrace.take(16).joinToString("\n") { it.toString() })
                    }
                    return
                }
                val fallback = fallbackMediaItems.firstOrNull()
                if (fallback != null && mediaController != null) {
                    fallbackMediaItems = fallbackMediaItems.drop(1)
                    val resumePosition = mediaController.currentPosition.coerceAtLeast(0L)
                    Log.w("MusicHubPlayer", "Playback source failed; trying next fallback at ${resumePosition}ms")
                    status = "Переключаем источник аудио…"
                    // Preserve playWhenReady, including a pause from the sleep timer.
                    mediaController.setMediaItem(fallback, resumePosition)
                    mediaController.prepare()
                } else {
                    status = "Ошибка воспроизведения (${error.errorCodeName}): ${error.message ?: "нет ответа сервера"}"
                }
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentTitle = mediaItem?.mediaMetadata?.title?.toString().orEmpty()
                currentArtist = mediaItem?.mediaMetadata?.artist?.toString().orEmpty()
                currentArtwork = mediaItem?.mediaMetadata?.artworkUri?.toString()
                val videoId = mediaItem?.mediaId.orEmpty()
                if (videoId != fallbackTrackId) {
                    fallbackTrackId = videoId
                    fallbackMediaItems = fallbackItemsByTrack.remove(videoId).orEmpty()
                }
                currentVideoUrl = videoUrlsByTrack[videoId]
                if (videoId.isNotBlank()) {
                    val transitionedIndex = playbackQueue.indexOfFirst { it.id == videoId }
                    if (transitionedIndex >= 0) queueIndex = transitionedIndex
                    val nextIndex = if (transitionedIndex >= 0) transitionedIndex + 1 else -1
                    val entry = playbackQueue.getOrNull(nextIndex)
                    if (entry != null && mediaController != null &&
                        mediaController.mediaItemCount <= mediaController.currentMediaItemIndex + 1
                    ) {
                        scope.launch {
                            val nextTrack = upcoming(entry) ?: return@launch
                            val localNext = offlineMediaItem(context, nextTrack)
                            if (localNext != null) {
                                if (mediaController.mediaItemCount <= mediaController.currentMediaItemIndex + 1 &&
                                    playbackQueue.getOrNull(queueIndex + 1)?.id == nextTrack.id) mediaController.addMediaItem(localNext)
                                return@launch
                            }
                            if (nextTrack.isLocalAudio() || offlineTracks.any { it.id == nextTrack.id }) return@launch
                            runCatching { resolvePlayback(nextTrack) }
                                .onSuccess { nextStream ->
                                    if (mediaController.currentMediaItem?.mediaId != videoId ||
                                        playbackQueue.getOrNull(queueIndex + 1)?.id != nextTrack.id) return@onSuccess
                                    nextStream.videoUrl?.takeIf { it.isNotBlank() }?.let { videoUrlsByTrack[nextTrack.id] = it }
                                    val nextMetadata = MediaMetadata.Builder()
                                        .setTitle(nextTrack.title)
                                        .setArtist(nextTrack.artist)
                                        .setArtworkUri(nextTrack.thumbnailUrl?.let(android.net.Uri::parse))
                                        .build()
                                    fallbackItemsByTrack[nextTrack.id] =
                                        buildFallbackMediaItems(nextTrack, nextStream, nextMetadata)
                                    val nextItem = buildPrimaryMediaItem(nextTrack, nextStream, nextMetadata)
                                    if (mediaController.mediaItemCount <= mediaController.currentMediaItemIndex + 1) {
                                        mediaController.addMediaItem(nextItem)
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
            duration = activeController.duration.takeIf { it > 0L } ?: 0L
            bufferedPosition = activeController.bufferedPosition.coerceAtLeast(0L)
            val activeId = currentItem.mediaId
            val savedIndex = snapshot?.queue?.indexOfFirst { it.id == activeId } ?: -1
            if (snapshot != null) {
                if (savedIndex >= 0) {
                    playbackQueue = snapshot.queue
                    queueIndex = savedIndex
                } else if (activeId.isNotBlank()) {
                    val activeTrack = YouTubeTrack(activeId, currentTitle, currentArtist, duration / 1000L,
                        currentArtwork, if (activeId.startsWith("local:")) activeId.removePrefix("local:") else "https://www.youtube.com/watch?v=$activeId")
                    val insertAt = snapshot.queueIndex.coerceIn(0, snapshot.queue.size)
                    playbackQueue = snapshot.queue.toMutableList().apply { add(insertAt, activeTrack) }
                    queueIndex = insertAt
                } else {
                    playbackQueue = snapshot.queue
                    queueIndex = snapshot.queueIndex
                }
            } else if (activeId.isNotBlank()) {
                playbackQueue = listOf(YouTubeTrack(activeId, currentTitle, currentArtist, duration / 1000L, currentArtwork,
                    if (activeId.startsWith("local:")) activeId.removePrefix("local:") else "https://www.youtube.com/watch?v=$activeId"))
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
                queueIndex in playbackQueue.indices
            ) {
                savePlaybackSnapshot(playbackPrefs, playbackQueue, queueIndex, controller?.currentPosition ?: currentPosition,
                    controller?.playWhenReady ?: isPlaying)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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

    fun playQueueOffset(offset: Int) {
        if (offset > 0 && activeFlow != null) {
            val skipped = playbackQueue.getOrNull(queueIndex)
            if (skipped != null && currentPosition < 30000L) {
                val prefs = context.getSharedPreferences("flow_skips", 0)
                prefs.edit { putInt(skipped.id, (prefs.getInt(skipped.id, 0) + 1).coerceAtMost(10)) }
            }
            if (queueIndex + offset > playbackQueue.lastIndex) {
                skipWaiting = true
                activeFlow?.let { refillFlow(it) }
                return
            }
        }
        val nextIndex = queueOffset(offset) ?: return
        val nextTrack = playbackQueue[nextIndex]
        val activeController = controller
        if (offset == 1 && activeController != null &&
            activeController.currentMediaItemIndex + 1 < activeController.mediaItemCount &&
            activeController.getMediaItemAt(activeController.currentMediaItemIndex + 1).mediaId == nextTrack.id
        ) {
            activeController.seekToNextMediaItem()
        } else {
            startTrack(nextTrack, playbackQueue, nextIndex, spotifyCollectionKey = activeSpotifyCollectionKey?.takeIf { it.startsWith("yandex:") || it == "hub-flow" })
        }
    }

    fun closeCurrentPlayback() {
        MusicPlaybackService.setSleepTimer(SleepTimer.Off)
        setTrackRepeat(TrackRepeat.OFF)
        exitFlow()
        yandexPlaybackJob?.cancel()
        activeSpotifyCollectionKey = null
        val activeTrackId = controller?.currentMediaItem?.mediaId
            ?.takeIf { it.isNotBlank() }
            ?: playbackQueue.getOrNull(queueIndex)?.id

        controller?.pause()
        controller?.clearMediaItems()
        if (!activeTrackId.isNullOrBlank()) {
            context.startService(
                Intent(context, MusicPlaybackService::class.java)
                    .setAction("com.watrooshkadev.musichub.CLEAR_TRACK_CACHE")
                    .putExtra("track_id", activeTrackId)
            )
            videoUrlsByTrack.remove(activeTrackId)
            fallbackItemsByTrack.remove(activeTrackId)
        }

        requestId.incrementAndGet()
        playbackPrefs.edit { clear() }
        restoredSnapshot = null
        restorationHandled = true
        playbackQueue = emptyList()
        queueIndex = -1
        currentTitle = ""
        currentArtist = ""
        currentArtwork = null
        currentVideoUrl = null
        currentPosition = 0L
        duration = 0L
        bufferedPosition = 0L
        fallbackMediaItems = emptyList()
        fallbackTrackId = ""
        showFullPlayer = false
        showQueueDialog = false
        isPlaying = false
        resolvingTrackId = null
        status = "Воспроизведение остановлено."
    }

    // Horizontal offset of the mini player while it is swiped away.
    val miniDismissX = remember { Animatable(0f) }
    LaunchedEffect(currentTitle.isNotBlank()) {
        // A new track brings the mini player back: make sure it starts from its resting position.
        if (currentTitle.isNotBlank()) miniDismissX.snapTo(0f)
    }

    BackHandler(enabled = selectedTab == 1 && !hubOpen) { section = LibrarySection.ALL }
    BackHandler(enabled = selectedTab == 1 && (selectedLibraryPlaylist != null || selectedSpotifyPlaylist != null || selectedSpotifyAlbum != null || selectedSpotifySavedTracks || selectedLocalFiles || selectedYandexCollection != null)) {
        selectedYandexCollection = null
        selectedLocalFiles = false
        selectedLibraryPlaylist = null
        libraryPlaylistTracks = emptyList()
        selectedSpotifyPlaylist = null
        spotifyPlaylistTracks = emptyList()
        selectedSpotifyAlbum = null
        spotifyAlbumTracks = emptyList()
        selectedSpotifySavedTracks = false
    }
    BackHandler(showQueueDialog) { showQueueDialog = false }
    BackHandler(showFullPlayer && !showQueueDialog) { showFullPlayer = false }

    offlinePlaybackError?.let { details ->
        AlertDialog(
            onDismissRequest = { offlinePlaybackError = null },
            title = { Text("Ошибка офлайн-воспроизведения") },
            text = { Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) { Text(details) } },
            confirmButton = { TextButton(onClick = { offlinePlaybackError = null }) { Text("Закрыть") } },
            dismissButton = {
                TextButton(onClick = {
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Music HUB", details))
                }) { Text("Копировать") }
            }
        )
    }

    val navItems = remember {
        listOf(
            Icons.Rounded.Home to "Главная",
            Icons.Rounded.LibraryMusic to "Библиотека",
            Icons.Rounded.Favorite to "Избранное",
            Icons.Rounded.MusicNote to "Загруженные",
            Icons.Rounded.Settings to "Настройки"
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (!showFullPlayer) {
                Column {
                    AnimatedVisibility(
                    visible = currentTitle.isNotBlank(),
                    // expand/shrink animate the layout height too, so the screen above does not jump
                    enter = slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it } +
                        expandVertically(tween(420, easing = FastOutSlowInEasing)) + fadeIn(tween(320)),
                    exit = slideOutVertically(tween(300)) { it / 2 } +
                        shrinkVertically(tween(300, easing = FastOutSlowInEasing)) + fadeOut(tween(220))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (classic) 10.dp else 16.dp, vertical = 4.dp)
                            .then(if (classic) Modifier.heightIn(min = 78.dp) else Modifier.height(96.dp))
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = { scope.launch { miniDismissX.stop() } },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        // The card follows the finger; dragging to the right is resisted.
                                        val delta = if (miniDismissX.value >= 0f && dragAmount > 0f) dragAmount * 0.3f else dragAmount
                                        val target = (miniDismissX.value + delta).coerceAtMost(40.dp.toPx())
                                        scope.launch { miniDismissX.snapTo(target) }
                                    },
                                    onDragEnd = {
                                        scope.launch {
                                            val width = size.width.toFloat()
                                            if (miniDismissX.value < -width * 0.3f) {
                                                // Slide the rest of the way out, and only then clear the player.
                                                miniDismissX.animateTo(-width * 1.15f, tween(220, easing = FastOutLinearInEasing))
                                                closeCurrentPlayback()
                                            } else {
                                                miniDismissX.animateTo(
                                                    0f,
                                                    spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)
                                                )
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            miniDismissX.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium))
                                        }
                                    }
                                )
                            }
                            .graphicsLayer {
                                // Placed after pointerInput so the touch area stays put while the card moves.
                                translationX = miniDismissX.value
                                alpha = 1f - (-miniDismissX.value / size.width).coerceIn(0f, 1f) * 0.85f
                            }
                            .pressClickable(pressedScale = 0.98f, ripple = false) { showFullPlayer = true }
                            .clip(RoundedCornerShape(26.dp))
                            .then(if (flowTheme) Modifier.background(flowGradient)
                                else Modifier.background(if (classic) panel else Color(0xE6141722)))
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(ink.copy(alpha = 0.35f), ink.copy(alpha = 0.10f))
                                ),
                                RoundedCornerShape(26.dp)
                            )
                    ) {
                        if (appearance == HubAppearance.GLASS) Crossfade(targetState = currentArtwork, animationSpec = tween(600), label = "mini-backdrop") { art ->
                            AsyncImage(
                                model = art,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize().blur(30.dp),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                alpha = 0.55f
                            )
                        }
                        if (appearance == HubAppearance.GLASS) Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.40f),
                                        Color.Black.copy(alpha = 0.60f)
                                    )
                                )
                            )
                        )
                        Column(Modifier.padding(horizontal = if (classic) 8.dp else 12.dp, vertical = if (classic) 4.dp else 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(if (classic) 40.dp else 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ink.copy(alpha = 0.10f))
                                        .border(
                                            1.dp,
                                            ink.copy(alpha = 0.25f),
                                            RoundedCornerShape(12.dp)
                                        )
                                ) {
                                    Crossfade(targetState = currentArtwork, animationSpec = tween(450), label = "mini-art") { url ->
                                        AsyncImage(model = url, contentDescription = null, modifier = Modifier.fillMaxSize(),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                    }
                                }
                                if (classic) Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(currentTitle, color = ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(currentArtist.ifBlank { "YouTube Music" }, color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                } else AnimatedMiniTrackInfo(currentTitle, currentArtist.ifBlank { "YouTube Music" },
                                    Modifier.weight(1f).padding(start = 12.dp))
                                IconButton(
                                    onClick = { playQueueOffset(-1) },
                                    enabled = queueOffset(-1) != null && resolvingTrackId == null,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Предыдущий трек",
                                        tint = ink, modifier = Modifier.size(22.dp))
                                }
                                IconButton(
                                    onClick = { if (controller?.isPlaying == true) controller?.pause() else controller?.play() },
                                    modifier = Modifier.size(44.dp).then(if (classic) Modifier.background(accent, CircleShape) else Modifier)
                                ) {
                                    AnimatedPlayPauseIcon(isPlaying, if (flowTheme) FlowAqua else if (classic) Color.White else ink, 28.dp)
                                }
                                IconButton(
                                    onClick = { playQueueOffset(1) },
                                    enabled = (queueOffset(1) != null || activeFlow != null) && resolvingTrackId == null,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Следующий трек",
                                        tint = ink, modifier = Modifier.size(22.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(formatDuration(currentPosition / 1000),
                                    modifier = Modifier.width(38.dp),
                                    color = ink.copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1)
                                PlaybackProgressBar(
                                    progress = if (duration > 0L) ((if (isSeeking) seekPosition.toLong() else currentPosition).toFloat() / duration).coerceIn(0f, 1f) else 0f,
                                    buffered = if (duration > 0L) (bufferedPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f,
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
                                    modifier = Modifier.width(38.dp),
                                    color = ink.copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1)
                            }
                        }
                    }
                }
                    if (classic) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 4.dp),
                            color = panel, shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, ink.copy(alpha = 0.15f)),
                            shadowElevation = if (appearance == HubAppearance.PEARL) 6.dp else 0.dp
                        ) {
                            Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                navItems.forEachIndexed { index, item ->
                                    val selected = selectedTab == (when (index) { 3 -> 4; 4 -> 3; else -> index })
                                    Column(
                                        Modifier.weight(1f).heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(if (selected) accent.copy(alpha = 0.13f) else Color.Transparent)
                                            .clickable { selectedTab = when (index) { 3 -> 4; 4 -> 3; else -> index } }
                                            .padding(vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(item.first, contentDescription = null, tint = if (selected) accent else ink, modifier = Modifier.size(23.dp))
                                        Text(item.second, color = if (selected) accent else ink.copy(alpha = 0.75f),
                                            fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    } else FloatingGlassNavigationBar(
                        selectedTab = when (selectedTab) { 3 -> 4; 4 -> 3; else -> selectedTab },
                        onTabSelected = { selectedTab = when (it) { 3 -> 4; 4 -> 3; else -> it } },
                        items = navItems
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (showUpdateDialog && updateInfo != null) {
                val available = updateInfo!!
                AlertDialog(
                    onDismissRequest = { if (!available.mandatory) showUpdateDialog = false },
                    title = { Text("Доступно обновление Music HUB") },
                    text = {
                        Column {
                            Text("Версия " + available.versionName)
                            if (available.changelog.isNotBlank()) Text(available.changelog, modifier = Modifier.padding(top = 8.dp))
                            updateError?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
                        }
                    },
                    confirmButton = {
                        TextButton(enabled = !updateDownloading, onClick = {
                            scope.launch {
                                updateDownloading = true
                                updateError = null
                                runCatching {
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        downloadAndInstallUpdate(context, available)
                                    }
                                }.onFailure { updateError = it.message ?: "Не удалось установить обновление" }
                                updateDownloading = false
                            }
                        }) {
                            if (updateDownloading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Text("Установить")
                        }
                    },
                    dismissButton = {
                        if (!available.mandatory) TextButton(onClick = { showUpdateDialog = false }) { Text("Позже") }
                    }
                )
            }
            val displayedTracks = when (selectedTab) {
                1 -> if (selectedLocalFiles) localAudioTracks else libraryPlaylistTracks
                2 -> favoriteTracks
                else -> if (query.trim().length >= 2) results else categoryTracks.ifEmpty { popularTracks }
            }

            // Keep each screen in its own DEX method. Inlining all tabs into the
            // Scaffold content lambda can make ART reject MainActivityKt at startup.
            @Composable
            fun ColumnScope.HomeTab() {
                @Composable
                fun HomeSearch() {
                    Spacer(Modifier.size(if (classic) 10.dp else 24.dp))
                    if (classic) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MusicNote, null, tint = accent, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("MUSIC ", color = ink, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            Text("HUB", color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        }
                    } else Text("MUSIC HUB", color = accent,
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(homeGreeting(), color = ink,
                        style = if (classic) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp, bottom = if (classic) 3.dp else 16.dp))
                    if (classic) Text("Слушай, создавай, открывай новое", color = ink.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 8.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it; suppressedSuggestionQuery = null; if (it.trim().length < 2) suggestions = emptyList() },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ink.copy(alpha = 46f / 255f),
                            unfocusedContainerColor = ink.copy(alpha = 31f / 255f),
                            focusedBorderColor = accent,
                            unfocusedBorderColor = ink.copy(alpha = 0.2f),
                            focusedLabelColor = accent,
                            unfocusedLabelColor = ink.copy(alpha = 0.65f),
                            focusedTextColor = ink,
                            unfocusedTextColor = ink
                        ),
                        label = if (classic) null else { { Text("Трек, исполнитель или альбом") } },
                        placeholder = if (classic) { { Text("Трек, исполнитель или альбом", style = MaterialTheme.typography.bodySmall) } } else null,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = accent) },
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
                                    Icon(Icons.Rounded.Close, contentDescription = "Очистить поиск", tint = ink)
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
                        GlassCard(
                            Modifier.fillMaxWidth().padding(top = 6.dp),
                            shape = RoundedCornerShape(16.dp),
                            backgroundColor = if (classic || flowTheme) panel else Color(0xF21C202C),
                            borderColor = ink.copy(alpha = 68f / 255f)
                        ) {
                            Column(Modifier.padding(vertical = 4.dp)) {
                                suggestions.forEach { suggestion ->
                                    Text(suggestion, modifier = Modifier.fillMaxWidth().clickable {
                                        query = suggestion
                                        suppressedSuggestionQuery = suggestion.trim()
                                        suggestions = emptyList()
                                        keyboard?.hide()
                                        focusManager.clearFocus()
                                    }.padding(horizontal = 14.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyMedium, color = ink)
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (classic) 5.dp else 10.dp)
                            .height(if (classic) 36.dp else 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (query.trim().length >= 2 && !isSearching)
                                    actionGradient
                                else Brush.horizontalGradient(listOf(ink.copy(alpha = 0.2f), ink.copy(alpha = 34f / 255f)))
                            )
                            .pressClickable(enabled = query.trim().length >= 2 && !isSearching) { performSearch() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSearching) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = ink)
                                Spacer(Modifier.width(8.dp))
                                Text("Поиск…", color = ink, fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Найти музыку", color = ink, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                @Composable
                fun HomeDiscovery() {
                    if (!showAllMusicCategories && selectedMusicCategory == null) {
                        FlowPanel(activeFlow, flowJob != null, resolvingTrackId != null || controller == null, currentArtist,
                            start = { launchFlow(it) },
                            stop = {
                                if (flowJob != null) {
                                    flowJob?.cancel()
                                    flowJob = null
                                } else exitFlow()
                            })
                        PersonalHome(ink, history, favoriteTracks, repository, wave = { seedFlow(it) }) { tracks, index ->
                            startTrack(tracks[index], tracks, index)
                        }
                    }
                    if (showAllMusicCategories) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { showAllMusicCategories = false }) {
                                Text("Назад", color = accent)
                            }
                            Text("Все категории", color = ink,
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        if (categoryLoading && musicCategories.isEmpty()) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = ink)
                            }
                        } else if (musicCategories.isEmpty()) {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Text("Категории пока недоступны", color = ink.copy(alpha = 0.7f))
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                musicCategories.chunked(2).forEach { categoryRow ->
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        categoryRow.forEach { category ->
                                            GlassCard(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(18.dp),
                                                backgroundColor = ink.copy(alpha = 36f / 255f),
                                                borderColor = ink.copy(alpha = 0.2f),
                                                onClick = {
                                                    showAllMusicCategories = false
                                                    selectedMusicCategory = category
                                                    categoryFolderStack = emptyList()
                                                    categoryPlaylists = emptyList()
                                                    categoryTracks = emptyList()
                                                    categoryTrackTitle = ""
                                                    categoryLoading = true
                                                    scope.launch {
                                                        runCatching {
                                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                                repository.getCategoryPlaylists(category, null)
                                                            }
                                                        }.onSuccess { categoryPlaylists = it }
                                                            .onFailure { Log.w("MusicHubCategories", "Failed to load category ${category.title}", it) }
                                                        categoryLoading = false
                                                    }
                                                }
                                            ) {
                                                Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 18.dp),
                                                    contentAlignment = Alignment.Center) {
                                                    Text(category.title, color = ink,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                                }
                                            }
                                        }
                                        if (categoryRow.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxWidth().padding(top = if (classic) 2.dp else 8.dp, bottom = 4.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Настроения и жанры", color = ink,
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    selectedMusicCategory = null
                                    categoryPlaylists = emptyList()
                                    categoryTracks = emptyList()
                                    showAllMusicCategories = true
                                }) { Text("Все категории", color = accent) }
                            }
                            when {
                                categoryLoading && musicCategories.isEmpty() -> {
                                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = ink)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Загружаем категории YouTube Music…",
                                            color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                musicCategories.isEmpty() -> Text("Категории пока недоступны",
                                    color = ink.copy(alpha = 0.58f),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 8.dp))
                                else -> Row(
                                    Modifier.fillMaxWidth().padding(top = if (classic) 2.dp else 10.dp).horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    musicCategories.forEach { category ->
                                        val active = selectedMusicCategory?.params == category.params
                                        Box(
                                            Modifier.clip(RoundedCornerShape(18.dp))
                                                .background(if (active) accent else ink.copy(alpha = 46f / 255f))
                                                .border(1.dp, if (active) accent else ink.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                                                .clickable {
                                                    selectedMusicCategory = category
                                                    categoryFolderStack = emptyList()
                                                    categoryPlaylists = emptyList()
                                                    categoryTracks = emptyList()
                                                    categoryLoading = true
                                                    scope.launch {
                                                        runCatching {
                                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                                repository.getCategoryPlaylists(category, null)
                                                            }
                                                        }.onSuccess { categoryPlaylists = it }
                                                            .onFailure { Log.w("MusicHubCategories", "Failed to load category ${category.title}", it) }
                                                        categoryLoading = false
                                                    }
                                                }.padding(horizontal = if (classic) 10.dp else 14.dp, vertical = if (classic) 5.dp else 9.dp)
                                        ) {
                                            Text(category.title, color = if (flowTheme && active) FlowInk else if (classic && active) Color.White else ink,
                                                style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            selectedMusicCategory?.let { category ->
                                Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(categoryFolderStack.lastOrNull()?.title ?: category.title,
                                        color = ink, fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall)
                                }
                                if (categoryLoading) {
                                    CircularProgressIndicator(Modifier.size(20.dp).padding(top = 4.dp),
                                        strokeWidth = 2.dp, color = ink)
                                } else if (categoryPlaylists.isEmpty()) {
                                    Text("Подборки не найдены", color = ink.copy(alpha = 0.62f),
                                        style = MaterialTheme.typography.bodySmall)
                                } else {
                                    Row(
                                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        categoryPlaylists.forEach { playlist ->
                                            Column(
                                                Modifier.width(138.dp).clip(RoundedCornerShape(16.dp))
                                                    .background(ink.copy(alpha = 34f / 255f))
                                                    .clickable {
                                                        categoryLoading = true
                                                        scope.launch {
                                                            if (playlist.isFolder) {
                                                                runCatching {
                                                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                                        repository.getCategoryPlaylists(playlist.browseId, playlist.params, null)
                                                                    }
                                                                }.onSuccess { contents ->
                                                                    categoryFolderStack = categoryFolderStack + playlist
                                                                    categoryPlaylists = contents
                                                                    categoryTracks = emptyList()
                                                                    categoryTrackTitle = ""
                                                                    status = playlist.title
                                                                }.onFailure {
                                                                    Log.w("MusicHubCategories", "Failed to open folder", it)
                                                                    status = "Не удалось открыть папку"
                                                                }
                                                            } else {
                                                                runCatching {
                                                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                                        repository.getPublicPlaylistTracks(playlist.browseId, null)
                                                                    }
                                                                }.onSuccess { tracks ->
                                                                    categoryTracks = tracks
                                                                    categoryTrackTitle = playlist.title
                                                                    status = if (tracks.isEmpty()) "В этой подборке не удалось получить треки" else playlist.title
                                                                }.onFailure {
                                                                    Log.w("MusicHubCategories", "Failed to load playlist tracks", it)
                                                                    status = "Не удалось загрузить подборку"
                                                                }
                                                            }
                                                            categoryLoading = false
                                                        }
                                                    }.padding(8.dp)
                                            ) {
                                                AsyncImage(
                                                    model = playlist.thumbnailUrl,
                                                    contentDescription = playlist.title,
                                                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)),
                                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                )
                                                Text(playlist.title, color = ink, maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    modifier = Modifier.padding(top = 7.dp))
                                                if (playlist.subtitle.isNotBlank()) Text(playlist.subtitle,
                                                    color = ink.copy(alpha = 0.62f), maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                @Composable
                fun HomeTracks() {
                    AnimatedContent(
                        targetState = status,
                        modifier = Modifier.padding(vertical = if (classic) 3.dp else 10.dp),
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
                        label = "status"
                    ) { statusText ->
                        Text(statusText, style = MaterialTheme.typography.bodySmall,
                            color = ink.copy(alpha = 0.70f))
                    }
                    val tracksSectionTitle = when {
                        query.trim().length >= 2 -> "Результаты поиска"
                        categoryTracks.isNotEmpty() -> categoryTrackTitle.ifBlank { "Треки подборки" }
                        else -> "Популярное сейчас"
                    }
                    AnimatedContent(
                        targetState = tracksSectionTitle,
                        modifier = Modifier.padding(bottom = if (classic) 5.dp else 10.dp),
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "heading"
                    ) { heading ->
                        Text(heading, color = ink,
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    AnimatedVisibility(
                        visible = displayedTracks.isNotEmpty(),
                        enter = fadeIn(tween(260)) + expandVertically(tween(300)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
                    ) {
                        Row(Modifier.fillMaxWidth().padding(bottom = if (classic) 6.dp else 12.dp), horizontalArrangement = Arrangement.spacedBy(if (classic) 6.dp else 10.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (classic) accent else ink.copy(alpha = 0.2f))
                                    .border(1.dp, if (classic) accent else ink.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
                                    .pressClickable(enabled = resolvingTrackId == null) {
                                        startTrack(displayedTracks.first(), displayedTracks, 0)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = if (classic) Color.White else accent)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Слушать всё", color = if (classic) Color.White else ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(ink.copy(alpha = 0.2f))
                                    .border(1.dp, ink.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
                                    .pressClickable(enabled = resolvingTrackId == null) {
                                        val shuffled = displayedTracks.shuffled()
                                        startTrack(shuffled.first(), shuffled, 0)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = accent)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Перемешать", color = ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                    if (classic) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            color = panel, shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, ink.copy(alpha = 0.12f)),
                            shadowElevation = if (appearance == HubAppearance.PEARL) 3.dp else 0.dp
                        ) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp)) {
                                displayedTracks.forEachIndexed { index, track ->
                                    val alreadyQueued = playbackQueue.any { it.id == track.id }
                                    Row(
                                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(enabled = resolvingTrackId == null) {
                                            suggestions = emptyList()
                                            suppressedSuggestionQuery = query.trim()
                                            keyboard?.hide()
                                            focusManager.clearFocus()
                                            startTrack(track, displayedTracks, index)
                                        }.padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(model = track.thumbnailUrl, contentDescription = "Обложка ${track.title}",
                                            modifier = Modifier.size(width = 66.dp, height = 46.dp).clip(RoundedCornerShape(9.dp)),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                        Column(Modifier.weight(1f).padding(start = 9.dp)) {
                                            Text(track.title, color = ink, fontWeight = FontWeight.Bold, maxLines = 1,
                                                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                                            Text(track.artist, color = ink.copy(alpha = 0.7f), maxLines = 1,
                                                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (activeFlow == null) IconButton(onClick = { addTrackToQueue(track) }, enabled = !alreadyQueued, modifier = Modifier.size(48.dp)) {
                                            Icon(if (alreadyQueued) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.QueueMusic,
                                                contentDescription = if (alreadyQueued) "В очереди" else "Добавить в очередь",
                                                tint = if (alreadyQueued) accent else ink, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    if (index < displayedTracks.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(ink.copy(alpha = 0.08f)))
                                }
                            }
                        }
                    } else if (libraryListView) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            displayedTracks.forEachIndexed { index, track ->
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth().fadeInOnAppear(index),
                                    shape = RoundedCornerShape(16.dp),
                                    backgroundColor = ink.copy(alpha = 31f / 255f),
                                    borderColor = ink.copy(alpha = 38f / 255f),
                                    onClick = {
                                        if (resolvingTrackId == null) {
                                            suggestions = emptyList()
                                            suppressedSuggestionQuery = query.trim()
                                            keyboard?.hide()
                                            focusManager.clearFocus()
                                            startTrack(track, displayedTracks, index)
                                        }
                                    }
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = track.thumbnailUrl,
                                            contentDescription = "Обложка ${track.title}",
                                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                        )
                                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                            Text(track.title, color = ink, fontWeight = FontWeight.Bold,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.titleSmall)
                                            Text(track.artist, modifier = Modifier.padding(top = 3.dp),
                                                color = ink.copy(alpha = 0.72f), maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall)
                                            val alreadyQueued = playbackQueue.any { it.id == track.id }
                                            if (activeFlow == null) TextButton(
                                                onClick = { addTrackToQueue(track) },
                                                enabled = !alreadyQueued,
                                                modifier = Modifier.padding(top = 0.dp)
                                            ) {
                                                if (alreadyQueued) {
                                                    Icon(Icons.Rounded.Check, contentDescription = null,
                                                        tint = accent,
                                                        modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("В очереди", color = accent,
                                                        style = MaterialTheme.typography.labelMedium)
                                                } else {
                                                    Text("＋ В очередь", color = accent,
                                                        style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            displayedTracks.chunked(2).forEachIndexed { rowIndex, trackRow ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    trackRow.forEachIndexed { columnIndex, track ->
                                        val index = rowIndex * 2 + columnIndex
                                        GlassCard(
                                            modifier = Modifier.weight(1f).fadeInOnAppear(index),
                                            shape = RoundedCornerShape(20.dp),
                                            backgroundColor = ink.copy(alpha = 31f / 255f),
                                            borderColor = ink.copy(alpha = 38f / 255f),
                                            onClick = {
                                                if (resolvingTrackId == null) {
                                                    suggestions = emptyList()
                                                    suppressedSuggestionQuery = query.trim()
                                                    keyboard?.hide()
                                                    focusManager.clearFocus()
                                                    startTrack(track, displayedTracks, index)
                                                }
                                            }
                                        ) {
                                            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))) {
                                                    AsyncImage(
                                                        model = track.thumbnailUrl, contentDescription = "Обложка ${track.title}",
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                    )
                                                }
                                                Text(
                                                    track.title, modifier = Modifier.padding(top = 10.dp), color = ink,
                                                    fontWeight = FontWeight.Bold, maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    track.artist, modifier = Modifier.padding(top = 2.dp),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ink.copy(alpha = 0.72f), maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val alreadyQueued = playbackQueue.any { it.id == track.id }
                                                if (activeFlow == null) TextButton(
                                                    onClick = { addTrackToQueue(track) },
                                                    enabled = !alreadyQueued,
                                                    modifier = Modifier.padding(top = 2.dp)
                                                ) {
                                                    if (alreadyQueued) {
                                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("В очереди", color = accent, style = MaterialTheme.typography.labelMedium)
                                                    } else {
                                                        Text("＋ В очередь", color = accent, style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (trackRow.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                HomeSearch()
                if (query.trim().length < 2) HomeDiscovery()
                if (!showAllMusicCategories) HomeTracks()
            }

            @Composable
            fun ColumnScope.DownloadsTab() {
                Spacer(Modifier.size(if (classic) 10.dp else 24.dp))
                Text("Загруженные", color = ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${offlineTracks.size} треков · доступны без интернета", color = ink.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
                if (offlineTracks.isEmpty()) Text("Скачайте композицию из полноэкранного плеера.", color = ink.copy(alpha = 0.7f))
                else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(offlineTracks, key = { _, track -> track.id }) { index, track ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(ink.copy(alpha = 0.07f))
                            .clickable { startTrack(track, offlineTracks, index) }.padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(model = track.thumbnailUrl, contentDescription = null,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                Text(track.title, color = ink, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                            IconButton(onClick = {
                                if (controller?.currentMediaItem?.mediaId == track.id || playbackQueue.any { it.id == track.id }) {
                                    Toast.makeText(context, if (activeFlow != null) "Трек используется в HUB Flow" else "Сначала уберите трек из очереди", Toast.LENGTH_SHORT).show()
                                } else {
                                    scope.launch {
                                        try {
                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                MusicPlaybackService.deleteOfflineAudio(track.id)
                                                offlineCoverFile(context, track.id).delete()
                                            }
                                            offlineTracks = offlineTracks.filterNot { it.id == track.id }
                                            writeOfflineTracks(context, offlineTracks)
                                        } catch (error: Exception) {
                                            if (error is kotlinx.coroutines.CancellationException) throw error
                                            Toast.makeText(context, error.message ?: "Не удалось удалить загрузку", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }) { Icon(Icons.Rounded.Delete, "Удалить загрузку", tint = ink) }
                        }
                    }
                }
            }

            @Composable
            fun ColumnScope.SettingsTab() {
                SettingsContent(
                    appearance = appearance,
                    onAppearanceChange = onAppearanceChange,
                    crossfadeSeconds = crossfadeSeconds,
                    onCrossfadeChange = { seconds ->
                        crossfadeSeconds = seconds
                        libraryDisplayPrefs.edit { putInt("crossfade_seconds", seconds) }
                    },
                    libraryListView = libraryListView,
                    onLibraryListViewChange = { enabled ->
                        listView = enabled
                        libraryDisplayPrefs.edit { putBoolean(viewKey, enabled) }
                    },
                    yandexConnected = yandexConnected,
                    yandexLibrary = yandexLibrary,
                    yandexLoading = yandexLoading,
                    yandexError = yandexError,
                    onConnectYandex = { yandexShowLogin = true },
                    onRefreshYandex = { refreshYandex() },
                    onDisconnectYandex = {
                        yandexRefreshJob?.cancel()
                        yandexPlaybackJob?.cancel()
                        YandexConnectionManager.disconnect(context)
                        yandexConnected = false
                        yandexLibrary = null
                        selectedYandexCollection = null
                        yandexError = null
                    },
                    youtubeMusicConnected = accountCookie.isNotBlank(),
                    youtubeMusicAccountName = accountDisplayName,
                    spotifyConnected = spotifyAccountName.isNotBlank(),
                    spotifyAccountName = spotifyAccountName,
                    spotifyPlaylists = spotifyPlaylists,
                    spotifyAlbums = spotifyAlbums,
                    spotifyLikedSongsCount = spotifyLikedSongsCount,
                    spotifyLoading = spotifyLoading,
                    spotifyIndexingProgress = spotifyIndexingProgress,
                    spotifyError = spotifyError,
                    onConnectSpotify = { showSpotifyLogin = true },
                    onRefreshSpotify = {
                        if (!spotifyLoading) scope.launch {
                            spotifyLoading = true
                            spotifyError = null
                            runCatching { SpotifyConnectionManager.refresh(context) }
                                .onSuccess { connection ->
                                    if (connection != null) {
                                        spotifyAccountName = connection.accountName
                                        spotifyPlaylists = connection.playlists
                                        spotifyAlbums = connection.albums
                                        spotifySavedTracks = connection.savedTracks
                                        spotifyLikedSongsCount = connection.likedSongsCount
                                    } else {
                                        spotifyAccountName = ""
                                        spotifyPlaylists = emptyList()
                                        spotifyAlbums = emptyList()
                                        spotifySavedTracks = emptyList()
                                        selectedSpotifyAlbum = null
                                        spotifyAlbumTracks = emptyList()
                                        spotifyLikedSongsCount = 0
                                    }
                                }
                                .onFailure { spotifyError = it.message ?: "Не удалось обновить Spotify." }
                            spotifyLoading = false
                        }
                    },
                    onLogoutSpotify = {
                        SpotifyConnectionManager.disconnect(context)
                        spotifyAccountName = ""
                        spotifyPlaylists = emptyList()
                        spotifyAlbums = emptyList()
                        spotifySavedTracks = emptyList()
                        selectedSpotifyAlbum = null
                        spotifyAlbumTracks = emptyList()
                        spotifyLikedSongsCount = 0
                        spotifyError = null
                    },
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
                        context.getSharedPreferences("youtube_music_account", 0).edit { clear() }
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
                    appVersion = installedVersionName,
                    updateStatus = updateCheckStatus,
                    updateAvailable = updateInfo?.takeIf { it.versionCode > installedVersionCode },
                    updateDownloading = updateDownloading,
                    updateChecking = updateChecking,
                    onCheckUpdates = {
                        if (!updateChecking && !updateDownloading) {
                            scope.launch {
                                updateChecking = true
                                updateCheckStatus = "Проверяем обновления…"
                                updateError = null
                                runCatching {
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { fetchAppUpdateInfo() }
                                }.onSuccess { info ->
                                    if (info.versionCode > installedVersionCode) {
                                        updateInfo = info
                                        updateCheckStatus = "Доступна версия " + info.versionName
                                        showUpdateDialog = true
                                    } else {
                                        updateInfo = null
                                        updateCheckStatus = "Установлена последняя версия"
                                    }
                                }.onFailure { error ->
                                    updateCheckStatus = "Не удалось проверить обновления"
                                    updateError = error.message ?: "Ошибка проверки обновлений"
                                    Log.w("MusicHubUpdater", "Manual update check failed", error)
                                }
                                updateChecking = false
                            }
                        }
                    },
                    onInstallUpdate = {
                        updateInfo?.let { available ->
                            scope.launch {
                                updateDownloading = true
                                updateError = null
                                runCatching {
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        downloadAndInstallUpdate(context, available)
                                    }
                                }.onFailure { updateError = it.message ?: "Не удалось установить обновление" }
                                updateDownloading = false
                            }
                        }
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
            }

            @Composable
            fun ColumnScope.LibraryTab() {
                @Composable
                fun CollectionTracks() {
                    if (selectedTab == 1 && selectedYandexCollection != null) {
                        val collection = selectedYandexCollection!!
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(collection.title, color = ink, fontWeight = FontWeight.Bold)
                                Text("${collection.tracks.size} треков", color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { selectedYandexCollection = null }) { Text("Закрыть", color = ink) }
                        }
                        yandexProgress?.let { Text(it, color = accent, style = MaterialTheme.typography.bodySmall) }
                        if (collection.tracks.isEmpty()) Text("В этом разделе пока нет треков.", color = ink.copy(alpha = 0.7f))
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (classic) 4.dp else 8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)) {
                            itemsIndexed(collection.tracks, key = { index, track -> "yandex_${track.id}_$index" }) { _, track ->
                                val match = YandexConnectionManager.match(context, track.id)
                                val current = match != null && controller?.currentMediaItem?.mediaId == match.id
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(if (current) accent.copy(alpha = 0.18f) else ink.copy(alpha = 0.12f))
                                    .clickable { if (current && activeSpotifyCollectionKey == "yandex:${collection.id}") showFullPlayer = true else playYandexTrack(track, collection) }
                                    .padding(horizontal = 10.dp, vertical = if (classic) 4.dp else 9.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(model = track.cover, contentDescription = null,
                                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(9.dp)),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                    Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                        Text(track.title, color = if (current) accent else ink, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(track.artist, color = ink.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(if (current && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Воспроизвести на YouTube Music", tint = accent)
                                }
                            }
                        }
                    } else if (selectedTab == 1 && selectedLocalFiles) {
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Локальная музыка", color = ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            TextButton(onClick = { selectedLocalFiles = false }) { Text("Закрыть", color = ink) }
                        }
                        if (localAudioLoading) CircularProgressIndicator(Modifier.size(20.dp), color = accent, strokeWidth = 2.dp)
                        if (!localAudioGranted) {
                            TextButton(onClick = { localPermissionLauncher.launch(localAudioPermission()) }) { Text("Разрешить доступ к музыке", color = accent) }
                        } else if (localAudioTracks.isEmpty() && !localAudioLoading) {
                            Text(localAudioError ?: "На устройстве не найдено аудиофайлов.", color = ink.copy(alpha = 0.7f))
                        }
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (classic) 4.dp else 8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)) {
                            itemsIndexed(localAudioTracks, key = { _, track -> track.id }) { index, track ->
                                val current = controller?.currentMediaItem?.mediaId == track.id
                                val queued = playbackQueue.any { it.id == track.id }
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(if (current) accent.copy(alpha = 0.18f) else ink.copy(alpha = 0.12f))
                                    .clickable {
                                        if (current) showFullPlayer = true
                                        else if (resolvingTrackId == null) startTrack(track, localAudioTracks, index)
                                    }.padding(horizontal = 10.dp, vertical = if (classic) 4.dp else 9.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(9.dp)).background(ink.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center) {
                                        if (current) AnimatedPlayPauseIcon(isPlaying, accent, 24.dp)
                                        else Icon(Icons.Rounded.MusicNote, null, tint = accent)
                                    }
                                    Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                        Text(track.title, color = if (current) accent else ink, fontWeight = FontWeight.SemiBold,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(track.artist + " · " + formatDuration(track.durationSeconds), color = ink.copy(alpha = 0.68f),
                                            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (activeFlow == null) IconButton(onClick = { addTrackToQueue(track) }, enabled = !queued) {
                                        Icon(if (queued) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.QueueMusic,
                                            contentDescription = if (queued) "Уже в очереди" else "Добавить в очередь", tint = if (queued) accent else ink)
                                    }
                                }
                            }
                        }
                    } else if (selectedTab == 2) {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(if (classic) 4.dp else 10.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)
                        ) {
                            itemsIndexed(displayedTracks, key = { _, track -> track.pageUrl }) { index, track ->
                                val isCurrentTrack = controller?.currentMediaItem?.mediaId == track.id
                                val alreadyQueued = playbackQueue.any { it.id == track.id }
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth().animateItem().fadeInOnAppear(index),
                                    shape = RoundedCornerShape(18.dp),
                                    backgroundColor = if (isCurrentTrack) selectedTint else ink.copy(alpha = 36f / 255f),
                                    borderColor = if (isCurrentTrack) accent else ink.copy(alpha = 0.2f),
                                    onClick = {
                                        if (resolvingTrackId == null && !isCurrentTrack) {
                                            startTrack(track, displayedTracks, index)
                                        } else if (isCurrentTrack) {
                                            showFullPlayer = true
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = if (classic) 4.dp else 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            Modifier.size(if (classic) 46.dp else 58.dp).clip(RoundedCornerShape(12.dp))
                                                .background(ink.copy(alpha = 0.08f))
                                        ) {
                                            AsyncImage(
                                                model = track.thumbnailUrl,
                                                contentDescription = "Обложка ${track.title}",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                            if (isCurrentTrack) {
                                                Box(
                                                    Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    AnimatedPlayPauseIcon(isPlaying, ink, 26.dp)
                                                }
                                            }
                                        }
                                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                            Text(
                                                track.title,
                                                color = ink,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                track.artist,
                                                color = ink.copy(alpha = 0.70f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                            if (isCurrentTrack) {
                                                Text(
                                                    if (isPlaying) "Сейчас играет" else "Сейчас выбрано",
                                                    color = accent,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(top = 3.dp)
                                                )
                                            }
                                        }
                                        if (activeFlow == null) IconButton(
                                            onClick = { addTrackToQueue(track) },
                                            enabled = !alreadyQueued
                                        ) {
                                            Icon(
                                                if (alreadyQueued) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.QueueMusic,
                                                contentDescription = if (alreadyQueued) "Уже в очереди" else "Добавить в очередь",
                                                tint = if (alreadyQueued) accent else ink
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(if (selectedTab == 1 && libraryListView) 1 else 2),
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(if (classic) 4.dp else 8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)
                        ) {
                            if (selectedTab == 1 && selectedLibraryPlaylist == null && selectedSpotifyPlaylist == null && selectedSpotifyAlbum == null && !selectedSpotifySavedTracks) {
                                item(key = "youtube_library_header", span = { GridItemSpan(maxLineSpan) }) {
                                    LibrarySectionHeader("YouTube Music", youtubeExpanded) {
                                        youtubeExpanded = !youtubeExpanded
                                        libraryDisplayPrefs.edit { putBoolean("library_youtube_expanded", youtubeExpanded) }
                                    }
                                }
                                if (youtubeExpanded) {
                                if (accountCookie.isBlank()) {
                                    item(key = "youtube_connect_hint", span = { GridItemSpan(maxLineSpan) }) {
                                        Text("Подключите YouTube Music, чтобы увидеть плейлисты и альбомы.",
                                            color = ink.copy(alpha = 0.65f),
                                            style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                items(accountPlaylists, key = { "account_playlist_${it.id}" }) { item ->
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth().animateItem().fadeInOnAppear(0),
                                        shape = RoundedCornerShape(20.dp),
                                        backgroundColor = if (selectedLibraryPlaylist?.id == item.id) selectedTint else ink.copy(alpha = 31f / 255f),
                                        borderColor = if (selectedLibraryPlaylist?.id == item.id) accent else ink.copy(alpha = 38f / 255f),
                                        onClick = {
                                            if (!libraryPlaylistLoading) {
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
                                            }
                                        }
                                    ) {
                                        LibraryCollectionContent(item.thumbnailUrl, item.title, item.subtitle, "Плейлист", libraryListView)
                                    }
                                }
                                items(accountAlbums, key = { "account_album_${it.id}" }) { item ->
                                    GlassCard(modifier = Modifier.fillMaxWidth().animateItem().fadeInOnAppear(0),
                                        shape = RoundedCornerShape(20.dp), backgroundColor = ink.copy(alpha = 31f / 255f),
                                        borderColor = ink.copy(alpha = 38f / 255f),
                                        onClick = {
                                            if (!libraryPlaylistLoading && accountCookie.isNotBlank()) {
                                                selectedLibraryPlaylist = item
                                                libraryPlaylistTracks = emptyList()
                                                scope.launch {
                                                    libraryPlaylistLoading = true
                                                    accountError = null
                                                    runCatching {
                                                        accountRepository.loadPlaylistTracks(item.id, accountCookie, accountVisitorData, accountDataSyncId)
                                                    }.onSuccess { tracks ->
                                                        libraryPlaylistTracks = tracks
                                                        if (tracks.isEmpty()) accountError = "В альбоме «${item.title}» не удалось найти композиции."
                                                    }.onFailure { error ->
                                                        accountError = error.message ?: "Не удалось загрузить альбом."
                                                    }
                                                    libraryPlaylistLoading = false
                                                }
                                            }
                                        }) {
                                        LibraryCollectionContent(item.thumbnailUrl, item.title, item.trackCount?.let { "$it треков" } ?: item.subtitle, "Альбом", libraryListView)
                                    }
                                }
                                }
                                item(key = "spotify_library_header", span = { GridItemSpan(maxLineSpan) }) {
                                    LibrarySectionHeader("Spotify", spotifyExpanded) {
                                        spotifyExpanded = !spotifyExpanded
                                        libraryDisplayPrefs.edit { putBoolean("library_spotify_expanded", spotifyExpanded) }
                                    }
                                }
                                if (spotifyExpanded) {
                                if (spotifyAccountName.isBlank()) {
                                    item(key = "spotify_connect_hint", span = { GridItemSpan(maxLineSpan) }) {
                                        Text("Подключите Spotify, чтобы увидеть плейлисты и альбомы.",
                                            color = ink.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                if (spotifySavedTracks.isNotEmpty()) {
                                    item(key = "spotify_saved_tracks_folder") {
                                        GlassCard(
                                            modifier = Modifier.fillMaxWidth().animateItem().fadeInOnAppear(0),
                                            shape = RoundedCornerShape(20.dp),
                                            backgroundColor = ink.copy(alpha = 31f / 255f),
                                            borderColor = ink.copy(alpha = 38f / 255f),
                                            onClick = {
                                                selectedSpotifyPlaylist = null
                                                selectedSpotifyAlbum = null
                                                selectedSpotifySavedTracks = true
                                            }
                                        ) {
                                            LibraryCollectionContent(spotifySavedTracks.firstOrNull()?.album?.images?.maxByOrNull { (it.width ?: 0) * (it.height ?: 0) }?.url,
                                                "Сохранённые треки", "${spotifySavedTracks.size} треков", "Сохранённые треки", libraryListView)
                                        }
                                    }
                                }
                                items(spotifyPlaylists.distinctBy { it.id }, key = { "spotify_playlist_${it.id}" }) { playlist ->
                                    GlassCard(modifier = Modifier.fillMaxWidth().animateItem().fadeInOnAppear(0),
                                        shape = RoundedCornerShape(20.dp), backgroundColor = ink.copy(alpha = 31f / 255f),
                                        borderColor = ink.copy(alpha = 38f / 255f),
                                        onClick = {
                                            if (!spotifyPlaylistLoading) {
                                                selectedSpotifyPlaylist = playlist
                                                selectedSpotifyAlbum = null
                                                libraryPlaylistTracks = emptyList()
                                                spotifyPlaylistTracks = emptyList()
                                                scope.launch {
                                                    spotifyPlaylistLoading = true
                                                    runCatching { SpotifyConnectionManager.loadPlaylist(context, playlist.id) }
                                                        .onSuccess { spotifyPlaylistTracks = it }
                                                        .onFailure { spotifyError = it.message ?: "Не удалось загрузить плейлист Spotify." }
                                                    spotifyPlaylistLoading = false
                                                }
                                            }
                                        }) {
                                        LibraryCollectionContent(playlist.images.maxByOrNull { (it.width ?: 0) * (it.height ?: 0) }?.url,
                                            playlist.name, "${playlist.tracks?.total ?: 0} треков", "Плейлист", libraryListView)
                                    }
                                }
                                items(spotifyAlbums.distinctBy { it.id }, key = { "spotify_album_${it.id}" }) { album ->
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth().animateItem().fadeInOnAppear(0),
                                        shape = RoundedCornerShape(20.dp),
                                        backgroundColor = if (selectedSpotifyAlbum?.id == album.id) selectedTint else ink.copy(alpha = 31f / 255f),
                                        borderColor = if (selectedSpotifyAlbum?.id == album.id) accent else ink.copy(alpha = 38f / 255f),
                                        onClick = {
                                            if (!spotifyAlbumLoading) {
                                                selectedSpotifyAlbum = album
                                                spotifyAlbumTracks = emptyList()
                                                spotifyAlbumLoading = true
                                                scope.launch {
                                                    runCatching { SpotifyConnectionManager.loadAlbum(context, album.id) }
                                                        .onSuccess { loaded -> spotifyAlbumTracks = loaded.tracks }
                                                        .onFailure { error ->
                                                            spotifyError = error.message ?: "Не удалось загрузить альбом Spotify."
                                                        }
                                                    spotifyAlbumLoading = false
                                                }
                                            }
                                        }
                                    ) {
                                        LibraryCollectionContent(album.images.maxByOrNull { (it.width ?: 0) * (it.height ?: 0) }?.url,
                                            album.name, "${album.totalTracks} треков", "Альбом", libraryListView)
                                    }
                                }
                                }
                                if (yandexConnected) {
                                    item(key = "yandex_library_header", span = { GridItemSpan(maxLineSpan) }) {
                                        LibrarySectionHeader("Яндекс Музыка", yandexExpanded) {
                                            yandexExpanded = !yandexExpanded
                                            libraryDisplayPrefs.edit { putBoolean("library_yandex_expanded", yandexExpanded) }
                                        }
                                    }
                                    if (yandexExpanded) {
                                        if (yandexLoading) item(key = "yandex_loading", span = { GridItemSpan(maxLineSpan) }) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                CircularProgressIndicator(Modifier.size(18.dp), color = accent, strokeWidth = 2.dp)
                                                Spacer(Modifier.width(8.dp))
                                                Text("Синхронизация Яндекс Музыки…", color = ink, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        items(yandexLibrary?.collections.orEmpty(), key = { "yandex_collection_${it.id}" }) { collection ->
                                            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                                                backgroundColor = ink.copy(alpha = 0.12f), borderColor = ink.copy(alpha = 0.15f),
                                                onClick = { selectedYandexCollection = collection }) {
                                                LibraryCollectionContent(collection.cover, collection.title, "${collection.tracks.size} треков", collection.type, libraryListView)
                                            }
                                        }
                                        if (!yandexLoading && yandexLibrary?.collections.isNullOrEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                                            TextButton(onClick = { refreshYandex() }) { Text("Обновить библиотеку", color = accent) }
                                        }
                                    }
                                }
                                item(key = "local_library_header", span = { GridItemSpan(maxLineSpan) }) {
                                    LibrarySectionHeader("Локальные файлы", localExpanded) {
                                        localExpanded = !localExpanded
                                        libraryDisplayPrefs.edit { putBoolean("library_local_expanded", localExpanded) }
                                    }
                                }
                                if (localExpanded) {
                                    if (!localAudioGranted) {
                                        item(key = "local_permission", span = { GridItemSpan(maxLineSpan) }) {
                                            Column {
                                                Text("Разрешите доступ к аудиофайлам на устройстве.", color = ink.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall)
                                                Row {
                                                    TextButton(onClick = { localPermissionLauncher.launch(localAudioPermission()) }) {
                                                        Text("Разрешить", color = accent)
                                                    }
                                                    TextButton(onClick = {
                                                        context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                            "package:${context.packageName}".toUri()))
                                                    }) { Text("Настройки доступа", color = ink) }
                                                }
                                            }
                                        }
                                    } else if (localAudioLoading) {
                                        item(key = "local_loading", span = { GridItemSpan(maxLineSpan) }) {
                                            CircularProgressIndicator(Modifier.size(20.dp), color = accent, strokeWidth = 2.dp)
                                        }
                                    } else if (localAudioTracks.isNotEmpty()) {
                                        item(key = "local_collection") {
                                            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                                                backgroundColor = ink.copy(alpha = 0.12f), borderColor = ink.copy(alpha = 0.15f),
                                                onClick = { selectedLocalFiles = true }) {
                                                if (libraryListView) {
                                                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Box(Modifier.size(width = 66.dp, height = 46.dp).clip(RoundedCornerShape(10.dp))
                                                            .background(accent.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Rounded.LibraryMusic, null, tint = accent, modifier = Modifier.size(26.dp))
                                                        }
                                                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                                            Text("Музыка на устройстве", color = ink, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            Text("${localAudioTracks.size} треков", color = ink.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                                                        }
                                                    }
                                                } else {
                                                    Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                                                            .background(accent.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Rounded.LibraryMusic, null, tint = accent, modifier = Modifier.size(44.dp))
                                                        }
                                                        Text("Музыка на устройстве", color = ink, fontWeight = FontWeight.Bold, maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                                                        Text("${localAudioTracks.size} треков", color = ink.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        item(key = "local_empty", span = { GridItemSpan(maxLineSpan) }) {
                                            Text(localAudioError ?: "На устройстве не найдено аудиофайлов.", color = ink.copy(alpha = 0.68f),
                                                style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            if (selectedTab == 1 && selectedLibraryPlaylist != null) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Text(selectedLibraryPlaylist?.title.orEmpty(), color = ink,
                                            fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f))
                                        TextButton(onClick = {
                                            selectedLibraryPlaylist = null
                                            libraryPlaylistTracks = emptyList()
                                            accountError = null
                                        }) { Text("Закрыть", color = ink) }
                                    }
                                }
                                if (libraryPlaylistLoading) item(span = { GridItemSpan(maxLineSpan) }) {
                                    CircularProgressIndicator(Modifier.size(20.dp), color = ink, strokeWidth = 2.dp)
                                }
                                if (!libraryPlaylistLoading && libraryPlaylistTracks.isEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        Text(accountError ?: "В этом разделе пока нет треков.",
                                            color = ink.copy(alpha = 0.72f),
                                            modifier = Modifier.padding(vertical = 12.dp))
                                    }
                                }
                                items(libraryPlaylistTracks, key = { "youtube_library_track_${it.id}" },
                                    span = { GridItemSpan(maxLineSpan) }) { track ->
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                        .background(ink.copy(alpha = 34f / 255f))
                                        .clickable { startTrack(track, libraryPlaylistTracks, libraryPlaylistTracks.indexOf(track)) }
                                        .padding(horizontal = 12.dp, vertical = if (classic) 4.dp else 10.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        AsyncImage(model = track.thumbnailUrl, contentDescription = null,
                                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(9.dp)),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                        Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                            Text(track.title, color = ink, fontWeight = FontWeight.SemiBold,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(track.artist, color = ink.copy(alpha = 0.68f),
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Воспроизвести",
                                            tint = accent)
                                    }
                                }
                            }
                            if (selectedTab == 1 && selectedLibraryPlaylist == null && (spotifyAccountName.isNotBlank() || selectedSpotifyAlbum != null || selectedSpotifyPlaylist != null || selectedSpotifySavedTracks || spotifySavedTracks.isNotEmpty())) {
                                if (selectedSpotifySavedTracks) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Text("Сохранённые треки", color = ink, fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            TextButton(onClick = { selectedSpotifySavedTracks = false }) {
                                                Text("Закрыть", color = ink)
                                            }
                                        }
                                    }
                                    items(spotifySavedTracks, key = { "spotify_saved_track_detail_${it.id}" },
                                        span = { GridItemSpan(maxLineSpan) }) { track ->
                                        val trackPlaying = isPlaying && currentTitle.equals(track.name, ignoreCase = true)
                                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                            .background(if (trackPlaying) playingTint else ink.copy(alpha = 34f / 255f))
                                            .clickable { playSpotifyTrack(track) }
                                            .padding(horizontal = 12.dp, vertical = if (classic) 4.dp else 10.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            AsyncImage(
                                                model = track.album?.images?.maxByOrNull { (it.width ?: 0) * (it.height ?: 0) }?.url,
                                                contentDescription = null,
                                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(9.dp)),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                                Text(track.name, color = if (trackPlaying) accent else ink,
                                                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(if (trackPlaying) "СЕЙЧАС ИГРАЕТ · " + track.artists.joinToString(", ") { it.name }
                                                    else track.artists.joinToString(", ") { it.name },
                                                    color = ink.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Icon(if (trackPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (trackPlaying) "Сейчас играет" else "Найти на YouTube Music",
                                                tint = accent)
                                        }
                                    }
                                } else if (selectedSpotifyPlaylist != null) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(selectedSpotifyPlaylist?.name.orEmpty(), color = ink, fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            TextButton(onClick = { selectedSpotifyPlaylist = null; spotifyPlaylistTracks = emptyList() }) {
                                                Text("Закрыть", color = ink)
                                            }
                                        }
                                    }
                                    if (spotifyPlaylistLoading) item(span = { GridItemSpan(maxLineSpan) }) {
                                        CircularProgressIndicator(Modifier.size(20.dp), color = ink, strokeWidth = 2.dp)
                                    }
                                    items(spotifyPlaylistTracks, key = { "spotify_playlist_track_${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { track ->
                                        val trackPlaying = isPlaying && currentTitle.equals(track.name, ignoreCase = true)
                                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                            .background(if (trackPlaying) playingTint else ink.copy(alpha = 34f / 255f))
                                            .clickable { playSpotifyPlaylistTrack(track) }.padding(horizontal = 12.dp, vertical = if (classic) 4.dp else 10.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            AsyncImage(
                                                model = track.album?.images?.maxByOrNull { (it.width ?: 0) * (it.height ?: 0) }?.url,
                                                contentDescription = null,
                                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(9.dp)),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                                Text(track.name, color = if (trackPlaying) accent else ink,
                                                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(if (trackPlaying) "СЕЙЧАС ИГРАЕТ · " + track.artists.joinToString(", ") { it.name }
                                                    else track.artists.joinToString(", ") { it.name },
                                                    color = ink.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Icon(if (trackPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (trackPlaying) "Сейчас играет" else "Найти на YouTube Music",
                                                tint = accent)
                                        }
                                    }
                                } else if (selectedSpotifyAlbum != null) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Text(selectedSpotifyAlbum?.name.orEmpty(), color = ink,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.weight(1f))
                                            TextButton(onClick = {
                                                selectedSpotifyAlbum = null
                                                spotifyAlbumTracks = emptyList()
                                            }) { Text("Закрыть", color = ink) }
                                        }
                                    }
                                    if (spotifyAlbumLoading) {
                                        item(span = { GridItemSpan(maxLineSpan) }) {
                                            CircularProgressIndicator(Modifier.size(20.dp), color = ink,
                                                strokeWidth = 2.dp)
                                        }
                                    }
                                    items(spotifyAlbumTracks, key = { "spotify_album_track_${it.id}" },
                                        span = { GridItemSpan(maxLineSpan) }) { track ->
                                        val trackPlaying = isPlaying && currentTitle.equals(track.name, ignoreCase = true)
                                        Row(
                                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                                .background(if (trackPlaying) playingTint else ink.copy(alpha = 34f / 255f))
                                                .clickable { playSpotifyAlbumTrack(track) }
                                                .padding(horizontal = 12.dp, vertical = if (classic) 4.dp else 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = track.album?.images?.maxByOrNull { (it.width ?: 0) * (it.height ?: 0) }?.url,
                                                contentDescription = null,
                                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(9.dp)),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                                Text(track.name, color = if (trackPlaying) accent else ink,
                                                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(if (trackPlaying) "СЕЙЧАС ИГРАЕТ · " + track.artists.joinToString(", ") { it.name }
                                                    else track.artists.joinToString(", ") { it.name },
                                                    color = ink.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Icon(if (trackPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (trackPlaying) "Сейчас играет" else "Найти на YouTube Music",
                                                tint = accent)
                                        }
                                    }
                                }
                            }
                            itemsIndexed(displayedTracks, key = { _, track -> track.pageUrl }) { index, track ->
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth().animateItem().fadeInOnAppear(index),
                                    shape = RoundedCornerShape(20.dp),
                                    backgroundColor = if (selectedTab == 2) ink.copy(alpha = 42f / 255f) else ink.copy(alpha = 31f / 255f),
                                    borderColor = if (selectedTab == 2) ink.copy(alpha = 64f / 255f) else ink.copy(alpha = 38f / 255f),
                                    onClick = {
                                        if (resolvingTrackId == null) {
                                            startTrack(track, displayedTracks, index)
                                        }
                                    }
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))) {
                                            AsyncImage(
                                                model = track.thumbnailUrl, contentDescription = "Обложка ${track.title}",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                        }
                                        Text(
                                            track.title, modifier = Modifier.padding(top = 10.dp), color = ink,
                                            fontWeight = FontWeight.Bold, maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            track.artist, modifier = Modifier.padding(top = 2.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ink.copy(alpha = 0.72f), maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val alreadyQueued = playbackQueue.any { it.id == track.id }
                                        if (activeFlow == null) TextButton(
                                            onClick = { addTrackToQueue(track) },
                                            enabled = !alreadyQueued,
                                            modifier = Modifier.padding(top = 2.dp)
                                        ) {
                                            if (alreadyQueued) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("В очереди", color = accent, style = MaterialTheme.typography.labelMedium)
                                            } else {
                                                Text("＋ В очередь", color = accent, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.size(24.dp))
                Text(if (selectedTab == 1) "МОЯ МУЗЫКА" else "КОЛЛЕКЦИЯ",
                    color = accent,
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(if (selectedTab == 1) "Библиотека" else "Избранное",
                    color = ink, style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
                if (selectedTab == 2) {
                    val downloadableFavorites = favoriteTracks.distinctBy { it.id }.filterNot { it.isLocalAudio() }
                    val downloadedIds = offlineTracks.mapTo(mutableSetOf()) { it.id }
                    val downloadedCount = downloadableFavorites.count { it.id in downloadedIds }
                    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${favoriteTracks.size} сохранённых композиций", style = MaterialTheme.typography.bodyMedium,
                                color = ink.copy(alpha = 0.70f))
                            if (favoritesDownloadRunning) {
                                val currentProgress = favoritesDownloadCurrentId?.let { offlineProgress[it] } ?: 0f
                                val progress = ((favoritesDownloadProcessed + currentProgress) / favoritesDownloadTotal.coerceAtLeast(1)).coerceIn(0f, 1f)
                                Text("Загрузка: $favoritesDownloadProcessed из $favoritesDownloadTotal · ${(progress * 100).toInt()}%",
                                    color = accent, style = MaterialTheme.typography.labelSmall)
                            } else if (downloadedCount > 0) {
                                Text("Загружено: $downloadedCount из ${downloadableFavorites.size}", color = accent,
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (downloadableFavorites.isNotEmpty() || favoritesDownloadRunning) {
                            val allSaved = downloadableFavorites.isNotEmpty() && downloadedCount == downloadableFavorites.size
                            TextButton(
                                onClick = { downloadAllFavorites() },
                                enabled = !favoritesDownloadRunning && !allSaved && controller != null
                            ) {
                                if (favoritesDownloadRunning) {
                                    CircularProgressIndicator(Modifier.size(16.dp), color = accent, strokeWidth = 2.dp)
                                } else {
                                    Icon(if (allSaved) Icons.Rounded.Check else Icons.Rounded.FileDownload,
                                        contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(when {
                                    favoritesDownloadRunning -> "Загрузка…"
                                    allSaved -> "Скачано"
                                    else -> "Скачать всё"
                                },
                                    color = accent, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }
                if (selectedTab == 1 && selectedLibraryPlaylist == null && !selectedLocalFiles &&
                    selectedYandexCollection == null && selectedSpotifyPlaylist == null &&
                    selectedSpotifyAlbum == null && !selectedSpotifySavedTracks) {
                    LibrarySections(section, ink, accent) { section = it }
                }
                if (selectedTab == 1 && !unified && !selectedLocalFiles && selectedYandexCollection == null && selectedSpotifyPlaylist == null && selectedSpotifyAlbum == null && !selectedSpotifySavedTracks) {
                    if (accountCookie.isBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(actionGradient)
                                .pressClickable { showGoogleLogin = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Войти через Google и загрузить библиотеку", color = ink, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (accountLoading) {
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = ink)
                            Spacer(Modifier.width(8.dp))
                            Text("Синхронизация библиотеки…", style = MaterialTheme.typography.bodySmall, color = ink)
                        }
                    }
                    accountError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp))
                    }
                }
                if (!unified && displayedTracks.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(ink.copy(alpha = 0.2f))
                                .border(1.dp, ink.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
                                .pressClickable(enabled = resolvingTrackId == null) {
                                    startTrack(displayedTracks.first(), displayedTracks, 0)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accent)
                                Spacer(Modifier.width(6.dp))
                                Text("Воспроизвести", color = ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(ink.copy(alpha = 0.2f))
                                .border(1.dp, ink.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
                                .pressClickable(enabled = resolvingTrackId == null) {
                                    val shuffled = displayedTracks.shuffled()
                                    startTrack(shuffled.first(), shuffled, 0)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = accent)
                                Spacer(Modifier.width(6.dp))
                                Text("Перемешать", color = ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
                if (selectedTab == 1 && section == LibrarySection.PLAYLISTS) {
                    Playlists(ink, wave = { seedFlow(it) }) { tracks, index -> startTrack(tracks[index], tracks, index) }
                } else if (selectedTab == 1 && section == LibrarySection.STATS) {
                    ListeningStats(ink)
                } else if (unified) {
                    val cachedMatch: (HubSong) -> YouTubeTrack? = { song ->
                        song.spotify?.let { SpotifyConnectionManager.getCachedYouTubeTrack(context, it.id) }
                            ?: song.yandex?.let { YandexConnectionManager.match(context, it.id) }
                    }
                    val songs = if (historyOpen) remember(history) { history.map { HubSong(it, "") } }
                    else androidx.compose.runtime.produceState<List<HubSong>>(emptyList(),
                        localAudioTracks, localAudioGranted, offlineTracks, favoriteTracks, spotifySavedTracks, yandexLibrary) {
                        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            hubSongs(if (localAudioGranted) localAudioTracks else emptyList(), offlineTracks,
                                favoriteTracks, spotifySavedTracks, yandexLibrary, cachedMatch)
                        }
                    }.value
                    androidx.compose.runtime.key(section) {
                        HubLibraryContent(
                            songs = songs,
                            ink = ink, accent = accent,
                            clear = if (historyOpen) ({
                                history = emptyList()
                                historyPrefs.edit { clear() }
                            }) else null,
                            cached = cachedMatch,
                            resolve = { song ->
                                song.spotify?.let { findSpotifyYouTubeTrack(it) } ?: song.yandex?.let { findYandexMatch(it) }
                            },
                            search = { repository.searchSongs(it) },
                            save = { song, track ->
                                song.spotify?.let { SpotifyConnectionManager.saveYouTubeMatch(context, it.id, track) }
                                song.yandex?.let { YandexConnectionManager.saveMatch(context, it.id, track) }
                            },
                            play = { track, queue -> startTrack(track, queue, queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)) }
                        )
                    }
                } else if (displayedTracks.isEmpty() && selectedTab != 1) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            when {
                                selectedTab == 1 && accountCookie.isBlank() -> "Войдите в YouTube Music, чтобы загрузить свои плейлисты."
                                selectedTab == 1 -> "В подключённых аккаунтах пока нет плейлистов, альбомов или сохранённых треков."
                                else -> "Здесь появятся треки, добавленные в избранное."
                            },
                            color = ink.copy(alpha = 0.70f)
                        )
                    }
                } else {
                    CollectionTracks()
                }
            }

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
                .padding(horizontal = if (classic) 12.dp else 20.dp)
                .then(if (selectedTab == 0) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
                when (selectedTab) {
                    0 -> HomeTab()
                    4 -> DownloadsTab()
                    3 -> SettingsTab()
                    else -> LibraryTab()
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
                    context.getSharedPreferences("youtube_music_account", 0).edit {
                        putString("cookie", cookie)
                        putString("visitor_data", visitorData)
                        putString("data_sync_id", dataSyncId)
                    }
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

    if (yandexShowLogin) {
        AlertDialog(
            onDismissRequest = { yandexShowLogin = false },
            title = { Text("Подключить Яндекс Музыку") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Перед подключением Яндекс Музыки отключите VPN, если он включён.", style = MaterialTheme.typography.bodySmall)
                    val code = yandexCode
                    if (yandexLoginError != null) {
                        Text(yandexLoginError.orEmpty(), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { yandexLoginAttempt++ }) { Text("Повторить") }
                    } else if (code == null) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                        Text("Получаем код устройства…")
                    } else {
                        Text("Откройте ya.ru/device и подтвердите вход с помощью кода:")
                        Text(code.code, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = {
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Яндекс", code.code))
                        }) { Text("Копировать код") }
                        Text("Ожидаем подтверждение…")
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = yandexCode != null, onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, "https://ya.ru/device".toUri()))
                }) { Text("Открыть Яндекс") }
            },
            dismissButton = { TextButton(onClick = { yandexShowLogin = false }) { Text("Отмена") } }
        )
    }

    if (showSpotifyLogin) {
        Dialog(
            onDismissRequest = { showSpotifyLogin = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(20.dp),
                color = if (classic || flowTheme) panel else Color(0xFF111318)
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Вход в Spotify", color = ink, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = { showSpotifyLogin = false }) {
                            Text("Закрыть", color = ink)
                        }
                    }
                    SpotifyLoginWebView(modifier = Modifier.weight(1f)) { spDc, spKey ->
                        showSpotifyLogin = false
                        spotifyLoading = true
                        spotifyError = null
                        scope.launch {
                            runCatching {
                                SpotifyConnectionManager.connect(context, spDc, spKey)
                            }.onSuccess { connection ->
                                spotifyAccountName = connection.accountName
                                spotifyPlaylists = connection.playlists
                                spotifyAlbums = connection.albums
                                spotifySavedTracks = connection.savedTracks
                                spotifyLikedSongsCount = connection.likedSongsCount
                            }.onFailure { error ->
                                spotifyError = error.message ?: "Не удалось подключить Spotify."
                                Log.w("MusicHubSpotify", "Spotify connection failed", error)
                            }
                            spotifyLoading = false
                        }
                    }
                }
            }
        }
    }

    val wave = activeFlow
    if (showFlowInfo && wave != null) {
        FlowNowPlaying(wave, currentTitle, currentArtist, queueIndex == playbackQueue.lastIndex,
            dismiss = { showFlowInfo = false },
            leave = { exitFlow() },
            feedback = { more ->
                playbackQueue.getOrNull(queueIndex)?.let { track ->
                    applyFlowFeedback(wave.feedback(track, more))
                    showFlowInfo = false
                    Toast.makeText(context, if (more) "Будем чаще подбирать похожую музыку"
                        else "Трек скрыт в HUB Flow", Toast.LENGTH_SHORT).show()
                }
            },
            busy = flowJob != null || resolvingTrackId != null || controller == null,
            apply = { launchFlow(it, uninterrupted = true) },
            seed = { seedCurrent(it) })
    } else if (showQueueDialog && wave == null) {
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
                            if (activeSpotifyCollectionKey?.startsWith("yandex:") == true) {
                                yandexProgress?.let { Text(it, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary) }
                            }
                        }
                         IconButton(onClick = { showQueueDialog = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Продолжать после конца очереди", Modifier.weight(1f))
                        androidx.compose.material3.Switch(continuous, onCheckedChange = {
                            continuous = it
                            libraryDisplayPrefs.edit { putBoolean("continuous", it) }
                        })
                    }
                    if (playbackQueue.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Очередь пока пуста", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(state = queueListState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(playbackQueue, key = { index, track -> "queue_${index}_${track.id}" }) { index, track ->
                                Row(
                                    Modifier.fillMaxWidth().animateItem()
                                        .background(
                                            if (index == queueIndex) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable(enabled = resolvingTrackId == null) {
                                            showQueueDialog = false
                                            startTrack(track, playbackQueue, index, spotifyCollectionKey = activeSpotifyCollectionKey?.takeIf { it.startsWith("yandex:") || it == "hub-flow" })
                                        }.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(model = track.thumbnailUrl, contentDescription = null,
                                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                        Text(track.title, maxLines = 1, color = ink, fontWeight = FontWeight.SemiBold)
                                        Text(track.artist, maxLines = 1, style = MaterialTheme.typography.bodySmall,
                                            color = ink)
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
                                            Text("⠿", color = ink.copy(alpha = 0.75f),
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

    // Fixed full-screen backdrop behind the sheet: it fades in place instead of riding up with the sheet.
    AnimatedVisibility(
        visible = showFullPlayer && currentTitle.isNotBlank(),
        modifier = Modifier.fillMaxSize(),
        enter = fadeIn(tween(380)),
        exit = fadeOut(tween(320))
    ) {
        when {
            flowTheme -> FlowBackdrop(player = true, playing = isPlaying)
            classic -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            else -> PlayerBackdrop(currentArtwork, Modifier.fillMaxSize())
        }
    }

    if (showFullPlayer && currentTitle.isNotBlank()) {
        val canGoBack = queueOffset(-1) != null && resolvingTrackId == null
        val canGoForward = (queueOffset(1) != null || activeFlow != null) && resolvingTrackId == null
        ModalBottomSheet(
            onDismissRequest = { showFullPlayer = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = Color.Transparent,
            dragHandle = { Box(modifier = Modifier.padding(vertical = 8.dp).size(width = 42.dp, height = 5.dp).background(ink.copy(alpha = 0.65f), RoundedCornerShape(50))) }
        ) {
            Box(Modifier.fillMaxWidth().fillMaxHeight()) {
                Column(Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 24.dp).padding(top = 30.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    StaggerIn(0) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            PlayerIconButton(onClick = { showFullPlayer = false }, size = 44.dp) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Свернуть плеер",
                                    tint = ink, modifier = Modifier.size(32.dp))
                            }
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                if (wave == null) StartFlowButton { seedCurrent(it) }
                            }
                            if (currentVideoUrl != null) {
                                PlayerIconButton(onClick = { videoEnabled = !videoEnabled }, size = 44.dp) {
                                    Icon(if (videoEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                        contentDescription = if (videoEnabled) "Отключить клип" else "Включить клип",
                                        tint = ink, modifier = Modifier.size(24.dp))
                                }
                            } else Spacer(Modifier.size(44.dp))
                            AddSongButton(ink) { playbackQueue.getOrNull(queueIndex) }
                            if (wave != null) FlowBadge { showFlowInfo = true }
                            else PlayerIconButton(onClick = { showQueueDialog = true }, size = 44.dp) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Очередь воспроизведения",
                                    tint = ink, modifier = Modifier.size(26.dp))
                            }
                        }
                    }
                    // The cover takes whatever height is left, so small screens never overflow.
                    StaggerIn(1, Modifier.weight(1f)) {
                        FullPlayerSwipeArea(
                            trackId = playbackQueue.getOrNull(queueIndex)?.id,
                            queueIndex = queueIndex,
                            canGoBack = canGoBack,
                            canGoForward = canGoForward,
                            onSkip = { playQueueOffset(it) }
                        ) { artworkModifier ->
                            if (clipPlayer != null) {
                                AndroidView(
                                    factory = { viewContext -> PlayerView(viewContext).apply {
                                        player = clipPlayer
                                        useController = false
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                                    } },
                                    update = { it.player = clipPlayer },
                                    modifier = Modifier.fillMaxWidth().fillMaxHeight()
                                )
                            } else PlayerArtwork(currentArtwork, isPlaying, artworkModifier)
                        }
                    }
                    StaggerIn(2) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            if (classic) Column(Modifier.weight(1f)) {
                                Text(currentTitle, color = ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text(currentArtist, color = ink.copy(alpha = 0.7f))
                            } else AnimatedTrackInfo(currentTitle, currentArtist, Modifier.weight(1f))
                            val activeTrack = playbackQueue.getOrNull(queueIndex)
                            if (activeTrack != null && !activeTrack.isLocalAudio()) {
                                val downloaded = offlineTracks.any { it.id == activeTrack.id }
                                val downloading = downloadingTracks[activeTrack.id] == true
                                IconButton(onClick = { downloadTrack(activeTrack) }, enabled = !downloaded && !downloading) {
                                    if (downloading) {
                                        val progress = offlineProgress[activeTrack.id] ?: 0f
                                        Text("${(progress * 100).toInt()}%", color = accent, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                    else if (downloaded) Icon(Icons.Rounded.Check, contentDescription = "Загружено", tint = accent)
                                    else Icon(Icons.Rounded.FileDownload, contentDescription = "Скачать", tint = accent, modifier = Modifier.size(28.dp))
                                }
                            }
                            val activeIsLiked = activeTrack != null && favoriteTracks.any { it.id == activeTrack.id }
                            if (activeTrack?.isLocalAudio() != true) LikeButton(liked = activeIsLiked, onClick = {
                            val active = activeTrack ?: return@LikeButton
                            val shouldLike = !activeIsLiked
                            val previousFavorites = favoriteTracks
                            favoriteTracks = if (shouldLike) listOf(active) + previousFavorites.filterNot { it.id == active.id } else previousFavorites.filterNot { it.id == active.id }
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
                    StaggerIn(3) {
                        Column(Modifier.fillMaxWidth()) {
                            val active = controller
                            val id = active?.currentMediaItem?.mediaId.orEmpty()
                            WaveformSeekBar(
                                trackId = id,
                                position = currentPosition,
                                duration = duration,
                                buffered = bufferedPosition,
                                enabled = id.isNotEmpty() && duration > 0 && active?.isCurrentMediaItemSeekable == true,
                                onSeek = { target ->
                                    if (active != null && active.currentMediaItem?.mediaId == id) {
                                        active.seekTo(target)
                                        currentPosition = target
                                    }
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    StaggerIn(4) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically) {
                            RepeatButton(if (wave != null && trackRepeat == TrackRepeat.ALL) TrackRepeat.OFF else trackRepeat,
                                flow = wave != null, ink = ink, onChange = ::setTrackRepeat)
                            PlayerIconButton(
                                modifier = Modifier.weight(1f, fill = false),
                                onClick = { playQueueOffset(-1) },
                                enabled = canGoBack,
                                size = 64.dp
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Предыдущий трек",
                                    tint = ink, modifier = Modifier.size(38.dp))
                            }
                            PlayPauseButton(
                                isPlaying = isPlaying,
                                onClick = { if (controller?.isPlaying == true) controller?.pause() else controller?.play() }
                            )
                            PlayerIconButton(
                                modifier = Modifier.weight(1f, fill = false),
                                onClick = { playQueueOffset(1) },
                                enabled = canGoForward,
                                size = 64.dp
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Следующий трек",
                                    tint = ink, modifier = Modifier.size(38.dp))
                            }
                            SleepTimerButton(ink)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    StaggerIn(5) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(if (wave != null) wave.label else "В очереди · ${if (queueIndex >= 0) queueIndex + 1 else 0} / ${playbackQueue.size}",
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge,
                                color = ink.copy(alpha = 0.72f))
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
    }
}

}
}

@androidx.compose.runtime.Composable
private fun LibrarySectionHeader(label: String, expanded: Boolean, onToggle: () -> Unit) {
    val ink = appearanceInk()
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onToggle)
        .padding(horizontal = 4.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f))
        Icon(if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (expanded) "Свернуть" else "Развернуть", tint = ink)
    }
}

@androidx.compose.runtime.Composable
private fun LibraryCollectionContent(imageUrl: String?, title: String, subtitle: String, typeLabel: String, listMode: Boolean) {
    val ink = appearanceInk()
    val accent = appearanceAccent()
    val classic = LocalHubAppearance.current.classic
    if (listMode) {
        Row(Modifier.fillMaxWidth().padding(horizontal = if (classic) 8.dp else 10.dp, vertical = if (classic) 4.dp else 9.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(model = imageUrl, contentDescription = null, modifier = (if (classic) Modifier.size(width = 66.dp, height = 46.dp) else Modifier.size(64.dp)).clip(RoundedCornerShape(11.dp)),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, maxLines = 1, color = ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, overflow = TextOverflow.Ellipsis)
                if (!classic) Text(typeLabel, color = accent, style = MaterialTheme.typography.labelSmall)
                Text(if (classic) "$typeLabel · $subtitle" else subtitle, maxLines = 1, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.72f), overflow = TextOverflow.Ellipsis)
            }
        }
    } else {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))) {
                AsyncImage(model = imageUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            }
            Text(title, maxLines = 1, color = ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 10.dp), overflow = TextOverflow.Ellipsis)
            Text(typeLabel, color = accent, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, maxLines = 1, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.72f),
                modifier = Modifier.padding(top = 2.dp), overflow = TextOverflow.Ellipsis)
        }
    }
}

@androidx.compose.runtime.Composable
private fun SettingsContent(
    appearance: HubAppearance,
    onAppearanceChange: (HubAppearance) -> Unit,
    crossfadeSeconds: Int,
    onCrossfadeChange: (Int) -> Unit,
    libraryListView: Boolean,
    onLibraryListViewChange: (Boolean) -> Unit,
    yandexConnected: Boolean,
    yandexLibrary: YandexLibrary?,
    yandexLoading: Boolean,
    yandexError: String?,
    onConnectYandex: () -> Unit,
    onRefreshYandex: () -> Unit,
    onDisconnectYandex: () -> Unit,
    youtubeMusicConnected: Boolean,
    youtubeMusicAccountName: String,
    spotifyConnected: Boolean,
    spotifyAccountName: String,
    spotifyPlaylists: List<SpotifyPlaylist>,
    spotifyAlbums: List<SpotifyAlbum>,
    spotifyLikedSongsCount: Int,
    spotifyLoading: Boolean,
    spotifyIndexingProgress: String?,
    spotifyError: String?,
    onConnectSpotify: () -> Unit,
    onRefreshSpotify: () -> Unit,
    onLogoutSpotify: () -> Unit,
    accountLoading: Boolean,
    accountError: String?,
    onConnectYouTubeMusic: () -> Unit,
    onRefreshYouTubeMusic: () -> Unit,
    onLogoutYouTubeMusic: () -> Unit,
    appVersion: String,
    updateStatus: String,
    updateAvailable: AppUpdateInfo?,
    updateDownloading: Boolean,
    updateChecking: Boolean,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    onClearCache: () -> Unit
) {
    val context = LocalContext.current
    val ink = appearanceInk()
    val accent = appearanceAccent()
    val services = listOf(
        "VK Музыка" to "Треки и плейлисты",
        "Apple Music" to "Музыкальная библиотека",
        "Deezer" to "Музыка и рекомендации",
        "SoundCloud" to "Независимая музыка и миксы"
    )
    val glassBackground = ink.copy(alpha = 36f / 255f)
    val glassBorder = ink.copy(alpha = 0.2f)

    Column(Modifier.fillMaxSize().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("НАСТРОЙКИ", color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text("Настройки приложения", color = ink, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            item {
                Text("ТЕМА ОФОРМЛЕНИЯ", style = MaterialTheme.typography.labelMedium, color = ink, fontWeight = FontWeight.Bold)
                Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HubAppearance.entries.forEach { option ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onAppearanceChange(option) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (!appearance.classic) ink.copy(alpha = 36f / 255f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (appearance == option) accent else ink.copy(alpha = 0.15f))
                        ) {
                            val preview = option == HubAppearance.FLOW
                            Row(Modifier.then(if (preview) Modifier.background(flowGradient) else Modifier)
                                .padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(option.label, color = if (preview) Color.White else ink, modifier = Modifier.weight(1f))
                                if (preview) FlowWave(Modifier.padding(end = 10.dp).size(72.dp, 24.dp), bars = 24)
                                if (appearance == option) Icon(Icons.Rounded.Check, null, tint = accent)
                            }
                        }
                    }
                }
            }
            item { LauncherIconPicker(ink, accent) }
            if (!appearance.classic) item {
                Text("ВИД БИБЛИОТЕКИ", style = MaterialTheme.typography.labelMedium,
                    color = ink.copy(alpha = 0.62f), fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp))
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    backgroundColor = glassBackground, borderColor = glassBorder) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("Отображение коллекций", color = ink, fontWeight = FontWeight.SemiBold)
                        Text("Выберите, как показывать плейлисты и альбомы", color = ink.copy(alpha = 0.66f),
                            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 3.dp, bottom = 10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(false, true).forEach { mode ->
                                val label = if (mode) "Список" else "Плитки"
                                Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                    .background(if (libraryListView == mode) ink.copy(alpha = 0.2f) else ink.copy(alpha = 20f / 255f))
                                    .border(1.dp, if (libraryListView == mode) accent else glassBorder, RoundedCornerShape(12.dp))
                                    .pressClickable { onLibraryListViewChange(mode) }.padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center) {
                                    Text(label, color = ink, fontWeight = if (libraryListView == mode) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Text("ВОСПРОИЗВЕДЕНИЕ", style = MaterialTheme.typography.labelMedium,
                    color = ink.copy(alpha = 0.62f), fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp))
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    backgroundColor = glassBackground, borderColor = glassBorder) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Crossfade", color = ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(if (crossfadeSeconds == 0) "Выкл." else "$crossfadeSeconds сек.", color = accent)
                        }
                        Text("Плавное наложение конца трека на начало следующего",
                            style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.68f))
                        listOf(listOf(0, 2, 4, 6), listOf(8, 10, 12)).forEach { values ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                values.forEach { seconds ->
                                    Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                        .background(if (crossfadeSeconds == seconds) accent.copy(alpha = 0.18f) else ink.copy(alpha = 0.078f))
                                        .border(1.dp, if (crossfadeSeconds == seconds) accent else glassBorder, RoundedCornerShape(12.dp))
                                        .pressClickable { onCrossfadeChange(seconds) }.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center) {
                                        Text(if (seconds == 0) "Выкл." else "$seconds с", color = ink,
                                            style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                                if (values.size == 3) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            item {
                Text("МУЗЫКАЛЬНЫЕ СЕРВИСЫ", style = MaterialTheme.typography.labelMedium,
                    color = ink.copy(alpha = 0.62f), fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    backgroundColor = glassBackground,
                    borderColor = glassBorder
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MusicNote, null, tint = accent,
                                modifier = Modifier.size(28.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text("YouTube Music", color = ink, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (youtubeMusicConnected) youtubeMusicAccountName.ifBlank { "Аккаунт подключён" }
                                    else "Подключить аккаунт Google",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ink.copy(alpha = 0.68f)
                                )
                            }
                            Text(if (youtubeMusicConnected) "Подключён" else "Не подключён",
                                color = accent,
                                style = MaterialTheme.typography.labelMedium)
                        }
                        if (youtubeMusicConnected) {
                            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = onRefreshYouTubeMusic, enabled = !accountLoading) {
                                    if (accountLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    else Text("Обновить", color = ink)
                                }
                                TextButton(onClick = onLogoutYouTubeMusic, enabled = !accountLoading) {
                                    Text("Выйти", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        } else {
                            Box(
                                Modifier.fillMaxWidth().padding(top = 10.dp).height(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ink.copy(alpha = 38f / 255f))
                                    .border(1.dp, glassBorder, RoundedCornerShape(14.dp))
                                    .pressClickable(onClick = onConnectYouTubeMusic),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Подключить Google", color = ink, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        accountError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    backgroundColor = glassBackground,
                    borderColor = glassBorder
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MusicNote, null, tint = Color(0xFF1DB954),
                                modifier = Modifier.size(28.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text("Spotify", color = ink, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (spotifyConnected) spotifyAccountName else "Импорт плейлистов и любимых треков",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ink.copy(alpha = 0.68f)
                                )
                            }
                            Text(if (spotifyConnected) "Подключён" else "Не подключён",
                                color = if (spotifyConnected) Color(0xFF1DB954) else ink.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelMedium)
                        }
                        if (spotifyConnected) {
                            Text("Плейлистов: ${spotifyPlaylists.size} · Альбомов: ${spotifyAlbums.size} · Сохранённых треков: $spotifyLikedSongsCount",
                                color = ink.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 8.dp))
                            if (spotifyPlaylists.isNotEmpty()) {
                                Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                    spotifyPlaylists.take(5).forEach { playlist ->
                                        Text(
                                            playlist.name,
                                            color = ink.copy(alpha = 0.88f),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            modifier = Modifier.padding(vertical = 3.dp)
                                        )
                                    }
                                    if (spotifyPlaylists.size > 5) {
                                        Text("+ ещё ${spotifyPlaylists.size - 5}",
                                            color = ink.copy(alpha = 0.58f),
                                            style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = onRefreshSpotify, enabled = !spotifyLoading) {
                                    if (spotifyLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    else Text("Обновить", color = ink)
                                }
                                TextButton(onClick = onLogoutSpotify, enabled = !spotifyLoading) {
                                    Text("Отключить", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        } else {
                            Box(
                                Modifier.fillMaxWidth().padding(top = 10.dp).height(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF1DB954))
                                    .pressClickable(onClick = onConnectSpotify),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (spotifyLoading) "Подключение…" else "Войти через Spotify",
                                    color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                        spotifyIndexingProgress?.let {
                            Text(it, color = ink.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 6.dp))
                        }
                        spotifyError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    backgroundColor = glassBackground, borderColor = glassBorder) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MusicNote, null, tint = Color(0xFFFFCC00), modifier = Modifier.size(28.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text("Яндекс Музыка", color = ink, fontWeight = FontWeight.SemiBold)
                                Text(if (yandexConnected) yandexLibrary?.name ?: "Аккаунт подключён" else "Импорт музыкальной библиотеки",
                                    color = ink.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (yandexConnected) {
                            Text("${yandexLibrary?.collections?.size ?: 0} коллекций · ${yandexLibrary?.collections?.sumOf { it.tracks.size } ?: 0} треков",
                                color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            Row {
                                TextButton(onClick = onRefreshYandex, enabled = !yandexLoading) {
                                    if (yandexLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    else Text("Обновить", color = ink)
                                }
                                TextButton(onClick = onDisconnectYandex, enabled = !yandexLoading) { Text("Отключить", color = MaterialTheme.colorScheme.error) }
                            }
                        } else TextButton(onClick = onConnectYandex) { Text("Подключить Яндекс Музыку", color = accent) }
                        Text("Для подключения аккаунта и обновления библиотеки отключите VPN, если он включён. После подключения для прослушивания можно снова включить VPN.",
                            color = ink.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                        yandexError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            items(services) { service ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    backgroundColor = glassBackground,
                    borderColor = glassBorder,
                    onClick = {
                        Toast.makeText(context, service.first + " появится в будущих обновлениях", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MusicNote, null, tint = ink.copy(alpha = 0.82f), modifier = Modifier.size(26.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(service.first, color = ink, fontWeight = FontWeight.Medium)
                            Text(service.second, style = MaterialTheme.typography.bodySmall,
                                color = ink.copy(alpha = 0.66f))
                        }
                        Text("Скоро", color = accent,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            item {
                Text("ХРАНИЛИЩЕ", style = MaterialTheme.typography.labelMedium,
                    color = ink.copy(alpha = 0.62f), fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    backgroundColor = glassBackground,
                    borderColor = glassBorder
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Кэш обложек", color = ink, fontWeight = FontWeight.SemiBold)
                            Text("Удалить сохранённые изображения и освободить место",
                                style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.66f))
                        }
                        TextButton(onClick = onClearCache) { Text("Очистить", color = ink) }
                    }
                }
            }
            item {
                Text("ОБНОВЛЕНИЯ", style = MaterialTheme.typography.labelMedium,
                    color = ink.copy(alpha = 0.62f), fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    backgroundColor = glassBackground,
                    borderColor = glassBorder
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Music HUB", color = ink, fontWeight = FontWeight.SemiBold)
                                Text("Установлена версия $appVersion",
                                    style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.66f))
                            }
                            Text(if (updateAvailable != null) "Доступно" else "Актуально",
                                color = accent,
                                style = MaterialTheme.typography.labelMedium)
                        }
                        Text("Перед проверкой и скачиванием обновлений отключите VPN, если он включён.",
                            style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.72f),
                            modifier = Modifier.padding(top = 8.dp))
                        Text(updateStatus, style = MaterialTheme.typography.bodySmall,
                            color = ink.copy(alpha = 0.66f), modifier = Modifier.padding(top = 6.dp))
                        TextButton(onClick = onCheckUpdates, enabled = !updateChecking && !updateDownloading,
                            modifier = Modifier.padding(top = 4.dp)) {
                            if (updateChecking) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Проверяем…", color = ink)
                            } else {
                                Text("Проверить обновление", color = ink)
                            }
                        }
                        updateAvailable?.let { available ->
                            Text("Новая версия: " + available.versionName, color = ink, modifier = Modifier.padding(top = 8.dp))
                            if (available.changelog.isNotBlank()) Text(available.changelog,
                                style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.66f),
                                modifier = Modifier.padding(top = 4.dp))
                            TextButton(onClick = onInstallUpdate, enabled = !updateDownloading) {
                                if (updateDownloading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Text("Установить обновление", color = ink)
                            }
                        }
                    }
                }
            }
            item {
                Text("О ПРИЛОЖЕНИИ", style = MaterialTheme.typography.labelMedium,
                    color = ink.copy(alpha = 0.62f), fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    backgroundColor = glassBackground,
                    borderColor = glassBorder
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("Music HUB", color = ink, fontWeight = FontWeight.SemiBold)
                        Text("Музыка без границ",
                            style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.66f))
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun WaveformSeekBar(
    trackId: String,
    position: Long,
    duration: Long,
    buffered: Long,
    enabled: Boolean,
    onSeek: (Long) -> Unit
) {
    val ink = appearanceInk()
    val accent = appearanceAccent()
    val seek by rememberUpdatedState(onSeek)
    val context = LocalContext.current
    val flowTheme = LocalHubAppearance.current == HubAppearance.FLOW
    val waveform = remember(trackId, duration) { TrackWaveform.forTrack(trackId, duration) }
    var analysisFinished by remember(waveform) { mutableStateOf(false) }
    LaunchedEffect(waveform) {
        if (trackId.startsWith("local:") && duration > 0) {
            waveform.analyzeLocal(context.applicationContext)
            analysisFinished = true
        }
    }
    val levels = remember(waveform, position, analysisFinished) { waveform.snapshot() }
    var preview by remember(trackId, duration, enabled) { mutableFloatStateOf(-1f) }
    val played = if (preview >= 0f) preview else if (duration > 0) {
        (position.toFloat() / duration).coerceIn(0f, 1f)
    } else 0f
    val loaded = if (duration > 0) (buffered.toFloat() / duration).coerceIn(0f, 1f) else 0f
    fun jump(fraction: Float) {
        if (enabled) seek((fraction.coerceIn(0f, 1f).toDouble() * duration).toLong())
    }
    Canvas(
        Modifier.fillMaxWidth().height(48.dp)
            .semantics {
                contentDescription = "Перемотка трека"
                progressBarRangeInfo = ProgressBarRangeInfo(played, 0f..1f)
                if (enabled) setProgress { jump(it); true }
            }
            .pointerInput(trackId, duration, enabled) {
                if (enabled) detectTapGestures { jump(it.x / size.width) }
            }
            .pointerInput(trackId, duration, enabled) {
                if (enabled) detectHorizontalDragGestures(
                    onDragStart = { preview = (it.x / size.width).coerceIn(0f, 1f) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        preview = (change.position.x / size.width).coerceIn(0f, 1f)
                    },
                    onDragCancel = { preview = -1f },
                    onDragEnd = {
                        if (preview >= 0f) jump(preview)
                        preview = -1f
                    }
                )
            }
    ) {
        val count = (size.width / 4.dp.toPx()).toInt().coerceIn(1, 256)
        val pitch = size.width / count
        val middle = size.height / 2f
        for (i in 0 until count) {
            var peak = 0
            for (j in i * levels.size / count until (i + 1) * levels.size / count) {
                peak = maxOf(peak, levels[j])
            }
            val x = pitch * (i + 0.5f)
            val half = 1.5.dp.toPx() + peak * 0.18.dp.toPx()
            val color = when {
                flowTheme && x <= played * size.width ->
                    androidx.compose.ui.graphics.lerp(FlowLilac, FlowAqua, x / size.width)
                x <= played * size.width -> accent
                x <= loaded * size.width -> ink.copy(alpha = 0.58f)
                else -> ink.copy(alpha = 0.24f)
            }
            drawLine(color, Offset(x, middle - half), Offset(x, middle + half),
                strokeWidth = pitch * 0.6f, cap = StrokeCap.Round)
        }
        val x = played * size.width
        drawLine(accent, Offset(x, 3.dp.toPx()), Offset(x, size.height - 3.dp.toPx()),
            strokeWidth = if (preview >= 0f) 4.dp.toPx() else 2.dp.toPx(), cap = StrokeCap.Round)
    }
    val shown = if (preview >= 0) (preview.toDouble() * duration).toLong() else position
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatDuration(shown / 1000), style = MaterialTheme.typography.labelSmall,
            color = if (preview >= 0) accent else ink.copy(alpha = 0.78f))
        Text(formatDuration((duration - shown).coerceAtLeast(0L) / 1000),
            style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.78f))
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
    val classic = LocalHubAppearance.current.classic
    val ink = appearanceInk()
    val accent = appearanceAccent()
    val useAccent = classic || LocalHubAppearance.current == HubAppearance.FLOW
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
            color = ink.copy(alpha = 0.20f),
            topLeft = Offset(0f, top),
            size = Size(size.width, thickness),
            cornerRadius = CornerRadius(thickness / 2f)
        )
        drawRoundRect(
            color = ink.copy(alpha = 0.48f),
            topLeft = Offset(0f, top),
            size = Size(size.width * loaded, thickness),
            cornerRadius = CornerRadius(thickness / 2f)
        )
        drawRoundRect(
            color = if (useAccent) accent else Color.White,
            topLeft = Offset(0f, top),
            size = Size(size.width * played, thickness),
            cornerRadius = CornerRadius(thickness / 2f)
        )
        val thumbCenter = Offset(size.width * played, size.height / 2f)
        val thumbRadius = 5.2.dp.toPx()
        if (classic) {
            drawCircle(color = accent, radius = thumbRadius + 1.dp.toPx(), center = thumbCenter)
            return@Canvas
        }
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
private fun PlayerBackdrop(artwork: String?, modifier: Modifier = Modifier) {
    val backdropTransition = rememberInfiniteTransition(label = "backdrop")
    val backdropDrift by backdropTransition.animateFloat(
        initialValue = 1.12f,
        targetValue = 1.34f,
        animationSpec = infiniteRepeatable(
            tween(16000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "backdrop-drift"
    )

    Box(modifier.background(Color(0xFF09090D))) {
        Crossfade(
            targetState = artwork,
            animationSpec = tween(700),
            label = "backdrop-art"
        ) { art ->
            AsyncImage(
                model = art,
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
                    .graphicsLayer {
                        scaleX = backdropDrift
                        scaleY = backdropDrift
                    }
                    .blur(66.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                alpha = if (android.os.Build.VERSION.SDK_INT >= 31) 0.90f else 0.30f
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(Color(0x997D345F), Color(0x55403E83), Color.Transparent),
                    center = Offset(0.18f, 0.22f),
                    radius = 1100f
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(Color(0x7750A6B8), Color(0x33465D9B), Color.Transparent),
                    center = Offset(0.88f, 0.52f),
                    radius = 1050f
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x55202435),
                        Color(0x7730384B),
                        Color(0xAA11151F),
                        Color(0xDD090B11)
                    )
                )
            )
        )
    }
}

@androidx.compose.runtime.Composable
private fun AmbientMusicBackground() {
    val transition = rememberInfiniteTransition(label = "ambient-bg-transition")
    val shiftX by transition.animateFloat(
        initialValue = -30f,
        targetValue = 30f,
        animationSpec = infiniteRepeatable(tween(12000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shift-x"
    )
    val shiftY by transition.animateFloat(
        initialValue = -40f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(tween(16000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shift-y"
    )

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0D0E15),
                    Color(0xFF141724),
                    Color(0xFF0F1018),
                    Color(0xFF08090D)
                )
            )
        )
    ) {
        Box(
            Modifier.align(Alignment.TopStart)
                .graphicsLayer {
                    translationX = shiftX * 1.5f
                    translationY = shiftY * 1.2f
                }
                .padding(start = 0.dp, top = 40.dp)
                .size(320.dp).background(Color(0xFFFF2D55).copy(alpha = 0.42f), CircleShape)
                .blur(110.dp)
        )
        Box(
            Modifier.align(Alignment.TopEnd)
                .graphicsLayer {
                    translationX = -shiftX * 1.8f
                    translationY = -shiftY * 1.5f
                }
                .padding(end = 0.dp, top = 160.dp)
                .size(290.dp).background(Color(0xFF6B3CE9).copy(alpha = 0.45f), CircleShape)
                .blur(115.dp)
        )
        Box(
            Modifier.align(Alignment.CenterStart)
                .graphicsLayer {
                    translationX = shiftY * 1.4f
                    translationY = shiftX * 1.6f
                }
                .padding(start = 10.dp)
                .size(260.dp).background(Color(0xFF007AFF).copy(alpha = 0.35f), CircleShape)
                .blur(120.dp)
        )
        Box(
            Modifier.align(Alignment.BottomEnd)
                .graphicsLayer {
                    translationX = -shiftX * 1.3f
                    translationY = shiftY * 1.4f
                }
                .padding(end = 10.dp, bottom = 90.dp)
                .size(330.dp).background(Color(0xFFD8286A).copy(alpha = 0.38f), CircleShape)
                .blur(125.dp)
        )
        Box(Modifier.fillMaxSize().background(Color(0x3D090A0F)))
    }
}
