package com.cloudwave.android.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cloudwave.android.AppContainer
import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.domain.model.AlbumGrouper
import com.cloudwave.android.domain.model.PlaylistDetail
import com.cloudwave.android.domain.model.Track
import com.cloudwave.android.playback.PlayerConnection
import com.cloudwave.android.playback.StreamCache
import com.cloudwave.android.ui.components.CwPullToRefresh
import com.cloudwave.android.ui.components.HairlineDivider
import com.cloudwave.android.ui.components.PlaylistArtwork
import com.cloudwave.android.ui.modifier.ChromeFadeStrip
import com.cloudwave.android.ui.screens.detail.CollectionScreen
import com.cloudwave.android.ui.screens.favorites.FavoritesScreen
import com.cloudwave.android.ui.screens.favorites.FavoritesViewModel
import com.cloudwave.android.ui.screens.home.HomeScreen
import com.cloudwave.android.ui.screens.history.HistoryViewModel
import com.cloudwave.android.ui.screens.home.HomeViewModel
import com.cloudwave.android.ui.screens.library.LibraryScreen
import com.cloudwave.android.ui.screens.library.LibraryViewModel
import com.cloudwave.android.ui.screens.playlists.CreatePlaylistDialog
import com.cloudwave.android.ui.screens.playlists.PlaylistsScreen
import com.cloudwave.android.ui.screens.profile.ChangePasswordDialog
import com.cloudwave.android.ui.screens.profile.EditProfileDialog
import com.cloudwave.android.ui.screens.profile.ProfileScreen
import com.cloudwave.android.ui.screens.profile.ProfileViewModel
import com.cloudwave.android.ui.screens.profile.SignOutDialog
import com.cloudwave.android.ui.screens.search.SearchScreen
import com.cloudwave.android.ui.screens.search.SearchViewModel
import com.cloudwave.android.ui.theme.CwDimens
import com.cloudwave.android.ui.theme.Motion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    actions: TrackActionsState,
    onOpenNowPlaying: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val navController = rememberNavController()
    val playback by playerConnection.state.collectAsState()
    val hasPlayer = playback.hasQueue

    LaunchedEffect(Unit) {
        container.catalogRepository.ensureSynced()
        container.likesRepository.ensureLoaded()
        container.playlistRepository.refresh()
    }

    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val chromeHeight by animateDpAsState(
        targetValue = CwDimens.tabBarHeight + navBarInset +
            if (hasPlayer) MiniPlayerTotalHeight else 0.dp,
        animationSpec = Motion.settle(),
        label = "chromeHeight",
    )
    val contentInsets = remember(chromeHeight) { PaddingValues(bottom = chromeHeight) }

    fun openAlbumFor(track: Track) {
        track.releaseKey?.let { navController.navigate(AlbumRoute(it)) }
    }

    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalContentInsets provides contentInsets) {
            ShellNavHost(navController, container, playerConnection, actions, onMessage)
        }

        Column(Modifier.align(Alignment.BottomCenter)) {
            ChromeFadeStrip()
            AnimatedVisibility(
                visible = hasPlayer,
                enter = expandVertically(Motion.settle()) + fadeIn(),
                exit = shrinkVertically(Motion.settle()) + fadeOut(),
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

        TrackActionsHost(
            state = actions,
            container = container,
            playerConnection = playerConnection,
            onOpenAlbum = ::openAlbumFor,
            onOpenArtist = { navController.navigate(ArtistRoute(it.artist)) },
            onMessage = onMessage,
        )
    }
}

@Composable
private fun currentTab(navController: NavHostController): Tab {
    val entry by navController.currentBackStackEntryAsState()
    // Type-safe routes serialise to the route class's qualified name.
    val route = entry?.destination?.route ?: return Tab.Home
    return Tab.entries.firstOrNull { tab ->
        route.contains(tab.route::class.qualifiedName ?: " ")
    } ?: Tab.Library
}

