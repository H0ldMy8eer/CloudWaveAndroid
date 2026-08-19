package com.cloudwave.android.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.data.repository.CatalogRepository
import com.cloudwave.android.data.repository.TrackRepository
import com.cloudwave.android.ui.screens.library.LibraryUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** How far back the dedicated screen looks; the home carousel asks for far less. */
private const val HISTORY_SCREEN_LIMIT = 50

/**
 * Recently played. `/api/history` returns bare ids, most recent first, so the
 * catalog does the resolving — and the order it returns must be preserved.
 *
 * Reuses [LibraryUiState] because this is the same shape as any other track list,
 * just without paging.
 */
class HistoryViewModel(
    private val trackRepository: TrackRepository,
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(LibraryUiState())
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val ids = trackRepository.historyIds(HISTORY_SCREEN_LIMIT)) {
                is ApiResult.Success -> _state.value = LibraryUiState(
                    tracks = catalogRepository.awaitTracks(ids.data),
                    loading = false,
                    hasMore = false,
                )

                is ApiResult.Failure -> _state.value = _state.value.copy(
                    loading = false,
                    error = ids.error.message,
                )
            }
        }
    }
}
