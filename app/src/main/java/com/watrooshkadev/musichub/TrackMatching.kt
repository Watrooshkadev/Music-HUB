package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlin.math.abs

private val punctuation = Regex("[^\\p{L}\\p{N}]+")
internal fun normalized(text: String) = text.lowercase().replace(punctuation, " ").trim()

private val versions = listOf("live", "remix", "cover", "instrumental", "karaoke", "acoustic",
    "sped up", "slowed", "nightcore", "концерт", "кавер", "ремикс", "минус")
private fun variants(title: String) = versions.filter { " $it " in " $title " }

internal fun bestMatch(title: String, artist: String, seconds: Long, songs: List<YouTubeTrack>): YouTubeTrack? {
    val name = normalized(title)
    if (name.isBlank()) return null
    val artistName = normalized(artist)
    val words = artistName.split(" ").filter { it.isNotBlank() }.toSet()
    val artists = (words - setOf("the", "and", "feat", "ft", "dj", "и")).ifEmpty { words }
    val edition = variants(name)
    return songs.mapNotNull { song ->
        val other = normalized(song.title)
        if (other.isBlank() || variants(other) != edition) return@mapNotNull null
        val titleScore = when {
            name == other -> 20
            " $name " in " $other " || " $other " in " $name " -> 8
            else -> return@mapNotNull null
        }
        val performer = normalized(song.artist)
        val common = artists.intersect(performer.split(" ").toSet()).size
        if (artists.isNotEmpty() && common == 0) return@mapNotNull null
        val durationScore = if (seconds > 0 && song.durationSeconds > 0) {
            when (abs(seconds - song.durationSeconds)) {
                in 0L..3L -> 8
                in 4L..12L -> 4
                in 13L..35L -> -4
                else -> return@mapNotNull null
            }
        } else 0
        song to (titleScore + durationScore + common * 3 + if (performer == artistName) 5 else 0)
    }.maxByOrNull { it.second }?.first
}

internal fun recentTracks(previous: List<YouTubeTrack>, track: YouTubeTrack) =
    listOf(track) + previous.filterNot { it.id == track.id }.take(99)
