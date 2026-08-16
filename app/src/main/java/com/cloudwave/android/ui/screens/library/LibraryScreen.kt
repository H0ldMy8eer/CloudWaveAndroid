package com.cloudwave.android.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.ui.components.TrackRow

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onTrackClick: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onTrackMore: (Track) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState = rememberLazyListState(),
    header: (@Composable () -> Unit)? = null,
) {
    when {
        state.loading -> Box(modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator()
        }

        state.error != null && state.tracks.isEmpty() -> Box(
            modifier.fillMaxSize(),
            Alignment.Center,
        ) {
            Text(state.error, color = MaterialTheme.colorScheme.error)
        }

        state.tracks.isEmpty() -> Box(modifier.fillMaxSize(), Alignment.Center) {
            Text(
                "Пока нет музыки",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        else -> TrackList(
            state = state,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            likedIds = likedIds,
            onTrackClick = onTrackClick,
            onToggleLike = onToggleLike,
            onTrackMore = onTrackMore,
            onLoadMore = onLoadMore,
            modifier = modifier,
            contentPadding = contentPadding,
            listState = listState,
            header = header,
        )
    }
}

@Composable
private fun TrackList(
    state: LibraryUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onTrackClick: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onTrackMore: (Track) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier,
    contentPadding: PaddingValues,
    listState: LazyListState,
    header: (@Composable () -> Unit)?,
) {
    // Ask for the next page a few rows before the end so scrolling stays smooth.
    val shouldLoadMore by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= state.tracks.size - 5
        }
    }
    if (shouldLoadMore) onLoadMore()

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        if (header != null) {
            item(key = "header") { header() }
        }
        items(state.tracks, key = { it.id }) { track ->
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
        if (state.loadingMore) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    Alignment.Center,
                ) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }
        }
    }
}
