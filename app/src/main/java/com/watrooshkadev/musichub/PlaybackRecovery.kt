package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlinx.coroutines.CancellationException
import kotlin.math.abs

private fun Exception.unplayable(): Boolean {
    if (this is CancellationException) throw this
    return generateSequence<Throwable>(this) { it.cause }.take(8).any {
        it.message?.contains("UNPLAYABLE", ignoreCase = true) == true
    }
}

internal class RecordingUnavailable(cause: Throwable) :
    Exception("Эта запись недоступна на YouTube. Других подходящих версий не найдено.", cause)

internal suspend fun <T> resolveRecording(
    track: YouTubeTrack,
    search: suspend (String) -> List<YouTubeTrack>,
    resolve: suspend (String) -> T
): T {
    val failure = try {
        return resolve(track.pageUrl)
    } catch (error: Exception) {
        if (!error.unplayable()) throw error
        error
    }
    if (track.artist.isBlank() || track.title.isBlank()) throw RecordingUnavailable(failure)
    val candidates = search("${track.title} ${track.artist}").filter {
        it.id != track.id && it.pageUrl != track.pageUrl && it.pageUrl.isNotBlank() &&
            normalized(it.title) == normalized(track.title) &&
            (track.durationSeconds <= 0 || it.durationSeconds <= 0 ||
                abs(track.durationSeconds - it.durationSeconds) <= 12)
    }.toMutableList()
    repeat(2) {
        val next = bestMatch(track.title, track.artist, track.durationSeconds, candidates) ?: throw RecordingUnavailable(failure)
        candidates.removeAll { it.id == next.id || it.pageUrl == next.pageUrl }
        try {
            return resolve(next.pageUrl)
        } catch (error: Exception) {
            if (!error.unplayable()) throw error
        }
    }
    throw RecordingUnavailable(failure)
}
