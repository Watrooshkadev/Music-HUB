package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlin.math.abs

private val label = Regex("""(?i)\s*[(\[]\s*(?:official (?:music )?(?:audio|video)|lyrics?|audio|visualizer|official lyric video)\s*[)\]]""")
private val feature = Regex("""(?i)\s*[(\[]?\b(?:feat|ft|featuring)\.?\s+([^()\[\]]+)[)\]]?""")
private val separators = Regex("""(?i)\s*(?:,|;|&|\b(?:feat|ft|featuring)\.?\s+)\s*""")

internal fun HubSong.signature(): String? {
    val titleText = title.replace(label, "")
    val names = (artist.removeSuffix(" - Topic").split(separators) +
        feature.findAll(titleText).flatMap { it.groupValues[1].split(separators) })
        .map(::normalized).filter { it.isNotBlank() }.distinct().sorted()
    val name = normalized(titleText.replace(feature, ""))
    if (names.isEmpty() || name.isEmpty()) return null
    return name + "|" + names.joinToString("|")
}

internal fun mergeRecordings(songs: List<HubSong>, cached: (HubSong) -> YouTubeTrack? = { null }): List<HubSong> {
    val result = mutableListOf<HubSong>()
    val ids = mutableMapOf<String, Int>()
    val groups = mutableMapOf<String, MutableList<Int>>()
    for (song in songs) {
        val id = song.direct?.id ?: cached(song)?.id ?: "${song.source}:${song.spotify?.id ?: song.yandex?.id}"
        val group = song.signature()?.let { groups.getOrPut(it) { mutableListOf() } }
        val index = ids[id] ?: group?.firstOrNull {
            val duration = result[it].seconds
            duration <= 0 || song.seconds <= 0 || abs(duration - song.seconds) <= 5
        }
        if (index == null) {
            ids[id] = result.size
            group?.add(result.size)
            result.add(song)
        } else {
            ids[id] = index
            val first = result[index]
            if (song.source !in first.source.split(" · ")) {
                result[index] = first.copy(source = first.source + " · " + song.source)
            }
        }
    }
    return result.sortedBy { it.title.lowercase() }
}

// Keep original service IDs across queue snapshots. Resolve only on selection or preload.
internal fun libraryQueue(songs: List<HubSong>, selected: HubSong, playing: YouTubeTrack,
                          cached: (HubSong) -> YouTubeTrack?): List<YouTubeTrack> =
    songs.map { song ->
        when (song) {
            selected -> playing
            else -> song.direct ?: cached(song) ?: run {
                val id = song.spotify?.let { "hub:spotify:${it.id}" } ?: "hub:yandex:${requireNotNull(song.yandex).id}"
                YouTubeTrack(id, song.title, song.artist, song.seconds,
                    song.spotify?.album?.images?.firstOrNull()?.url ?: song.yandex?.cover, id)
            }
        }
    }.distinctBy { it.id }

internal fun YouTubeTrack.pendingMatch() = id.startsWith("hub:") && pageUrl == id
