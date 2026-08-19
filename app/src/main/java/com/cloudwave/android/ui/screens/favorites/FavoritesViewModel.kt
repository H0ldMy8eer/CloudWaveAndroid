package com.cloudwave.android.ui.screens.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudwave.android.data.repository.CatalogRepository
import com.cloudwave.android.data.repository.LikesRepository
import com.cloudwave.android.domain.model.Track
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Liked ids ∩ catalog — so favorites show liked tracks from anywhere in the
 * library, unlike the web client which only surfaced likes within the first 50.
 */
class FavoritesViewModel(
    private val likes: LikesRepository,
    private val catalog: CatalogRepository,
) : ViewModel() {

    val tracks: StateFlow<List<Track>> =
        combine(catalog.tracks, likes.likedIds) { byId, ids ->
            ids.mapNotNull { byId[it] }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ready: StateFlow<Boolean> = likes.loaded

    init {
        catalog.ensureSynced()
        likes.ensureLoaded()
    }

    /** Pull-to-refresh: likes can change from the web client or another device. */
    fun refresh() {
        viewModelScope.launch { likes.refresh() }
    }
}
