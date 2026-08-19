package com.cloudwave.android.ui.shell

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable object HomeRoute

@Serializable object LibraryRoute

@Serializable object SearchRoute

@Serializable object FavoritesRoute

@Serializable data class AlbumRoute(val albumKey: String)

@Serializable data class ArtistRoute(val artistName: String)

@Serializable object PlaylistsRoute

@Serializable data class PlaylistRoute(val playlistId: String)

@Serializable object ProfileRoute

@Serializable data class GenreRoute(val genre: String)

@Serializable object HistoryRoute

enum class Tab(
    val route: Any,
    val label: String,
    val icon: ImageVector,
) {
    Home(HomeRoute, "Слушать", Icons.Filled.PlayCircle),
    Library(LibraryRoute, "Медиатека", Icons.Filled.LibraryMusic),
    Search(SearchRoute, "Поиск", Icons.Filled.Search),
    Favorites(FavoritesRoute, "Избранное", Icons.Filled.Favorite),
}
