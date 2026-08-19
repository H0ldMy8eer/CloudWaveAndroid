package com.cloudwave.android.ui.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.theme.CwDimens
import com.cloudwave.android.util.formatDuration

/**
 * The one track row used everywhere. Apple-style: 48dp art, headline title,
 * subhead artist, inset hairline below, press dim instead of ripple, and an
 * animated equaliser on the playing row.
 *
 * Duration renders only when [showDuration] (album context) and the value exists —
 * "00:00" for an unknown duration is banned.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMore: (() -> Unit)? = null,
    liked: Boolean = false,
    onToggleLike: (() -> Unit)? = null,
    showDuration: Boolean = false,
    showDivider: Boolean = true,
    /** Set inside an album, where the position matters more than repeating one cover. */
    trackNumber: Int? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }

    Box(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(CwDimens.trackRowHeight)
                .combinedClickable(
                    interactionSource = source,
                    indication = null,
                    onLongClick = onMore?.let {
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            it()
                        }
                    },
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onClick()
                }
                .pressScale(source, pressed = 0.985f)
                .padding(start = CwDimens.screenMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (trackNumber != null) {
                Box(
                    Modifier.size(CwDimens.trackArt),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        trackNumber.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            } else {
                CoverImage(
                    url = track.coverUrl,
                    seed = track.id,
                    modifier = Modifier
                        .size(CwDimens.trackArt)
                        .clip(RoundedCornerShape(CwDimens.radiusArtSmall)),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onBackground
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isCurrent) {
                Spacer(Modifier.width(8.dp))
                EqualizerBars(
                    playing = isPlaying,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(width = 15.dp, height = 14.dp),
                )
            }
            if (showDuration && track.durationSecs != null) {
                Spacer(Modifier.width(10.dp))
                Text(
                    formatDuration(track.durationSecs),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onToggleLike != null) {
                LikeButton(
                    liked = liked,
                    onToggle = onToggleLike,
                    iconSize = 18.dp,
                    touchSize = 40.dp,
                )
            }
            if (onMore != null) {
                IconButton(onClick = onMore, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Filled.MoreHoriz,
                        contentDescription = "Ещё",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                Spacer(Modifier.width(CwDimens.screenMargin))
            }
        }
        if (showDivider) {
            HairlineDivider(
                startInset = CwDimens.separatorInset,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
}
