package com.sftwr.cleandevelopment.musicplayer.music_player

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.navigation.compose.rememberNavController
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.music_player.navigation.AppRootContent
import com.sftwr.cleandevelopment.musicplayer.music_player.navigation.MainViewModel
import com.sftwr.cleandevelopment.musicplayer.music_player.ui.theme.Music_playerTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Main entry point activity annotated with @AndroidEntryPoint
 * to enable Hilt dependency injection across Compose UI components and ViewModels.
 * Handles App Shortcuts (Quick Actions) intent dispatches.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var adManager: AdManager

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Handle App Shortcut intent on initial launch (fresh start only, not config changes)
        if (savedInstanceState == null) {
            handleShortcutIntent(intent)
        }

        // Initialize Tapsell SDK and pass mandatory Activity User Consent (GDPR compliance)
        adManager.initialize()
        adManager.setUserConsent(this, userConsent = true)

        // Enable edge-to-edge display and disable system window fitting
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            val settings by mainViewModel.settingsState.collectAsStateWithLifecycle()

            // Apply application custom theme with active settings
            Music_playerTheme(palette = settings.colorPalette) {
                // Initialize top-level navigation controller for Compose navigation graph
                val navController = rememberNavController()

                // Render root content container holding the navigation host and global UI elements
                AppRootContent(
                    navController = navController,
                    mainViewModel = mainViewModel
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mainViewModel.syncAppShortcuts()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent?) {
        val action = intent?.action ?: return
        mainViewModel.handleShortcutAction(action)
        intent.action = null
    }
}
