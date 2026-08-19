package com.cloudwave.android.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.cloudwave.android.AppContainer
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.guava.future

/**
 * Session callback for [PlaybackService].
 *
 * Controllers that are not our own UI — Android Auto, Assistant, the media-resumption
 * card — hand over [MediaItem]s carrying nothing but a `mediaId`, and browse the
 * library before they play anything. Both paths end up here, and both resolve against
 * the catalog, because the backend has no `GET /api/tracks/{id}`.
 */
@UnstableApi
class LibraryCallback(
    private val container: AppContainer,
    private val tree: MediaLibraryTree,
) : MediaLibrarySession.Callback {

    private val scope = container.applicationScope

    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): MediaSession.ConnectionResult =
        MediaSession.ConnectionResult.AcceptedResultBuilder(session)
            .setAvailableSessionCommands(MediaButtons.sessionCommands())
            .setMediaButtonPreferences(
                MediaButtons.preferences(
                    liked = session.player.currentMediaItem?.mediaId
                        ?.let(container.likesRepository::isLiked) == true,
                    shuffleEnabled = session.player.shuffleModeEnabled,
                ),
            )
            .build()

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: android.os.Bundle,
    ): ListenableFuture<SessionResult> {
        when (customCommand.customAction) {
            MediaButtons.ACTION_TOGGLE_LIKE ->
                session.player.currentMediaItem?.mediaId?.let(container.likesRepository::toggle)

            MediaButtons.ACTION_TOGGLE_SHUFFLE ->
                session.player.shuffleModeEnabled = !session.player.shuffleModeEnabled

            else -> return Futures.immediateFuture(
                SessionResult(SessionError.ERROR_NOT_SUPPORTED),
            )
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }

    // --- Browsing -----------------------------------------------------------------

    override fun onGetLibraryRoot(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> = scope.future {
        if (!signedIn()) return@future authExpired()
        LibraryResult.ofItem(tree.root(), params)
    }

    override fun onGetChildren(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = scope.future {
        if (!signedIn()) return@future authExpired()
        LibraryResult.ofItemList(tree.children(parentId).page(page, pageSize), params)
    }

    override fun onGetItem(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String,
    ): ListenableFuture<LibraryResult<MediaItem>> = scope.future {
        if (!signedIn()) return@future authExpired()
        tree.item(mediaId)
            ?.let { LibraryResult.ofItem(it, null) }
            ?: LibraryResult.ofError<MediaItem>(SessionError.ERROR_BAD_VALUE)
    }

    override fun onSearch(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<Void>> = scope.future {
        if (!signedIn()) return@future authExpired()
        val results = tree.search(query)
        session.notifySearchResultChanged(browser, query, results.size, params)
        LibraryResult.ofVoid()
    }

    override fun onGetSearchResult(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = scope.future {
        if (!signedIn()) return@future authExpired()
        val items = tree.search(query).map { it.toMediaItem(container.baseUrl) }
        LibraryResult.ofItemList(items.page(page, pageSize), params)
    }

    // --- Playback -----------------------------------------------------------------

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: MutableList<MediaItem>,
    ): ListenableFuture<MutableList<MediaItem>> = scope.future {
        mediaItems.flatMap { resolve(it) }.toMutableList()
    }

    /**
     * A car controller plays a browsed row by sending that one id, which on its own
     * would make a queue of exactly one track. When the id is still remembered from
     * the node it was listed in, the whole node is queued starting at that track —
     * matching what tapping a row does on the phone.
     */
    override fun onSetMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: MutableList<MediaItem>,
        startIndex: Int,
        startPositionMs: Long,
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = scope.future {
        val single = mediaItems.singleOrNull()
        val siblings = single
            ?.takeIf { it.localConfiguration == null }
            ?.let { tree.siblingsOf(it.mediaId) }

        if (siblings != null) {
            val index = siblings.indexOfFirst { it.id == single.mediaId }.coerceAtLeast(0)
            return@future MediaSession.MediaItemsWithStartPosition(
                siblings.map { it.toMediaItem(container.baseUrl) },
                index,
                startPositionMs,
            )
        }

        val resolved = mediaItems.flatMap { resolve(it) }
        MediaSession.MediaItemsWithStartPosition(
            resolved,
            // Expanding a voice search turns one requested item into many; anything
            // else keeps the caller's index.
            if (resolved.size > mediaItems.size) 0 else startIndex,
            startPositionMs,
        )
    }

    /**
     * Restores the last queue when the system asks a cold service to resume — the
     * resumption card in the shade, or Auto reconnecting after the car restarts.
     *
     * `isForPlayback` is false when the system only wants metadata to render that
     * card; the work is identical either way, since resolving one id costs the same
     * catalog sync as resolving all of them.
     */
    override fun onPlaybackResumption(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        isForPlayback: Boolean,
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = scope.future {
        val snapshot = container.playbackStateStore.load()
        val tracks = container.catalogRepository.awaitTracks(snapshot.trackIds)
        check(tracks.isNotEmpty()) { "nothing to resume" }

        // Ids that no longer resolve are dropped, so the saved index has to be
        // remapped onto what survived rather than used as-is.
        val kept = tracks.mapTo(HashSet()) { it.id }
        val startIndex = snapshot.trackIds
            .take(snapshot.index + 1)
            .count { it in kept }
            .minus(1)
            .coerceAtLeast(0)

        MediaSession.MediaItemsWithStartPosition(
            tracks.map { it.toMediaItem(container.baseUrl) },
            startIndex,
            snapshot.positionMs,
        )
    }

    // --- Internals ----------------------------------------------------------------

    /**
     * Auto can bind this service on a cold start with no Activity ever created, so the
     * token has to be read from disk before deciding the user is signed out.
     */
    private suspend fun signedIn(): Boolean {
        container.tokenStore.loaded.first { it }
        return container.tokenStore.current != null
    }

    /** Tells a head unit to say "войдите в приложение на телефоне" rather than showing
     *  an empty library. */
    private fun <T : Any> authExpired(): LibraryResult<T> =
        LibraryResult.ofError(SessionError.ERROR_SESSION_AUTHENTICATION_EXPIRED)

    /**
     * An item is already playable if it carries a URI (our own UI builds them that
     * way). Otherwise it is either a bare id from a browse row, or a voice request
     * like "поставь X" that arrives as a search query and expands to several tracks.
     */
    private suspend fun resolve(item: MediaItem): List<MediaItem> {
        if (item.localConfiguration != null) return listOf(item)

        val query = item.requestMetadata.searchQuery
        if (!query.isNullOrBlank()) {
            return tree.search(query).map { it.toMediaItem(container.baseUrl) }
        }

        val track = container.catalogRepository.awaitTrack(item.mediaId) ?: return emptyList()
        return listOf(track.toMediaItem(container.baseUrl))
    }
}

/** Browsers may page; `pageSize` is routinely [Int.MAX_VALUE], so the maths is in Long. */
private fun <T> List<T>.page(page: Int, pageSize: Int): List<T> {
    val from = (page.toLong() * pageSize).coerceIn(0L, size.toLong()).toInt()
    val to = (from.toLong() + pageSize).coerceIn(0L, size.toLong()).toInt()
    return subList(from, to)
}
