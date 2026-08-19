package com.cloudwave.android.playback

import android.os.Bundle
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionCommands
import com.google.common.collect.ImmutableList

/**
 * Like and shuffle as session commands, so they appear on surfaces that have no UI of
 * ours — Android Auto's playback screen, the notification, Wear.
 *
 * Both are custom rather than player commands because "liked" lives on the server, and
 * because the button has to redraw with a filled or hollow heart as the state flips.
 */
@UnstableApi
object MediaButtons {

    const val ACTION_TOGGLE_LIKE = "com.cloudwave.android.action.TOGGLE_LIKE"
    const val ACTION_TOGGLE_SHUFFLE = "com.cloudwave.android.action.TOGGLE_SHUFFLE"

    private val likeCommand = SessionCommand(ACTION_TOGGLE_LIKE, Bundle.EMPTY)
    private val shuffleCommand = SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY)

    fun sessionCommands(): SessionCommands =
        MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
            .buildUpon()
            .add(likeCommand)
            .add(shuffleCommand)
            .build()

    fun preferences(liked: Boolean, shuffleEnabled: Boolean): ImmutableList<CommandButton> =
        ImmutableList.of(
            CommandButton.Builder(
                if (liked) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED,
            )
                .setSessionCommand(likeCommand)
                .setDisplayName(if (liked) "Убрать из любимых" else "В любимые")
                .build(),
            CommandButton.Builder(
                if (shuffleEnabled) {
                    CommandButton.ICON_SHUFFLE_ON
                } else {
                    CommandButton.ICON_SHUFFLE_OFF
                },
            )
                .setSessionCommand(shuffleCommand)
                .setDisplayName("Перемешать")
                .build(),
        )
}
