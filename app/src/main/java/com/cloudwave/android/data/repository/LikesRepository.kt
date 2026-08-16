package com.cloudwave.android.data.repository

import com.cloudwave.android.core.ApiResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * One source of truth for "which tracks are liked".
 *
 * Every screen with a heart reads this flow, so tapping the heart in a list row,
 * in Now Playing, or in an album updates all of them at once — the web client's
 * per-screen copies drifted out of sync.
 */
class LikesRepository(
    private val trackRepository: TrackRepository,
    private val scope: CoroutineScope,
) {
    private val _likedIds = MutableStateFlow<Set<String>>(emptySet())
    val likedIds: StateFlow<Set<String>> = _likedIds.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    fun ensureLoaded() {
        if (_loaded.value) return
        scope.launch { refresh() }
    }

    suspend fun refresh() {
        when (val result = trackRepository.likedTrackIds()) {
            is ApiResult.Success -> _likedIds.value = result.data
            is ApiResult.Failure -> Unit
        }
        _loaded.value = true
    }

    fun isLiked(trackId: String): Boolean = trackId in _likedIds.value

    /** Optimistic: flips immediately, rolls back if the server rejects it. */
    fun toggle(trackId: String) {
        val wasLiked = trackId in _likedIds.value
        _likedIds.value =
            if (wasLiked) _likedIds.value - trackId else _likedIds.value + trackId

        scope.launch {
            val result = if (wasLiked) {
                trackRepository.unlike(trackId)
            } else {
                trackRepository.like(trackId)
            }
            if (result is ApiResult.Failure) {
                _likedIds.value =
                    if (wasLiked) _likedIds.value + trackId else _likedIds.value - trackId
            }
        }
    }

    fun clear() {
        _likedIds.value = emptySet()
        _loaded.value = false
    }
}
