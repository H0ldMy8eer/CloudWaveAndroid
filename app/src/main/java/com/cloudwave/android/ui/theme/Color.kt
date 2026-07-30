package com.cloudwave.android.ui.theme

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

val CwBackground = Color(0xFF0D0D0F)
val CwSurface = Color(0xFF1A1A1C)
val CwSurfaceVariant = Color(0xFF242428)
val CwOnBackground = Color(0xFFF2F2F4)
val CwOnSurfaceVariant = Color(0xFF9A9AA2)
val CwOutline = Color(0xFF3A3A3E)
val CwError = Color(0xFFFF6B6B)

/** Hairline separators, iOS-style: white at low alpha, inset from the leading edge. */
val CwHairline = Color(0x26FFFFFF)

/** Filled text-field background (login), no floating label. */
val CwFieldFill = Color(0xFF1E1E22)

/** Chrome (tab bar / mini player) fallback fill when backdrop blur is unavailable. */
val CwChrome = Color(0xF71A1A1C)
