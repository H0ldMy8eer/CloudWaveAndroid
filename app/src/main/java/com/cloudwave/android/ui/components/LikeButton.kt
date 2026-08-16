package com.cloudwave.android.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cloudwave.android.ui.theme.Motion
import kotlinx.coroutines.delay

/**
 * Heart with the little overshoot pop on like — the one place a bouncy spring is
 * worth it, because the gesture is the reward.
 */
@Composable
fun LikeButton(
    liked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
    touchSize: Dp = 44.dp,
    inactiveTint: Color? = null,
) {
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }

    // A one-shot pop that fires only on the like → not on unlike, matching iOS.
    var popping by remember { mutableStateOf(false) }
    LaunchedEffect(liked) {
        if (liked) {
            popping = true
            delay(180)
            popping = false
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (popping) 1.28f else 1f,
        animationSpec = Motion.bouncyFloat(),
        label = "likePop",
    )

    Box(
        modifier
            .size(touchSize)
            .clickable(interactionSource = source, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onToggle()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (liked) "Убрать из избранного" else "В избранное",
            tint = if (liked) {
                MaterialTheme.colorScheme.primary
            } else {
                inactiveTint ?: MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        )
    }
}
