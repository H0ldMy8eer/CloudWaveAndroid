package com.cloudwave.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * CloudWave is dark-only, like the web listener. The accent colour is the only
 * thing the user can change, and it drives [MaterialTheme]'s primary role.
 */
@Composable
fun CloudWaveTheme(
    accent: Accent = Accent.Default,
    content: @Composable () -> Unit,
) {
    val scheme = darkColorScheme(
        primary = accent.color,
        onPrimary = Color.Black,
        primaryContainer = accent.color.copy(alpha = 0.22f),
        onPrimaryContainer = accent.color,
        secondary = accent.color,
        onSecondary = Color.Black,
        background = CwBackground,
        onBackground = CwOnBackground,
        surface = CwSurface,
        onSurface = CwOnBackground,
        surfaceVariant = CwSurfaceVariant,
        onSurfaceVariant = CwOnSurfaceVariant,
        outline = CwOutline,
        outlineVariant = CwOutline,
        error = CwError,
        onError = Color.Black,
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = CloudWaveTypography,
        content = content,
    )
}
