package com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.ui

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.sftwr.cleandevelopment.musicplayer.data.util.LocaleHelper
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.viewmodel.LockScreenUiEvent
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.viewmodel.LockScreenViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Dedicated Lock Screen Player Activity designed to run securely over keyguard.
 * Uses [setShowWhenLocked] and [setTurnScreenOn] flags for Android 8.1+ (API 27+)
 * and fallback window parameters for legacy platforms.
 */
@AndroidEntryPoint
class LockScreenActivity : ComponentActivity() {

    companion object {
        private const val TAG = "LockScreenActivity"
    }

    private val viewModel: LockScreenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate called. Initializing LockScreenActivity flags and Compose UI.")

        setupLockScreenFlags()

        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        observeUiEvents()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val palette by viewModel.colorPalette.collectAsStateWithLifecycle()

            val currentLanguage = settings.language
            val layoutDirection = when (currentLanguage) {
                AppLanguage.PERSIAN -> LayoutDirection.Rtl
                else -> LayoutDirection.Ltr
            }
            val context = LocalContext.current

            LaunchedEffect(currentLanguage) {
                LocaleHelper.applyLanguage(context, currentLanguage)
            }

            CompositionLocalProvider(
                LocalLayoutDirection provides layoutDirection,
                LocalColorPalette provides palette
            ) {
                MaterialTheme {
                    LockScreenPlayerScreen(
                        viewModel = viewModel,
                        onCloseClick = { viewModel.close() },
                        onUnlockClick = { viewModel.unlockDevice() }
                    )
                }
            }
        }
    }

    private fun setupLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun observeUiEvents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiEvent.collect { event ->
                    when (event) {
                        is LockScreenUiEvent.FinishActivity -> {
                            Log.d(TAG, "Received FinishActivity event. Finishing LockScreenActivity.")
                            finish()
                        }
                        is LockScreenUiEvent.DismissKeyguard -> {
                            Log.d(TAG, "Received DismissKeyguard event. Requesting keyguard dismissal.")
                            dismissKeyguard()
                        }
                    }
                }
            }
        }
    }

    private fun dismissKeyguard() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val keyguardManager = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
            keyguardManager?.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    Log.d(TAG, "Keyguard dismiss succeeded. Finishing activity.")
                    finish()
                }

                override fun onDismissCancelled() {
                    Log.d(TAG, "Keyguard dismiss cancelled by user.")
                }

                override fun onDismissError() {
                    Log.e(TAG, "Keyguard dismiss error encountered. Finishing activity.")
                    finish()
                }
            })
        } else {
            finish()
        }
    }
}
