package com.watrooshkadev.musichub

import android.content.Context
import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import kotlin.random.Random

internal enum class FlowMode(val label: String) {
    PERSONAL("Для меня"), DISCOVER("Открытия"), FAVORITES("Любимое"),
    ENERGY("Энергия"), CALM("Спокойствие"), MEMORY("Ностальгия")
}

internal data class FlowSeed(val label: String, val artist: String = "", val tracks: List<YouTubeTrack> = emptyList())

internal data class FlowOptions(
    val mode: FlowMode, val percent: Int, val blocked: Set<String>,
    val language: String = "", val genres: Set<String> = emptySet(),
    val preferred: Set<String> = emptySet(), val hidden: Set<String> = emptySet(),
    val seed: FlowSeed? = null, val likedTrack: String? = null
) {
    val label get() = seed?.label ?: mode.label

    val usesSearch get() = seed != null || (mode != FlowMode.FAVORITES && mode != FlowMode.MEMORY)

    fun accepts(track: YouTubeTrack): Boolean =
        (!usesSearch || track.matchesLanguage(language)) && track.id !in hidden && track.feedbackKey() !in hidden &&
            blocked.none { name -> normalized(name) == normalized(track.artist) ||
                track.artist.split(',', '&', ';').any { normalized(it) == normalized(name) } }

    fun feedback(song: YouTubeTrack, more: Boolean): FlowOptions = if (more) {
        copy(preferred = preferred + song.artist, hidden = hidden - song.id - song.feedbackKey(), likedTrack = song.id)
    } else copy(hidden = hidden + song.id + song.feedbackKey(), likedTrack = likedTrack?.takeUnless { it == song.id })

    fun query(base: String, genre: String = genres.randomOrNull().orEmpty()): String = listOf(base, language, genre)
        .filter { it.isNotBlank() }.joinToString(" ")
}

private fun YouTubeTrack.feedbackKey() = "song|${normalized(artist)}|${normalized(title)}"

internal fun Context.flowPreferences() = readFlowPreferences(getSharedPreferences("hub_flow", 0).all)

internal fun readFlowPreferences(values: Map<String, *>): FlowOptions {
    fun names(key: String) = (values[key] as? Set<*>)?.filterIsInstance<String>()?.toSet().orEmpty()
    return FlowOptions(
        mode = FlowMode.entries.firstOrNull { it.name == values["mode"] } ?: FlowMode.PERSONAL,
        percent = (values["percent"] as? Int ?: 40).coerceIn(0, 100),
        blocked = names("blocked"), language = values["language"] as? String ?: "",
        genres = names("genres"), preferred = names("preferred"), hidden = names("hidden"),
        likedTrack = values["liked_track"] as? String
    )
}

internal fun Context.saveFlow(options: FlowOptions) {
    getSharedPreferences("hub_flow", 0).edit().putString("mode", options.mode.name)
        .putInt("percent", options.percent).putStringSet("blocked", options.blocked)
        .putString("language", options.language).putStringSet("genres", options.genres)
        .putString("liked_track", options.likedTrack)
        .putStringSet("preferred", options.preferred).putStringSet("hidden", options.hidden).apply()
}

