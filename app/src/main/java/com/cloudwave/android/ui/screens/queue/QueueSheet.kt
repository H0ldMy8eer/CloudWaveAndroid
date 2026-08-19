package com.cloudwave.android.ui.screens.queue

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.cloudwave.android.playback.QueueItem
import com.cloudwave.android.playback.RepeatMode
import com.cloudwave.android.ui.components.CoverImage
import com.cloudwave.android.ui.components.EqualizerBars
import com.cloudwave.android.ui.components.HairlineDivider
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.theme.CwDimens
import kotlin.math.roundToInt

private val RowHeight = 58.dp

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
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    onDismiss: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onClearQueue: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentIndex = queue.indexOfFirst { it.isCurrent }
    val upNext = remember(queue) {
        if (currentIndex >= 0) queue.drop(currentIndex + 1) else queue
    }
    var confirmingClear by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.navigationBarsPadding()) {
            QueueHeader(
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode,
                canClear = queue.isNotEmpty(),
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
                onClear = { confirmingClear = true },
            )

            if (currentIndex >= 0) {
                QueueRow(
                    item = queue[currentIndex],
                    isPlaying = isPlaying,
                    onClick = onTogglePlayPause,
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
                        "Дальше ничего нет",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                UpNextList(
                    upNext = upNext,
                    // Positions in this list are offset from the player's timeline
                    // by everything at or before the current track.
                    firstTimelineIndex = currentIndex + 1,
                    onJumpTo = onJumpTo,
                    onRemove = onRemove,
                    onMove = onMove,
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (confirmingClear) {
        AlertDialog(
            onDismissRequest = { confirmingClear = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Очистить очередь?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Воспроизведение остановится.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmingClear = false
                        onClearQueue()
                        onDismiss()
                    },
                ) {
                    Text("Очистить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingClear = false }) {
                    Text("Отмена", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }
}

/**
 * Drag-to-reorder over a [LazyColumn].
 *
 * The reorder is kept local until the finger lifts, then committed as a single
 * move. Rewriting the timeline on every crossed row would make the player echo a
 * fresh list mid-gesture and yank the row out from under the drag.
 */
@Composable
private fun UpNextList(
    upNext: List<QueueItem>,
    firstTimelineIndex: Int,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
) {
    val rowHeightPx = with(LocalDensity.current) { RowHeight.toPx() }
    val haptics = LocalHapticFeedback.current

    var order by remember(upNext) { mutableStateOf(upNext) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    LazyColumn {
        items(order, key = { it.index }) { item ->
            val isDragged = item.index == draggingIndex
            QueueRow(
                item = item,
                isPlaying = false,
                onClick = { onJumpTo(item.index) },
                onRemove = { onRemove(item.index) },
                modifier = Modifier
                    .zIndex(if (isDragged) 1f else 0f)
                    .graphicsLayer { translationY = if (isDragged) dragOffset else 0f },
                dragHandle = {
                    DragHandle(
                        onDragStart = {
                            draggingIndex = item.index
                            dragOffset = 0f
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDrag = { delta ->
                            val dragged = draggingIndex ?: return@DragHandle
                            dragOffset += delta
                            val position = order.indexOfFirst { it.index == dragged }
                            if (position < 0) return@DragHandle
                            val target = (position + (dragOffset / rowHeightPx).roundToInt())
                                .coerceIn(0, order.lastIndex)
                            if (target != position) {
                                order = order.toMutableList()
                                    .apply { add(target, removeAt(position)) }
                                dragOffset -= (target - position) * rowHeightPx
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            }
                        },
                        onDragEnd = {
                            val dragged = draggingIndex
                            draggingIndex = null
                            dragOffset = 0f
                            if (dragged == null) return@DragHandle
                            val position = order.indexOfFirst { it.index == dragged }
                            if (position >= 0) {
                                onMove(dragged, firstTimelineIndex + position)
                            }
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun DragHandle(
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    Box(
        Modifier
            .size(44.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onDragStart() },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd,
                    onDrag = { change, amount ->
                        change.consume()
                        onDrag(amount.y)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.DragHandle,
            contentDescription = "Переместить в очереди",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun QueueHeader(
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    canClear: Boolean,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onClear: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = CwDimens.screenMargin, end = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Далее",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )

        IconButton(onClick = onToggleShuffle) {
            Icon(
                Icons.Filled.Shuffle,
                contentDescription = if (shuffleEnabled) "Перемешивание включено" else "Перемешать",
                tint = if (shuffleEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }

        IconButton(onClick = onCycleRepeat) {
            Icon(
                if (repeatMode == RepeatMode.One) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                contentDescription = when (repeatMode) {
                    RepeatMode.Off -> "Повтор выключен"
                    RepeatMode.All -> "Повтор очереди"
                    RepeatMode.One -> "Повтор трека"
                },
                tint = if (repeatMode == RepeatMode.Off) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
        }

        if (canClear) {
            TextButton(onClick = onClear) {
                Text("Очистить", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun QueueRow(
    item: QueueItem,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
    dragHandle: (@Composable () -> Unit)? = null,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .height(RowHeight)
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
        } else {
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Убрать из очереди",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            dragHandle?.invoke()
        }
    }
}
