package com.cloudwave.android.ui.screens.queue

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cloudwave.android.playback.QueueItem
import com.cloudwave.android.ui.components.CoverImage
import com.cloudwave.android.ui.components.EqualizerBars
import com.cloudwave.android.ui.components.HairlineDivider
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.theme.CwDimens
import com.cloudwave.android.ui.theme.CwSurface

/**
 * "Далее" — the live player timeline. Unlike the web client, which derived the
 * queue from whatever page you were on, this reflects the actual ExoPlayer
 * timeline, so it can be reordered and appended to.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    queue: List<QueueItem>,
    isPlaying: Boolean,
    onDismiss: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentIndex = queue.indexOfFirst { it.isCurrent }
    val upNext = if (currentIndex >= 0) queue.drop(currentIndex + 1) else queue

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CwSurface,
    ) {
        Column(Modifier.navigationBarsPadding()) {
            Text(
                "Далее",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(
                    start = CwDimens.screenMargin,
                    end = CwDimens.screenMargin,
                    bottom = 8.dp,
                ),
            )

            if (currentIndex >= 0) {
                QueueRow(
                    item = queue[currentIndex],
                    isPlaying = isPlaying,
                    onClick = {},
                    onRemove = null,
                )
                HairlineDivider(startInset = CwDimens.separatorInset)
            }

            if (upNext.isEmpty()) {
                Box(
                    Modifier.fillMaxWidth().padding(36.dp),
                    Alignment.Center,
                ) {
                    Text(
                        "Очередь пуста",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn {
                    items(upNext, key = { it.index }) { item ->
                        QueueRow(
                            item = item,
                            isPlaying = false,
                            onClick = { onJumpTo(item.index) },
                            onRemove = { onRemove(item.index) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun QueueRow(
    item: QueueItem,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .pressScale(source, pressed = 0.99f)
            .padding(start = CwDimens.screenMargin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverImage(
            url = item.artworkUri,
            seed = item.trackId,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(CwDimens.radiusArtSmall)),
        )
        Spacer(Modifier.width(12.dp))
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (item.isCurrent) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                item.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (item.isCurrent) {
            EqualizerBars(
                playing = isPlaying,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(width = 15.dp, height = 14.dp),
            )
            Spacer(Modifier.width(CwDimens.screenMargin))
        } else if (onRemove != null) {
            IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Убрать из очереди",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
