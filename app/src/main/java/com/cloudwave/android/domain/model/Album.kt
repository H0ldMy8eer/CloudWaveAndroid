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
    val releaseType: String,
    val tracks: List<Track>,
)

object AlbumGrouper {

    /** Groups by `"${album.trim()}|$artist"`; blank albums are excluded (singles). */
    fun albums(tracks: Collection<Track>): List<Album> =
        tracks
            .filter { it.hasAlbum }
            .groupBy { it.albumKey }
            .map { (key, group) ->
                Album(
                    key = key,
                    title = group.first().album.orEmpty().trim(),
                    artist = group.first().artist,
                    coverUrl = group.firstNotNullOfOrNull { it.coverUrl },
                    releaseType = group.firstNotNullOfOrNull { it.releaseType } ?: "Album",
                    tracks = group,
                )
            }
            .sortedBy { it.title }

    fun singles(tracks: Collection<Track>): List<Track> = tracks.filterNot { it.hasAlbum }
}
