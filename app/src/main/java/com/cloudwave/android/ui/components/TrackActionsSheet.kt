package com.cloudwave.android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.theme.CwDimens

/**
 * Long-press / ⋯ menu for a track. On the web this menu was unreachable on
 * phone-width screens; here it is a proper sheet reachable from every list.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TrackActionsSheet(
    track: Track,
    liked: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenAlbum: (() -> Unit)?,
    onOpenArtist: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            // Header: which track these actions apply to.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(CwDimens.screenMargin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverImage(
                    url = track.coverUrl,
                    seed = track.id,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(CwDimens.radiusArtSmall)),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HairlineDivider(startInset = CwDimens.screenMargin)

            SheetAction(Icons.Filled.PlayArrow, "Воспроизвести") {
                onPlay(); onDismiss()
            }
            SheetAction(
                icon = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                label = if (liked) "Убрать из избранного" else "В избранное",
                tinted = liked,
                onClick = { onToggleLike(); onDismiss() },
            )
            SheetAction(Icons.AutoMirrored.Filled.PlaylistPlay, "Играть следующим") {
                onPlayNext(); onDismiss()
            }
            SheetAction(Icons.AutoMirrored.Filled.QueueMusic, "В конец очереди") {
                onAddToQueue(); onDismiss()
            }
            SheetAction(Icons.AutoMirrored.Filled.PlaylistAdd, "Добавить в плейлист") {
                onAddToPlaylist()
            }
            if (onOpenAlbum != null) {
                SheetAction(Icons.Filled.Album, "Перейти к альбому") {
                    onOpenAlbum(); onDismiss()
                }
            }
            SheetAction(Icons.Filled.Person, "Перейти к исполнителю") {
                onOpenArtist(); onDismiss()
            }
            if (onRemoveFromPlaylist != null) {
                SheetAction(
                    icon = Icons.Filled.RemoveCircleOutline,
                    label = "Удалить из плейлиста",
                    destructive = true,
                ) { onRemoveFromPlaylist(); onDismiss() }
            }
        }
    }
}

@Composable
private fun SheetAction(
    icon: ImageVector,
    label: String,
    tinted: Boolean = false,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val tint = when {
        destructive -> MaterialTheme.colorScheme.error
        tinted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onBackground
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .pressScale(source, pressed = 0.99f)
            .padding(horizontal = CwDimens.screenMargin, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

