package com.cloudwave.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * The accent colour drives [MaterialTheme]'s primary role; the appearance mode picks
 * between the two palettes. Dark was the app's only look originally, and stays the
 * one the design was drawn for.
 */
@Composable
fun CloudWaveTheme(
    appearance: AppearanceMode = AppearanceMode.Default,
    accent: Accent = Accent.Default,
    content: @Composable () -> Unit,
) {
    val dark = when (appearance) {
        AppearanceMode.System -> isSystemInDarkTheme()
        AppearanceMode.Light -> false
        AppearanceMode.Dark -> true
    }

    // The accents range from near-black violet to bright green, so a fixed label
    // colour is unreadable on at least one of them either way round.
    val onAccent = if (accent.color.luminance() > 0.45f) Color.Black else Color.White

    val scheme = if (dark) {
        darkColorScheme(
            primary = accent.color,
            onPrimary = onAccent,
            primaryContainer = accent.color.copy(alpha = 0.22f),
            onPrimaryContainer = accent.color,
            secondary = accent.color,
            onSecondary = onAccent,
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
    } else {
        lightColorScheme(
            primary = accent.color,
            onPrimary = onAccent,
            primaryContainer = accent.color.copy(alpha = 0.18f),
            onPrimaryContainer = accent.color,
            secondary = accent.color,
            onSecondary = onAccent,
            background = CwBackgroundLight,
            onBackground = CwOnBackgroundLight,
            surface = CwSurfaceLight,
            onSurface = CwOnBackgroundLight,
            surfaceVariant = CwSurfaceVariantLight,
            onSurfaceVariant = CwOnSurfaceVariantLight,
            outline = CwOutlineLight,
            outlineVariant = CwOutlineLight,
            error = CwErrorLight,
            onError = Color.White,
        )
    }

    CompositionLocalProvider(LocalCwExtraColors provides extraColors(dark)) {
        MaterialTheme(
            colorScheme = scheme,
            typography = CloudWaveTypography,
            content = content,
        )
    }
}
