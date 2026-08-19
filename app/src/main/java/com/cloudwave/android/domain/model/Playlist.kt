package com.cloudwave.android.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector

data class Playlist(
    val id: String,
    val name: String,
    val icon: String,
    val description: String,
) {
    /**
     * The backend stores a short icon name chosen on the web client. Anything it
     * doesn't recognise falls back to a generic note rather than rendering nothing.
     */
    val iconVector: ImageVector
        get() = when (icon.trim().lowercase()) {
            "music", "note" -> Icons.Filled.MusicNote
            "heart", "love" -> Icons.Filled.Favorite
            "star", "favorite" -> Icons.Filled.Star
            "fire", "hot" -> Icons.Filled.LocalFireDepartment
            "chill", "moon", "night" -> Icons.Filled.NightsStay
            "workout", "run", "energy" -> Icons.Filled.Bolt
            "party" -> Icons.Filled.Celebration
            "headphones" -> Icons.Filled.Headphones
            "guitar", "rock" -> Icons.Filled.Audiotrack
            "wave", "cloud" -> Icons.Filled.GraphicEq
            else -> Icons.Filled.LibraryMusic
        }
}

/** The choices offered when creating a playlist, in the order the web client shows them. */
val PLAYLIST_ICONS = listOf(
    "music", "heart", "star", "fire", "chill", "workout", "party", "headphones",
    "guitar", "wave",
)

data class PlaylistDetail(
    val playlist: Playlist,
    val tracks: List<Track>,
)
