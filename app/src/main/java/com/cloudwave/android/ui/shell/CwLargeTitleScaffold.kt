package com.cloudwave.android.ui.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cloudwave.android.ui.components.HairlineDivider
import com.cloudwave.android.ui.modifier.chromeSurface
import com.cloudwave.android.ui.theme.CwDimens

/**
 * Apple's large-title pattern, hand-rolled on a [LazyListState].
 *
 * The screen's list must emit [LargeTitleItem] as its FIRST item; as it scrolls
 * away, the compact centred bar fades in over ~44dp with a 9dp rise. A linear
 * ramp tied to scroll — deliberately not a spring.
 */
@Composable
fun CwCompactTitleBar(
    title: String,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val collapseRange = with(density) { 44.dp.toPx() }

    // Fraction of the large title scrolled away, 0..1. Read via derivedStateOf so
    // only frames where the value actually changes invalidate.
    val collapsed by remember(listState) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / collapseRange).coerceIn(0f, 1f)
            }
        }
    }

    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = collapsed }
            .chromeSurface(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(WindowInsets.statusBars.asPaddingValues())
                .height(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.graphicsLayer {
                    translationY = (1f - collapsed) * 9.dp.toPx()
                },
            )
        }
        HairlineDivider()
    }
}

/**
 * The large title itself — emit as the first item of the screen's list. [trailing]
 * sits at the end of the same row, which is where the home header's avatar goes.
 */
@Composable
fun LargeTitleItem(title: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(
                start = CwDimens.screenMargin,
                end = if (trailing == null) CwDimens.screenMargin else 6.dp,
                top = 6.dp,
                bottom = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}
