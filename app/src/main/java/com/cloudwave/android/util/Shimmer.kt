package com.cloudwave.android.util

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import com.cloudwave.android.ui.theme.CwSurface
import com.cloudwave.android.ui.theme.CwSurfaceVariant

/**
 * Skeleton shimmer. The sweep phase is read inside the draw block, so the
 * infinite transition invalidates draw only — no recomposition per frame.
 */
fun Modifier.shimmer(shape: Shape = RectangleShape): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1250, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "shimmerX",
    )
    clip(shape).drawWithCache {
        val w = size.width
        onDrawBehind {
            val start = -w + 2f * w * x
            drawRect(
                Brush.linearGradient(
                    listOf(CwSurface, CwSurfaceVariant, CwSurface),
                    start = Offset(start, 0f),
                    end = Offset(start + w * 0.9f, size.height),
                ),
            )
        }
    }
}
