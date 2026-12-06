package com.sftwr.cleandevelopment.musicplayer.library.service.receivers

import android.bluetooth.BluetoothA2dp
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.helper.LockScreenStateHelper
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.ui.LockScreenActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Handles registering and unregistering broadcast receivers for screen state changes,
 * Bluetooth A2DP connection events, and dedicated Lock Screen Player activation.
 *
 * Ensures the Lock Screen Player is launched ONLY when the device lock screen (Keyguard) is locked
 * and cancels any pending delayed launches if the screen becomes unlocked or interactive.
 */
class ServiceBroadcastReceivers(
    private val context: Context,
    private val getMediaSession: () -> MediaSession?,
    private val getScreenOffPlaybackEnabled: () -> Boolean,
    private val getAllowExternalDevicePlayback: () -> Boolean,
    private val getLockScreenPlayerEnabled: () -> Boolean = { false },
    private val getLockScreenTurnScreenOnEnabled: () -> Boolean = { false }
) {

    companion object {
        private const val TAG = "ServiceBroadcastReceivers"
    }

    private var screenReceiver: BroadcastReceiver? = null
    private var bluetoothReceiver: BroadcastReceiver? = null

    private var receiverScope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var pendingLaunchJob: Job? = null

    fun registerReceivers() {
        if (receiverScope.coroutineContext[Job]?.isCancelled == true) {
            receiverScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        }

        screenReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                val timestamp = System.currentTimeMillis()
                val player = getMediaSession()?.player
                val isLockScreenEnabled = getLockScreenPlayerEnabled()
                val isTurnScreenOnEnabled = getLockScreenTurnScreenOnEnabled()
                val isPlaying = player?.isPlaying ?: false
                val playbackState = player?.playbackState
                val isKeyguardLocked = LockScreenStateHelper.isKeyguardLocked(this@ServiceBroadcastReceivers.context)
                val isInteractive = LockScreenStateHelper.isInteractive(this@ServiceBroadcastReceivers.context)

                Log.d(
                    TAG,
                    "[$timestamp] Screen receiver onReceive action='$action': " +
                            "isKeyguardLocked=$isKeyguardLocked, isInteractive=$isInteractive, " +
                            "lockScreenEnabled=$isLockScreenEnabled, turnScreenOnEnabled=$isTurnScreenOnEnabled, " +
                            "isPlaying=$isPlaying, playbackState=$playbackState"
                )

                when (action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        if (!getScreenOffPlaybackEnabled()) {
                            player?.let { p ->
                                if (p.isPlaying) {
                                    Log.d(TAG, "[$timestamp] Screen off playback disabled. Pausing player.")
                                    p.pause()
                                }
                            }
                        }

                        val isPlayerActive = player != null && (player.isPlaying || player.playbackState == Player.STATE_BUFFERING || player.playbackState == Player.STATE_READY)

                        if (isLockScreenEnabled && isPlayerActive) {
                            if (LockScreenStateHelper.shouldDisplayLockScreenPlayer(
                                    this@ServiceBroadcastReceivers.context,
                                    isLockScreenEnabled,
                                    "ACTION_SCREEN_OFF"
                                )
                            ) {
                                cancelPendingLaunchJob("ACTION_SCREEN_OFF immediate launch")
                                launchLockScreenActivity("ACTION_SCREEN_OFF")
                            } else if (!isInteractive) {
                                // Screen is turning off, but keyguard lock state might take a brief moment to transition on some devices.
                                // Schedule a guarded delayed check and cancel if screen unlocks in the interim.
                                cancelPendingLaunchJob("New delayed check scheduled")
                                pendingLaunchJob = receiverScope.launch {
                                    delay(250L)
                                    val delayedKeyguardLocked = LockScreenStateHelper.isKeyguardLocked(this@ServiceBroadcastReceivers.context)
                                    val delayedInteractive = LockScreenStateHelper.isInteractive(this@ServiceBroadcastReceivers.context)
                                    val delayedEnabled = getLockScreenPlayerEnabled()
                                    val delayedPlayer = getMediaSession()?.player
                                    val delayedActive = delayedPlayer != null && (delayedPlayer.isPlaying || delayedPlayer.playbackState == Player.STATE_BUFFERING || delayedPlayer.playbackState == Player.STATE_READY)

                                    Log.d(
                                        TAG,
                                        "[$timestamp] Delayed launch check executing (250ms post-SCREEN_OFF): " +
                                                "isKeyguardLocked=$delayedKeyguardLocked, isInteractive=$delayedInteractive, " +
                                                "lockScreenEnabled=$delayedEnabled, isPlayerActive=$delayedActive"
                                    )

                                    if (LockScreenStateHelper.shouldDisplayLockScreenPlayer(
                                            this@ServiceBroadcastReceivers.context,
                                            delayedEnabled,
                                            "DELAYED_LAUNCH_CHECK"
                                        ) && delayedActive
                                    ) {
                                        launchLockScreenActivity("DELAYED_LAUNCH_CHECK")
                                    } else {
                                        Log.d(
                                            TAG,
                                            "[$timestamp] Delayed launch check skipped: Lock screen display condition not met (isKeyguardLocked=$delayedKeyguardLocked, isInteractive=$delayedInteractive)."
                                        )
                                    }
                                }
                            } else {
                                Log.d(
                                    TAG,
                                    "[$timestamp] Device is interactive and unlocked. LockScreenActivity launch skipped."
                                )
                            }
                        }
                    }

                    Intent.ACTION_USER_PRESENT, Intent.ACTION_SCREEN_ON -> {
                        cancelPendingLaunchJob(action)
                    }
                }
            }
        }

        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(screenReceiver, screenFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(screenReceiver, screenFilter)
        }

        bluetoothReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED) {
                    val state = intent.getIntExtra(BluetoothA2dp.EXTRA_STATE, BluetoothA2dp.STATE_DISCONNECTED)
                    if (state == BluetoothA2dp.STATE_CONNECTED) {
                        if (!getAllowExternalDevicePlayback()) {
                            Log.d("MusicPlaybackService", "External device (Bluetooth A2DP) connected, but external device playback is DISABLED. Access DENIED (pausing playback).")
                            getMediaSession()?.player?.let { p ->
                                if (p.isPlaying) {
                                    p.pause()
                                }
                            }
                        } else {
                            Log.d("MusicPlaybackService", "External device (Bluetooth A2DP) connected. External device playback is ENABLED. Access GRANTED.")
                        }
                    }
                }
            }
        }
        val btFilter = IntentFilter(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(bluetoothReceiver, btFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(bluetoothReceiver, btFilter)
        }
    }

    private fun cancelPendingLaunchJob(reason: String) {
        pendingLaunchJob?.let { job ->
            if (job.isActive) {
                val timestamp = System.currentTimeMillis()
                val isKeyguardLocked = LockScreenStateHelper.isKeyguardLocked(context)
                val isInteractive = LockScreenStateHelper.isInteractive(context)
                val lockScreenEnabled = getLockScreenPlayerEnabled()
                Log.d(
                    TAG,
                    "[$timestamp] Cancelling pending/delayed lock screen launch callback. " +
                            "Reason=$reason, isKeyguardLocked=$isKeyguardLocked, " +
                            "isInteractive=$isInteractive, lockScreenEnabled=$lockScreenEnabled"
                )
                job.cancel()
            }
        }
        pendingLaunchJob = null
    }

    private fun launchLockScreenActivity(source: String) {
        val targetContext = context.applicationContext ?: context
        val lockIntent = Intent(targetContext, LockScreenActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        try {
            val timestamp = System.currentTimeMillis()
            Log.d(
                TAG,
                "[$timestamp] Launching LockScreenActivity from source '$source'."
            )
            targetContext.startActivity(lockIntent)
            Log.d(TAG, "[$timestamp] Successfully called startActivity for LockScreenActivity.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch LockScreenActivity from '$source': ${e.message}", e)
        }
    }

    fun unregisterReceivers() {
        cancelPendingLaunchJob("unregisterReceivers")
        try {
            receiverScope.cancel()
        } catch (_: Exception) {}

        screenReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (_: Exception) {}
            screenReceiver = null
        }
        bluetoothReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (_: Exception) {}
            bluetoothReceiver = null
        }
    }
}
