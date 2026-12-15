package com.sftwr.cleandevelopment.musicplayer.library.service.notification

import com.sftwr.cleandevelopment.musicplayer.library.service.MusicPlaybackService

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaStyleNotificationHelper
import com.google.common.collect.ImmutableList
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val NOTIFICATION_ID = 1001
internal const val NOTIFICATION_CHANNEL_ID = "music_playback_channel"

/**
 * Manages notification channel creation, custom media notification provider, fallback notifications,
 * and service promotion to foreground with error resilience and POST_NOTIFICATIONS permission checks.
 */
@OptIn(UnstableApi::class)
class ServiceNotificationManager(
    private val service: MusicPlaybackService,
    private val playerManagerProvider: () -> PlayerManager?,
    private val getLockscreenControlsEnabled: () -> Boolean,
    private val getMediaSession: () -> MediaSession? = { null },
) {

    private var lastNotification: Notification? = null

    var isForegroundServiceState: Boolean = false
        internal set

    var foregroundStartFailedState: Boolean = false
        internal set

    fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                service,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                service.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.media_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Music playback controls and metadata display"
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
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
            },
            buildNotification = { buildFallbackNotification() }
        )
    }

    fun onMediaNotificationCreated(notification: Notification) {
        lastNotification = notification
    }

    fun notifyLatestNotification() {
        val notification = lastNotification ?: buildFallbackNotification()
        try {
            if (hasNotificationPermission()) {
                service.getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, notification)
            }
        } catch (e: Throwable) {
            Log.w("MusicPlaybackService", "Failed notifyLatestNotification: ${e.message}")
        }
    }

    fun onUpdateNotification(startInForegroundRequired: Boolean) {
        if (startInForegroundRequired && !isForegroundServiceState) {
            tryPromoteToForeground()
        } else if (!startInForegroundRequired && isForegroundServiceState) {
            isForegroundServiceState = false
            MusicPlaybackService.isForeground = false
        }
    }

    fun stopForegroundState() {
        if (isForegroundServiceState) {
            try {
                ServiceCompat.stopForeground(service, ServiceCompat.STOP_FOREGROUND_DETACH)
            } catch (e: Throwable) {
                Log.w("MusicPlaybackService", "Error in ServiceCompat.stopForeground: ${e.message}")
            }
            isForegroundServiceState = false
            MusicPlaybackService.isForeground = false
            Log.d("MusicPlaybackService", "stopForegroundState: Service foreground status detached cleanly.")
        }
    }

    fun tryPromoteToForeground() {
        val notification = lastNotification ?: buildFallbackNotification()

        if (!isForegroundServiceState && !foregroundStartFailedState) {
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
                isForegroundServiceState = true
                MusicPlaybackService.isForeground = true
                foregroundStartFailedState = false
                Log.d("MusicPlaybackService", "ServiceCompat.startForeground SUCCESS: isForegroundService=true, isForeground=true")
            } catch (e: Throwable) {
                if (isForegroundStartNotAllowedException(e)) {
                    Log.w("MusicPlaybackService", "ForegroundServiceStartNotAllowedException caught during ServiceCompat.startForeground: ${e.message}")
                    isForegroundServiceState = false
                    MusicPlaybackService.isForeground = false
                    foregroundStartFailedState = true
                } else {
                    Log.w("MusicPlaybackService", "Failed ServiceCompat.startForeground: ${e.message}", e)
                }
            }
        }
    }

    @Volatile
    private var cachedArtworkBitmap: Bitmap? = null
    private val artworkScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun updateCachedArtwork(songId: String?) {
        if (songId.isNullOrEmpty()) {
            cachedArtworkBitmap = null
            notifyLatestNotification()
            return
        }
        artworkScope.launch {
            val playerManager = playerManagerProvider()
            val artBytes = playerManager?.getArtworkBytesForSong(songId)
            val bitmap = artBytes?.let {
                com.sftwr.cleandevelopment.musicplayer.library.core.util.decodeSampledBitmapFromByteArray(it, 512, 512)
            }
            withContext(Dispatchers.Main) {
                cachedArtworkBitmap = bitmap
                notifyLatestNotification()
            }
        }
    }

    fun buildFallbackNotification(): Notification {
        val activityIntent = service.packageManager.getLaunchIntentForPackage(service.packageName)
        val pendingIntent = if (activityIntent != null) {
            PendingIntent.getActivity(
                service, 0, activityIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        } else null

        val playerManager = playerManagerProvider()
        val song = playerManager?.currentSong?.value
        val songTitle = song?.title ?: service.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.media_notification_channel_name)
        val songArtist = song?.artist ?: ""
        val isPlaying = playerManager?.isPlaying?.value == true

        val artworkBitmap = cachedArtworkBitmap

        val playPauseIntent = Intent(service, MusicPlaybackService::class.java).apply {
            action = if (isPlaying) "ACTION_PAUSE" else "ACTION_PLAY"
        }
        val playPausePendingIntent = PendingIntent.getService(
            service, 1, playPauseIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val prevIntent = Intent(service, MusicPlaybackService::class.java).apply { action = "ACTION_PREVIOUS" }
        val prevPendingIntent = PendingIntent.getService(
            service, 2, prevIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val nextIntent = Intent(service, MusicPlaybackService::class.java).apply { action = "ACTION_NEXT" }
        val nextPendingIntent = PendingIntent.getService(
            service, 3, nextIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val playPauseIcon = if (isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }

        val builder = NotificationCompat.Builder(service, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(songTitle)
            .setContentText(songArtist)
            .apply {
                if (!song?.album.isNullOrBlank()) {
                    setSubText(song.album)
                }
                if (artworkBitmap != null) {
                    setLargeIcon(artworkBitmap)
                }
            }
            .setSmallIcon(com.sftwr.cleandevelopment.musicplayer.home.R.drawable.ic_notification)
            .setOngoing(isPlaying)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setContentIntent(pendingIntent)
            .setVisibility(if (getLockscreenControlsEnabled()) NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_SECRET)
            .addAction(android.R.drawable.ic_media_previous, "Previous", prevPendingIntent)
            .addAction(playPauseIcon, if (isPlaying) "Pause" else "Play", playPausePendingIntent)
            .addAction(android.R.drawable.ic_media_next, "Next", nextPendingIntent)

        val session = getMediaSession()
        if (session != null) {
            builder.setStyle(
                MediaStyleNotificationHelper.MediaStyle(session)
                    .setShowActionsInCompactView(0, 1, 2)
            )
        }

        return builder.build()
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
    private val buildNotification: () -> Notification,
) : MediaNotification.Provider {

    override fun createNotification(
        mediaSession: MediaSession,
        customLayout: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        callback: MediaNotification.Provider.Callback
    ): MediaNotification {
        val notification = buildNotification()
        val visibility = if (getLockscreenControlsEnabled()) {
            NotificationCompat.VISIBILITY_PUBLIC
        } else {
            NotificationCompat.VISIBILITY_SECRET
        }
        notification.visibility = visibility
        notification.category = NotificationCompat.CATEGORY_TRANSPORT
        onNotificationCreated(notification)
        return MediaNotification(NOTIFICATION_ID, notification)
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: android.os.Bundle
    ): Boolean {
        return false
    }
}