@Composable
private fun ShellNavHost(
    navController: NavHostController,
    container: AppContainer,
    playerConnection: PlayerConnection,
    actions: TrackActionsState,
    onMessage: (String) -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        enterTransition = { fadeIn(tween(90)) },
        exitTransition = { fadeOut(tween(90)) },
    ) {
        composable<HomeRoute> {
            HomeTab(container, playerConnection, actions, navController)
        }
        composable<LibraryRoute> {
            LibraryTab(container, playerConnection, actions, navController)
        }
        composable<SearchRoute> {
            SearchTab(container, playerConnection, actions, navController)
        }
        composable<FavoritesRoute> {
            FavoritesTab(container, playerConnection, actions)
        }

        // Detail destinations slide in from the trailing edge, iOS push-style.
        composable<AlbumRoute>(
            enterTransition = { slideInHorizontally(Motion.sheet()) { it } + fadeIn(tween(120)) },
            exitTransition = { fadeOut(tween(120)) },
            popExitTransition = {
                slideOutHorizontally(Motion.sheet()) { it } + fadeOut(tween(120))
            },
        ) { entry ->
            AlbumDetail(entry.toRoute<AlbumRoute>().albumKey, container, playerConnection, actions, navController)
        }

        composable<ArtistRoute>(
            enterTransition = { slideInHorizontally(Motion.sheet()) { it } + fadeIn(tween(120)) },
            exitTransition = { fadeOut(tween(120)) },
            popExitTransition = {
                slideOutHorizontally(Motion.sheet()) { it } + fadeOut(tween(120))
            },
        ) { entry ->
            ArtistDetail(entry.toRoute<ArtistRoute>().artistName, container, playerConnection, actions, navController)
        }

        composable<PlaylistsRoute>(
            enterTransition = { slideInHorizontally(Motion.sheet()) { it } + fadeIn(tween(120)) },
            popExitTransition = {
                slideOutHorizontally(Motion.sheet()) { it } + fadeOut(tween(120))
            },
        ) {
            PlaylistsTab(container, navController, actions)
        }

        composable<PlaylistRoute>(
            enterTransition = { slideInHorizontally(Motion.sheet()) { it } + fadeIn(tween(120)) },
            popExitTransition = {
                slideOutHorizontally(Motion.sheet()) { it } + fadeOut(tween(120))
            },
        ) { entry ->
            PlaylistDetailScreen(
                entry.toRoute<PlaylistRoute>().playlistId,
                container,
                playerConnection,
                actions,
                navController,
            )
        }

        composable<ProfileRoute>(
            enterTransition = { slideInHorizontally(Motion.sheet()) { it } + fadeIn(tween(120)) },
            popExitTransition = {
                slideOutHorizontally(Motion.sheet()) { it } + fadeOut(tween(120))
            },
        ) {
            ProfileTab(container, playerConnection, onMessage)
        }

        composable<GenreRoute>(
            enterTransition = { slideInHorizontally(Motion.sheet()) { it } + fadeIn(tween(120)) },
            popExitTransition = {
                slideOutHorizontally(Motion.sheet()) { it } + fadeOut(tween(120))
            },
        ) { entry ->
            GenreDetail(
                entry.toRoute<GenreRoute>().genre,
                container,
                playerConnection,
                actions,
                navController,
            )
        }

        composable<HistoryRoute>(
            enterTransition = { slideInHorizontally(Motion.sheet()) { it } + fadeIn(tween(120)) },
            popExitTransition = {
                slideOutHorizontally(Motion.sheet()) { it } + fadeOut(tween(120))
            },
        ) {
            HistoryDetail(container, playerConnection, actions, navController)
        }
    }
}

@Composable
private fun GenreDetail(
    genre: String,
    container: AppContainer,
    playerConnection: PlayerConnection,
    actions: TrackActionsState,
    navController: NavHostController,
) {
    val vm: LibraryViewModel = viewModel(
        key = "genre-$genre",
        factory = viewModelFactory {
            initializer {
                LibraryViewModel(container.trackRepository, playerConnection, genre = genre)
            }
        },
    )
    val state by vm.state.collectAsState()
    val playback by playerConnection.state.collectAsState()
    val likedIds by container.likesRepository.likedIds.collectAsState()

    LibraryScreen(
        state = state,
        currentTrackId = playback.trackId,
        isPlaying = playback.isPlaying,
        likedIds = likedIds,
        onTrackClick = { vm.onTrackClick(it, playback.trackId) },
        onToggleLike = { container.likesRepository.toggle(it.id) },
        onTrackMore = { actions.show(it, state.tracks) },
        onLoadMore = vm::loadMore,
        onRetry = vm::refresh,
        contentPadding = tabContentPadding(),
        header = { DetailListHeader(genre, onBack = { navController.popBackStack() }) },
    )
}

