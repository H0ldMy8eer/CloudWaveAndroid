package com.cloudwave.android.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class RegisterRequest(val username: String, val email: String, val password: String)

/** Returned by both register and login: the profile plus a fresh JWT. */
@Serializable
data class AuthResponseDto(
    val userId: String,
    val username: String,
    val email: String,
    val role: String,
    val avatarUrl: String? = null,
    val token: String,
)

@Serializable
data class ProfileDto(
    val userId: String,
    val username: String,
    val email: String,
    val role: String,
    val avatarUrl: String? = null,
    /**
     * `PUT /api/account` returns a re-issued token **only** when the email changed.
     * It must be stored whenever it is non-null or every later request 401s.
     */
    val token: String? = null,
)

@Serializable
data class UpdateProfileRequest(val username: String? = null, val email: String? = null)

@Serializable
data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)

@Serializable
data class TrackDto(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String? = null,
    val album: String? = null,
    val releaseType: String? = null,
    val durationSecs: Int? = null,
    val coverUrl: String? = null,
    val liked: Boolean = false,
)

@Serializable
data class TrackPageDto(
    val tracks: List<TrackDto>,
    val total: Long,
    val hasMore: Boolean,
)

/** Shared envelope of `GET /api/tracks/liked` and `GET /api/history`. */
@Serializable
data class TrackIdsDto(val trackIds: List<String>)

@Serializable
data class PlaylistSummaryDto(
    val id: String,
    val name: String,
    val icon: String = "music",
    val description: String = "",
)

/**
 * The playlist detail track is a narrower shape than [TrackDto]: no `album`,
 * no `releaseType`, and `coverUrl` is hardcoded null server-side. The repository
 * merges it against the catalog rather than letting it reach the UI.
 */
@Serializable
data class PlaylistTrackDto(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String? = null,
    val durationSecs: Int? = null,
    val coverUrl: String? = null,
    val liked: Boolean = false,
)

@Serializable
data class PlaylistDetailDto(
    val id: String,
    val name: String,
    val icon: String = "music",
    val description: String = "",
    val tracks: List<PlaylistTrackDto> = emptyList(),
)

@Serializable
data class CreatePlaylistRequest(
    val name: String,
    val icon: String = "music",
    val description: String? = null,
)

@Serializable
data class AddTrackRequest(val trackId: String)

/** The backend's error envelope. Absent on 401/403, which Spring Security emits empty. */
@Serializable
data class ApiErrorDto(
    val status: Int? = null,
    val error: String? = null,
    val timestamp: String? = null,
)
