package com.cloudwave.android.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cloudwave.android.ui.theme.CwColors

/**
 * iOS-style separator: hairline-thin, inset so it starts at the artwork's trailing
 * edge rather than the screen edge.
 */
@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    startInset: Dp = 0.dp,
) {
    HorizontalDivider(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startInset)
            .height(Dp.Hairline),
        thickness = Dp.Hairline,
        color = CwColors.hairline,
    )
}
