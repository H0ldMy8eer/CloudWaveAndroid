package com.cloudwave.android.data.repository

import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.core.PAGE_SIZE
import com.cloudwave.android.core.map
import com.cloudwave.android.data.remote.CloudWaveApi
import com.cloudwave.android.data.remote.apiCall
import com.cloudwave.android.data.toDomain
import com.cloudwave.android.domain.model.Track

data class TrackPage(
    val tracks: List<Track>,
    val total: Long,
    val hasMore: Boolean,
)

class TrackRepository(
    private val api: CloudWaveApi,
    private val baseUrl: String,
) {
    /**
     * Pages are addressed by index, never by raw offset: the server derives the page
     * with `offset / limit`, so an offset that isn't a multiple of [PAGE_SIZE] silently
     * returns the wrong rows. Keeping the arithmetic here makes that impossible to get wrong.
     */
    suspend fun loadPage(
        page: Int,
        search: String? = null,
        genre: String? = null,
    ): ApiResult<TrackPage> = apiCall {
        api.tracks(
            offset = page * PAGE_SIZE,
            limit = PAGE_SIZE,
            search = search?.takeIf { it.isNotBlank() },
            genre = genre?.takeIf { it.isNotBlank() },
        )
    }.map { dto ->
        TrackPage(
            tracks = dto.tracks.map { it.toDomain(baseUrl) },
            total = dto.total,
            hasMore = dto.hasMore,
        )
    }

    suspend fun likedTrackIds(): ApiResult<Set<String>> =
        apiCall { api.likedTrackIds() }.map { it.trackIds.toSet() }

    /** Distinct track ids, most recently played first. */
    suspend fun historyIds(limit: Int): ApiResult<List<String>> =
        apiCall { api.history(limit) }.map { it.trackIds }

    suspend fun like(trackId: String): ApiResult<Unit> = apiCall { api.like(trackId) }

    suspend fun unlike(trackId: String): ApiResult<Unit> = apiCall { api.unlike(trackId) }
}
