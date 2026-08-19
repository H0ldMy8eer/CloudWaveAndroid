package com.cloudwave.android.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import com.cloudwave.android.AppContainer
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.playback.PlayerConnection
import com.cloudwave.android.ui.components.TrackActionsSheet
import com.cloudwave.android.ui.screens.playlists.AddToPlaylistSheet
import com.cloudwave.android.ui.screens.playlists.CreatePlaylistDialog
import kotlinx.coroutines.launch

@Composable
fun rememberTrackActions(): TrackActionsState = remember { TrackActionsState() }

/**
 * Which track-level sheet is currently open. Hoisted to the shell so the sheets
 * render above the tab bar and any screen can raise them via [show].
 */
class TrackActionsState {
    var target by mutableStateOf<Track?>(null)
    var pickingPlaylist by mutableStateOf<Track?>(null)
    var creatingPlaylistFor by mutableStateOf<Track?>(null)

    /**
     * Set when the sheet was raised from inside a playlist, which is the only place
     * "remove from playlist" means anything.
     */
    var playlistContext by mutableStateOf<String?>(null)
        private set

    /** The list the track was tapped in, so "Воспроизвести" queues its neighbours. */
    var context by mutableStateOf<List<Track>>(emptyList())
        private set

    fun show(track: Track, context: List<Track> = emptyList(), playlistId: String? = null) {
        target = track
        this.context = context
        playlistContext = playlistId
    }
}

/**
 * Renders whichever sheet the [state] currently calls for. Mount once, at the
 * shell root.
 */
@Composable
fun TrackActionsHost(
    state: TrackActionsState,
    container: AppContainer,
    playerConnection: PlayerConnection,
    onOpenAlbum: (Track) -> Unit,
    onOpenArtist: (Track) -> Unit,
    onMessage: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val likedIds by container.likesRepository.likedIds.collectAsState()
    val playlists by container.playlistRepository.playlists.collectAsState()

    state.target?.let { track ->
        val playlistId = state.playlistContext
        TrackActionsSheet(
            track = track,
            liked = track.id in likedIds,
            onDismiss = { state.target = null },
            onPlay = {
                val queue = state.context.ifEmpty { listOf(track) }
                playerConnection.play(queue, queue.indexOfFirst { it.id == track.id })
            },
            onToggleLike = { container.likesRepository.toggle(track.id) },
            onPlayNext = {
                playerConnection.playNext(track)
                onMessage("Играет следующим")
            },
            onAddToQueue = {
                playerConnection.addToQueue(track)
                onMessage("Добавлено в очередь")
            },
            onAddToPlaylist = {
                state.target = null
                state.pickingPlaylist = track
                container.playlistRepository.refresh()
            },
            onOpenAlbum = if (track.hasAlbum) {
                { onOpenAlbum(track) }
            } else {
                null
            },
            onOpenArtist = { onOpenArtist(track) },
            onRemoveFromPlaylist = playlistId?.let {
                {
                    scope.launch {
                        val removed = container.playlistRepository.removeTrack(it, track.id)
                        onMessage(
                            if (removed is com.cloudwave.android.core.ApiResult.Success) {
                                "Удалено из плейлиста"
                            } else {
                                "Не удалось удалить"
                            },
                        )
                    }
                }
            },
        )
    }

    state.pickingPlaylist?.let { track ->
        AddToPlaylistSheet(
            playlists = playlists,
            onDismiss = { state.pickingPlaylist = null },
            onPick = { playlist ->
                state.pickingPlaylist = null
                scope.launch {
                    container.playlistRepository.addTrack(playlist.id, track.id)
                    onMessage("Добавлено в «${playlist.name}»")
                }
            },
            onCreateNew = {
                state.pickingPlaylist = null
                state.creatingPlaylistFor = track
            },
        )
    }

    state.creatingPlaylistFor?.let { track ->
        CreatePlaylistDialog(
            onDismiss = { state.creatingPlaylistFor = null },
            onCreate = { name, icon, description ->
                state.creatingPlaylistFor = null
                scope.launch {
                    val created = container.playlistRepository.create(name, icon, description)
                    if (created is com.cloudwave.android.core.ApiResult.Success) {
                        container.playlistRepository.addTrack(created.data.id, track.id)
                        onMessage("Плейлист «${created.data.name}» создан")
                    } else {
                        onMessage("Не удалось создать плейлист")
                    }
                }
            },
        )
    }
}
