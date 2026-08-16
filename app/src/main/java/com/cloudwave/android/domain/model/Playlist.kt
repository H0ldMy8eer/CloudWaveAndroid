package com.cloudwave.android.domain.model

data class Playlist(
    val id: String,
    val name: String,
    val icon: String,
    val description: String,
)

data class PlaylistDetail(
    val playlist: Playlist,
    val tracks: List<Track>,
)
