package com.cloudwave.android.domain.model

/**
 * Albums are not backend entities — they are derived client-side by grouping the
 * catalog, reproducing the web client's rules exactly.
 */
data class Album(
    val key: String,
    val title: String,
    val artist: String,
    val coverUrl: String?,
    val releaseType: ReleaseType,
    val tracks: List<Track>,
) {
    /** "Альбом · 12 треков" — the eyebrow above a collection title. */
    val subtitle: String get() = "${releaseType.label} · ${tracks.size} треков"
}

object AlbumGrouper {

    /** Groups by [Track.releaseKey]; singles and untitled albums never group. */
    fun albums(tracks: Collection<Track>): List<Album> =
        tracks
            .mapNotNull { track -> track.releaseKey?.let { it to track } }
            .groupBy({ it.first }, { it.second })
            .map { (key, group) ->
                Album(
                    key = key,
                    title = group.first().album.orEmpty().trim(),
                    artist = group.first().artist,
                    coverUrl = group.firstNotNullOfOrNull { it.coverUrl },
                    releaseType = group.first().release,
                    tracks = group,
                )
            }
            .sortedBy { it.title }

    fun singles(tracks: Collection<Track>): List<Track> = tracks.filter { it.releaseKey == null }
}
