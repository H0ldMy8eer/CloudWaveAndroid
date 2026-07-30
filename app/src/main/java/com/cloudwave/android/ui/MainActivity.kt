package com.cloudwave.android.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.cloudwave.android.appContainer
import com.cloudwave.android.playback.PlayerConnection
import com.cloudwave.android.ui.theme.CloudWaveTheme

class MainActivity : ComponentActivity() {

    private lateinit var playerConnection: PlayerConnection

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

        setContent {
            CloudWaveTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    CloudWaveRoot(playerConnection)
                }
            }
        }
    }

    override fun onDestroy() {
        playerConnection.release()
        super.onDestroy()
    }
}