@Composable
private fun HistoryDetail(
    container: AppContainer,
    playerConnection: PlayerConnection,
    actions: TrackActionsState,
    navController: NavHostController,
) {
    val vm: HistoryViewModel = viewModel(
        key = "history",
        factory = viewModelFactory {
            initializer {
                HistoryViewModel(container.trackRepository, container.catalogRepository)
            }
        },
    )
    val state by vm.state.collectAsState()
    val playback by playerConnection.state.collectAsState()
    val likedIds by container.likesRepository.likedIds.collectAsState()

    LibraryScreen(
        state = state,
        currentTrackId = playback.trackId,
        isPlaying = playback.isPlaying,
        likedIds = likedIds,
        onTrackClick = {
            playOrToggle(playerConnection, playback.trackId, it, state.tracks)
        },
        onToggleLike = { container.likesRepository.toggle(it.id) },
        onTrackMore = { actions.show(it, state.tracks) },
        onLoadMore = {},
        onRetry = vm::refresh,
        emptyMessage = "Здесь появится то, что вы слушали",
        contentPadding = tabContentPadding(),
        header = { DetailListHeader("История", onBack = { navController.popBackStack() }) },
    )
}

@Composable
private fun tabContentPadding(): PaddingValues {
    val bottom = LocalContentInsets.current.calculateBottomPadding()
    val statusInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    return PaddingValues(top = statusInset, bottom = bottom)
}

/** Wires a track tap: tapping the playing track toggles, anything else starts it. */
private fun playOrToggle(
    connection: PlayerConnection,
    currentTrackId: String?,
    track: Track,
    context: List<Track>,
) {
    if (track.id == currentTrackId) {
        connection.togglePlayPause()
    } else {
        connection.play(context, context.indexOfFirst { it.id == track.id })
    }
}

@Composable
private fun HomeTab(
    container: AppContainer,
    playerConnection: PlayerConnection,
    actions: TrackActionsState,
    navController: NavHostController,
) {
    val vm: HomeViewModel = viewModel(
        key = "home",
        factory = viewModelFactory {
            initializer {
                HomeViewModel(container.catalogRepository, container.trackRepository)
            }
        },
    )
    val state by vm.state.collectAsState()
    val playback by playerConnection.state.collectAsState()
    val likedIds by container.likesRepository.likedIds.collectAsState()
    val profile by container.accountRepository.profile.collectAsState()
    val genres by container.catalogRepository.genres.collectAsState()

    CwPullToRefresh(
        onRefresh = {
            container.catalogRepository.refresh()
            vm.refreshHistory()
            container.likesRepository.ensureLoaded()
        },
    ) {
    HomeScreen(
        recent = state.recent,
        albums = state.albums,
        singles = state.singles,
        loading = state.loading,
        likedIds = likedIds,
        currentTrackId = playback.trackId,
        isPlaying = playback.isPlaying,
        onPlayTrack = { track, context ->
            playOrToggle(playerConnection, playback.trackId, track, context)
        },
        onToggleLike = { container.likesRepository.toggle(it.id) },
        onTrackMore = { actions.show(it, state.singles) },
        onOpenAlbum = { navController.navigate(AlbumRoute(it.key)) },
        genres = genres,
        onOpenGenre = { navController.navigate(GenreRoute(it)) },
        username = profile?.username,
        avatarUrl = profile?.avatarUrl,
        onOpenProfile = { navController.navigate(ProfileRoute) },
        contentPadding = tabContentPadding(),
    )
    }
}