internal fun flowMix(
    options: FlowOptions, library: List<YouTubeTrack>, history: List<YouTubeTrack>,
    suggestions: List<YouTubeTrack>, listened: Map<String, Long>, skips: Map<String, Int>,
    current: String?, random: Random = Random.Default
): List<YouTubeTrack> {
    fun allowed(t: YouTubeTrack) = t.id != current && options.accepts(t)
    val preferred = options.preferred.map(::normalized).toSet()
    fun bonus(t: YouTubeTrack) = if (normalized(t.artist) in preferred) 40 else 0
    val known = (library + history).distinctBy { it.id }
    val savedIds = library.mapTo(mutableSetOf()) { it.id }
    val ids = known.mapTo(mutableSetOf()) { it.id } + listened.keys
    val artists = known.mapTo(mutableSetOf()) { normalized(it.artist) }
    val familiar = known.filter(::allowed).shuffled(random).sortedByDescending {
        (listened[it.id] ?: 0L).coerceAtMost(3600000L) / 30000 -
            (skips[it.id] ?: 0) * 12 + bonus(it)
    }
    val fresh = suggestions.distinctBy { it.id }.filter(::allowed).shuffled(random)
        .sortedBy { (skips[it.id] ?: 0) * 12 - bonus(it) }
    val pool = if (options.seed != null) {
        val source = options.seed
        val artists = (source.tracks.map { normalized(it.artist) } + normalized(source.artist)).filter { it.isNotBlank() }.toSet()
        val matches = familiar.filter { normalized(it.artist) in artists }
        val seeds = source.tracks.filter(::allowed).shuffled(random) + matches
        buildList {
            val a = seeds.distinctBy { it.id }.iterator()
            val b = fresh.iterator()
            while (a.hasNext() || b.hasNext()) {
                if (b.hasNext()) add(b.next())
                if (a.hasNext()) add(a.next())
            }
        }
    } else when (options.mode) {
        FlowMode.DISCOVER -> fresh.filter { it.id !in ids && normalized(it.artist) !in artists }
        FlowMode.FAVORITES -> familiar.filter { it.id in savedIds }
        FlowMode.MEMORY -> history.asReversed().filter(::allowed).take(30).shuffled(random)
        FlowMode.ENERGY, FlowMode.CALM -> fresh
        FlowMode.PERSONAL -> {
            val knownSongs = known.mapTo(mutableSetOf()) { it.flowKey() }
            val unknown = fresh.filter {
                it.id !in ids && it.flowKey() !in knownSongs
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
    return pool.withoutRecent(emptyList())
}

internal suspend fun buildFlow(
    context: Context, options: FlowOptions, library: List<YouTubeTrack>, history: List<YouTubeTrack>,
    popular: List<YouTubeTrack>, current: String?, search: suspend (String) -> List<YouTubeTrack>,
    related: suspend (YouTubeTrack) -> List<YouTubeTrack>, savedSignatures: Set<String>
): List<YouTubeTrack> = withContext(Dispatchers.IO) {
    val knownSongs = savedSignatures.toMutableSet()
    val stats = context.getSharedPreferences("hub_listening", 0).all.mapValues {
        runCatching {
            val row = JSONObject(it.value as String)
            HubSong(row.optString("title"), row.optString("artist"), 0L, "history")
                .signature()?.let { key -> knownSongs.add(key.replace('ё', 'е')) }
            row.optLong("ms")
        }.getOrDefault(0L)
    }
    val skips = context.getSharedPreferences("flow_skips", 0).all.mapValues { it.value as? Int ?: 0 }
    val playlists = context.getSharedPreferences("hub_playlists", 0).all.values.flatMap {
        runCatching { decodeTracks(it as String) }.getOrDefault(emptyList())
    }
    val saved = library + playlists
    val source = options.seed
    val anchor = if (source != null) source.tracks.filter(options::accepts).randomOrNull()
        else if (options.mode == FlowMode.PERSONAL && options.percent > 0 && options.likedTrack != null)
            (history + saved).firstOrNull { it.id == options.likedTrack && options.accepts(it) }
        else null
    val seed = options.preferred.filterNot { it in options.blocked }.randomOrNull()
        ?: (history + saved).filter { it.artist.isNotBlank() && options.accepts(it) }
        .sortedByDescending { stats[it.id] ?: 0L }.take(12).randomOrNull()?.artist
    val term = when {
        source != null -> anchor?.artist ?: source.artist.ifBlank { "похожие песни" }
        options.usesSearch && options.genres.isNotEmpty() -> when (options.mode) {
            FlowMode.ENERGY -> "энергичные песни"
            FlowMode.CALM -> "спокойные песни"
            FlowMode.DISCOVER -> "новые исполнители"
            else -> "новинки"
        }
        else -> when (options.mode) {
            FlowMode.ENERGY -> listOf("dance cardio hits", "workout electronic", "энергичная музыка рок").random()
            FlowMode.CALM -> listOf("chill acoustic", "спокойная музыка инди", "lofi relax").random()
            FlowMode.DISCOVER -> listOf("indie discoveries", "новинки музыки", "new alternative hits").random()
            FlowMode.PERSONAL -> if (options.percent > 0) seed ?: "новинки музыки" else null
            else -> null
        }
    }
    val terms = options.searchTerms(term)
    suspend fun fetch(query: String) = try {
        withTimeoutOrNull(6000) { search(query) }.orEmpty()
    } catch (e: CancellationException) { throw e }
    catch (_: Exception) { emptyList<YouTubeTrack>() }

    val filtered = options.language.isNotBlank() || options.genres.isNotEmpty()
    val jobs = terms.take(if (filtered) 2 else 1).map { async { fetch(it) } }
    val similar = if (anchor == null || filtered) emptyList()
    else try {
        withTimeoutOrNull(5000) { related(anchor) }.orEmpty()
    } catch (e: CancellationException) { throw e }
    catch (_: Exception) { emptyList() }
    val found = jobs.flatMap { it.await() }.toMutableList()
    fun select(): List<YouTubeTrack> {
        val suggestions = when {
            filtered || source != null || similar.isNotEmpty() -> similar + found
            options.mode == FlowMode.ENERGY || options.mode == FlowMode.CALM -> found
            else -> found + popular
        }
        val excludeKnown = options.seed == null && (options.mode == FlowMode.DISCOVER ||
            (options.mode == FlowMode.PERSONAL && options.percent == 100))
        val pool = if (excludeKnown) suggestions.filterNot { it.flowKey() in knownSongs } else suggestions
        val mix = flowMix(options, saved, history, pool, stats, skips, current)
        // The catalog has no genre field. Restrict familiar picks to artists or
        // recordings returned by genre-specific searches as well.
        val eligible = if (options.usesSearch && options.genres.isNotEmpty() && terms.isNotEmpty()) {
            val artists = found.filter(options::accepts).map { normalized(it.artist) }
                .filter { it.isNotBlank() && it != "youtube music" }.toSet()
            val ids = found.mapTo(mutableSetOf()) { it.id }
            mix.filter { it.id in ids || normalized(it.artist) in artists }
        } else mix
        return eligible.withoutRecent(history.take(FLOW_GAP))
    }
    val first = select()
    if (first.size >= 4 || terms.size <= jobs.size) return@withContext first
    val extra = terms.drop(jobs.size).take(2).map { async { fetch(it) } }
    found.addAll(extra.flatMap { it.await() })
    select()
}

// Retain a short back stack, never replace an already preloaded next song.
internal data class FlowWindow(val tracks: List<YouTubeTrack>, val index: Int)

internal fun extendFlow(queue: List<YouTubeTrack>, index: Int, candidates: List<YouTubeTrack>,
                        recent: List<YouTubeTrack>): FlowWindow {
    require(index in queue.indices)
    val committed = queue.drop(index)
    val room = (4 - committed.size).coerceAtLeast(0)
    val additions = candidates.withoutRecent(queue + recent.take(FLOW_GAP)).take(room)
    val past = queue.take(index).takeLast(10)
    return FlowWindow(past + committed + additions, past.size)
}

// Do not replace a working wave until we have at least one new, eligible song.
internal data class FlowUpdate(val tracks: List<YouTubeTrack>, val keepCurrent: Boolean)

internal fun planFlowUpdate(
    options: FlowOptions, candidates: List<YouTubeTrack>, current: YouTubeTrack?, uninterrupted: Boolean
): FlowUpdate? {
    val keep = uninterrupted && current != null && options.accepts(current)
    val next = candidates.withoutRecent(listOfNotNull(current)).asSequence()
        .filter { it.id != current?.id && options.accepts(it) }
        .distinctBy { it.id }
        .take(if (keep) 3 else 4)
        .toList()
    if (next.isEmpty()) return null
    return FlowUpdate(if (keep) listOfNotNull(current) + next else next, keep)
}
