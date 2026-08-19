package com.cloudwave.android.ui.modifier

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import com.cloudwave.android.ui.theme.CwColors

/**
 * The chrome surface for the tab bar and mini player.
 *
 * Deliberately near-opaque rather than blurred: iOS dark-mode bars are barely
 * translucent anyway, and this exact look ships on every API level instead of
 * only 31+. Content "dissolves" into the chrome via [ChromeFadeStrip] above it.
 */
@Composable
fun Modifier.chromeSurface(): Modifier = background(CwColors.chrome)

/**
 * A short vertical gradient placed directly above bottom chrome so scrolling
 * content fades out instead of being cut by a hard edge.
 */
@Composable
fun ChromeFadeStrip(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(14.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        MaterialTheme.colorScheme.background.copy(alpha = 0.9f),
                    ),
                ),
            ),
    )
}
