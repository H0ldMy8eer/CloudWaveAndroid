package com.cloudwave.android.data.repository

import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The load-bearing cache: the backend has no `GET /api/tracks/{id}`, and both
 * liked tracks and history come back as bare ID lists, while albums and artists
 * are client-side derivations over the whole library. So after login we page the
 * entire catalog into memory and everything resolves against it.
 */
class CatalogRepository(
    private val trackRepository: TrackRepository,
    private val scope: CoroutineScope,
) {
    private val _tracks = MutableStateFlow<Map<String, Track>>(emptyMap())
    val tracks: StateFlow<Map<String, Track>> = _tracks.asStateFlow()

    private val _synced = MutableStateFlow(false)
    val synced: StateFlow<Boolean> = _synced.asStateFlow()

    private var syncJob: Job? = null

    /** Idempotent; call from the shell once the user is signed in. */
    fun ensureSynced() {
        if (syncJob?.isActive == true || _synced.value) return
        syncJob = scope.launch {
            var page = 0
            while (true) {
                when (val result = trackRepository.loadPage(page)) {
                    is ApiResult.Success -> {
                        _tracks.value = _tracks.value + result.data.tracks.associateBy { it.id }
                        if (!result.data.hasMore) break
                        page += 1
                    }

                    is ApiResult.Failure -> break // partial catalog is still useful
                }
            }
            _synced.value = _tracks.value.isNotEmpty()
        }
    }

    fun byId(id: String): Track? = _tracks.value[id]

    /** Cancel + wipe on sign-out, or a stale sync repopulates the next user's view. */
    fun clear() {
        syncJob?.cancel()
        syncJob = null
        _tracks.value = emptyMap()
        _synced.value = false
    }
}
