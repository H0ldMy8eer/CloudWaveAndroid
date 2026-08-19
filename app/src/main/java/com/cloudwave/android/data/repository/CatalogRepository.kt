package com.cloudwave.android.data.repository

import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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

    /**
     * Genres are not an endpoint — they are whatever the catalog happens to contain,
     * in first-seen order so the chip row stays stable between launches.
     */
    val genres: StateFlow<List<String>> = _tracks
        .map { tracks ->
            val seen = mutableSetOf<String>()
            tracks.values.mapNotNull { it.genre?.trim()?.takeIf(String::isNotEmpty) }
                .filter { seen.add(it.lowercase()) }
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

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

    /**
     * Re-pages the whole catalog. Existing tracks are kept until the new ones land so
     * pull-to-refresh doesn't blank the screen it was pulled on.
     */
    fun refresh() {
        syncJob?.cancel()
        syncJob = null
        _synced.value = false
        ensureSynced()
    }

    /**
     * Resolves an id even when the catalog hasn't been paged in yet.
     *
     * Android Auto and media resumption both hand the service bare media ids on a cold
     * start, before any screen has triggered a sync — so this kicks one off and waits
     * rather than returning null. The timeout bounds a car sitting on a dead network.
     */
    suspend fun awaitTrack(id: String, timeoutMs: Long = 10_000): Track? {
        _tracks.value[id]?.let { return it }
        ensureSynced()
        return withTimeoutOrNull(timeoutMs) {
            combine(_tracks, _synced) { tracks, synced -> tracks[id] to synced }
                .first { (track, synced) -> track != null || synced }
                .first
        }
    }

    /** Bulk counterpart of [awaitTrack]; unresolvable ids are dropped, order is kept. */
    suspend fun awaitTracks(ids: List<String>, timeoutMs: Long = 15_000): List<Track> {
        if (ids.isEmpty()) return emptyList()
        awaitSynced(timeoutMs)
        val snapshot = _tracks.value
        return ids.mapNotNull { snapshot[it] }
    }

    /** Triggers a sync if needed and waits for it, for callers that scan the catalog. */
    suspend fun awaitSynced(timeoutMs: Long = 15_000) {
        if (_synced.value) return
        ensureSynced()
        withTimeoutOrNull(timeoutMs) { _synced.first { it } }
    }

    /** Cancel + wipe on sign-out, or a stale sync repopulates the next user's view. */
    fun clear() {
        syncJob?.cancel()
        syncJob = null
        _tracks.value = emptyMap()
        _synced.value = false
    }
}
