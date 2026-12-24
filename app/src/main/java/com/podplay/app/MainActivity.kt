package com.podplay.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.podplay.app.ui.screens.BrowserSession
import com.podplay.app.ui.screens.SearchCatalog
import com.podplay.app.ui.screens.WheelPlayer
import com.podplay.app.ui.theme.PodPlayTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        requestNotificationPermissionIfNeeded()

        val app = application as PodPlayApp
        app.playbackController.connect()
        val browser = ViewModelProvider(this, viewModelFactory {
            initializer {
                val prefs = getSharedPreferences("browser", MODE_PRIVATE)
                val source = if (prefs.getBoolean("use_audius", false)) SearchCatalog.AUDIUS
                    else SearchCatalog.YOUTUBE_MUSIC
                BrowserSession(source) { choice ->
                    prefs.edit { putBoolean("use_audius", choice == SearchCatalog.AUDIUS) }
                }
            }
        })[BrowserSession::class.java]
        setContent {
            PodPlayTheme {
                WheelPlayer(app, browser)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
