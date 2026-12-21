package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.sftwr.cleandevelopment.musicplayer.data.worker.SleepTimerWorker

/**
 * Collaborator managing sleep timer broadcast listener and action handling for [PlayerManager].
 */
class PlayerSleepTimerManager(
    private val context: Context,
    private val onStopPlaybackRequested: () -> Unit
) {
    private var isRegistered = false

    private val sleepTimerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == SleepTimerWorker.ACTION_STOP_SLEEP_TIMER_PLAYBACK) {
                onStopPlaybackRequested()
            }
        }
    }

    fun register() {
        if (!isRegistered) {
            val filter = IntentFilter(SleepTimerWorker.ACTION_STOP_SLEEP_TIMER_PLAYBACK)
            ContextCompat.registerReceiver(
                context,
                sleepTimerReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isRegistered = true
        }
    }

    fun unregister() {
        if (isRegistered) {
            runCatching {
                context.unregisterReceiver(sleepTimerReceiver)
            }
            isRegistered = false
        }
    }
}
