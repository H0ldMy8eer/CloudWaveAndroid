package com.cloudwave.android.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.cloudwave.android.appContainer
import com.cloudwave.android.core.SEEK_TO_PREVIOUS_THRESHOLD_MS
import com.cloudwave.android.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Hosts the one and only [ExoPlayer] and publishes it as a [MediaLibrarySession].
 *
 * A *library* session rather than a plain one because Android Auto browses before it
 * plays: the session has to answer "what can I listen to?" from a cold service, with
 * no Activity ever having been created. That also makes the notification, lock-screen
 * controls, Bluetooth buttons and background playback fall out for free.
 */
@UnstableApi
class PlaybackService : MediaLibraryService() {

    private var mediaSession: MediaLibrarySession? = null

    /** Player calls must happen on its application thread, which is the main one. */
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val queueChanged = events.containsAny(
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                Player.EVENT_REPEAT_MODE_CHANGED,
                // Pausing is the cheapest reliable moment to record a position.
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
            )
            if (queueChanged) persist(player)
            if (events.containsAny(
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                )
            ) {
                refreshMediaButtons()
            }
        }
    }

    /** Re-publishes like/shuffle so their icons match the current track and mode. */
    private fun refreshMediaButtons() {
        val session = mediaSession ?: return
        session.setMediaButtonPreferences(
            MediaButtons.preferences(
                liked = session.player.currentMediaItem?.mediaId
                    ?.let(appContainer.likesRepository::isLiked) == true,
                shuffleEnabled = session.player.shuffleModeEnabled,
            ),
        )
    }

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
                // "Previous" restarts the track past 3s, otherwise steps back.
                setMaxSeekToPreviousPositionMs(SEEK_TO_PREVIOUS_THRESHOLD_MS)
                addListener(listener)
            }

        mediaSession = MediaLibrarySession
            .Builder(this, player, LibraryCallback(container, MediaLibraryTree(container)))
            .setSessionActivity(openAppIntent())
            // Artwork over the shared client: it reuses the connection pool and keeps
            // working if /api/covers ever stops being anonymous.
            .setBitmapLoader(
                CacheBitmapLoader(
                    DataSourceBitmapLoader.Builder(this)
                        .setDataSourceFactory(upstream)
                        .build(),
                ),
            )
            .build()

        // Repeat/shuffle are the user's, not the session's, so they outlive the process.
        mainScope.launch {
            val snapshot = container.playbackStateStore.load()
            player.repeatMode = snapshot.repeatMode
            player.shuffleModeEnabled = snapshot.shuffleEnabled
        }

        // The heart on Auto's playback screen has to follow the like state wherever it
        // was changed from — including a tap in the phone UI while the car is showing it.
        mainScope.launch {
            container.likesRepository.likedIds.collect { refreshMediaButtons() }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? =
        mediaSession

    /** Swiping the app away while nothing is playing should not leave a zombie service. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player ?: return stopSelf()
        persist(player)
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            persist(player)
            player.removeListener(listener)
            player.release()
            release()
        }
        mediaSession = null
        mainScope.cancel()
        super.onDestroy()
    }

    /**
     * Snapshots the timeline so a stopped service can still answer a resumption
     * request. Reading the player must stay on this thread; the write does not.
     */
    private fun persist(player: Player) {
        val ids = List(player.mediaItemCount) { player.getMediaItemAt(it).mediaId }
        val snapshot = PlaybackSnapshot(
            trackIds = ids,
            index = player.currentMediaItemIndex,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
        )
        // The application scope, not mainScope: this has to complete even while the
        // service is being torn down.
        appContainer.applicationScope.launch {
            if (snapshot.trackIds.isEmpty()) {
                appContainer.playbackStateStore.saveModes(
                    snapshot.shuffleEnabled,
                    snapshot.repeatMode,
                )
            } else {
                appContainer.playbackStateStore.save(snapshot)
            }
        }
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
