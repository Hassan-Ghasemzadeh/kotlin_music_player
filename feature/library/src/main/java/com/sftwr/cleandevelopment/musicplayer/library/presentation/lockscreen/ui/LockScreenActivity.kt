package com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.ui

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import com.sftwr.cleandevelopment.musicplayer.domain.model.*
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.helper.LockScreenStateHelper
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.viewmodel.LockScreenUiEvent
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.viewmodel.LockScreenViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Dedicated Lock Screen Player Activity designed to run securely ONLY over keyguard.
 * Uses [setShowWhenLocked] and [setTurnScreenOn] flags for Android 8.1+ (API 27+)
 * and fallback window parameters for legacy platforms.
 *
 * Verifies keyguard lock state on every lifecycle event and dismisses immediately
 * if the device keyguard is unlocked or if the user is in an unlocked interactive session.
 */
@AndroidEntryPoint
class LockScreenActivity : ComponentActivity() {

    companion object {
        private const val TAG = "LockScreenActivity"
    }

    private val viewModel: LockScreenViewModel by viewModels()
    private var lockStateReceiver: BroadcastReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val timestamp = System.currentTimeMillis()
        Log.d(
            TAG,
            "[$timestamp] onCreate called. Initializing LockScreenActivity. Intent action=${intent?.action}, flags=${intent?.flags}"
        )

        if (!verifyLockStateGuard("onCreate")) {
            Log.d(TAG, "[$timestamp] onCreate lock state check failed. Aborting activity display.")
            return
        }

        observeTurnScreenOnSetting()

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

    override fun onStart() {
        super.onStart()
        val timestamp = System.currentTimeMillis()
        Log.d(TAG, "[$timestamp] onStart called. Registering lock state broadcast receiver.")
        registerLockStateReceiver()
        verifyLockStateGuard("onStart")
    }

    override fun onResume() {
        super.onResume()
        val timestamp = System.currentTimeMillis()
        Log.d(TAG, "[$timestamp] onResume called. Re-verifying keyguard lock state guard.")
        verifyLockStateGuard("onResume")
    }

    override fun onStop() {
        super.onStop()
        val timestamp = System.currentTimeMillis()
        Log.d(TAG, "[$timestamp] onStop called. Unregistering lock state broadcast receiver.")
        unregisterLockStateReceiver()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val timestamp = System.currentTimeMillis()
        val turnScreenOn = viewModel.isTurnScreenOnEnabled.value
        Log.d(
            TAG,
            "[$timestamp] onNewIntent called. Intent action=${intent.action}, flags=${intent.flags}, turnScreenOnEnabled=$turnScreenOn."
        )

        if (!verifyLockStateGuard("onNewIntent")) {
            Log.d(TAG, "[$timestamp] onNewIntent lock state check failed. Finishing activity.")
            return
        }

        updateLockScreenFlags(turnScreenOn)
    }

    /**
     * Verifies whether the device is currently in a locked keyguard state and whether the Lock Screen Player feature is enabled.
     * Logs diagnostic state details (`isKeyguardLocked`, `isInteractive`, `lockScreenEnabled`, `lifecycleState`).
     * If keyguard is unlocked or disabled, finishes the activity immediately to prevent remaining over an unlocked session.
     *
     * @return `true` if display check passes, `false` otherwise.
     */
    private fun verifyLockStateGuard(lifecycleState: String): Boolean {
        val lockScreenEnabled = viewModel.isLockScreenPlayerEnabled.value
        val isKeyguardLocked = LockScreenStateHelper.isKeyguardLocked(this)
        val isInteractive = LockScreenStateHelper.isInteractive(this)
        val timestamp = System.currentTimeMillis()

        Log.d(
            TAG,
            "[$timestamp] verifyLockStateGuard check at '$lifecycleState': " +
                    "isKeyguardLocked=$isKeyguardLocked, isInteractive=$isInteractive, " +
                    "lockScreenEnabled=$lockScreenEnabled"
        )

        val canDisplay = LockScreenStateHelper.shouldDisplayLockScreenPlayer(this, lockScreenEnabled, lifecycleState)

        if (!canDisplay) {
            Log.d(
                TAG,
                "[$timestamp] Lock state guard check failed at '$lifecycleState'. " +
                        "Finishing LockScreenActivity immediately."
            )
            finish()
            return false
        }
        return true
    }

    private fun registerLockStateReceiver() {
        if (lockStateReceiver != null) return

        lockStateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                val timestamp = System.currentTimeMillis()
                val isKeyguardLocked = LockScreenStateHelper.isKeyguardLocked(this@LockScreenActivity)
                val isInteractive = LockScreenStateHelper.isInteractive(this@LockScreenActivity)
                val lockScreenEnabled = viewModel.isLockScreenPlayerEnabled.value

                Log.d(
                    TAG,
                    "[$timestamp] LockScreenActivity broadcast receiver onReceive action='$action': " +
                            "isKeyguardLocked=$isKeyguardLocked, isInteractive=$isInteractive, " +
                            "lockScreenEnabled=$lockScreenEnabled"
                )

                if (action == Intent.ACTION_USER_PRESENT) {
                    Log.d(
                        TAG,
                        "[$timestamp] Keyguard unlocked (ACTION_USER_PRESENT). " +
                                "Finishing LockScreenActivity immediately to reveal unlocked session."
                    )
                    finish()
                } else {
                    verifyLockStateGuard("receiver:$action")
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction("android.intent.action.KEYGUARD_CHANGED")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(lockStateReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(lockStateReceiver, filter)
        }
    }

    private fun unregisterLockStateReceiver() {
        lockStateReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {}
            lockStateReceiver = null
        }
    }

    private fun observeTurnScreenOnSetting() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                viewModel.isTurnScreenOnEnabled.collect { turnScreenOn ->
                    val timestamp = System.currentTimeMillis()
                    Log.d(TAG, "[$timestamp] Observed isTurnScreenOnEnabled change: turnScreenOn = $turnScreenOn")
                    updateLockScreenFlags(turnScreenOn)
                }
            }
        }
    }

    private fun updateLockScreenFlags(turnScreenOn: Boolean) {
        val timestamp = System.currentTimeMillis()
        val callerStack = Log.getStackTraceString(Throwable())
        Log.d(
            TAG,
            "[$timestamp] updateLockScreenFlags called: turnScreenOn = $turnScreenOn, SDK = ${Build.VERSION.SDK_INT}.\nCaller stack:\n$callerStack"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(turnScreenOn)
            Log.d(TAG, "[$timestamp] Applied API 27+ flags: setShowWhenLocked(true), setTurnScreenOn($turnScreenOn)")
        } else {
            @Suppress("DEPRECATION")
            if (turnScreenOn) {
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
                Log.d(TAG, "[$timestamp] Applied legacy window flags: FLAG_SHOW_WHEN_LOCKED and FLAG_TURN_SCREEN_ON set")
            } else {
                window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
                window.clearFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
                Log.d(TAG, "[$timestamp] Applied legacy window flags: FLAG_SHOW_WHEN_LOCKED set, FLAG_TURN_SCREEN_ON cleared")
            }
        }
        @Suppress("DEPRECATION")
        window.clearFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )
        Log.d(TAG, "[$timestamp] Cleared FLAG_KEEP_SCREEN_ON and FLAG_DISMISS_KEYGUARD flags.")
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
