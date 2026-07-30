package com.cloudwave.android.ui.modifier

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import com.cloudwave.android.ui.theme.Motion

/**
 * iOS-style press feedback: a slight scale-down plus dimming, no ripple.
 * Pair with `clickable(interactionSource, indication = null)`.
 */
fun Modifier.pressScale(
    source: MutableInteractionSource,
    pressed: Float = 0.97f,
    dim: Float = 0.82f,
): Modifier = composed {
    val isPressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressed else 1f,
        animationSpec = Motion.snappyFloat(),
        label = "pressScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (isPressed) dim else 1f,
        animationSpec = Motion.snappyFloat(),
        label = "pressDim",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}
