package com.cloudwave.android.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The five accent choices offered by the web listener's appearance picker. */
enum class Accent(val color: Color) {
    Violet(Color(0xFFA855F7)),
    Green(Color(0xFF39FF88)),
    Cyan(Color(0xFF22D3EE)),
    Pink(Color(0xFFFF4D8D)),
    Amber(Color(0xFFFFA726));

    companion object {
        val Default = Violet

        fun fromName(name: String?): Accent =
            entries.firstOrNull { it.name == name } ?: Default
    }
}

/** Which palette to paint with; [System] follows the OS setting. */
enum class AppearanceMode {
    System,
    Light,
    Dark,
    ;

    companion object {
        val Default = System

        fun fromName(name: String?): AppearanceMode =
            entries.firstOrNull { it.name == name } ?: Default
    }
}

// --- Dark palette (the original CloudWave look) ------------------------------------

val CwBackground = Color(0xFF0D0D0F)
val CwSurface = Color(0xFF1A1A1C)
val CwSurfaceVariant = Color(0xFF242428)
val CwOnBackground = Color(0xFFF2F2F4)
val CwOnSurfaceVariant = Color(0xFF9A9AA2)
val CwOutline = Color(0xFF3A3A3E)
val CwError = Color(0xFFFF6B6B)

// --- Light palette ------------------------------------------------------------------

val CwBackgroundLight = Color(0xFFF7F7F9)
val CwSurfaceLight = Color(0xFFFFFFFF)
val CwSurfaceVariantLight = Color(0xFFECECF0)
val CwOnBackgroundLight = Color(0xFF16161A)
val CwOnSurfaceVariantLight = Color(0xFF66666F)
val CwOutlineLight = Color(0xFFD6D6DC)
val CwErrorLight = Color(0xFFC62828)

/**
 * Roles Material has no slot for, so they cannot ride on `MaterialTheme.colorScheme`
 * and still flip with the theme.
 */
@Immutable
data class CwExtraColors(
    /** Tab bar / mini player fill, standing in for a backdrop blur. */
    val chrome: Color,
    /** iOS-style hairline separator, inset from the leading edge. */
    val hairline: Color,
    /** Filled text-field background, no floating label. */
    val fieldFill: Color,
)

private val DarkExtras = CwExtraColors(
    chrome = Color(0xF71A1A1C),
    hairline = Color(0x26FFFFFF),
    fieldFill = Color(0xFF1E1E22),
)

private val LightExtras = CwExtraColors(
    chrome = Color(0xF7FFFFFF),
    hairline = Color(0x1F000000),
    fieldFill = Color(0xFFEDEDF1),
)

internal fun extraColors(dark: Boolean): CwExtraColors = if (dark) DarkExtras else LightExtras

internal val LocalCwExtraColors = staticCompositionLocalOf { DarkExtras }

/** Theme-aware counterpart of `MaterialTheme.colorScheme` for CloudWave's own roles. */
object CwColors {
    val chrome: Color @Composable get() = LocalCwExtraColors.current.chrome
    val hairline: Color @Composable get() = LocalCwExtraColors.current.hairline
    val fieldFill: Color @Composable get() = LocalCwExtraColors.current.fieldFill
}