@Composable
private fun ProfileTab(
    container: AppContainer,
    playerConnection: PlayerConnection,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val vm: ProfileViewModel = viewModel(
        key = "profile",
        factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    accountRepository = container.accountRepository,
                    authRepository = container.authRepository,
                    settingsStore = container.settingsStore,
                    readCacheBytes = {
                        withContext(Dispatchers.IO) {
                            StreamCache.sizeBytes(context) +
                                (container.imageLoader.diskCache?.size ?: 0L)
                        }
                    },
                    clearCaches = {
                        withContext(Dispatchers.IO) {
                            StreamCache.clear(context)
                            container.imageLoader.diskCache?.clear()
                        }
                    },
                )
            }
        },
    )
    val state by vm.state.collectAsState()
    val message by vm.messages.collectAsState()
    val playback by playerConnection.state.collectAsState()

    var editing by remember { mutableStateOf(false) }
    var changingPassword by remember { mutableStateOf(false) }
    var signingOut by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        message?.let {
            onMessage(it)
            vm.consumeMessage()
        }
    }

    val pickAvatar = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val resolver = context.contentResolver
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes == null) {
            onMessage("Не удалось прочитать изображение")
        } else {
            vm.uploadAvatar(bytes, resolver.getType(uri) ?: "image/jpeg")
        }
    }

    ProfileScreen(
        state = state,
        onEditProfile = { editing = true },
        onChangePassword = { changingPassword = true },
        onPickAvatar = {
            pickAvatar.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        },
        onSignOut = { signingOut = true },
        onSetAppearance = vm::setAppearance,
        onSetAccent = vm::setAccent,
        onClearCache = {
            // Evicting spans the player is mid-read of makes it stall on a resource
            // that vanished, so this waits for a quiet moment.
            if (playback.isPlaying) {
                onMessage("Остановите воспроизведение, чтобы очистить кэш")
            } else {
                vm.clearCache()
            }
        },
        contentPadding = tabContentPadding(),
    )

    val profile = state.profile
    if (editing && profile != null) {
        EditProfileDialog(
            initialUsername = profile.username,
            initialEmail = profile.email,
            busy = state.busy,
            onDismiss = { editing = false },
            onSave = { username, email ->
                vm.updateProfile(username, email) { editing = false }
            },
        )
    }

    if (changingPassword) {
        ChangePasswordDialog(
            busy = state.busy,
            onDismiss = { changingPassword = false },
            onSave = { current, new ->
                vm.changePassword(current, new) { changingPassword = false }
            },
        )
    }

    if (signingOut) {
        SignOutDialog(
            onDismiss = { signingOut = false },
            onConfirm = {
                signingOut = false
                playerConnection.stop()
                vm.signOut()
            },
        )
    }
}

