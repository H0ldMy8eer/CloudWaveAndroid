package com.cloudwave.android.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.cloudwave.android.appContainer
import com.cloudwave.android.core.SEEK_TO_PREVIOUS_THRESHOLD_MS
import com.cloudwave.android.ui.MainActivity

/**
 * Hosts the one and only [ExoPlayer] and publishes it as a [MediaSession], which is
 * what gives us the notification, lock-screen controls, Bluetooth buttons and
 * background playback for free.
 */
@UnstableApi
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()

        val container = appContainer

        // Auth for /api/stream comes for free: OkHttpDataSource delegates to this
        // call factory, so the interceptor stamps the *current* token onto every
        // request, including each Range request after a seek. Never snapshot the
        // token via setDefaultRequestProperties — it goes stale when the server
        // re-issues one after an email change.
        val upstream = OkHttpDataSource.Factory(container.okHttpClient)

        val cacheFactory = CacheDataSource.Factory()
            .setCache(StreamCache.get(this))
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(cacheFactory))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            // Pause when headphones are unplugged.
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .apply {
                // The web player never stops at the end of the queue, it wraps.
                repeatMode = Player.REPEAT_MODE_ALL
                // "Previous" restarts the track past 3s, otherwise steps back.
                setMaxSeekToPreviousPositionMs(SEEK_TO_PREVIOUS_THRESHOLD_MS)
            }

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openAppIntent())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    /** Swiping the app away while nothing is playing should not leave a zombie service. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player ?: return stopSelf()
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun openAppIntent(): PendingIntent =
        PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_NOW_PLAYING, true)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    companion object {
        const val EXTRA_OPEN_NOW_PLAYING = "cw.open_now_playing"
    }
}
