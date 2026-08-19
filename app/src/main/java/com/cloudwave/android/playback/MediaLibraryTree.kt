package com.cloudwave.android.playback

import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaConstants
import com.cloudwave.android.AppContainer
import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.core.HISTORY_LIMIT
import com.cloudwave.android.domain.model.AlbumGrouper
import com.cloudwave.android.domain.model.Track

const val ROOT_ID = "cw_root"
private const val RECENT_ID = "cw_recent"
private const val FAVORITES_ID = "cw_favorites"
private const val PLAYLISTS_ID = "cw_playlists"
private const val ALBUMS_ID = "cw_albums"
private const val PLAYLIST_PREFIX = "cw_playlist:"
private const val ALBUM_PREFIX = "cw_album:"
private const val SEARCH_ID = "cw_search"

/** How many browsed nodes to remember for sibling expansion. */
private const val BROWSE_MEMORY = 8

/**
 * The catalog as a browsable tree for Android Auto, Assistant and Wear.
 *
 * Everything here is derived from the same repositories the phone UI uses, so a car
 * shows the same library without a second data path. Nodes are namespaced by prefix
 * because [onGetChildren][LibraryCallback] gets nothing but an id to route on.
 */
@UnstableApi
class MediaLibraryTree(private val container: AppContainer) {

    /**
     * The last few browsed node contents, newest last.
     *
     * Car controllers play a tapped row by sending that one id, which on its own
     * would make a queue of exactly one track. Remembering what was listed lets a tap
     * start the whole album or playlist from that point, the way it works on the phone.
     */
    private val recentlyBrowsed = LinkedHashMap<String, List<Track>>()

    @Synchronized
    private fun remember(parentId: String, tracks: List<Track>) {
        recentlyBrowsed.remove(parentId)
        recentlyBrowsed[parentId] = tracks
        while (recentlyBrowsed.size > BROWSE_MEMORY) {
            recentlyBrowsed.remove(recentlyBrowsed.keys.first())
        }
    }

    /** The list a browsed track was shown in, if it is still remembered. */
    @Synchronized
    fun siblingsOf(trackId: String): List<Track>? =
        recentlyBrowsed.values.lastOrNull { list -> list.any { it.id == trackId } }

    @Synchronized
    fun forget() = recentlyBrowsed.clear()

    fun root(): MediaItem = browsableNode(ROOT_ID, "CloudWave")

    suspend fun children(parentId: String): List<MediaItem> = when {
        parentId == ROOT_ID -> listOf(
            browsableNode(RECENT_ID, "Недавнее", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED),
            browsableNode(FAVORITES_ID, "Любимые", MediaMetadata.MEDIA_TYPE_PLAYLIST),
            browsableNode(PLAYLISTS_ID, "Плейлисты", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS),
            browsableNode(ALBUMS_ID, "Альбомы", MediaMetadata.MEDIA_TYPE_FOLDER_ALBUMS),
        )

        parentId == RECENT_ID -> trackNodes(parentId, recentTracks())

        parentId == FAVORITES_ID -> {
            container.likesRepository.refresh()
            val liked = container.likesRepository.likedIds.value
            trackNodes(parentId, container.catalogRepository.awaitTracks(liked.toList()))
        }

        parentId == PLAYLISTS_ID -> {
            val playlists = when (val result = container.playlistRepository.load()) {
                is ApiResult.Success -> result.data
                is ApiResult.Failure -> emptyList()
            }
            playlists.map { playlist ->
                browsableNode(
                    id = PLAYLIST_PREFIX + playlist.id,
                    title = playlist.name,
                    mediaType = MediaMetadata.MEDIA_TYPE_PLAYLIST,
                    subtitle = playlist.description.takeIf { it.isNotBlank() },
                    grid = true,
                )
            }
        }

        parentId == ALBUMS_ID ->
            AlbumGrouper.albums(container.catalogRepository.tracks.value.values).map { album ->
                browsableNode(
                    id = ALBUM_PREFIX + album.key,
                    title = album.title,
                    mediaType = MediaMetadata.MEDIA_TYPE_ALBUM,
                    subtitle = album.artist,
                    artworkUri = album.coverUrl,
                    grid = true,
                )
            }

        parentId.startsWith(PLAYLIST_PREFIX) -> {
            val id = parentId.removePrefix(PLAYLIST_PREFIX)
            val tracks = when (val result = container.playlistRepository.detail(id)) {
                is ApiResult.Success -> result.data.tracks
                is ApiResult.Failure -> emptyList()
            }
            trackNodes(parentId, tracks)
        }

        parentId.startsWith(ALBUM_PREFIX) -> {
            val key = parentId.removePrefix(ALBUM_PREFIX)
            val tracks = AlbumGrouper
                .albums(container.catalogRepository.tracks.value.values)
                .firstOrNull { it.key == key }
                ?.tracks
                .orEmpty()
            trackNodes(parentId, tracks)
        }

        else -> emptyList()
    }

    /** Resolves any node id back to a single item, browsable or playable. */
    suspend fun item(id: String): MediaItem? = when {
        id == ROOT_ID -> root()
        id.startsWith("cw_") -> children(ROOT_ID).firstOrNull { it.mediaId == id }
            ?: children(parentIdOf(id)).firstOrNull { it.mediaId == id }

        else -> container.catalogRepository.awaitTrack(id)?.toMediaItem(container.baseUrl)
    }

    /**
     * Voice search in the car ("поставь …") lands here. Matching is done over the
     * in-memory catalog rather than `/api/tracks?search=` so a result set can be
     * queued straight away without a second round trip per track.
     */
    suspend fun search(query: String): List<Track> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return emptyList()
        container.catalogRepository.awaitSynced()
        val all = container.catalogRepository.tracks.value.values
        val matches = all.filter { track ->
            track.title.lowercase().contains(needle) ||
                track.artist.lowercase().contains(needle) ||
                track.album?.lowercase()?.contains(needle) == true
        }
        // Whole-field hits first: "поставь Radiohead" should start with the artist's
        // own tracks, not something that merely mentions the word.
        val ranked = matches.sortedBy { track ->
            when (needle) {
                track.artist.lowercase(), track.album?.lowercase() -> 0
                track.title.lowercase() -> 1
                else -> 2
            }
        }
        remember(SEARCH_ID, ranked)
        return ranked
    }

    private fun parentIdOf(id: String): String = when {
        id.startsWith(PLAYLIST_PREFIX) -> PLAYLISTS_ID
        id.startsWith(ALBUM_PREFIX) -> ALBUMS_ID
        else -> ROOT_ID
    }

    private suspend fun recentTracks(): List<Track> =
        when (val result = container.trackRepository.historyIds(HISTORY_LIMIT)) {
            is ApiResult.Success -> container.catalogRepository.awaitTracks(result.data)
            is ApiResult.Failure -> emptyList()
        }

    private fun trackNodes(parentId: String, tracks: List<Track>): List<MediaItem> {
        remember(parentId, tracks)
        return tracks.map { it.toMediaItem(container.baseUrl) }
    }

    private fun browsableNode(
        id: String,
        title: String,
        mediaType: Int = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
        subtitle: String? = null,
        artworkUri: String? = null,
        grid: Boolean = false,
    ): MediaItem {
        val extras = Bundle().apply {
            putInt(
                MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE,
                if (grid) {
                    MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM
                } else {
                    MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM
                },
            )
            putInt(
                MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE,
                MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            )
        }
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setArtworkUri(artworkUri?.toUri())
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(mediaType)
                    .setExtras(extras)
                    .build(),
            )
            .build()
    }
}
