package com.cloudwave.android.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.data.repository.TrackRepository
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.playback.PlayerConnection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    val tracks: List<Track> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val error: String? = null,
)

class LibraryViewModel(
    private val trackRepository: TrackRepository,
    private val playerConnection: PlayerConnection,
) : ViewModel() {

    private val _state = MutableStateFlow(LibraryUiState())
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    private var nextPage = 0

    init {
        refresh()
    }

    fun refresh() {
        nextPage = 0
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val result = trackRepository.loadPage(0)) {
                is ApiResult.Success -> {
                    nextPage = 1
                    _state.update {
                        it.copy(
                            tracks = result.data.tracks,
                            loading = false,
                            hasMore = result.data.hasMore,
                        )
                    }
                }

                is ApiResult.Failure -> _state.update {
                    it.copy(loading = false, error = result.error.message)
                }
            }
        }
    }

    fun loadMore() {
        val snapshot = _state.value
        if (snapshot.loadingMore || snapshot.loading || !snapshot.hasMore) return
        _state.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            when (val result = trackRepository.loadPage(nextPage)) {
                is ApiResult.Success -> {
                    nextPage += 1
                    _state.update {
                        it.copy(
                            tracks = it.tracks + result.data.tracks,
                            loadingMore = false,
                            hasMore = result.data.hasMore,
                        )
                    }
                }

                is ApiResult.Failure -> _state.update {
                    it.copy(loadingMore = false, error = result.error.message)
                }
            }
        }
    }

    /** Tapping the track that is already playing toggles it, matching the web player. */
    fun onTrackClick(track: Track, currentTrackId: String?) {
        if (track.id == currentTrackId) {
            playerConnection.togglePlayPause()
        } else {
            val tracks = _state.value.tracks
            playerConnection.play(tracks, tracks.indexOfFirst { it.id == track.id })
        }
    }
}
