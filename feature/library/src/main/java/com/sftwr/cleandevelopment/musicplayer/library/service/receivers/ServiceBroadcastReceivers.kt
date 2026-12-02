package com.sftwr.cleandevelopment.musicplayer.library.service.receivers

import android.bluetooth.BluetoothA2dp
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import androidx.media3.session.MediaSession

/**
 * Handles registering and unregistering broadcast receivers for screen off state
 * and Bluetooth A2DP connection events.
 */
class ServiceBroadcastReceivers(
    private val context: Context,
    private val getMediaSession: () -> MediaSession?,
    private val getScreenOffPlaybackEnabled: () -> Boolean,
    private val getAllowExternalDevicePlayback: () -> Boolean,
) {

    private var screenOffReceiver: BroadcastReceiver? = null
    private var bluetoothReceiver: BroadcastReceiver? = null

    fun registerReceivers() {
        screenOffReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    if (!getScreenOffPlaybackEnabled()) {
                        getMediaSession()?.player?.let { p ->
                            if (p.isPlaying) {
                                p.pause()
                            }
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
