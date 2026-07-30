package com.cloudwave.android.data

import com.cloudwave.android.data.remote.dto.AuthResponseDto
import com.cloudwave.android.data.remote.dto.PlaylistTrackDto
import com.cloudwave.android.data.remote.dto.ProfileDto
import com.cloudwave.android.data.remote.dto.TrackDto
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.domain.model.UserProfile

/** The API hands out relative paths like `/api/covers/{id}`; the app wants absolute ones. */
fun String.absolutise(baseUrl: String): String =
    if (startsWith("http://") || startsWith("https://")) this
    else baseUrl.trimEnd('/') + "/" + trimStart('/')

fun TrackDto.toDomain(baseUrl: String) = Track(
    id = id,
    title = title,
    artist = artist,
    genre = genre,
    album = album,
    releaseType = releaseType,
    durationSecs = durationSecs,
    coverUrl = coverUrl?.absolutise(baseUrl),
    liked = liked,
)

/**
 * The playlist endpoint always sends `coverUrl: null` and omits album/releaseType.
 * When the catalog has the full track we prefer it; otherwise we synthesise the
 * cover URL, since `/api/covers/{trackId}` exists regardless of what the DTO says.
 */
fun PlaylistTrackDto.toDomain(baseUrl: String, known: Track?): Track =
    known?.copy(liked = liked) ?: Track(
        id = id,
        title = title,
        artist = artist,
        genre = genre,
        album = null,
        releaseType = null,
        durationSecs = durationSecs,
        coverUrl = "/api/covers/$id".absolutise(baseUrl),
        liked = liked,
    )

fun ProfileDto.toDomain(baseUrl: String) = UserProfile(
    userId = userId,
    username = username,
    email = email,
    role = role,
    avatarUrl = avatarUrl?.absolutise(baseUrl),
)

fun AuthResponseDto.toDomain(baseUrl: String) = UserProfile(
    userId = userId,
    username = username,
    email = email,
    role = role,
    avatarUrl = avatarUrl?.absolutise(baseUrl),
)
