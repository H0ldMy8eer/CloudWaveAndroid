package com.cloudwave.android.ui.screens.nowplaying

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.cloudwave.android.appContainer
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.playback.PlaybackUiState
import com.cloudwave.android.playback.PlayerConnection
import com.cloudwave.android.playback.RepeatMode
import com.cloudwave.android.playback.rememberPlayerPosition
import com.cloudwave.android.ui.components.CoverImage
import com.cloudwave.android.ui.components.LikeButton
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.theme.CwDimens
import com.cloudwave.android.ui.theme.Motion
import kotlin.math.roundToInt

/**
 * The full-screen player. Rises as a sheet, dismisses by swipe (rubber-banded),
 * and paints itself in the artwork's colours.
 */
@Composable
fun NowPlayingScreen(
    playback: PlaybackUiState,
    connection: PlayerConnection,
    liked: Boolean,
    onToggleLike: () -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val haptics = LocalHapticFeedback.current

    // The overflow actions need a full Track, which the playback state does not
    // carry — only the catalog has album, genre and duration.
    val currentTrack = playback.trackId?.let(container.catalogRepository::byId)

    BackHandler(onBack = onDismiss)

    // Colour extraction re-runs per track. `produceState` alone was not enough:
    // its `initialValue` is only ever applied once, so a failed extraction left
    // the *first* track's colours on screen forever. Driving an explicit state
    // from a keyed LaunchedEffect guarantees every track change repaints.
    val colorSource = remember { ArtworkColorSource(context, container.imageLoader) }
    var backdrop by remember {
        mutableStateOf(colorSource.fallbackFor(playback.trackId ?: "np"))
    }
    LaunchedEffect(playback.trackId, playback.artworkUri) {
        val seed = playback.trackId ?: "np"
        // Show the seed-derived colours immediately, then refine from the artwork.
        backdrop = colorSource.fallbackFor(seed)
        backdrop = colorSource.extract(playback.artworkUri, seed)
    }

    // Drag-to-dismiss with rubber-banding; flicks dismiss, slow drags spring back.
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dismissing by remember { mutableStateOf(false) }
    val settledOffset by animateFloatAsState(
        targetValue = if (dismissing) 3000f else dragOffset,
        animationSpec = Motion.sheet(),
        finishedListener = { if (dismissing) onDismiss() },
        label = "npSettle",
    )
    val shownOffset = if (dragOffset > 0f && !dismissing) dragOffset else settledOffset

    LaunchedEffect(playback.trackId) {
        // A track change while dragging shouldn't leave the sheet half-lowered.
        if (!dismissing) dragOffset = 0f
    }

    Box(
        Modifier
            .fillMaxSize()
            .offset { IntOffset(0, shownOffset.roundToInt().coerceAtLeast(0)) }
            .pointerInput(Unit) {
                var velocity = 0f
                detectVerticalDragGestures(
                    onDragStart = { velocity = 0f },
                    onDragEnd = {
                        if (velocity > 2.2f || dragOffset > size.height * 0.35f) {
                            dismissing = true
                        } else {
                            dragOffset = 0f
                        }
                    },
                    onDragCancel = { dragOffset = 0f },
                ) { change, delta ->
                    velocity = delta / (change.uptimeMillis - change.previousUptimeMillis)
                        .coerceAtLeast(1L)
                    val raw = (dragOffset + delta).coerceAtLeast(0f)
                    // Rubber-banding: the further down, the heavier it gets.
                    dragOffset = raw / (1f + raw / (size.height * 1.6f))
                }
            },
    ) {
        ArtworkBackdrop(backdrop)

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            // Grabber + collapse chevron.
            Box(Modifier.fillMaxWidth().height(48.dp)) {
                androidx.compose.foundation.Canvas(
                    Modifier
                        .align(Alignment.Center)
                        .size(width = 36.dp, height = 5.dp),
                ) {
                    drawRoundRect(
                        Color.White.copy(alpha = 0.35f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                            size.height / 2f,
                        ),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Свернуть",
                        tint = Color.White.copy(alpha = 0.7f),
                    )
                }
            }

            Spacer(Modifier.weight(0.6f))

            // The signature move: artwork breathes with playback.
            val artScale by animateFloatAsState(
                targetValue = if (playback.isPlaying) 1f else 0.84f,
                animationSpec = Motion.bouncyFloat(),
                label = "artScale",
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center,
            ) {
                CoverImage(
                    url = playback.artworkUri,
                    seed = playback.trackId ?: "np",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                            shadowElevation = 24.dp.toPx() * artScale
                            shape = RoundedCornerShape(CwDimens.radiusArtLarge)
                            clip = true
                        },
                )
            }

            Spacer(Modifier.weight(0.5f))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        playback.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth().basicMarquee(),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        playback.artist,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                LikeButton(
                    liked = liked,
                    onToggle = onToggleLike,
                    iconSize = 24.dp,
                    touchSize = 48.dp,
                    inactiveTint = Color.White.copy(alpha = 0.7f),
                )
            }

            Spacer(Modifier.height(20.dp))

            val position = rememberPlayerPosition(connection, playback.isPlaying)
            ScrubBar(
                position = position,
                durationMs = playback.durationMs,
                onSeek = connection::seekTo,
            )

            Spacer(Modifier.height(10.dp))

            // Transport: shuffle · prev · play · next · repeat-one.
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransportToggle(
                    icon = Icons.Filled.Shuffle,
                    active = playback.shuffleEnabled,
                    contentDescription = "Перемешать",
                ) { connection.setShuffle(!playback.shuffleEnabled) }

                TransportButton(Icons.Filled.SkipPrevious, "Назад", 44.dp) {
                    connection.previous()
                }

                PlayPauseButton(playback.isPlaying) {
                    haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                    connection.togglePlayPause()
                }

                TransportButton(Icons.Filled.SkipNext, "Вперёд", 44.dp) {
                    connection.next()
                }

                TransportToggle(
                    icon = when (playback.repeatMode) {
                        RepeatMode.One -> Icons.Filled.RepeatOne
                        else -> Icons.Filled.Repeat
                    },
                    active = playback.repeatMode != RepeatMode.Off,
                    contentDescription = when (playback.repeatMode) {
                        RepeatMode.Off -> "Повтор выключен"
                        RepeatMode.All -> "Повтор очереди"
                        RepeatMode.One -> "Повтор трека"
                    },
                    onClick = connection::cycleRepeat,
                )
            }

            Spacer(Modifier.height(14.dp))

            VolumeRow()

            Spacer(Modifier.height(6.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val outputIntent = remember(context) { outputSwitcherIntent(context) }
                if (outputIntent != null) {
                    TransportToggle(
                        icon = Icons.Filled.Speaker,
                        active = false,
                        contentDescription = "Устройство вывода",
                        onClick = { context.startActivity(outputIntent) },
                    )
                }

                TransportToggle(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    active = false,
                    contentDescription = "Очередь",
                    onClick = onOpenQueue,
                )

                Box {
                    var menuOpen by remember { mutableStateOf(false) }
                    TransportToggle(
                        icon = Icons.Filled.MoreHoriz,
                        active = false,
                        contentDescription = "Ещё",
                        onClick = { menuOpen = true },
                    )
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Играть следующим") },
                            enabled = currentTrack != null,
                            onClick = {
                                menuOpen = false
                                currentTrack?.let(connection::playNext)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("В конец очереди") },
                            enabled = currentTrack != null,
                            onClick = {
                                menuOpen = false
                                currentTrack?.let(connection::addToQueue)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Добавить в плейлист") },
                            enabled = currentTrack != null,
                            onClick = {
                                menuOpen = false
                                currentTrack?.let(onAddToPlaylist)
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.weight(0.7f))
        }
    }
}

@Composable
private fun TransportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Icon(
        icon,
        contentDescription = contentDescription,
        tint = Color.White,
        modifier = Modifier
            .size(size)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .pressScale(source, pressed = 0.88f),
    )
}

@Composable
private fun TransportToggle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Icon(
        icon,
        contentDescription = contentDescription,
        tint = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.65f),
        modifier = Modifier
            .size(26.dp)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .pressScale(source, pressed = 0.85f),
    )
}

@Composable
private fun PlayPauseButton(isPlaying: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .pressScale(source, pressed = 0.9f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isPlaying) "Пауза" else "Играть",
            tint = Color.White,
            modifier = Modifier.size(56.dp),
        )
    }
}
