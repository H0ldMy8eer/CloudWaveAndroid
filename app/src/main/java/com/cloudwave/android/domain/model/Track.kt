package com.cloudwave.android.domain.model

/**
 * A track as the app uses it. [coverUrl] and stream URLs are already absolute here —
 * the API returns relative paths like `/api/covers/{id}`.
 */
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String?,
    val album: String?,
    val releaseType: String?,
    val durationSecs: Int?,
    val coverUrl: String?,
    val liked: Boolean,
) {
    /** Composite key the web client groups albums by; keeps same-named albums apart. */
    val albumKey: String get() = "${album.orEmpty().trim()}|$artist"

    val hasAlbum: Boolean get() = !album.isNullOrBlank()
}
