package com.cloudwave.android.ui.screens.nowplaying

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.cloudwave.android.ui.theme.Motion
import com.cloudwave.android.util.formatDurationMs

/**
 * Apple-style scrubber: a 3dp track that thickens to 7dp under the finger, labels
 * that grow slightly while dragging, and a spring back on release.
 *
 * Ownership rule: while dragging, the position shown is local; after `seekTo`, a
 * ~600ms "pending seek" window ignores the poller (which can report the pre-seek
 * position for a tick or two).
 */
@Composable
fun ScrubBar(
    position: LongState,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.25f),
) {
    val haptics = LocalHapticFeedback.current

    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var pendingSeekUntil by remember { mutableLongStateOf(0L) }
    var pendingFraction by remember { mutableFloatStateOf(0f) }

    val barHeight by animateDpAsState(
        if (dragging) 7.dp else 3.dp,
        Motion.snappy(),
        label = "scrubHeight",
    )
    val labelScale by animateFloatAsState(
        if (dragging) 1.08f else 1f,
        Motion.snappy(),
        label = "scrubLabel",
    )

    fun currentFraction(): Float {
        if (durationMs <= 0) return 0f
        return when {
            dragging -> dragFraction
            System.currentTimeMillis() < pendingSeekUntil -> pendingFraction
            else -> (position.longValue.toFloat() / durationMs).coerceIn(0f, 1f)
        }
    }

    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(24.dp)
                // Drag and tap are pointer-only, so TalkBack needs the position
                // exposed as an adjustable range or the scrubber is unusable.
                .semantics {
                    contentDescription = "Позиция воспроизведения"
                    if (durationMs > 0) {
                        progressBarRangeInfo = ProgressBarRangeInfo(
                            current = currentFraction() * durationMs,
                            range = 0f..durationMs.toFloat(),
                        )
                        setProgress { target ->
                            val clamped = target.coerceIn(0f, durationMs.toFloat())
                            pendingFraction = clamped / durationMs
                            pendingSeekUntil = System.currentTimeMillis() + 600
                            onSeek(clamped.toLong())
                            true
                        }
                    }
                }
                .pointerInput(durationMs) {
                    if (durationMs <= 0) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDragEnd = {
                            dragging = false
                            pendingFraction = dragFraction
                            pendingSeekUntil = System.currentTimeMillis() + 600
                            onSeek((dragFraction * durationMs).toLong())
                        },
                        onDragCancel = { dragging = false },
                    ) { change, _ ->
                        dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                }
                .pointerInput(durationMs) {
                    if (durationMs <= 0) return@pointerInput
                    detectTapGestures { offset ->
                        val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                        pendingFraction = fraction
                        pendingSeekUntil = System.currentTimeMillis() + 600
                        onSeek((fraction * durationMs).toLong())
                    }
                },
        ) {
            val h = barHeight.toPx()
            val y = (size.height - h) / 2f
            val radius = CornerRadius(h / 2f, h / 2f)
            drawRoundRect(
                inactiveColor,
                topLeft = Offset(0f, y),
                size = Size(size.width, h),
                cornerRadius = radius,
            )
            val fraction = currentFraction()
            if (fraction > 0f) {
                drawRoundRect(
                    activeColor,
                    topLeft = Offset(0f, y),
                    size = Size(size.width * fraction, h),
                    cornerRadius = radius,
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
            val fraction = currentFraction()
            val shownMs = if (durationMs > 0) (fraction * durationMs).toLong() else 0L
            Text(
                formatDurationMs(shownMs),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.graphicsLayer {
                    scaleX = labelScale
                    scaleY = labelScale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                },
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (durationMs > 0) "−" + formatDurationMs(durationMs - shownMs) else "--:--",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.graphicsLayer {
                    scaleX = labelScale
                    scaleY = labelScale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)
                },
            )
        }
    }
}
