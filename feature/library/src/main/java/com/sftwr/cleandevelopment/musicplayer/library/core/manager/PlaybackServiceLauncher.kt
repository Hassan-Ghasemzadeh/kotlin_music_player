package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.sftwr.cleandevelopment.musicplayer.library.service.MusicPlaybackService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Handles launching [MusicPlaybackService] safely, checking app foreground state
 * and catching Android S+ [ForegroundServiceStartNotAllowedException] gracefully.
 */
internal class PlaybackServiceLauncher @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    companion object {
        private const val TAG = "PlaybackServiceLauncher"
    }

    private fun isForegroundStartNotAllowedException(e: Throwable): Boolean {
        var current: Throwable? = e
        while (current != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (current is android.app.ForegroundServiceStartNotAllowedException) return true
            }
            val message = current.message ?: ""
            if (message.contains("ForegroundServiceStartNotAllowedException", ignoreCase = true) ||
                message.contains("startForegroundService", ignoreCase = true) ||
                message.contains("mAllowStartForeground", ignoreCase = true) ||
                message.contains("Not allowed to start service", ignoreCase = true) ||
                message.contains("foreground service", ignoreCase = true)
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    fun startPlaybackService(isAppInForeground: Boolean) {
        if (MusicPlaybackService.isRunning) {
            Log.d(TAG, "MusicPlaybackService is already running (isForeground=${MusicPlaybackService.isForeground}). Skipping startService call.")
            return
        }

        Log.d(TAG, "startPlaybackService called. isAppInForeground=$isAppInForeground, SDK=${Build.VERSION.SDK_INT}")

        try {
            val intent = Intent(context, MusicPlaybackService::class.java)
            if (isAppInForeground || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                context.startService(intent)
            } else {
                try {
                    ContextCompat.startForegroundService(context, intent)
                } catch (e: Throwable) {
                    if (isForegroundStartNotAllowedException(e)) {
                        Log.w(TAG, "ForegroundServiceStartNotAllowedException in startPlaybackService: ${e.message}")
                        context.startService(intent)
                    } else {
                        Log.w(TAG, "Failed to start playback service: ${e.message}")
                    }
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to start playback service: ${e.message}")
        }
    }
}
