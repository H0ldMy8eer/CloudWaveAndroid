package com.cloudwave.android.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Apple uses small radii on small artwork and bigger ones only on big surfaces —
 * a 48dp cover with a 12dp radius reads as a blob, so resist rounding everything.
 */
object CwDimens {
    val screenMargin = 16.dp

    val radiusArtSmall = 6.dp     // 48dp list covers
    val radiusArtCard = 10.dp     // carousel cards
    val radiusArtLarge = 12.dp    // Now Playing artwork
    val radiusField = 12.dp
    val radiusSheet = 16.dp

    val trackRowHeight = 60.dp
    val trackArt = 48.dp

    /** Where inset separators start: margin + art + gap. */
    val separatorInset = 76.dp

    val miniPlayerHeight = 64.dp
    val tabBarHeight = 56.dp
}
