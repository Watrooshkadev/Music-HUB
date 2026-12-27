/*
 * Spotify session and library adapter for Music HUB.
 * Uses the GPL-3.0 Spotify client adapted from vivizzz007/vivi-music.
 */
package com.watrooshkadev.musichub

import android.content.Context
import android.webkit.CookieManager
import android.util.Base64
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import com.music.spotify.Spotify
import com.music.spotify.SpotifyAuth
import com.music.spotify.models.SpotifyPlaylist
import com.music.spotify.models.SpotifyAlbum
import com.music.spotify.models.SpotifyPlaylistTracksRef
import com.music.spotify.models.SpotifyTrack
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class SpotifyConnection(
    val accountName: String,
    val avatarUrl: String?,
    val playlists: List<SpotifyPlaylist>,
    val likedSongsCount: Int,
    val savedTracks: List<com.music.spotify.models.SpotifyTrack>,
    val albums: List<SpotifyAlbum>,
)

internal object SpotifyConnectionManager {
    private const val PREFS = "spotify_account"
    private const val KEY_SP_DC = "sp_dc"
    private const val KEY_SP_KEY = "sp_key"
    private const val KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_EXPIRES_AT = "expires_at"
    private val cacheJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun connect(
        context: Context,
        spDc: String,
        spKey: String,
    ): SpotifyConnection = withContext(Dispatchers.IO) {
        require(spDc.isNotBlank()) { "Spotify не вернул сессию авторизации." }
        val token = SpotifyAuth.fetchAccessToken(spDc, spKey).getOrThrow()
        Spotify.accessToken = token.accessToken

        val profile = Spotify.me().getOrThrow()
        val playlists = loadAllPlaylists().map { playlist ->
            val tracks = loadPlaylistFromApi(playlist.id)
            savePlaylistTracks(context, playlist.id, tracks)
            playlist.copy(tracks = SpotifyPlaylistTracksRef(total = tracks.size, href = playlist.tracks?.href))
        }
        val likedTracks = loadAllLikedSongs()
        val albums = loadAllAlbums().map { album ->
            loadAlbumFromApi(album.id).also { saveAlbum(context, it) }
        }
        val likedCount = likedTracks.size

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SP_DC, encrypt(spDc))
            .putString(KEY_SP_KEY, encrypt(spKey))
            .putString(KEY_ACCESS_TOKEN, encrypt(token.accessToken))
            .putLong(KEY_EXPIRES_AT, token.accessTokenExpirationTimestampMs)
            .apply()

