package com.watrooshkadev.musichub

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.watrooshkadev.musichub.integrations.youtube.YouTubeMusicRepository
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.time.LocalTime

internal fun greeting(hour: Int) = when (hour) {
    in 5..11 -> "Доброе утро"
    in 12..17 -> "Добрый день"
    in 18..22 -> "Добрый вечер"
    else -> "Доброй ночи"
}

@Composable
internal fun homeGreeting(): String {
    val hour by produceState(LocalTime.now().hour) {
        while (true) {
            delay(60000L)
            value = LocalTime.now().hour
        }
    }
    return greeting(hour)
}

private suspend fun loadShelf(fetch: suspend () -> List<YouTubeTrack>) = try {
    withTimeoutOrNull(9000) { fetch() }.orEmpty()
} catch (e: CancellationException) { throw e }
catch (_: Exception) { emptyList<YouTubeTrack>() }

@Composable
private fun TrackShelf(label: String, songs: List<YouTubeTrack>, ink: Color, artists: Boolean = false,
                       select: (List<YouTubeTrack>, Int) -> Unit) {
    if (songs.isEmpty()) return
    Text(label, color = ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 14.dp, bottom = 10.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(songs) { index, track ->
            val size = if (artists) 94.dp else 122.dp
            Column(Modifier.width(size).clickable { select(songs, index) },
                horizontalAlignment = if (artists) Alignment.CenterHorizontally else Alignment.Start) {
                Box(Modifier.size(size).clip(if (artists) CircleShape else RoundedCornerShape(18.dp))
                    .background(flowGradient), contentAlignment = Alignment.Center) {
                    Text("♫", color = FlowAqua, style = MaterialTheme.typography.headlineMedium)
                    AsyncImage(track.thumbnailUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
                Text(if (artists) track.artist else track.title, Modifier.padding(top = 6.dp),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, color = ink,
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (!artists) Text(track.artist, color = ink.copy(alpha = 0.72f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun PersonalHome(
    ink: Color, history: List<YouTubeTrack>, favorites: List<YouTubeTrack>,
    repository: YouTubeMusicRepository, wave: (FlowSeed) -> Unit, play: (List<YouTubeTrack>, Int) -> Unit
) {
    val (_, prefs) = observeStore("hub_flow")
    val options = remember(prefs) { readFlowPreferences(prefs) }
    val (_, stats) = observeStore("hub_listening")
    val ranked = remember(history, favorites, stats, options) {
        val times = stats.mapValues { runCatching { JSONObject(it.value as String).optLong("ms") }.getOrDefault(0L) }
        (history + favorites).distinctBy { it.id }.filter(options::accepts)
            .sortedByDescending { (times[it.id] ?: 0L) + if (it.artist in options.preferred) 300000L else 0L }
    }
    val artists = remember(ranked) {
        ranked.filter { it.artist.isNotBlank() && it.artist != "YouTube Music" }.distinctBy { normalized(it.artist) }.take(8)
    }
    val anchor = remember(history, options) { history.firstOrNull(options::accepts) }
    val top = artists.take(2).map { it.artist }
    var uploads by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    var related by remember { mutableStateOf(emptyList<YouTubeTrack>()) }
    LaunchedEffect(top) {
        uploads = emptyList()
        delay(700L)
        top.forEach { name ->
            uploads = (uploads + loadShelf { repository.recentArtistUploads(name) }).distinctBy { it.id }
        }
    }
    LaunchedEffect(anchor?.id) {
        related = emptyList()
        if (anchor == null) return@LaunchedEffect
        delay(900L)
        related = loadShelf { repository.relatedSongs(anchor) }.ifEmpty {
            loadShelf { repository.searchSongs(anchor.artist) }
        }
    }
    TrackShelf("Недавно слушали", history.take(12), ink, select = play)
    TrackShelf("Любимые исполнители", artists, ink, artists = true) { list, i ->
        val artist = list[i].artist
        wave(FlowSeed(artist, artist))
    }
    val mixes = remember(ranked, history, favorites, options) {
        listOf("На повторе" to ranked.take(12),
            "Давно не слышали" to history.asReversed().dropLast(3).filter(options::accepts).take(12),
            "Из избранного" to favorites.filter(options::accepts).take(30))
            .filter { it.second.isNotEmpty() }.distinctBy { pair -> pair.second.map { it.id }.toSet() }
    }
    if (mixes.isNotEmpty()) {
        Text("Ваши миксы", color = ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp, bottom = 10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(mixes) { _, mix ->
                Column(Modifier.width(180.dp).clip(RoundedCornerShape(18.dp)).background(flowGradient)
                    .clickable { wave(FlowSeed(mix.first, tracks = mix.second)) }.padding(14.dp)) {
                    FlowWave(Modifier.fillMaxWidth().height(28.dp), bars = 32, animate = false)
                    Text(mix.first, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Text(mix.second.first().artist, color = FlowAqua, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    TrackShelf("Свежие публикации · 90 дней", uploads.filter(options::accepts), ink, select = play)
    if (anchor != null) {
        val known = (history + uploads).mapTo(mutableSetOf()) { it.id }
        TrackShelf("После «${anchor.title}»", related.filter { it.id !in known && options.accepts(it) }.take(10), ink, select = play)
    }
}
