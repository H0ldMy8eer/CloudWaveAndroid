package com.cloudwave.android.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.core.HISTORY_LIMIT
import com.cloudwave.android.data.repository.CatalogRepository
import com.cloudwave.android.data.repository.TrackRepository
import com.cloudwave.android.domain.model.Album
import com.cloudwave.android.domain.model.AlbumGrouper
import com.cloudwave.android.domain.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val recent: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val singles: List<Track> = emptyList(),
    val loading: Boolean = true,
)

class HomeViewModel(
    private val catalog: CatalogRepository,
    private val trackRepository: TrackRepository,
) : ViewModel() {

    private val historyIds = MutableStateFlow<List<String>>(emptyList())

    val state: StateFlow<HomeUiState> =
        combine(catalog.tracks, catalog.synced, historyIds) { byId, synced, history ->
            val tracks = byId.values
            HomeUiState(
                // History ids resolve against the catalog, so "recently played"
                // shows tracks from anywhere in the library, not just page one.
                recent = history.mapNotNull { byId[it] },
                albums = AlbumGrouper.albums(tracks),
                singles = AlbumGrouper.singles(tracks),
                loading = !synced && byId.isEmpty(),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        catalog.ensureSynced()
        refreshHistory()
    }

    fun refreshHistory() {
        viewModelScope.launch {
            when (val result = trackRepository.historyIds(HISTORY_LIMIT)) {
                is ApiResult.Success -> historyIds.value = result.data
                is ApiResult.Failure -> Unit // the shelf simply doesn't render
            }
        }
    }
}
