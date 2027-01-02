package com.watrooshkadev.musichub

import android.content.Context
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import kotlin.random.Random

internal enum class FlowMode(val label: String) {
    PERSONAL("Для меня"), DISCOVER("Открытия"), FAVORITES("Любимое"),
    ENERGY("Энергия"), CALM("Спокойствие"), MEMORY("Ностальгия")
}

internal data class FlowOptions(val mode: FlowMode, val percent: Int, val blocked: Set<String>)

internal fun flowMix(
    options: FlowOptions, library: List<YouTubeTrack>, history: List<YouTubeTrack>,
    suggestions: List<YouTubeTrack>, listened: Map<String, Long>, skips: Map<String, Int>,
    current: String?, random: Random = Random.Default
): List<YouTubeTrack> {
    val blocked = options.blocked.map(::normalized).filter { it.isNotBlank() }.toSet()
    fun allowed(t: YouTubeTrack) = t.id != current && t.artist.split(',', '&', ';').none {
        normalized(it) in blocked
    } && normalized(t.artist) !in blocked
    val known = (library + history).distinctBy { it.id }
    val savedIds = library.mapTo(mutableSetOf()) { it.id }
    val ids = known.mapTo(mutableSetOf()) { it.id } + listened.keys
    val artists = known.mapTo(mutableSetOf()) { normalized(it.artist) }
    val recent = history.take(5).mapTo(mutableSetOf()) { it.id }
    val familiar = known.filter(::allowed).shuffled(random).sortedByDescending {
        (listened[it.id] ?: 0L).coerceAtMost(3600000L) / 30000 -
            (skips[it.id] ?: 0) * 12 - (if (it.id in recent) 4 else 0)
    }
    val fresh = suggestions.distinctBy { it.id }.filter(::allowed).shuffled(random)
        .sortedBy { skips[it.id] ?: 0 }
    val pool = when (options.mode) {
        FlowMode.DISCOVER -> fresh.filter { it.id !in ids && normalized(it.artist) !in artists }
        FlowMode.FAVORITES -> familiar.filter { it.id in savedIds }
        FlowMode.MEMORY -> history.asReversed().filter(::allowed).take(30).shuffled(random)
        FlowMode.ENERGY, FlowMode.CALM -> fresh
        FlowMode.PERSONAL -> {
            val knownSongs = known.mapTo(mutableSetOf()) { normalized(it.artist) to normalized(it.title) }
            val unknown = fresh.filter {
                it.id !in ids && (normalized(it.artist) to normalized(it.title)) !in knownSongs
            }
            val ratio = options.percent.coerceIn(0, 100)
            val a = familiar.iterator()
            val b = unknown.iterator()
            buildList {
                var debt = 50
                repeat(familiar.size + unknown.size) {
                    debt += ratio
                    val discover = debt >= 100
                    if (discover) debt -= 100
                    when {
                        b.hasNext() && (discover || !a.hasNext()) && ratio > 0 -> add(b.next())
                        a.hasNext() && ratio < 100 -> add(a.next())
                    }
                }
            }
        }
    }
    val seen = mutableSetOf<Pair<String, String>>()
    return pool.filter { seen.add(normalized(it.artist) to normalized(it.title)) }
}

internal suspend fun buildFlow(
    context: Context, options: FlowOptions, library: List<YouTubeTrack>, history: List<YouTubeTrack>,
    popular: List<YouTubeTrack>, current: String?, search: suspend (String) -> List<YouTubeTrack>
): List<YouTubeTrack> = withContext(Dispatchers.IO) {
    val stats = context.getSharedPreferences("hub_listening", 0).all.mapValues {
        runCatching { JSONObject(it.value as String).optLong("ms") }.getOrDefault(0L)
    }
    val skips = context.getSharedPreferences("flow_skips", 0).all.mapValues { it.value as? Int ?: 0 }
    val playlists = context.getSharedPreferences("hub_playlists", 0).all.values.flatMap {
        runCatching { decodeTracks(it as String) }.getOrDefault(emptyList())
    }
    val saved = library + playlists
    val seed = (history + saved).filter { it.artist.isNotBlank() && it.artist !in options.blocked }
        .sortedByDescending { stats[it.id] ?: 0L }.take(12).randomOrNull()?.artist
    val term = when (options.mode) {
        FlowMode.ENERGY -> listOf("dance cardio hits", "workout electronic", "энергичная музыка рок").random()
        FlowMode.CALM -> listOf("chill acoustic", "спокойная музыка инди", "lofi relax").random()
        FlowMode.DISCOVER -> listOf("indie discoveries", "новинки музыки", "new alternative hits").random()
        FlowMode.PERSONAL -> if (options.percent > 0) seed ?: "новинки музыки" else null
        else -> null
    }
    val found = if (term == null) emptyList() else try {
        withTimeoutOrNull(8000) { search(term) }.orEmpty()
    } catch (e: CancellationException) { throw e }
    catch (_: Exception) { emptyList() }
    val suggestions = if (options.mode == FlowMode.ENERGY || options.mode == FlowMode.CALM) found else found + popular
    flowMix(options, saved, history, suggestions, stats, skips, current)
}

// Retain a short back stack, never replace an already preloaded next song.
internal data class FlowWindow(val tracks: List<YouTubeTrack>, val index: Int)

internal fun extendFlow(queue: List<YouTubeTrack>, index: Int, candidates: List<YouTubeTrack>,
                        recent: List<YouTubeTrack>): FlowWindow {
    require(index in queue.indices)
    val committed = queue.drop(index)
    val room = (4 - committed.size).coerceAtLeast(0)
    val recentIds = (queue.take(index).asReversed() + recent).map { it.id }.distinct().take(20)
    val avoid = committed.mapTo(mutableSetOf()) { it.id }
    // If discovery runs dry, reuse older picks from this wave while searching again.
    val pool = if (candidates.none { it.id !in avoid } && committed.size == 1) queue.take(index) else candidates
    val additions = pool.distinctBy { it.id }.filterNot { it.id in avoid }
        .sortedBy { song -> recentIds.indexOf(song.id).let { if (it < 0) 0 else 21 - it } }
        .take(room)
    val added = additions.mapTo(mutableSetOf()) { it.id }
    val past = queue.take(index).takeLast(10).filterNot { it.id in added }
    return FlowWindow(past + committed + additions, past.size)
}
