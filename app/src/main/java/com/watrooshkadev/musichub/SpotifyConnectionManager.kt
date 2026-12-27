/*
 * Spotify session and library adapter for Music HUB.
 * Uses the GPL-3.0 Spotify client adapted from vivizzz007/vivi-music.
 */
package com.watrooshkadev.musichub

import android.content.Context
import com.music.spotify.Spotify
import com.music.spotify.SpotifyAuth
import com.music.spotify.models.SpotifyPlaylist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class SpotifyConnection(
    val accountName: String,
    val avatarUrl: String?,
    val playlists: List<SpotifyPlaylist>,
    val likedSongsCount: Int,
)

internal object SpotifyConnectionManager {
    private const val PREFS = "spotify_account"
    private const val KEY_SP_DC = "sp_dc"
    private const val KEY_SP_KEY = "sp_key"
    private const val KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_EXPIRES_AT = "expires_at"

    suspend fun connect(
        context: Context,
        spDc: String,
        spKey: String,
    ): SpotifyConnection = withContext(Dispatchers.IO) {
        require(spDc.isNotBlank()) { "Spotify не вернул сессию авторизации." }
        val token = SpotifyAuth.fetchAccessToken(spDc, spKey).getOrThrow()
        Spotify.accessToken = token.accessToken

        val profile = Spotify.me().getOrThrow()
        val playlists = loadAllPlaylists()
        val likedCount = Spotify.likedSongs(limit = 1, offset = 0).getOrThrow().total

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SP_DC, spDc)
            .putString(KEY_SP_KEY, spKey)
            .putString(KEY_ACCESS_TOKEN, token.accessToken)
            .putLong(KEY_EXPIRES_AT, token.accessTokenExpirationTimestampMs)
            .apply()

        SpotifyConnection(
            accountName = profile.displayName.orEmpty().ifBlank { "Spotify" },
            avatarUrl = profile.images.firstOrNull()?.url,
            playlists = playlists,
            likedSongsCount = likedCount,
        )
    }

    suspend fun restore(context: Context): SpotifyConnection? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val spDc = prefs.getString(KEY_SP_DC, null)?.takeIf { it.isNotBlank() } ?: return@withContext null
        val spKey = prefs.getString(KEY_SP_KEY, "").orEmpty()
        val savedToken = prefs.getString(KEY_ACCESS_TOKEN, null)
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)

        val accessToken = if (!savedToken.isNullOrBlank() && expiresAt > System.currentTimeMillis() + 60_000L) {
            savedToken
        } else {
            val refreshed = SpotifyAuth.fetchAccessToken(spDc, spKey).getOrThrow()
            prefs.edit()
                .putString(KEY_ACCESS_TOKEN, refreshed.accessToken)
                .putLong(KEY_EXPIRES_AT, refreshed.accessTokenExpirationTimestampMs)
                .apply()
            refreshed.accessToken
        }
        Spotify.accessToken = accessToken

        val profile = Spotify.me().getOrThrow()
        val playlists = loadAllPlaylists()
        val likedCount = Spotify.likedSongs(limit = 1, offset = 0).getOrThrow().total
        SpotifyConnection(
            accountName = profile.displayName.orEmpty().ifBlank { "Spotify" },
            avatarUrl = profile.images.firstOrNull()?.url,
            playlists = playlists,
            likedSongsCount = likedCount,
        )
    }

    suspend fun refresh(context: Context): SpotifyConnection? = restore(context)

    fun disconnect(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        Spotify.accessToken = null
    }

    private suspend fun loadAllPlaylists(): List<SpotifyPlaylist> {
        val result = mutableListOf<SpotifyPlaylist>()
        var offset = 0
        while (true) {
            val page = Spotify.myPlaylists(limit = 50, offset = offset).getOrThrow()
            result += page.items
            offset += page.items.size
            if (page.items.isEmpty() || offset >= page.total) break
        }
        return result
    }
}
