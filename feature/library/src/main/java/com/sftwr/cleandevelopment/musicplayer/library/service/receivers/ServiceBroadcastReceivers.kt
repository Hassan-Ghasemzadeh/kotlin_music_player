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
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.ui.LockScreenActivity

/**
 * Handles registering and unregistering broadcast receivers for screen off state,
 * Bluetooth A2DP connection events, and dedicated Lock Screen Player activation.
 */
class ServiceBroadcastReceivers(
    private val context: Context,
    private val getMediaSession: () -> MediaSession?,
    private val getScreenOffPlaybackEnabled: () -> Boolean,
    private val getAllowExternalDevicePlayback: () -> Boolean,
    private val getLockScreenPlayerEnabled: () -> Boolean = { false },
    private val getLockScreenTurnScreenOnEnabled: () -> Boolean = { false }
) {

    private var screenOffReceiver: BroadcastReceiver? = null
    private var bluetoothReceiver: BroadcastReceiver? = null

    fun registerReceivers() {
        screenOffReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    val timestamp = System.currentTimeMillis()
                    val player = getMediaSession()?.player
                    val isLockScreenEnabled = getLockScreenPlayerEnabled()
                    val isTurnScreenOnEnabled = getLockScreenTurnScreenOnEnabled()
                    val isPlaying = player?.isPlaying ?: false
                    val playbackState = player?.playbackState

                    Log.d(
                        "ServiceBroadcastReceivers",
                        "[$timestamp] ACTION_SCREEN_OFF broadcast received. lockScreenPlayerEnabled=$isLockScreenEnabled, turnScreenOnEnabled=$isTurnScreenOnEnabled, isPlaying=$isPlaying, playbackState=$playbackState"
                    )

                    if (!getScreenOffPlaybackEnabled()) {
                        player?.let { p ->
                            if (p.isPlaying) {
                                Log.d("ServiceBroadcastReceivers", "[$timestamp] Screen off playback disabled. Pausing player.")
                                p.pause()
                            }
                        }
                    }

                    // Dedicated Lock Screen Player launch condition
                    if (isLockScreenEnabled && player != null && (player.isPlaying || player.playbackState == Player.STATE_BUFFERING || player.playbackState == Player.STATE_READY)) {
                        val lockIntent = Intent(context ?: this@ServiceBroadcastReceivers.context, LockScreenActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        try {
                            Log.d(
                                "ServiceBroadcastReceivers",
                                "[$timestamp] Launching LockScreenActivity on SCREEN_OFF. lockScreenPlayerEnabled=$isLockScreenEnabled, turnScreenOnEnabled=$isTurnScreenOnEnabled."
                            )
                            (context ?: this@ServiceBroadcastReceivers.context).startActivity(lockIntent)
                            Log.d("ServiceBroadcastReceivers", "[$timestamp] Successfully called startActivity for LockScreenActivity.")
                        } catch (e: Exception) {
                            Log.e("ServiceBroadcastReceivers", "[$timestamp] Failed to launch LockScreenActivity on SCREEN_OFF: ${e.message}", e)
                        }
                    }
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(screenOffReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(screenOffReceiver, filter)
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

    fun unregisterReceivers() {
        screenOffReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (_: Exception) {}
            screenOffReceiver = null
        }
        bluetoothReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (_: Exception) {}
            bluetoothReceiver = null
        }
    }
}
