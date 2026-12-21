package com.watrooshkadev.musichub.core.player

import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cronet.CronetDataSource
import androidx.media3.datasource.cronet.CronetUtil
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.util.EventLogger
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import org.chromium.net.CronetEngine
import java.util.concurrent.Executors

@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var cronetEngine: CronetEngine? = null

    override fun onCreate() {
        super.onCreate()

        // Allow up to two minutes of media to be buffered for unstable networks.
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                25_000,
                120_000,
                3_000,
                6_000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val httpDataSourceFactory = createHttpDataSourceFactory()
        val dataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)

        // Music HUB is audio-only. For DASH manifests, do not download video renditions.
        val trackSelector = DefaultTrackSelector(this).apply {
            setParameters(
                buildUponParameters()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                    .build()
            )
        }

        val exoPlayer = ExoPlayer.Builder(this)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setHandleAudioBecomingNoisy(true)
            .build()

        // Detailed load/bandwidth/state events are written to Logcat under Media3.
        exoPlayer.addAnalyticsListener(EventLogger())
        player = exoPlayer
        mediaSession = MediaSession.Builder(this, exoPlayer).build()
    }

    private fun createHttpDataSourceFactory(): androidx.media3.datasource.DataSource.Factory {
        val engine = runCatching {
            CronetUtil.buildCronetEngine(applicationContext)
        }.onFailure {
            Log.w(TAG, "Cronet initialization failed; using Android HTTP stack", it)
        }.getOrNull()

        if (engine != null) {
            cronetEngine = engine
            Log.i(TAG, "Network stack: Cronet (Google Play services provider)")
            return CronetDataSource.Factory(engine, cronetExecutor)
        }

        Log.i(TAG, "Network stack: DefaultHttpDataSource fallback")
        return DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(45_000)
            .setAllowCrossProtocolRedirects(true)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        runCatching { cronetEngine?.shutdown() }
        cronetEngine = null
        super.onDestroy()
    }

    private companion object {
        const val TAG = "MusicHubNetwork"
        const val USER_AGENT = "Music HUB/0.3.0 (Android)"
        val cronetExecutor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "MusicHub-Cronet").apply { isDaemon = true }
        }
    }
}
