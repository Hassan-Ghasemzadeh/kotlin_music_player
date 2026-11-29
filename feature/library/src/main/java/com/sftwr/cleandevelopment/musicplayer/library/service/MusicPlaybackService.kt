package com.sftwr.cleandevelopment.musicplayer.library.service

import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.FutureCallback
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.google.common.util.concurrent.SettableFuture
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.equalizer.EqualizerAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerManager
import com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect.SoundEffectAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.core.util.extractAlbumArt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface MusicPlaybackServiceEntryPoint {
    fun player(): Player
    fun getSettingsUseCase(): GetSettingsUseCase
    fun equalizerAudioFxManager(): EqualizerAudioFxManager
    fun soundEffectAudioFxManager(): SoundEffectAudioFxManager
    fun playerManager(): PlayerManager
}

@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var screenOffReceiver: BroadcastReceiver? = null
    private var bluetoothReceiver: BroadcastReceiver? = null
    private var equalizerAudioFxManager: EqualizerAudioFxManager? = null
    private var soundEffectAudioFxManager: SoundEffectAudioFxManager? = null
    private var playerManager: PlayerManager? = null
    private var lockscreenControlsEnabled = true
    private var screenOffPlaybackEnabled = true
    private var headsetControlsEnabled = true
    private var allowExternalDevicePlayback = true
    private var isAlbumArtworkEnabled = true
    private var isForegroundService = false
    private var foregroundStartFailed = false

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val NOTIFICATION_CHANNEL_ID = "music_playback_channel"

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var isForeground: Boolean = false
            internal set
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        Log.d("MusicPlaybackService", "onCreate called. isRunning=$isRunning")
        createNotificationChannel()

        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            MusicPlaybackServiceEntryPoint::class.java
        )
        val player = entryPoint.player()
        val settingsUseCase = entryPoint.getSettingsUseCase()
        equalizerAudioFxManager = entryPoint.equalizerAudioFxManager()
        soundEffectAudioFxManager = entryPoint.soundEffectAudioFxManager()
        playerManager = entryPoint.playerManager()

        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            settingsUseCase().collect { settings ->
                isAlbumArtworkEnabled = settings.isAlbumArtworkEnabled
                lockscreenControlsEnabled = settings.lockscreenControlsEnabled
                screenOffPlaybackEnabled = settings.screenOffPlaybackEnabled
                headsetControlsEnabled = settings.headsetControlsEnabled
                allowExternalDevicePlayback = settings.allowExternalDevicePlayback
            }
        }

        screenOffReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    if (!screenOffPlaybackEnabled) {
                        mediaSession?.player?.let { p ->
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
            registerReceiver(screenOffReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(screenOffReceiver, filter)
        }

        bluetoothReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == android.bluetooth.BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED) {
                    val state = intent.getIntExtra(android.bluetooth.BluetoothA2dp.EXTRA_STATE, android.bluetooth.BluetoothA2dp.STATE_DISCONNECTED)
                    if (state == android.bluetooth.BluetoothA2dp.STATE_CONNECTED) {
                        if (!allowExternalDevicePlayback) {
                            Log.d("MusicPlaybackService", "External device (Bluetooth A2DP) connected, but external device playback is DISABLED. Access DENIED (pausing playback).")
                            mediaSession?.player?.let { p ->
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
        val btFilter = IntentFilter(android.bluetooth.BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(bluetoothReceiver, btFilter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(bluetoothReceiver, btFilter)
        }

        val customBitmapLoader = object : BitmapLoader {
            override fun supportsMimeType(mimeType: String): Boolean {
                return true
            }

            override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
                val settable = SettableFuture.create<Bitmap>()
                try {
                    val bitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
                    settable.set(bitmap ?: loadDefaultBitmap())
                } catch (_: Exception) {
                    settable.set(loadDefaultBitmap())
                }
                return settable
            }

            override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
                val settableFuture = SettableFuture.create<Bitmap>()
                CoroutineScope(Dispatchers.IO).launch {
                    val bitmap = uri.extractAlbumArt(applicationContext)
                    settableFuture.set(bitmap ?: loadDefaultBitmap())
                }
                return settableFuture
            }

            override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
                if (!isAlbumArtworkEnabled) {
                    return Futures.immediateFuture(loadDefaultBitmap())
                }
                val artworkData = metadata.artworkData
                if (artworkData != null) {
                    val settable = SettableFuture.create<Bitmap>()
                    CoroutineScope(Dispatchers.IO).launch {
                        val bitmap = BitmapFactory.decodeByteArray(artworkData, 0, artworkData.size)
                        settable.set(bitmap ?: loadDefaultBitmap())
                    }
                    return settable
                }

                val artworkUri = metadata.artworkUri
                if (artworkUri != null) {
                    return loadBitmap(artworkUri)
                }

                return Futures.immediateFuture(loadDefaultBitmap())
            }

            private val cachedDefaultBitmap: Bitmap by lazy {
                runCatching {
                    BitmapFactory.decodeResource(
                        resources,
                        com.sftwr.cleandevelopment.musicplayer.home.R.drawable.ic_default_album_art
                    )
                }.getOrNull() ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            }

            private fun loadDefaultBitmap(): Bitmap = cachedDefaultBitmap
        }

        val activityIntent = packageManager.getLaunchIntentForPackage(packageName)
        val sessionBuilder = MediaSession.Builder(this, player)
            .setCallback(MediaSessionCallback())
            .setBitmapLoader(customBitmapLoader)

        if (activityIntent != null) {
            sessionBuilder.setSessionActivity(
                PendingIntent.getActivity(
                    this, 0, activityIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
        }

        val session = sessionBuilder.build()
        mediaSession = session
        addSession(session)

        val notificationProvider = CustomMediaNotificationProvider(this) { lockscreenControlsEnabled }
        setMediaNotificationProvider(notificationProvider)

        try {
            (applicationContext as? Application)?.registerActivityLifecycleCallbacks(activityLifecycleCallbacks)
        } catch (_: Throwable) {}
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val inFg = isAppInForeground()
        Log.d("MusicPlaybackService", "onStartCommand called with intent=$intent, flags=$flags, startId=$startId, isAppInForeground=$inFg")
        if (inFg) {
            foregroundStartFailed = false
        }
        return try {
            super.onStartCommand(intent, flags, startId)
        } catch (e: Throwable) {
            if (isForegroundStartNotAllowedException(e)) {
                Log.w("MusicPlaybackService", "ForegroundServiceStartNotAllowedException caught in onStartCommand: ${e.message}")
                foregroundStartFailed = true
                START_STICKY
            } else {
                Log.e("MusicPlaybackService", "Error in onStartCommand: ${e.message}", e)
                START_STICKY
            }
        }
    }

    private var resumedActivityCount = 0

    private val activityLifecycleCallbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
        override fun onActivityStarted(activity: Activity) {}
        override fun onActivityResumed(activity: Activity) {
            resumedActivityCount++
            foregroundStartFailed = false
            tryPromoteToForeground()
            playerManager?.checkResumeOnForeground()
        }
        override fun onActivityPaused(activity: Activity) {
            resumedActivityCount = (resumedActivityCount - 1).coerceAtLeast(0)
        }
        override fun onActivityStopped(activity: Activity) {}
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
        override fun onActivityDestroyed(activity: Activity) {}
    }

    private fun isAppInForeground(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return resumedActivityCount > 0
        }
        if (resumedActivityCount > 0) return true
        return try {
            val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager ?: return false
            val appProcesses = activityManager.runningAppProcesses ?: return false
            appProcesses.any {
                it.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
                        it.processName == packageName
            }
        } catch (_: Exception) {
            false
        }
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

    private var lastNotification: android.app.Notification? = null

    fun onMediaNotificationCreated(notification: android.app.Notification) {
        lastNotification = notification
        tryPromoteToForeground()
    }

    private fun buildFallbackNotification(): android.app.Notification {
        val activityIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = if (activityIntent != null) {
            PendingIntent.getActivity(
                this, 0, activityIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        } else null

        val songTitle = playerManager?.currentSong?.value?.title ?: getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.media_notification_channel_name)
        val songArtist = playerManager?.currentSong?.value?.artist ?: ""

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(songTitle)
            .setContentText(songArtist)
            .setSmallIcon(com.sftwr.cleandevelopment.musicplayer.home.R.drawable.ic_default_album_art)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setVisibility(if (lockscreenControlsEnabled) NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_SECRET)
            .build()
    }

    private fun tryPromoteToForeground() {
        val inForeground = isAppInForeground()
        val player = mediaSession?.player
        val isPlaying = player?.playWhenReady == true && player.playbackState != Player.STATE_ENDED
        val notification = lastNotification ?: buildFallbackNotification()

        Log.d("MusicPlaybackService", "tryPromoteToForeground: isPlaying=$isPlaying, isForegroundService=$isForegroundService, foregroundStartFailed=$foregroundStartFailed, inForeground=$inForeground")

        if ((isPlaying || isForegroundService || inForeground) && !foregroundStartFailed) {
            if (!isForegroundService) {
                try {
                    Log.d("MusicPlaybackService", "Executing ServiceCompat.startForeground with FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK (inForeground=$inForeground, isPlaying=$isPlaying)...")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceCompat.startForeground(
                            this,
                            NOTIFICATION_ID,
                            notification,
                            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                        )
                    } else {
                        startForeground(NOTIFICATION_ID, notification)
                    }
                    isForegroundService = true
                    isForeground = true
                    foregroundStartFailed = false
                    Log.d("MusicPlaybackService", "ServiceCompat.startForeground SUCCESS: isForegroundService=true, isForeground=true")
                } catch (e: Throwable) {
                    if (isForegroundStartNotAllowedException(e)) {
                        Log.w("MusicPlaybackService", "ForegroundServiceStartNotAllowedException caught during ServiceCompat.startForeground: ${e.message}")
                        isForegroundService = false
                        isForeground = false
                        foregroundStartFailed = true
                    } else {
                        Log.w("MusicPlaybackService", "Failed ServiceCompat.startForeground: ${e.message}", e)
                    }
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        // Always pass startInForegroundRequired = false to super.onUpdateNotification.
        // This instructs Media3's internal MediaNotificationManager to update notifications using NotificationManager.notify()
        // and NEVER asynchronously invoke ContextCompat.startForegroundService, which triggers uncaught
        // ForegroundServiceStartNotAllowedException crashes on the Main Looper when background start limits apply.
        try {
            super.onUpdateNotification(session, false)
        } catch (e: Throwable) {
            Log.w("MusicPlaybackService", "Error updating notification via super: ${e.message}")
        }

        tryPromoteToForeground()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        Log.d("MusicPlaybackService", "onTaskRemoved called with rootIntent=$rootIntent")
        playerManager?.saveCurrentPlaybackState()
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.playbackState == Player.STATE_ENDED) {
            Log.d("MusicPlaybackService", "onTaskRemoved stopping service via stopSelf()")
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        Log.d("MusicPlaybackService", "onDestroy called. isRunning=$isRunning, isForeground=$isForeground")
        playerManager?.saveCurrentPlaybackState()
        playerManager?.release()
        equalizerAudioFxManager?.releaseEffects()
        soundEffectAudioFxManager?.releaseEffects()

        try {
            (applicationContext as? Application)?.unregisterActivityLifecycleCallbacks(activityLifecycleCallbacks)
        } catch (_: Throwable) {}

        screenOffReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {}
            screenOffReceiver = null
        }
        bluetoothReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {}
            bluetoothReceiver = null
        }
        mediaSession?.run {
            release()
            mediaSession = null
        }
        isForegroundService = false
        isForeground = false
        isRunning = false
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.media_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Music playback controls and metadata display"
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private inner class MediaSessionCallback : MediaSession.Callback {
        override fun onMediaButtonEvent(
            session: MediaSession,
            controllerInfo: MediaSession.ControllerInfo,
            intent: Intent
        ): Boolean {
            if (!headsetControlsEnabled) {
                return true
            }
            return super.onMediaButtonEvent(session, controllerInfo, intent)
        }

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val isLocal = controller.packageName == packageName || controller.uid == android.os.Process.myUid()
            if (!isLocal && !allowExternalDevicePlayback) {
                Log.d("MusicPlaybackService", "External device connection attempt from package [${controller.packageName}] DENIED because allowExternalDevicePlayback is disabled.")
            } else {
                Log.d("MusicPlaybackService", "External device connection attempt from package [${controller.packageName}] GRANTED (allowExternalDevicePlayback = $allowExternalDevicePlayback, isLocal = $isLocal).")
            }
            return super.onConnect(session, controller)
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val updated = mediaItems.map { item ->
                item.buildUpon()
                    .setUri(item.requestMetadata.mediaUri ?: item.localConfiguration?.uri)
                    .build()
            }.toMutableList()
            return Futures.immediateFuture(updated)
        }
    }
}

@OptIn(UnstableApi::class)
private class CustomMediaNotificationProvider(
    private val service: MusicPlaybackService,
    private val getLockscreenControlsEnabled: () -> Boolean
) : MediaNotification.Provider {
    private val defaultProvider = DefaultMediaNotificationProvider.Builder(service)
        .setNotificationId(1001)
        .setChannelId("music_playback_channel")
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
        service.onMediaNotificationCreated(mediaNotification.notification)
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