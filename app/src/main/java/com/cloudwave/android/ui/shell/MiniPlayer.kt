package com.cloudwave.android.ui.shell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cloudwave.android.playback.PlaybackUiState
import com.cloudwave.android.playback.PlayerConnection
import com.cloudwave.android.playback.rememberPlayerPosition
import com.cloudwave.android.ui.components.CoverImage
import com.cloudwave.android.ui.components.HairlineDivider
import com.cloudwave.android.ui.modifier.chromeSurface
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.theme.CwDimens

/**
 * Docked above the tab bar. A 2dp accent progress line runs along its top edge,
 * drawn with a deferred position read so the 4Hz polling invalidates draw only.
 */
@Composable
fun MiniPlayer(
    playback: PlaybackUiState,
    connection: PlayerConnection,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val position by rememberPlayerPosition(connection, playback.isPlaying)
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier
            .fillMaxWidth()
            .chromeSurface()
            .clickable(interactionSource = source, indication = null, onClick = onExpand)
            .pressScale(source, pressed = 0.99f, dim = 0.92f),
    ) {
        Canvas(Modifier.fillMaxWidth().height(2.dp)) {
            drawRect(Color.White.copy(alpha = 0.08f))
            val duration = playback.durationMs
            if (duration > 0) {
                val fraction = (position.toFloat() / duration).coerceIn(0f, 1f)
                drawRect(accent, size = size.copy(width = size.width * fraction))
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(CwDimens.miniPlayerHeight)
                .padding(horizontal = CwDimens.screenMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverImage(
                url = playback.artworkUri,
                seed = playback.trackId ?: "mini",
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(CwDimens.radiusArtSmall)),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    playback.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    playback.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = connection::togglePlayPause) {
                Icon(
                    if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (playback.isPlaying) "Пауза" else "Играть",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(28.dp),
                )
            }
            IconButton(onClick = connection::next) {
                Icon(
                    Icons.Filled.SkipNext,
                    contentDescription = "Следующий",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        HairlineDivider()
    }
}

/** Kept for layout math: mini player height including its progress line. */
val MiniPlayerTotalHeight = CwDimens.miniPlayerHeight + 2.dp
