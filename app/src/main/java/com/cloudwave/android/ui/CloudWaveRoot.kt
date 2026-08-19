package com.cloudwave.android.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cloudwave.android.appContainer
import com.cloudwave.android.domain.SessionEvent
import com.cloudwave.android.playback.PlayerConnection
import com.cloudwave.android.ui.screens.login.LoginScreen
import com.cloudwave.android.ui.screens.login.LoginViewModel
import com.cloudwave.android.ui.screens.nowplaying.NowPlayingScreen
import com.cloudwave.android.ui.screens.queue.QueueSheet
import com.cloudwave.android.ui.shell.CloudWaveShell
import com.cloudwave.android.ui.shell.rememberTrackActions
import com.cloudwave.android.ui.theme.Motion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * The auth gate. With no token the whole app is the login screen, exactly like the
 * web client; once signed in the library takes over.
 */
@Composable
fun CloudWaveRoot(
    playerConnection: PlayerConnection,
    openNowPlayingRequests: MutableStateFlow<Boolean>,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val snackbarHost = remember { SnackbarHostState() }

    var tokenChecked by rememberSaveable { mutableStateOf(false) }
    var signedIn by rememberSaveable { mutableStateOf(false) }

    // The saved token is trusted on boot without validation — the first API call is
    // what reveals an expired one, and the 401 handling below picks it up from there.
    LaunchedEffect(Unit) {
        container.tokenStore.loaded.collect { loaded ->
            if (loaded && !tokenChecked) {
                signedIn = container.tokenStore.current != null
                tokenChecked = true
            }
        }
    }

    LaunchedEffect(Unit) {
        container.sessionManager.events.collect { event ->
            playerConnection.stop()
            container.authRepository.clearSession()
            // Without this the next account inherits this one's catalog, likes and
            // playlists until each happens to refetch.
            container.clearUserData()
            signedIn = false
            if (event is SessionEvent.Expired) {
                launch { snackbarHost.showSnackbar("Сессия истекла — войдите заново") }
            }
        }
    }

    LaunchedEffect(Unit) {
        playerConnection.errors.collect { error ->
            val result = snackbarHost.showSnackbar(
                message = error.message,
                actionLabel = "Повторить",
                withDismissAction = true,
            )
            if (result == SnackbarResult.ActionPerformed) playerConnection.retry()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHost) }) { padding ->
        when {
            !tokenChecked -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator()
            }

            !signedIn -> {
                val vm: LoginViewModel = viewModel(
                    key = "login",
                    factory = viewModelFactory {
                        initializer {
                            LoginViewModel(container.authRepository) { signedIn = true }
                        }
                    },
                )
                val state by vm.state.collectAsStateWithLifecycle()
                LoginScreen(
                    state = state,
                    onEmailChange = vm::onEmailChange,
                    onPasswordChange = vm::onPasswordChange,
                    onUsernameChange = vm::onUsernameChange,
                    onSubmit = vm::submit,
                    onToggleMode = vm::toggleMode,
                    onContinueAsGuest = vm::continueAsGuest,
                    modifier = Modifier.padding(padding),
                )
            }

            else -> {
                // Nothing else fetches the account, so the greeting and avatar would
                // stay empty for a returning user until they opened the profile.
                LaunchedEffect(Unit) { container.accountRepository.refresh() }

                var nowPlayingOpen by rememberSaveable { mutableStateOf(false) }
                var queueOpen by rememberSaveable { mutableStateOf(false) }

                // Tapping the media notification should land on the player, not just
                // wherever the app happened to be.
                LaunchedEffect(Unit) {
                    openNowPlayingRequests.collect { requested ->
                        if (requested) {
                            nowPlayingOpen = true
                            openNowPlayingRequests.value = false
                        }
                    }
                }
                val playback by playerConnection.state.collectAsStateWithLifecycle()
                val queue by playerConnection.queue.collectAsStateWithLifecycle()
                val likedIds by container.likesRepository.likedIds
                    .collectAsStateWithLifecycle()
                val scope = rememberCoroutineScope()

                // Owned here rather than inside the shell so Now Playing — which is an
                // overlay above it — can raise the same playlist picker.
                val trackActions = rememberTrackActions()

                // padding is deliberately ignored: the shell manages its own chrome
                // insets (status bar per screen, tab bar + mini player at the bottom).
                CloudWaveShell(
                    container = container,
                    playerConnection = playerConnection,
                    actions = trackActions,
                    onOpenNowPlaying = { nowPlayingOpen = true },
                    onMessage = { message ->
                        scope.launch { snackbarHost.showSnackbar(message) }
                    },
                )

                // Now Playing lives OUTSIDE the NavHost as a sheet overlay — shared
                // transitions and drag-to-dismiss fight navigation otherwise.
                AnimatedVisibility(
                    visible = nowPlayingOpen && playback.hasQueue,
                    enter = slideInVertically(Motion.sheet()) { it } + fadeIn(tween(160)),
                    exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160)),
                ) {
                    NowPlayingScreen(
                        playback = playback,
                        connection = playerConnection,
                        liked = playback.trackId?.let { it in likedIds } == true,
                        onToggleLike = {
                            playback.trackId?.let(container.likesRepository::toggle)
                        },
                        onOpenQueue = { queueOpen = true },
                        onAddToPlaylist = { track ->
                            trackActions.pickingPlaylist = track
                            container.playlistRepository.refresh()
                        },
                        onDismiss = { nowPlayingOpen = false },
                    )
                }

                if (queueOpen) {
                    QueueSheet(
                        queue = queue,
                        isPlaying = playback.isPlaying,
                        shuffleEnabled = playback.shuffleEnabled,
                        repeatMode = playback.repeatMode,
                        onDismiss = { queueOpen = false },
                        onJumpTo = playerConnection::jumpTo,
                        onRemove = playerConnection::removeFromQueue,
                        onMove = playerConnection::moveInQueue,
                        onTogglePlayPause = playerConnection::togglePlayPause,
                        onToggleShuffle = {
                            playerConnection.setShuffle(!playback.shuffleEnabled)
                        },
                        onCycleRepeat = playerConnection::cycleRepeat,
                        onClearQueue = playerConnection::clearQueue,
                    )
                }
            }
        }
    }
}
