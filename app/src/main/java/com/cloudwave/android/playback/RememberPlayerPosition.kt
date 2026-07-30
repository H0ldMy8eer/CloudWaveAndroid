package com.cloudwave.android.playback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay

/**
 * Polls the player position while playing, 4×/second. Used ONLY inside the mini
 * player progress line and the Now Playing scrub bar; the main [PlaybackUiState]
 * deliberately has no position so the rest of the tree never recomposes on ticks.
 *
 * Read the returned state inside a draw lambda where possible so only the draw
 * phase invalidates.
 */
@Composable
fun rememberPlayerPosition(
    connection: PlayerConnection,
    isPlaying: Boolean,
): LongState {
    val state = remember { mutableLongStateOf(connection.currentPositionMs()) }
    LaunchedEffect(isPlaying) {
        state.longValue = connection.currentPositionMs()
        while (isPlaying) {
            delay(250)
            state.longValue = connection.currentPositionMs()
        }
    }
    return state
}
