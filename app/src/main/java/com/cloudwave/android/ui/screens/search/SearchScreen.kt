package com.cloudwave.android.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cloudwave.android.domain.model.Album
import com.cloudwave.android.domain.model.AlbumGrouper
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.ui.components.CoverImage
import com.cloudwave.android.ui.components.GenreTile
import com.cloudwave.android.ui.components.TrackRow
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.shell.LargeTitleItem
import com.cloudwave.android.ui.theme.CwColors
import com.cloudwave.android.ui.theme.CwDimens

@Composable
fun SearchScreen(
    query: String,
    results: List<Track>,
    searching: Boolean,
    likedIds: Set<String>,
    currentTrackId: String?,
    isPlaying: Boolean,
    recentSearches: List<String>,
    genres: List<String>,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClearRecents: () -> Unit,
    onOpenGenre: (String) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onTrackClick: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onTrackMore: (Track) -> Unit,
    contentPadding: PaddingValues,
) {
    // Results arrive as a flat track list; the releases among them are worth
    // surfacing as one row each instead of repeating an album five times.
    val releases = remember(results) { AlbumGrouper.albums(results) }
    val loose = remember(results) { AlbumGrouper.singles(results) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item(key = "title") { LargeTitleItem("Поиск") }

        item(key = "field") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CwDimens.screenMargin, vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CwColors.fieldFill)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Box(Modifier.fillMaxWidth()) {
                    if (query.isEmpty()) {
                        Text(
                            "Треки и исполнители",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onBackground,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (query.isBlank()) {
            idleContent(
                recentSearches = recentSearches,
                genres = genres,
                onPickRecent = onQueryChange,
                onClearRecents = onClearRecents,
                onOpenGenre = onOpenGenre,
            )
            return@LazyColumn
        }

        if (results.isEmpty() && !searching) {
            item(key = "empty") {
                Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) {
                    Text(
                        "Ничего не найдено",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (releases.isNotEmpty()) {
            item(key = "releases-h") { SectionLabel("Релизы") }
            items(releases, key = { "r-" + it.key }) { album ->
                ReleaseRow(album, onClick = { onOpenAlbum(album) })
            }
        }

        if (loose.isNotEmpty()) {
            if (releases.isNotEmpty()) {
                item(key = "tracks-h") { SectionLabel("Треки") }
            }
            items(loose, key = { it.id }) { track ->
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
}

/** Recent queries above a grid of genres — the same shape as the iOS search idle state. */
private fun LazyListScope.idleContent(
    recentSearches: List<String>,
    genres: List<String>,
    onPickRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    onOpenGenre: (String) -> Unit,
) {
    if (recentSearches.isNotEmpty()) {
        item(key = "recent-h") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = CwDimens.screenMargin, end = 6.dp, top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Недавние",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClearRecents) {
                    Text("Очистить", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        items(recentSearches, key = { "q-$it" }) { recent ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPickRecent(recent) }
                    .padding(horizontal = CwDimens.screenMargin, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    recent,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    if (genres.isNotEmpty()) {
        item(key = "genres-h") { SectionLabel("Жанры") }
        // Two per row, paired here rather than in a nested grid — a LazyVerticalGrid
        // inside a LazyColumn needs a fixed height and would break the scroll.
        items(genres.chunked(2), key = { it.first() }) { pair ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CwDimens.screenMargin, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { genre ->
                    GenreTile(
                        genre = genre,
                        onOpen = { onOpenGenre(genre) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(
            start = CwDimens.screenMargin,
            end = CwDimens.screenMargin,
            top = 16.dp,
            bottom = 6.dp,
        ),
    )
}

@Composable
private fun ReleaseRow(album: Album, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .pressScale(source, pressed = 0.99f)
            .padding(horizontal = CwDimens.screenMargin, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverImage(
            url = album.coverUrl,
            seed = album.key,
            modifier = Modifier
                .size(CwDimens.trackArt)
                .clip(RoundedCornerShape(CwDimens.radiusArtSmall)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                album.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${album.releaseType.label} · ${album.artist}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
