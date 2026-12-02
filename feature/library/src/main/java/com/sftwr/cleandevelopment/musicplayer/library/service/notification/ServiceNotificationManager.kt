package com.sftwr.cleandevelopment.musicplayer.library.service.notification

import com.sftwr.cleandevelopment.musicplayer.library.service.MusicPlaybackService

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerManager

internal const val NOTIFICATION_ID = 1001
internal const val NOTIFICATION_CHANNEL_ID = "music_playback_channel"

/**
 * Manages notification channel creation, custom media notification provider, fallback notifications,
 * and service promotion to foreground with error resilience.
 */
@OptIn(UnstableApi::class)
class ServiceNotificationManager(
    private val service: MusicPlaybackService,
    private val playerManagerProvider: () -> PlayerManager?,
    private val getLockscreenControlsEnabled: () -> Boolean,
) {

    private var lastNotification: Notification? = null

    fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                service.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.media_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Music playback controls and metadata display"
            }
            service.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    fun createMediaNotificationProvider(): MediaNotification.Provider {
        return CustomMediaNotificationProvider(
            context = service,
            getLockscreenControlsEnabled = getLockscreenControlsEnabled,
            onNotificationCreated = { notification ->
                onMediaNotificationCreated(notification)
            }
        )
    }

    fun onMediaNotificationCreated(notification: Notification) {
        lastNotification = notification
        tryPromoteToForeground()
    }

    fun tryPromoteToForeground() {
        val notification = lastNotification ?: buildFallbackNotification()

        if (!MusicPlaybackService.isForegroundServiceState && !MusicPlaybackService.foregroundStartFailedState) {
            try {
                Log.d("MusicPlaybackService", "Executing ServiceCompat.startForeground with FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK...")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceCompat.startForeground(
                        service,
                        NOTIFICATION_ID,
                        notification,
                        android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    service.startForeground(NOTIFICATION_ID, notification)
                }
                MusicPlaybackService.isForegroundServiceState = true
                MusicPlaybackService.isForeground = true
                MusicPlaybackService.foregroundStartFailedState = false
                Log.d("MusicPlaybackService", "ServiceCompat.startForeground SUCCESS: isForegroundService=true, isForeground=true")
            } catch (e: Throwable) {
                if (isForegroundStartNotAllowedException(e)) {
                    Log.w("MusicPlaybackService", "ForegroundServiceStartNotAllowedException caught during ServiceCompat.startForeground: ${e.message}")
                    MusicPlaybackService.isForegroundServiceState = false
                    MusicPlaybackService.isForeground = false
                    MusicPlaybackService.foregroundStartFailedState = true
                } else {
                    Log.w("MusicPlaybackService", "Failed ServiceCompat.startForeground: ${e.message}", e)
                }
            }
        }
    }

    private fun buildFallbackNotification(): Notification {
        val activityIntent = service.packageManager.getLaunchIntentForPackage(service.packageName)
        val pendingIntent = if (activityIntent != null) {
            PendingIntent.getActivity(
                service, 0, activityIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        } else null

        val playerManager = playerManagerProvider()
        val songTitle = playerManager?.currentSong?.value?.title ?: service.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.media_notification_channel_name)
        val songArtist = playerManager?.currentSong?.value?.artist ?: ""

        return NotificationCompat.Builder(service, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(songTitle)
            .setContentText(songArtist)
            .setSmallIcon(com.sftwr.cleandevelopment.musicplayer.home.R.drawable.ic_notification)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setVisibility(if (getLockscreenControlsEnabled()) NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_SECRET)
            .build()
    }

    companion object {
        fun isForegroundStartNotAllowedException(e: Throwable): Boolean {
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
    }
}

@OptIn(UnstableApi::class)
private class CustomMediaNotificationProvider(
    context: Context,
    private val getLockscreenControlsEnabled: () -> Boolean,
    private val onNotificationCreated: (Notification) -> Unit,
) : MediaNotification.Provider {
    private val defaultProvider = DefaultMediaNotificationProvider.Builder(context)
        .setNotificationId(NOTIFICATION_ID)
        .setChannelId(NOTIFICATION_CHANNEL_ID)
        .setChannelName(com.sftwr.cleandevelopment.musicplayer.home.R.string.media_notification_channel_name)
        .build()

    override fun createNotification(
        mediaSession: MediaSession,
        customLayout: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        callback: MediaNotification.Provider.Callback
    ): MediaNotification {
        val mediaNotification = defaultProvider.createNotification(mediaSession, customLayout, actionFactory, callback)
        val visibility = if (getLockscreenControlsEnabled()) {
            NotificationCompat.VISIBILITY_PUBLIC
        } else {
            NotificationCompat.VISIBILITY_SECRET
        }
        mediaNotification.notification.visibility = visibility
        onNotificationCreated(mediaNotification.notification)
        return mediaNotification
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: android.os.Bundle
    ): Boolean {
        return defaultProvider.handleCustomCommand(session, action, extras)
    }
}
