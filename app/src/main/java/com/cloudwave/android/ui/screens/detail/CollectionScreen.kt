package com.cloudwave.android.ui.screens.detail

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.ui.components.CoverImage
import com.cloudwave.android.ui.components.TrackRow
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.theme.CwDimens
import com.cloudwave.android.util.formatTotalDuration

/**
 * Shared layout for album, artist and playlist detail: big centred artwork,
 * title/subtitle, Play + Shuffle buttons, then the track list.
 */
@Composable
fun CollectionScreen(
    title: String,
    subtitle: String,
    eyebrow: String?,
    coverUrl: String?,
    coverSeed: String,
    circularCover: Boolean = false,
    tracks: List<Track>,
    likedIds: Set<String>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onTrackMore: (Track) -> Unit,
    contentPadding: PaddingValues,
    /** Albums number their tracks; playlists show artwork, since the order is arbitrary. */
    showTrackNumbers: Boolean = false,
    /** Overrides the cover — a playlist supplies its mosaic here. */
    artwork: (@Composable (Modifier) -> Unit)? = null,
) {
    // "12 треков · 48 мин" — cheap to derive and the first thing you want to know
    // about a collection you haven't played before.
    val totalSeconds = remember(tracks) { tracks.sumOf { it.durationSecs ?: 0 } }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = contentPadding) {
            item(key = "header") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CwDimens.screenMargin),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(48.dp))
                    val coverModifier = Modifier
                        .size(220.dp)
                        .clip(
                            if (circularCover) {
                                CircleShape
                            } else {
                                RoundedCornerShape(CwDimens.radiusArtLarge)
                            },
                        )
                    if (artwork != null) {
                        artwork(coverModifier)
                    } else {
                        CoverImage(url = coverUrl, seed = coverSeed, modifier = coverModifier)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        listOfNotNull(
                            eyebrow,
                            formatTotalDuration(totalSeconds).takeIf { totalSeconds > 0 },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HeaderButton(
                            icon = Icons.Filled.PlayArrow,
                            label = "Слушать",
                            onClick = onPlayAll,
                            modifier = Modifier.weight(1f),
                        )
                        HeaderButton(
                            icon = Icons.Filled.Shuffle,
                            label = "Вперемешку",
                            onClick = onShuffleAll,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }

            itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                TrackRow(
                    track = track,
                    isCurrent = track.id == currentTrackId,
                    isPlaying = isPlaying && track.id == currentTrackId,
                    onClick = { onTrackClick(track) },
                    onMore = { onTrackMore(track) },
                    liked = track.id in likedIds,
                    onToggleLike = { onToggleLike(track) },
                    showDuration = true,
                    trackNumber = (index + 1).takeIf { showTrackNumbers },
                )
            }
        }

        // Floating back button over the artwork, iOS-style.
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .padding(top = contentPadding.calculateTopPadding() + 4.dp, start = 4.dp)
                .align(Alignment.TopStart),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Назад",
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun HeaderButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .height(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f))
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .pressScale(source, pressed = 0.96f),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = accent)
    }
}