        SpotifyConnection(
            accountName = profile.displayName.orEmpty().ifBlank { "Spotify" },
            avatarUrl = profile.images.firstOrNull()?.url,
            playlists = playlists,
            likedSongsCount = likedCount,
            savedTracks = likedTracks,
            albums = albums,
        ).also { saveLibraryCache(context, it) }
    }

    suspend fun restore(context: Context): SpotifyConnection? = withContext(Dispatchers.IO) {
        loadLibraryCache(context)?.let { return@withContext it }
        restoreFromNetwork(context)
    }

    private suspend fun restoreFromNetwork(context: Context): SpotifyConnection? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val encryptedSpDc = prefs.getString(KEY_SP_DC, null)?.takeIf { it.isNotBlank() } ?: return@withContext null
        val spDc = decrypt(encryptedSpDc)
        val spKey = prefs.getString(KEY_SP_KEY, null)?.let(::decrypt).orEmpty()
        val savedToken = prefs.getString(KEY_ACCESS_TOKEN, null)?.let { runCatching { decrypt(it) }.getOrNull() }
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)

        val accessToken = if (!savedToken.isNullOrBlank() && expiresAt > System.currentTimeMillis() + 60_000L) {
            savedToken
        } else {
            val refreshed = SpotifyAuth.fetchAccessToken(spDc, spKey).getOrThrow()
            prefs.edit()
                .putString(KEY_ACCESS_TOKEN, encrypt(refreshed.accessToken))
                .putLong(KEY_EXPIRES_AT, refreshed.accessTokenExpirationTimestampMs)
                .apply()
            refreshed.accessToken
        }
        Spotify.accessToken = accessToken

        val profile = Spotify.me().getOrThrow()
        val playlists = loadAllPlaylists().map { playlist ->
            val tracks = loadPlaylistFromApi(playlist.id)
            savePlaylistTracks(context, playlist.id, tracks)
            playlist.copy(tracks = SpotifyPlaylistTracksRef(total = tracks.size, href = playlist.tracks?.href))
        }
        val likedTracks = loadAllLikedSongs()
        val albums = loadAllAlbums().map { album ->
            loadAlbumFromApi(album.id).also { saveAlbum(context, it) }
        }
        val likedCount = likedTracks.size
        SpotifyConnection(
            accountName = profile.displayName.orEmpty().ifBlank { "Spotify" },
            avatarUrl = profile.images.firstOrNull()?.url,
            playlists = playlists,
            likedSongsCount = likedCount,
            savedTracks = likedTracks,
            albums = albums,
        ).also { saveLibraryCache(context, it) }
    }

    suspend fun refresh(context: Context): SpotifyConnection? = restoreFromNetwork(context)

    private fun saveLibraryCache(context: Context, connection: SpotifyConnection) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("cached_account_name", connection.accountName)
            .putString("cached_avatar_url", connection.avatarUrl)
            .putString("cached_playlists", cacheJson.encodeToString(ListSerializer(SpotifyPlaylist.serializer()), connection.playlists))
            .putString("cached_saved_tracks", cacheJson.encodeToString(ListSerializer(SpotifyTrack.serializer()), connection.savedTracks))
            .putString("cached_albums", cacheJson.encodeToString(ListSerializer(SpotifyAlbum.serializer()), connection.albums))
            .putInt("cached_liked_count", connection.likedSongsCount)
            .apply()
    }

    private fun loadLibraryCache(context: Context): SpotifyConnection? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val playlistsRaw = prefs.getString("cached_playlists", null) ?: return null
        val savedRaw = prefs.getString("cached_saved_tracks", null) ?: return null
        val albumsRaw = prefs.getString("cached_albums", null) ?: return null
        return runCatching {
            SpotifyConnection(
                accountName = prefs.getString("cached_account_name", "Spotify").orEmpty(),
                avatarUrl = prefs.getString("cached_avatar_url", null),
                playlists = cacheJson.decodeFromString(ListSerializer(SpotifyPlaylist.serializer()), playlistsRaw),
                likedSongsCount = prefs.getInt("cached_liked_count", 0),
                savedTracks = cacheJson.decodeFromString(ListSerializer(SpotifyTrack.serializer()), savedRaw),
                albums = cacheJson.decodeFromString(ListSerializer(SpotifyAlbum.serializer()), albumsRaw),
            )
        }.getOrNull()
    }

    private fun encodeYouTubeTrack(track: com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack) =
        org.json.JSONObject().apply {
            put("id", track.id)
            put("title", track.title)
            put("artist", track.artist)
            put("durationSeconds", track.durationSeconds)
            put("thumbnailUrl", track.thumbnailUrl)
            put("pageUrl", track.pageUrl)
        }

    fun hasCachedYouTubeMatch(context: Context, spotifyTrackId: String): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains("youtube_match_$spotifyTrackId")

    fun saveYouTubeMiss(context: Context, spotifyTrackId: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("youtube_match_$spotifyTrackId", "__NO_MATCH__").apply()
    }

    fun saveYouTubeMatch(context: Context, spotifyTrackId: String, track: com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack) {
        saveYouTubeMatches(context, mapOf(spotifyTrackId to track))
    }

    fun saveYouTubeMatches(context: Context, matches: Map<String, com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack>) {
        if (matches.isEmpty()) return
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        matches.forEach { (spotifyId, track) ->
            editor.putString("youtube_match_$spotifyId", encodeYouTubeTrack(track).toString())
        }
        editor.apply()
    }

    fun getCachedYouTubeTrack(context: Context, spotifyTrackId: String): com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("youtube_match_$spotifyTrackId", null) ?: return null
        if (raw == "__NO_MATCH__") return null
        return runCatching {
            val item = org.json.JSONObject(raw)
            com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack(
                item.getString("id"),
                item.optString("title"),
                item.optString("artist"),
                item.optLong("durationSeconds", 0L),
                item.optString("thumbnailUrl").takeIf { it.isNotBlank() && it != "null" },
                item.optString("pageUrl"),
            )
        }.getOrNull()
    }

    fun disconnect(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        Spotify.accessToken = null
        clearSpotifyCookies()
    }

    private fun clearSpotifyCookies() {
        val cookies = CookieManager.getInstance()
        listOf("https://accounts.spotify.com", "https://open.spotify.com").forEach { url ->
            val names = cookies.getCookie(url).orEmpty()
                .split(";")
                .mapNotNull { item -> item.trim().substringBefore("=").takeIf(String::isNotBlank) }
                .distinct()
            names.forEach { name ->
                cookies.setCookie(url, "$name=; Max-Age=0; Path=/")
                cookies.setCookie(url, "$name=; Max-Age=0; Path=/; Domain=.spotify.com")
            }
        }
        cookies.flush()
    }

    private const val KEY_ALIAS = "music_hub_spotify_session_key"

    private fun getSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val payload = Base64.decode(value, Base64.NO_WRAP)
        require(payload.size > 12) { "Invalid encrypted Spotify session" }
        val iv = payload.copyOfRange(0, 12)
        val encrypted = payload.copyOfRange(12, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(encrypted).toString(Charsets.UTF_8)
    }
    suspend fun loadPlaylist(context: Context, playlistId: String): List<SpotifyTrack> = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cached = prefs.getString("playlist_tracks_$playlistId", null)
        if (!cached.isNullOrBlank()) {
            runCatching { cacheJson.decodeFromString(ListSerializer(SpotifyTrack.serializer()), cached) }
                .getOrNull()?.let { return@withContext it }
        }
        loadPlaylistFromApi(playlistId).also { savePlaylistTracks(context, playlistId, it) }
    }

    private suspend fun loadPlaylistFromApi(playlistId: String): List<SpotifyTrack> {
        val result = mutableListOf<SpotifyTrack>()
        var offset = 0
        while (true) {
            val page = Spotify.playlistTracks(playlistId, limit = 100, offset = offset).getOrThrow()
            result += page.items.mapNotNull { it.track }
            offset += page.items.size
            if (page.items.isEmpty() || offset >= page.total) break
        }
        return result
    }

    private fun savePlaylistTracks(context: Context, playlistId: String, tracks: List<SpotifyTrack>) {
        val encoded = cacheJson.encodeToString(ListSerializer(SpotifyTrack.serializer()), tracks)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("playlist_tracks_$playlistId", encoded).apply()
    }

    suspend fun loadAlbum(context: Context, albumId: String): SpotifyAlbum = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cached = prefs.getString("album_data_$albumId", null)
        if (!cached.isNullOrBlank()) {
            runCatching { cacheJson.decodeFromString(SpotifyAlbum.serializer(), cached) }
                .getOrNull()?.let { return@withContext it }
        }
        loadAlbumFromApi(albumId).also { saveAlbum(context, it) }
    }

    private suspend fun loadAlbumFromApi(albumId: String): SpotifyAlbum {
        val firstPage = Spotify.album(albumId, limit = 50, offset = 0).getOrThrow()
        val tracks = firstPage.tracks.toMutableList()
        var offset = tracks.size
        while (offset < firstPage.totalTracks) {
            val page = Spotify.album(albumId, limit = 50, offset = offset).getOrThrow()
            if (page.tracks.isEmpty()) break
            tracks += page.tracks
            offset += page.tracks.size
        }
        return firstPage.copy(tracks = tracks)
    }

    private fun saveAlbum(context: Context, album: SpotifyAlbum) {
        val encoded = cacheJson.encodeToString(SpotifyAlbum.serializer(), album)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("album_data_${album.id}", encoded).apply()
    }

    private suspend fun loadAllLikedSongs(): List<com.music.spotify.models.SpotifyTrack> {
        val result = mutableListOf<com.music.spotify.models.SpotifyTrack>()
        var offset = 0
        while (true) {
            val page = Spotify.likedSongs(limit = 50, offset = offset).getOrThrow()
            result += page.items.map { it.track }
            offset += page.items.size
            if (page.items.isEmpty() || offset >= page.total) break
        }
        return result
    }

    private suspend fun loadAllAlbums(): List<SpotifyAlbum> {
        val result = mutableListOf<SpotifyAlbum>()
        var offset = 0
        while (true) {
            val page = Spotify.myAlbums(limit = 50, offset = offset).getOrThrow()
            result += page.items
            offset += page.items.size
            if (page.items.isEmpty() || offset >= page.total) break
        }
        return result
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
