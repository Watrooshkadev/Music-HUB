package com.watrooshkadev.musichub.core.player

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.Player
import org.json.JSONObject

data class ListeningDelta(val id: String, val millis: Long, val starts: Int)

class ListeningClock {
    private var last = 0L
    private var active: String? = null
    private var counted: String? = null

    fun tick(now: Long, id: String?, playing: Boolean): ListeningDelta? {
        val elapsed = (now - last).coerceAtLeast(0)
        val previous = active
        last = now
        active = id.takeIf { playing }
        val delta = if (previous != null && elapsed > 0) {
            ListeningDelta(previous, elapsed, if (previous == counted) 0 else 1).also { counted = previous }
        } else null
        if (id != counted) counted = null
        return delta
    }
}

internal class ListeningRecorder(context: Context, private val current: () -> Player?) : Player.Listener {
    private val prefs = context.getSharedPreferences("hub_listening", 0)
    private val clock = ListeningClock()
    private val handler = Handler(Looper.getMainLooper())
    private val checkpoint = Runnable { sample() }
    private var title = ""
    private var artist = ""

    override fun onEvents(player: Player, events: Player.Events) {
        if (player === current() && events.containsAny(Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_PLAYBACK_STATE_CHANGED)) sample()
    }

    fun sample(stop: Boolean = false) {
        handler.removeCallbacks(checkpoint)
        val player = if (stop) null else current()
        val item = player?.currentMediaItem
        val playing = player?.isPlaying == true
        val id = item?.mediaId?.takeIf { it.isNotBlank() }
        clock.tick(SystemClock.elapsedRealtime(), id.takeUnless { player?.playbackState == Player.STATE_ENDED }, playing)?.let { delta ->
            val row = runCatching { JSONObject(prefs.getString(delta.id, "{}") ?: "{}") }.getOrElse { JSONObject() }
            row.put("title", title).put("artist", artist)
                .put("ms", row.optLong("ms") + delta.millis)
                .put("plays", row.optLong("plays") + delta.starts)
            prefs.edit().putString(delta.id, row.toString()).apply()
        }
        title = item?.mediaMetadata?.title?.toString().orEmpty()
        artist = item?.mediaMetadata?.artist?.toString().orEmpty()
        if (playing) handler.postDelayed(checkpoint, 10000)
    }
}
