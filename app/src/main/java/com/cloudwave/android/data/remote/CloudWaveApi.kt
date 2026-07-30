package com.cloudwave.android.data.remote

import com.cloudwave.android.data.remote.dto.AddTrackRequest
import com.cloudwave.android.data.remote.dto.AuthResponseDto
import com.cloudwave.android.data.remote.dto.ChangePasswordRequest
import com.cloudwave.android.data.remote.dto.CreatePlaylistRequest
import com.cloudwave.android.data.remote.dto.LoginRequest
import com.cloudwave.android.data.remote.dto.PlaylistDetailDto
import com.cloudwave.android.data.remote.dto.PlaylistSummaryDto
import com.cloudwave.android.data.remote.dto.ProfileDto
import com.cloudwave.android.data.remote.dto.RegisterRequest
import com.cloudwave.android.data.remote.dto.TrackIdsDto
import com.cloudwave.android.data.remote.dto.TrackPageDto
import com.cloudwave.android.data.remote.dto.UpdateProfileRequest
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The whole CloudWave surface the listener app is allowed to touch.
 *
 * The admin-only endpoints (`POST`/`PUT`/`DELETE /api/tracks`) are deliberately
 * absent — this client has no business calling them.
 */
interface CloudWaveApi {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponseDto

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponseDto

    @GET("api/account")
    suspend fun profile(): ProfileDto

    @PUT("api/account")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): ProfileDto

    @PUT("api/account/password")
    suspend fun changePassword(@Body body: ChangePasswordRequest)

    @Multipart
    @POST("api/account/avatar")
    suspend fun uploadAvatar(@Part file: MultipartBody.Part): ProfileDto

    /**
     * [offset] must be a multiple of [limit] — the server does integer division to
     * derive the page. Callers go through the repository, which enforces that.
     */
    @GET("api/tracks")
    suspend fun tracks(
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
        @Query("search") search: String? = null,
        @Query("genre") genre: String? = null,
    ): TrackPageDto

    @GET("api/tracks/liked")
    suspend fun likedTrackIds(): TrackIdsDto

    @POST("api/tracks/{id}/like")
    suspend fun like(@Path("id") trackId: String)

    @DELETE("api/tracks/{id}/like")
    suspend fun unlike(@Path("id") trackId: String)

    /** Note: a bare JSON array, not an envelope like the track list. */
    @GET("api/playlists")
    suspend fun playlists(): List<PlaylistSummaryDto>

    @POST("api/playlists")
    suspend fun createPlaylist(@Body body: CreatePlaylistRequest): PlaylistSummaryDto

    @GET("api/playlists/{id}")
    suspend fun playlist(@Path("id") id: String): PlaylistDetailDto

    @POST("api/playlists/{id}/tracks")
    suspend fun addTrackToPlaylist(@Path("id") id: String, @Body body: AddTrackRequest)

    @DELETE("api/playlists/{id}/tracks/{trackId}")
    suspend fun removeTrackFromPlaylist(
        @Path("id") id: String,
        @Path("trackId") trackId: String,
    )

    @GET("api/history")
    suspend fun history(@Query("limit") limit: Int): TrackIdsDto
}
