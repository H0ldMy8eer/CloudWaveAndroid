package com.cloudwave.android.ui.screens.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.data.repository.CatalogRepository
import com.cloudwave.android.data.repository.TrackRepository
import com.cloudwave.android.domain.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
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
    private val trackRepository: TrackRepository,
    private val catalog: CatalogRepository,
) : ViewModel() {

    private val likedIds = MutableStateFlow<Set<String>>(emptySet())
    private val loaded = MutableStateFlow(false)

    val tracks: StateFlow<List<Track>> =
        combine(catalog.tracks, likedIds) { byId, ids ->
            ids.mapNotNull { byId[it] }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ready: StateFlow<Boolean> = loaded

    init {
        catalog.ensureSynced()
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            when (val result = trackRepository.likedTrackIds()) {
                is ApiResult.Success -> likedIds.value = result.data
                is ApiResult.Failure -> Unit
            }
            loaded.value = true
        }
    }

    /** Optimistic like toggle with rollback, shared semantics with the web. */
    fun toggleLike(track: Track) {
        val wasLiked = track.id in likedIds.value
        likedIds.value = if (wasLiked) likedIds.value - track.id else likedIds.value + track.id
        viewModelScope.launch {
            val result = if (wasLiked) {
                trackRepository.unlike(track.id)
            } else {
                trackRepository.like(track.id)
            }
            if (result is ApiResult.Failure) {
                likedIds.value =
                    if (wasLiked) likedIds.value + track.id else likedIds.value - track.id
            }
        }
    }
}
