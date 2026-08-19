package com.cloudwave.android.playback

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.cloudwave.android.domain.model.Track
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * UI-facing snapshot of playback.
 *
 * Position is deliberately absent: a flow emitting several times a second would
 * recompose half the tree. Screens that need it poll via [rememberPlayerPosition].
 */
/** One entry of the live player timeline, for the queue screen. */
data class QueueItem(
    val index: Int,
    val trackId: String,
    val title: String,
    val artist: String,
    val artworkUri: String?,
    val isCurrent: Boolean,
)

/** Off / all / one, cycled in that order — the same three states as the iOS player. */
enum class RepeatMode {
    Off,
    All,
    One,
    ;

    fun next(): RepeatMode = entries[(ordinal + 1) % entries.size]

    fun toPlayer(): Int = when (this) {
        Off -> Player.REPEAT_MODE_OFF
        All -> Player.REPEAT_MODE_ALL
        One -> Player.REPEAT_MODE_ONE
    }

    companion object {
        fun fromPlayer(mode: Int): RepeatMode = when (mode) {
            Player.REPEAT_MODE_ONE -> One
            Player.REPEAT_MODE_ALL -> All
            else -> Off
        }
    }
}

/** A stream that stopped for a reason worth telling the user about. */
data class PlaybackError(val message: String)

data class PlaybackUiState(
    val trackId: String? = null,
    val title: String = "",
    val artist: String = "",
    val artworkUri: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.All,
    val hasQueue: Boolean = false,
) {
    companion object {
        val Idle = PlaybackUiState()
    }
}

/**
 * The single bridge between Compose and [PlaybackService].
 *
 * Connected once for the lifetime of the Activity rather than per `onStart`:
 * tearing the controller down whenever the app is backgrounded is precisely when
 * playback matters most. The service survives independently as a foreground service.
 */
class PlayerConnection(private val context: Context, private val baseUrl: String) {

    private var controller: MediaController? = null

    private val _state = MutableStateFlow(PlaybackUiState.Idle)
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    /** The live timeline, so the queue screen can show and reorder it. */
    private val _queue = MutableStateFlow<List<QueueItem>>(emptyList())
    val queue: StateFlow<List<QueueItem>> = _queue.asStateFlow()

    /** Tracks the UI handed us, kept so the queue screen can render covers. */
    private val known = mutableMapOf<String, Track>()

    /**
     * Stream failures worth a snackbar. 401s are deliberately absent: `AuthInterceptor`
     * already tears the session down, and a second message on top of "сессия истекла"
     * would just be noise.
     */
    private val _errors = MutableSharedFlow<PlaybackError>(extraBufferCapacity = 1)
    val errors: SharedFlow<PlaybackError> = _errors.asSharedFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            push(player)
            pushQueue(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            val http = generateSequence(error.cause) { it.cause }
                .filterIsInstance<InvalidResponseCodeException>()
                .firstOrNull()
            if (http?.responseCode == 401 || http?.responseCode == 403) return
            _errors.tryEmit(
                PlaybackError(
                    when {
                        http != null -> "Не удалось загрузить трек (${http.responseCode})"
                        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                            "Нет соединения — воспроизведение остановлено"

                        else -> "Ошибка воспроизведения"
                    },
                ),
            )
        }
    }

    fun connect() {
        if (controller != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { c ->
                    controller = c
                    c.addListener(listener)
                    push(c)
                }
            },
            MoreExecutors.directExecutor(),
        )
    }

    fun release() {
        controller?.removeListener(listener)
        controller?.release()
        controller = null
        _state.value = PlaybackUiState.Idle
    }

    /** Replaces the whole timeline. ExoPlayer wants a concrete list — that is what
     *  powers the notification, lock screen and prefetch. */
    fun play(tracks: List<Track>, startIndex: Int) {
        val c = controller ?: return
        if (tracks.isEmpty()) return
        tracks.forEach { known[it.id] = it }
        c.setMediaItems(
            tracks.map { it.toMediaItem(baseUrl) },
            startIndex.coerceIn(0, tracks.lastIndex),
            C.TIME_UNSET,
        )
        c.prepare()
        c.play()
    }

    /** Inserts right after the current item, iOS "Play Next". */
    fun playNext(track: Track) {
        val c = controller ?: return
        known[track.id] = track
        if (c.mediaItemCount == 0) {
            play(listOf(track), 0)
            return
        }
        c.addMediaItem(c.currentMediaItemIndex + 1, track.toMediaItem(baseUrl))
    }

    fun addToQueue(track: Track) {
        val c = controller ?: return
        known[track.id] = track
        if (c.mediaItemCount == 0) {
            play(listOf(track), 0)
            return
        }
        c.addMediaItem(track.toMediaItem(baseUrl))
    }

    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount && index != c.currentMediaItemIndex) {
            c.removeMediaItem(index)
        }
    }

    fun moveInQueue(from: Int, to: Int) {
        val c = controller ?: return
        if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount) {
            c.moveMediaItem(from, to)
        }
    }

    fun jumpTo(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) {
            c.seekTo(index, 0L)
            c.play()
        }
    }

    /** Tapping the currently playing track toggles it, matching the web player. */
    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    /** With maxSeekToPreviousPositionMs = 3s this is "restart if past 3s, else back". */
    fun previous() {
        controller?.seekToPrevious()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    fun setShuffle(enabled: Boolean) {
        controller?.shuffleModeEnabled = enabled
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = RepeatMode.fromPlayer(c.repeatMode).next().toPlayer()
    }

    /** Re-arms the current item after a network failure, from wherever it stopped. */
    fun retry() {
        controller?.run {
            prepare()
            play()
        }
    }

    fun currentPositionMs(): Long = controller?.currentPosition ?: 0L

    /** Empties the timeline without ending the session, unlike [stop]. */
    fun clearQueue() {
        controller?.clearMediaItems()
    }

    fun stop() {
        controller?.run {
            stop()
            clearMediaItems()
        }
    }

    private fun pushQueue(player: Player) {
        val items = buildList {
            for (i in 0 until player.mediaItemCount) {
                val item = player.getMediaItemAt(i)
                val id = item.mediaId
                add(
                    QueueItem(
                        index = i,
                        trackId = id,
                        title = item.mediaMetadata.title?.toString().orEmpty(),
                        artist = item.mediaMetadata.artist?.toString().orEmpty(),
                        artworkUri = item.mediaMetadata.artworkUri?.toString(),
                        isCurrent = i == player.currentMediaItemIndex,
                    ),
                )
            }
        }
        _queue.value = items
    }

    private fun push(player: Player) {
        val meta = player.mediaMetadata
        _state.value = PlaybackUiState(
            trackId = player.currentMediaItem?.mediaId,
            title = meta.title?.toString().orEmpty(),
            artist = meta.artist?.toString().orEmpty(),
            artworkUri = meta.artworkUri?.toString(),
            isPlaying = player.isPlaying,
            isBuffering = player.playbackState == Player.STATE_BUFFERING,
            durationMs = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = RepeatMode.fromPlayer(player.repeatMode),
            hasQueue = player.mediaItemCount > 0,
        )
    }
}
