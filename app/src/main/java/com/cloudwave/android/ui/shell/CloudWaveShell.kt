package com.cloudwave.android.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cloudwave.android.AppContainer
import com.cloudwave.android.playback.PlayerConnection
import com.cloudwave.android.ui.modifier.ChromeFadeStrip
import com.cloudwave.android.ui.screens.library.LibraryScreen
import com.cloudwave.android.ui.screens.library.LibraryViewModel
import com.cloudwave.android.ui.theme.CwDimens

/**
 * Bottom padding screens must give their scrollables so content clears the tab
 * bar and (when present) the mini player. Animated once when playback starts or
 * stops — never on scroll.
 */
val LocalContentInsets = compositionLocalOf { PaddingValues(0.dp) }

@Composable
fun CloudWaveShell(
    container: AppContainer,
    playerConnection: PlayerConnection,
    onOpenNowPlaying: () -> Unit,
) {
    val navController = rememberNavController()
    val playback by playerConnection.state.collectAsState()
    val hasPlayer = playback.hasQueue

    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val chromeHeight by animateDpAsState(
        targetValue = CwDimens.tabBarHeight + navBarInset +
            if (hasPlayer) MiniPlayerTotalHeight else 0.dp,
        animationSpec = com.cloudwave.android.ui.theme.Motion.settle(),
        label = "chromeHeight",
    )

    val layoutDirection = LocalLayoutDirection.current
    val contentInsets = remember(chromeHeight) {
        PaddingValues(bottom = chromeHeight)
    }

    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalContentInsets provides contentInsets) {
            ShellNavHost(navController, container, playerConnection)
        }

        // Chrome stack pinned to the bottom: fade strip, mini player, tab bar.
        Column(Modifier.align(Alignment.BottomCenter)) {
            ChromeFadeStrip()
            AnimatedVisibility(
                visible = hasPlayer,
                enter = expandVertically(com.cloudwave.android.ui.theme.Motion.settle()) + fadeIn(),
                exit = shrinkVertically(com.cloudwave.android.ui.theme.Motion.settle()) + fadeOut(),
            ) {
                MiniPlayer(
                    playback = playback,
                    connection = playerConnection,
                    onExpand = onOpenNowPlaying,
                )
            }
            CwBottomBar(
                selected = currentTab(navController),
                onSelect = { tab ->
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        }
    }
}

@Composable
private fun currentTab(navController: NavHostController): Tab {
    val entry by navController.currentBackStackEntryAsState()
    // Type-safe routes serialise to the route class's qualified name.
    val route = entry?.destination?.route ?: return Tab.Library
    return Tab.entries.firstOrNull { tab ->
        route.contains(tab.route::class.qualifiedName ?: " ")
    } ?: Tab.Library
}

@Composable
private fun ShellNavHost(
    navController: NavHostController,
    container: AppContainer,
    playerConnection: PlayerConnection,
) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        enterTransition = { fadeIn(androidx.compose.animation.core.tween(90)) },
        exitTransition = { fadeOut(androidx.compose.animation.core.tween(90)) },
    ) {
        composable<HomeRoute> { HomeTab(container, playerConnection) }

        composable<LibraryRoute> { LibraryTab(container, playerConnection) }

        composable<SearchRoute> { SearchTab(container, playerConnection) }

        composable<FavoritesRoute> { FavoritesTab(container, playerConnection) }
    }
}

@Composable
private fun tabContentPadding(): PaddingValues {
    val bottom = LocalContentInsets.current.calculateBottomPadding()
    val statusInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    return PaddingValues(top = statusInset, bottom = bottom)
}

