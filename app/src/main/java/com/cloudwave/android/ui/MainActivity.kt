package com.cloudwave.android.ui

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import com.cloudwave.android.appContainer
import com.cloudwave.android.playback.PlaybackService
import com.cloudwave.android.playback.PlayerConnection
import com.cloudwave.android.ui.theme.AppearanceMode
import com.cloudwave.android.ui.theme.CloudWaveTheme

class MainActivity : ComponentActivity() {

    private lateinit var playerConnection: PlayerConnection

    /**
     * Set when the user arrives by tapping the media notification. `launchMode` is
     * singleTask, so a tap while the Activity is alive arrives via [onNewIntent]
     * rather than a fresh [onCreate] — both have to feed this.
     */
    private val openNowPlaying = MutableStateFlow(false)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // On API 29+ the system otherwise draws its own contrast scrim behind the
        // gesture bar, which reads as a grey band under our chrome.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        // Connected for the whole Activity lifetime, not per onStart: dropping the
        // controller whenever the app is backgrounded is exactly when playback matters.
        playerConnection = PlayerConnection(applicationContext, appContainer.baseUrl)
        playerConnection.connect()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        consumeNowPlayingIntent(intent)

        setContent {
            val settings by appContainer.settingsStore.settings.collectAsStateWithLifecycle()

            // Edge-to-edge picks its bar-icon contrast at call time, so it has to be
            // re-applied whenever the resolved theme flips.
            val dark = when (settings.appearance) {
                AppearanceMode.System -> isSystemInDarkTheme()
                AppearanceMode.Light -> false
                AppearanceMode.Dark -> true
            }
            LaunchedEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            CloudWaveTheme(appearance = settings.appearance, accent = settings.accent) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    CloudWaveRoot(playerConnection, openNowPlaying)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNowPlayingIntent(intent)
    }

    private fun consumeNowPlayingIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(PlaybackService.EXTRA_OPEN_NOW_PLAYING, false) == true) {
            openNowPlaying.value = true
            // Cleared so a configuration change doesn't reopen the player.
            intent.removeExtra(PlaybackService.EXTRA_OPEN_NOW_PLAYING)
        }
    }

    override fun onDestroy() {
        playerConnection.release()
        super.onDestroy()
    }
}
