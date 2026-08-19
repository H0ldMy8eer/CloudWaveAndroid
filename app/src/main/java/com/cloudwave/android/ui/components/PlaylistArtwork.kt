package com.cloudwave.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cloudwave.android.domain.model.Playlist
import com.cloudwave.android.util.artColorBottom
import com.cloudwave.android.util.artColorTop
import com.cloudwave.android.util.artSpecFor

/**
 * Playlist cover: a 2×2 mosaic of the first four distinct track covers, the way
 * every music app renders a user playlist.
 *
 * With fewer than four covers a mosaic reads as broken, so anything short of a full
 * grid falls back to a single tile with the playlist's chosen icon.
 */
@Composable
fun PlaylistArtwork(
    playlist: Playlist,
    coverUrls: List<String?>,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val covers = coverUrls.filterNotNull().distinct().take(4)
    Box(modifier.size(size)) {
        if (covers.size < 4) {
            IconTile(playlist, size)
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    QuadrantCover(covers[0], playlist.id + "0", Modifier.weight(1f))
                    QuadrantCover(covers[1], playlist.id + "1", Modifier.weight(1f))
                }
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    QuadrantCover(covers[2], playlist.id + "2", Modifier.weight(1f))
                    QuadrantCover(covers[3], playlist.id + "3", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QuadrantCover(url: String?, seed: String, modifier: Modifier) {
    Box(modifier.fillMaxSize()) {
        CoverImage(url = url, seed = seed, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun IconTile(playlist: Playlist, size: Dp) {
    val spec = artSpecFor(playlist.id + playlist.name)
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(artColorTop(spec.hue1), artColorBottom(spec.hue2)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            playlist.iconVector,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(size * 0.42f),
        )
    }
}

/** Icon-only tile, for pickers and rows where there are no covers to show. */
@Composable
fun PlaylistIconTile(playlist: Playlist, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size)) { IconTile(playlist, size) }
}
