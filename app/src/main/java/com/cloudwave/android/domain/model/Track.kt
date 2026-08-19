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
    val release: ReleaseType get() = ReleaseType.parse(releaseType)

    /**
     * The release this track groups into, or null when it stands alone.
     *
     * Singles are excluded even when they carry an album name: the admin site copies
     * the title into `album` for some of them, and grouping on that would invent
     * one-track "albums" all over the library.
     */
    val releaseKey: String?
        get() = if (release == ReleaseType.Single || album.isNullOrBlank()) {
            null
        } else {
            "${album.trim()}|$artist"
        }

    val hasAlbum: Boolean get() = releaseKey != null
}
