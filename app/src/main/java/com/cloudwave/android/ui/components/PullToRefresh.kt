package com.cloudwave.android.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Shortest time the spinner stays up, so a cached refresh doesn't just flicker. */
private const val MIN_SPINNER_MS = 550L

/**
 * Pull-to-refresh with the opt-in and the spinner's lifetime handled once.
 *
 * Most of the refreshes here are fire-and-forget — the repositories push new values
 * through their own flows rather than returning — so the spinner is driven by a
 * timer rather than by the call completing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CwPullToRefresh(
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            onRefresh()
            refreshing = true
            scope.launch {
                delay(MIN_SPINNER_MS)
                refreshing = false
            }
        },
        modifier = modifier.fillMaxSize(),
    ) {
        content()
    }
}
