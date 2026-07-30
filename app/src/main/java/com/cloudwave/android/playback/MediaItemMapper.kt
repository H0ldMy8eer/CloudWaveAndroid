package com.cloudwave.android.playback

import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.cloudwave.android.domain.model.Track

/**
 * Metadata is filled in fully because `DefaultMediaNotificationProvider` reads it
 * straight from here to build the notification and the platform lock-screen session.
 */
fun Track.toMediaItem(baseUrl: String): MediaItem {
    val root = baseUrl.trimEnd('/')
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri("$root/api/stream/$id")
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setAlbumArtist(artist)
                .setGenre(genre)
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                // /api/covers is unauthenticated, so the notification's bitmap loader
                // can fetch this without any token plumbing.
                .setArtworkUri((coverUrl ?: "$root/api/covers/$id").toUri())
                .build(),
        )
        .build()
}
