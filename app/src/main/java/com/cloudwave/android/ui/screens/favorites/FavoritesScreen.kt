package com.cloudwave.android.ui.screens.favorites

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.ui.shell.LargeTitleItem
import com.cloudwave.android.ui.components.TrackRow

@Composable
fun FavoritesScreen(
    tracks: List<Track>,
    ready: Boolean,
    likedIds: Set<String>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onTrackClick: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onTrackMore: (Track) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item(key = "title") { LargeTitleItem("Избранное") }

        if (ready && tracks.isEmpty()) {
            item(key = "empty") {
                Box(Modifier.fillMaxWidth().padding(48.dp), Alignment.Center) {
                    Text(
                        "Здесь появятся треки с сердечком",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        items(tracks, key = { it.id }) { track ->
            TrackRow(
                track = track,
                isCurrent = track.id == currentTrackId,
                isPlaying = isPlaying && track.id == currentTrackId,
                onClick = { onTrackClick(track) },
                onMore = { onTrackMore(track) },
                liked = track.id in likedIds,
                onToggleLike = { onToggleLike(track) },
            )
        }
    }
}