@Composable
private fun LibraryTab(
    container: AppContainer,
    playerConnection: PlayerConnection,
    actions: TrackActionsState,
    navController: NavHostController,
) {
    val vm: LibraryViewModel = viewModel(
        key = "library",
        factory = viewModelFactory {
            initializer { LibraryViewModel(container.trackRepository, playerConnection) }
        },
    )
    val state by vm.state.collectAsState()
    val playback by playerConnection.state.collectAsState()
    val likedIds by container.likesRepository.likedIds.collectAsState()
    val listState: LazyListState = rememberLazyListState()
    val padding = tabContentPadding()

    Box(Modifier.fillMaxSize()) {
        CwPullToRefresh(onRefresh = vm::refresh) {
        LibraryScreen(
            state = state,
            currentTrackId = playback.trackId,
            isPlaying = playback.isPlaying,
            likedIds = likedIds,
            onTrackClick = { vm.onTrackClick(it, playback.trackId) },
            onToggleLike = { container.likesRepository.toggle(it.id) },
            onTrackMore = { actions.show(it, state.tracks) },
            onLoadMore = vm::loadMore,
            listState = listState,
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 44.dp,
                bottom = padding.calculateBottomPadding(),
            ),
            header = {
                Column {
                    LargeTitleItem("Медиатека")
                    LibraryNavRow("Плейлисты") { navController.navigate(PlaylistsRoute) }
                    LibraryNavRow("История") { navController.navigate(HistoryRoute) }
                }
            },
        )
        }
        CwCompactTitleBar(
            title = "Медиатека",
            listState = listState,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun SearchTab(
    container: AppContainer,
    playerConnection: PlayerConnection,
    actions: TrackActionsState,
    navController: NavHostController,
) {
    val vm: SearchViewModel = viewModel(
        key = "search",
        factory = viewModelFactory {
            initializer { SearchViewModel(container.trackRepository, container.settingsStore) }
        },
    )
    val query by vm.query.collectAsState()
    val results by vm.results.collectAsState()
    val searching by vm.searching.collectAsState()
    val recentSearches by vm.recentSearches.collectAsState()
    val genres by container.catalogRepository.genres.collectAsState()
    val playback by playerConnection.state.collectAsState()
    val likedIds by container.likesRepository.likedIds.collectAsState()

    SearchScreen(
        query = query,
        results = results,
        searching = searching,
        likedIds = likedIds,
        currentTrackId = playback.trackId,
        isPlaying = playback.isPlaying,
        recentSearches = recentSearches,
        genres = genres,
        onQueryChange = vm::onQueryChange,
        onSubmit = { vm.commitQuery() },
        onClearRecents = vm::clearRecentSearches,
        onOpenGenre = { navController.navigate(GenreRoute(it)) },
        onOpenAlbum = { navController.navigate(AlbumRoute(it.key)) },
        onTrackClick = {
            vm.commitQuery()
            playOrToggle(playerConnection, playback.trackId, it, results)
        },
        onToggleLike = { container.likesRepository.toggle(it.id) },
        onTrackMore = { actions.show(it, results) },
        contentPadding = tabContentPadding(),
    )
}

@Composable
private fun FavoritesTab(
    container: AppContainer,
    playerConnection: PlayerConnection,
    actions: TrackActionsState,
) {
    val vm: FavoritesViewModel = viewModel(
        key = "favorites",
        factory = viewModelFactory {
            initializer {
                FavoritesViewModel(container.likesRepository, container.catalogRepository)
            }
        },
    )
    val tracks by vm.tracks.collectAsState()
    val ready by vm.ready.collectAsState()
    val playback by playerConnection.state.collectAsState()
    val likedIds by container.likesRepository.likedIds.collectAsState()

    CwPullToRefresh(onRefresh = vm::refresh) {
    FavoritesScreen(
        tracks = tracks,
        ready = ready,
        likedIds = likedIds,
        currentTrackId = playback.trackId,
        isPlaying = playback.isPlaying,
        onTrackClick = { playOrToggle(playerConnection, playback.trackId, it, tracks) },
        onToggleLike = { container.likesRepository.toggle(it.id) },
        onTrackMore = { actions.show(it, tracks) },
        contentPadding = tabContentPadding(),
    )
    }
}

@Composable
private fun AlbumDetail(
    albumKey: String,
    container: AppContainer,
    playerConnection: PlayerConnection,
    actions: TrackActionsState,
    navController: NavHostController,
) {
    val catalog by container.catalogRepository.tracks.collectAsState()
    val playback by playerConnection.state.collectAsState()
    val likedIds by container.likesRepository.likedIds.collectAsState()
    val album = remember(catalog, albumKey) {
        AlbumGrouper.albums(catalog.values).firstOrNull { it.key == albumKey }
    }

    if (album == null) {
        CollectionMissing(onBack = navController::popBackStack)
        return
    }

    CollectionScreen(
        title = album.title,
        subtitle = album.artist,
        eyebrow = album.subtitle,
        coverUrl = album.coverUrl,
        coverSeed = album.key,
        tracks = album.tracks,
        likedIds = likedIds,
        currentTrackId = playback.trackId,
        isPlaying = playback.isPlaying,
        onBack = { navController.popBackStack() },
        onPlayAll = { playerConnection.play(album.tracks, 0) },
        onShuffleAll = {
            playerConnection.setShuffle(true)
            playerConnection.play(album.tracks, album.tracks.indices.random())
        },
        onTrackClick = { playOrToggle(playerConnection, playback.trackId, it, album.tracks) },
        onToggleLike = { container.likesRepository.toggle(it.id) },
        onTrackMore = { actions.show(it, album.tracks) },
        contentPadding = tabContentPadding(),
        showTrackNumbers = true,
    )
}

@Composable
private fun ArtistDetail(
    artistName: String,
    container: AppContainer,
    playerConnection: PlayerConnection,
    actions: TrackActionsState,
    navController: NavHostController,
) {
    val catalog by container.catalogRepository.tracks.collectAsState()
    val playback by playerConnection.state.collectAsState()
    val likedIds by container.likesRepository.likedIds.collectAsState()
    val tracks = remember(catalog, artistName) {
        catalog.values.filter { it.artist == artistName }
    }

    if (tracks.isEmpty()) {
        CollectionMissing(onBack = navController::popBackStack)
        return
    }

    CollectionScreen(
        title = artistName,
        subtitle = "Исполнитель",
        eyebrow = "${tracks.size} треков",
        coverUrl = tracks.firstNotNullOfOrNull { it.coverUrl },
        coverSeed = artistName,
        circularCover = true,
        tracks = tracks,
        likedIds = likedIds,
        currentTrackId = playback.trackId,
        isPlaying = playback.isPlaying,
        onBack = { navController.popBackStack() },
        onPlayAll = { playerConnection.play(tracks, 0) },
        onShuffleAll = {
            playerConnection.setShuffle(true)
            playerConnection.play(tracks, tracks.indices.random())
        },
        onTrackClick = { playOrToggle(playerConnection, playback.trackId, it, tracks) },
        onToggleLike = { container.likesRepository.toggle(it.id) },
        onTrackMore = { actions.show(it, tracks) },
        contentPadding = tabContentPadding(),
    )
}

@Composable
private fun PlaylistsTab(
    container: AppContainer,
    navController: NavHostController,
    actions: TrackActionsState,
) {
    val playlists by container.playlistRepository.playlists.collectAsState()
    var creating by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { container.playlistRepository.refresh() }

    CwPullToRefresh(onRefresh = container.playlistRepository::refresh) {
    PlaylistsScreen(
        playlists = playlists,
        onOpen = { navController.navigate(PlaylistRoute(it.id)) },
        onCreate = { creating = true },
        contentPadding = tabContentPadding(),
    )
    }

    val scope = rememberCoroutineScope()
    if (creating) {
        CreatePlaylistDialog(
            onDismiss = { creating = false },
            onCreate = { name, icon, description ->
                creating = false
                // create() refreshes the list itself on success.
                scope.launch {
                    container.playlistRepository.create(name, icon, description)
                }
            },
        )
    }
}

@Composable
private fun PlaylistDetailScreen(
    playlistId: String,
    container: AppContainer,
    playerConnection: PlayerConnection,
    actions: TrackActionsState,
    navController: NavHostController,
) {
    val playback by playerConnection.state.collectAsState()
    val likedIds by container.likesRepository.likedIds.collectAsState()
    val catalog by container.catalogRepository.tracks.collectAsState()
    val revision by container.playlistRepository.revision.collectAsState()

    // Re-resolves when the catalog fills in, so covers appear even though the
    // playlist endpoint always returns coverUrl: null; and when the track sheet
    // adds or removes something, which happens from outside this screen.
    val detail by produceState<PlaylistDetail?>(null, playlistId, catalog.size, revision) {
        value = (container.playlistRepository.detail(playlistId) as? ApiResult.Success)?.data
    }

    val loaded = detail
    if (loaded == null) {
        CollectionMissing(onBack = navController::popBackStack, message = "Загрузка…")
        return
    }

    CollectionScreen(
        title = loaded.playlist.name,
        subtitle = loaded.playlist.description.ifBlank { "Плейлист" },
        eyebrow = " треков",
        coverUrl = loaded.tracks.firstNotNullOfOrNull { it.coverUrl },
        coverSeed = loaded.playlist.id,
        artwork = { modifier ->
            PlaylistArtwork(
                playlist = loaded.playlist,
                coverUrls = loaded.tracks.map { it.coverUrl },
                size = 220.dp,
                modifier = modifier,
            )
        },
        tracks = loaded.tracks,
        likedIds = likedIds,
        currentTrackId = playback.trackId,
        isPlaying = playback.isPlaying,
        onBack = { navController.popBackStack() },
        onPlayAll = { playerConnection.play(loaded.tracks, 0) },
        onShuffleAll = {
            playerConnection.setShuffle(true)
            if (loaded.tracks.isNotEmpty()) {
                playerConnection.play(loaded.tracks, loaded.tracks.indices.random())
            }
        },
        onTrackClick = { playOrToggle(playerConnection, playback.trackId, it, loaded.tracks) },
        onToggleLike = { container.likesRepository.toggle(it.id) },
        onTrackMore = { actions.show(it, loaded.tracks, playlistId = playlistId) },
        contentPadding = tabContentPadding(),
    )
}

@Composable
private fun CollectionMissing(onBack: () -> Unit, message: String = "Не найдено") {
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onBack,
            ),
        )
    }
}

/** The "Плейлисты >" entry at the top of the Library tab, Apple Music-style. */
@Composable
private fun LibraryNavRow(label: String, onClick: () -> Unit) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                )
                .padding(horizontal = CwDimens.screenMargin, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.QueueMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        HairlineDivider(startInset = CwDimens.screenMargin)
    }
}
