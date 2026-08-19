package com.cloudwave.android.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cloudwave.android.domain.model.Album
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.ui.components.CoverImage
import com.cloudwave.android.ui.components.GenreChips
import com.cloudwave.android.ui.components.ProfileAvatarButton
import com.cloudwave.android.ui.components.TrackRow
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.shell.LargeTitleItem
import com.cloudwave.android.ui.theme.CwDimens
import com.cloudwave.android.util.shimmer
import java.time.LocalTime

/**
 * Time-of-day greeting, falling back to the plain tab name until the profile has
 * loaded — "Доброе утро, null" is worse than no greeting at all.
 */
private fun greeting(username: String?): String {
    if (username.isNullOrBlank()) return "Слушать"
    val part = when (LocalTime.now().hour) {
        in 5..11 -> "Доброе утро"
        in 12..17 -> "Добрый день"
        in 18..22 -> "Добрый вечер"
        else -> "Доброй ночи"
    }
    return "$part, $username"
}

/**
 * The "Слушать" tab: Apple Music's Listen Now idiom — eyebrowed section headers,
 * edge-bleeding snapping carousels, bare album cards.
 */
@Composable
fun HomeScreen(
    recent: List<Track>,
    albums: List<Album>,
    singles: List<Track>,
    loading: Boolean,
    likedIds: Set<String>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onTrackMore: (Track) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    genres: List<String>,
    onOpenGenre: (String) -> Unit,
    username: String?,
    avatarUrl: String?,
    onOpenProfile: () -> Unit,
    contentPadding: PaddingValues,
    listState: LazyListState = rememberLazyListState(),
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item(key = "title") {
            LargeTitleItem(
                title = greeting(username),
                trailing = {
                    ProfileAvatarButton(
                        url = avatarUrl,
                        username = username.orEmpty(),
                        onClick = onOpenProfile,
                    )
                },
            )
        }

        if (loading && albums.isEmpty() && recent.isEmpty()) {
            item(key = "skeleton") { HomeSkeleton() }
            return@LazyColumn
        }

        if (recent.isNotEmpty()) {
            item(key = "recent-h") { SectionHeader("НЕДАВНО", "Вы слушали") }
            item(key = "recent") {
                AlbumStyleTrackCarousel(
                    tracks = recent,
                    currentTrackId = currentTrackId,
                    onPlay = { onPlayTrack(it, recent) },
                )
            }
        }

        if (albums.isNotEmpty()) {
            // Без надстрочника: карусель собирается из всего каталога, а не из
            // того, что пользователь отметил сердечком, — «из вашей медиатеки»
            // обещало бы личную подборку.
            item(key = "albums-h") { SectionHeader(null, "Альбомы") }
            item(key = "albums") { AlbumCarousel(albums, onOpenAlbum) }
        }

        if (genres.isNotEmpty()) {
            item(key = "genres-h") { SectionHeader("ЖАНРЫ", "Полистать") }
            item(key = "genres") { GenreChips(genres, onOpenGenre) }
        }

        if (singles.isNotEmpty()) {
            item(key = "singles-h") { SectionHeader("СИНГЛЫ", "По одному") }
            items(singles.take(12), key = { "s-" + it.id }) { track ->
                TrackRow(
                    track = track,
                    isCurrent = track.id == currentTrackId,
                    isPlaying = isPlaying && track.id == currentTrackId,
                    onClick = { onPlayTrack(track, singles) },
                    onMore = { onTrackMore(track) },
                    liked = track.id in likedIds,
                    onToggleLike = { onToggleLike(track) },
                )
            }
        }
    }
}

@Composable
fun SectionHeader(eyebrow: String?, title: String) {
    Column(
        Modifier.padding(
            start = CwDimens.screenMargin,
            end = CwDimens.screenMargin,
            top = 18.dp,
            bottom = 10.dp,
        ),
    ) {
        if (eyebrow != null) {
            Text(
                eyebrow,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(3.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun AlbumCarousel(albums: List<Album>, onOpen: (Album) -> Unit) {
    val state = rememberLazyListState()
    val cardWidth = LocalConfiguration.current.screenWidthDp.dp * 0.42f
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = CwDimens.screenMargin),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        flingBehavior = rememberSnapFlingBehavior(state),
    ) {
        items(albums, key = { it.key }) { album ->
            AlbumCard(album, cardWidth, onClick = { onOpen(album) })
        }
    }
}

/** Bare cover + two lines — no borders, no shadows, exactly like Apple Music. */
@Composable
fun AlbumCard(album: Album, width: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Column(
        Modifier
            .width(width)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .pressScale(source, pressed = 0.965f),
    ) {
        CoverImage(
            url = album.coverUrl,
            seed = album.key,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(CwDimens.radiusArtCard)),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            album.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            album.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AlbumStyleTrackCarousel(
    tracks: List<Track>,
    currentTrackId: String?,
    onPlay: (Track) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val state = rememberLazyListState()
    val cardWidth = LocalConfiguration.current.screenWidthDp.dp * 0.34f
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = CwDimens.screenMargin),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        flingBehavior = rememberSnapFlingBehavior(state),
    ) {
        items(tracks, key = { it.id }) { track ->
            val source = remember { MutableInteractionSource() }
            Column(
                Modifier
                    .width(cardWidth)
                    .clickable(interactionSource = source, indication = null) {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onPlay(track)
                    }
                    .pressScale(source, pressed = 0.965f),
            ) {
                CoverImage(
                    url = track.coverUrl,
                    seed = track.id,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(CwDimens.radiusArtCard)),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    track.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (track.id == currentTrackId) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onBackground
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Skeletons mirror the real card geometry; shown only when there is no data at all. */
@Composable
private fun HomeSkeleton() {
    val cardWidth = LocalConfiguration.current.screenWidthDp.dp * 0.42f
    Column {
        Box(
            Modifier
                .padding(start = CwDimens.screenMargin, top = 18.dp, bottom = 10.dp)
                .size(width = 180.dp, height = 22.dp)
                .shimmer(RoundedCornerShape(6.dp)),
        )
        Row(
            Modifier.padding(horizontal = CwDimens.screenMargin),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            repeat(3) {
                Column {
                    Box(
                        Modifier
                            .size(cardWidth)
                            .shimmer(RoundedCornerShape(CwDimens.radiusArtCard)),
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .size(width = cardWidth * 0.8f, height = 13.dp)
                            .shimmer(RoundedCornerShape(4.dp)),
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .size(width = cardWidth * 0.5f, height = 11.dp)
                            .shimmer(RoundedCornerShape(4.dp)),
                    )
                }
            }
        }
    }
}

