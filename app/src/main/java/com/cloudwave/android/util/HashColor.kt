package com.cloudwave.android.util

import androidx.compose.ui.graphics.Color

/**
 * Port of the web client's `hashStr` (frontend/src/utils.js):
 * `h = (h * 31 + charCode) | 0` is exactly Kotlin's [String.hashCode], so the two
 * clients generate identical placeholder art for the same seed.
 */
fun seedHash(seed: String): Int {
    val h = seed.hashCode()
    // abs(Int.MIN_VALUE) is still negative — clamp before taking the modulus.
    return if (h == Int.MIN_VALUE) Int.MAX_VALUE else kotlin.math.abs(h)
}

data class ArtSpec(val hue1: Float, val hue2: Float, val pattern: Int)

fun artSpecFor(seed: String): ArtSpec {
    val h = seedHash(seed)
    val hue1 = (h % 360).toFloat()
    val hue2 = ((hue1 + 60f + (h % 80)) % 360f)
    return ArtSpec(hue1, hue2, h % 5)
}

/**
 * The web uses `oklch()`, which Compose has no equivalent for. HSL at these
 * lightness/chroma levels is visually close enough for a placeholder.
 */
fun artColorTop(hue: Float): Color = Color.hsl(hue, 0.55f, 0.42f)

fun artColorBottom(hue: Float): Color = Color.hsl(hue, 0.50f, 0.24f)

fun artHighlight(hue: Float): Color = Color.hsl(hue, 0.70f, 0.62f)
