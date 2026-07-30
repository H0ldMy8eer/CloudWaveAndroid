package com.cloudwave.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlin.math.sin

/**
 * The 3-bar "now playing" indicator. Bars dance while [playing] and freeze at a
 * mid height on pause. Phase is read only inside the draw block, so the infinite
 * transition never recomposes anything.
 */
@Composable
fun EqualizerBars(
    playing: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 900, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "eqPhase",
    )

    Canvas(modifier) {
        val barWidth = size.width / 5f
        val gap = barWidth
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        // Distinct phase offsets so the bars never move in lockstep.
        val offsets = floatArrayOf(0f, 0.35f, 0.7f)
        for (i in 0..2) {
            val h = if (playing) {
                val wave = sin((phase + offsets[i]) * 2f * Math.PI.toFloat())
                (0.35f + 0.62f * (wave * wave)) * size.height
            } else {
                0.35f * size.height
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barWidth + gap), size.height - h),
                size = Size(barWidth, h),
                cornerRadius = corner,
            )
        }
    }
}
