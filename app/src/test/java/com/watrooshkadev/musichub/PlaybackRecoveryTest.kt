package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class PlaybackRecoveryTest {
    private val song = YouTubeTrack("a", "Море", "Группа", 180, null, "original")
    private fun unavailable(): Nothing = error("Got error UNPLAYABLE: This video is not available")

    @Test fun skipsUnavailableDuplicatesAndWrongVersions() = runBlocking {
        val other = song.copy(id = "b", pageUrl = "other")
        val calls = mutableListOf<String>()
        val result = resolveRecording(song, {
            listOf(song, other.copy(title = "Море Live"), other.copy(artist = "Другие"),
                other.copy(durationSeconds = 210), other, other.copy(id = "c", pageUrl = "ok"))
        }) { url ->
            calls.add(url)
            if (url != "ok") unavailable()
            url
        }
        assertEquals("ok", result)
        assertEquals(listOf("original", "other", "ok"), calls)
    }

    @Test fun doesNotSearchOnNetworkFailure() {
        assertThrows(IOException::class.java) {
            runBlocking { resolveRecording<String>(song, { error("unexpected search") }) { throw IOException("offline") } }
        }
    }

    @Test fun limitsAttemptsAndReportsUnavailable() {
        var attempts = 0
        assertThrows(RecordingUnavailable::class.java) {
            runBlocking {
                resolveRecording<String>(song, {
                    (1..5).map { song.copy(id = "$it", pageUrl = "url$it") }
                }) { attempts++; unavailable() }
            }
        }
        assertEquals(3, attempts)
    }
}
