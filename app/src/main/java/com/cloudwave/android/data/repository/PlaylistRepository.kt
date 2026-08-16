package com.cloudwave.android.data.repository

import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.core.map
import com.cloudwave.android.data.remote.CloudWaveApi
import com.cloudwave.android.data.remote.apiCall
import com.cloudwave.android.data.remote.dto.AddTrackRequest
import com.cloudwave.android.data.remote.dto.CreatePlaylistRequest
import com.cloudwave.android.data.toDomain
import com.cloudwave.android.domain.model.Playlist
import com.cloudwave.android.domain.model.PlaylistDetail
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PlaylistRepository(
    private val api: CloudWaveApi,
    private val catalog: CatalogRepository,
    private val baseUrl: String,
    private val scope: CoroutineScope,
) {
    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    fun refresh() {
        scope.launch { load() }
    }

    suspend fun load(): ApiResult<List<Playlist>> =
        // Note: a bare JSON array, not the enveloped shape /api/tracks uses.
        apiCall { api.playlists() }
            .map { list -> list.map { Playlist(it.id, it.name, it.icon, it.description) } }
            .also { if (it is ApiResult.Success) _playlists.value = it.data }

    suspend fun create(name: String): ApiResult<Playlist> =
        apiCall { api.createPlaylist(CreatePlaylistRequest(name = name.trim())) }
            .map { Playlist(it.id, it.name, it.icon, it.description) }
            .also { if (it is ApiResult.Success) refresh() }

    /**
     * The playlist track DTO is narrower than the catalog's: no album, no
     * releaseType, and `coverUrl` is hardcoded null server-side. Merge against
     * the catalog so playlist rows show real covers like everywhere else.
     */
    suspend fun detail(id: String): ApiResult<PlaylistDetail> =
        apiCall { api.playlist(id) }.map { dto ->
            PlaylistDetail(
                playlist = Playlist(dto.id, dto.name, dto.icon, dto.description),
                tracks = dto.tracks.map { it.toDomain(baseUrl, catalog.byId(it.id)) },
            )
        }

    suspend fun addTrack(playlistId: String, trackId: String): ApiResult<Unit> =
        apiCall { api.addTrackToPlaylist(playlistId, AddTrackRequest(trackId)) }

    /** The endpoint the web client never calls — we do. */
    suspend fun removeTrack(playlistId: String, trackId: String): ApiResult<Unit> =
        apiCall { api.removeTrackFromPlaylist(playlistId, trackId) }

    fun clear() {
        _playlists.value = emptyList()
    }
}