@Composable
private fun HomeTab(container: AppContainer, playerConnection: PlayerConnection) {
    val vm: com.cloudwave.android.ui.screens.home.HomeViewModel = viewModel(
        key = "home",
        factory = viewModelFactory {
            initializer {
                com.cloudwave.android.ui.screens.home.HomeViewModel(
                    container.catalogRepository,
                    container.trackRepository,
                )
            }
        },
    )
    val state by vm.state.collectAsState()
    val playback by playerConnection.state.collectAsState()

    com.cloudwave.android.ui.screens.home.HomeScreen(
        recent = state.recent,
        albums = state.albums,
        singles = state.singles,
        loading = state.loading,
        currentTrackId = playback.trackId,
        isPlaying = playback.isPlaying,
        onPlayTrack = { track, context ->
            if (track.id == playback.trackId) {
                playerConnection.togglePlayPause()
            } else {
                playerConnection.play(context, context.indexOfFirst { it.id == track.id })
            }
        },
        onOpenAlbum = { album ->
            // Album detail arrives with the next iteration; play it for now.
            playerConnection.play(album.tracks, 0)
        },
        contentPadding = tabContentPadding(),
    )
}

@Composable
private fun SearchTab(container: AppContainer, playerConnection: PlayerConnection) {
    val vm: com.cloudwave.android.ui.screens.search.SearchViewModel = viewModel(
        key = "search",
        factory = viewModelFactory {
            initializer {
                com.cloudwave.android.ui.screens.search.SearchViewModel(
                    container.trackRepository,
                )
            }
        },
    )
    val query by vm.query.collectAsState()
    val results by vm.results.collectAsState()
    val searching by vm.searching.collectAsState()
    val playback by playerConnection.state.collectAsState()

    com.cloudwave.android.ui.screens.search.SearchScreen(
        query = query,
        results = results,
        searching = searching,
        currentTrackId = playback.trackId,
        isPlaying = playback.isPlaying,
        onQueryChange = vm::onQueryChange,
        onTrackClick = { track ->
            if (track.id == playback.trackId) {
                playerConnection.togglePlayPause()
            } else {
                playerConnection.play(results, results.indexOfFirst { it.id == track.id })
            }
        },
        contentPadding = tabContentPadding(),
    )
}

@Composable
private fun FavoritesTab(container: AppContainer, playerConnection: PlayerConnection) {
    val vm: com.cloudwave.android.ui.screens.favorites.FavoritesViewModel = viewModel(
        key = "favorites",
        factory = viewModelFactory {
            initializer {
                com.cloudwave.android.ui.screens.favorites.FavoritesViewModel(
                    container.trackRepository,
                    container.catalogRepository,
                )
            }
        },
    )
    val tracks by vm.tracks.collectAsState()
    val ready by vm.ready.collectAsState()
    val playback by playerConnection.state.collectAsState()

    com.cloudwave.android.ui.screens.favorites.FavoritesScreen(
        tracks = tracks,
        ready = ready,
        currentTrackId = playback.trackId,
        isPlaying = playback.isPlaying,
        onTrackClick = { track ->
            if (track.id == playback.trackId) {
                playerConnection.togglePlayPause()
            } else {
                playerConnection.play(tracks, tracks.indexOfFirst { it.id == track.id })
            }
        },
        contentPadding = tabContentPadding(),
    )
}

@Composable
private fun LibraryTab(container: AppContainer, playerConnection: PlayerConnection) {
    val vm: LibraryViewModel = viewModel(
        key = "library",
        factory = viewModelFactory {
            initializer { LibraryViewModel(container.trackRepository, playerConnection) }
        },
    )
    val state by vm.state.collectAsState()
    val playback by playerConnection.state.collectAsState()
    val listState: LazyListState = rememberLazyListState()
    val bottomInsets = LocalContentInsets.current
    val layoutDirection = LocalLayoutDirection.current
    val statusInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(Modifier.fillMaxSize()) {
        LibraryScreen(
            state = state,
            currentTrackId = playback.trackId,
            isPlaying = playback.isPlaying,
            onTrackClick = { vm.onTrackClick(it, playback.trackId) },
            onLoadMore = vm::loadMore,
            listState = listState,
            contentPadding = PaddingValues(
                start = bottomInsets.calculateStartPadding(layoutDirection),
                top = statusInset + 44.dp,
                end = bottomInsets.calculateEndPadding(layoutDirection),
                bottom = bottomInsets.calculateBottomPadding(),
            ),
            header = { LargeTitleItem("Медиатека") },
        )
        CwCompactTitleBar(
            title = "Медиатека",
            listState = listState,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
