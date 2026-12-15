package com.sftwr.cleandevelopment.musicplayer.library.service

import android.app.Activity
import android.app.Application
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.equalizer.EqualizerAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerManager
import com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect.SoundEffectAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.service.notification.ServiceBitmapLoader
import com.sftwr.cleandevelopment.musicplayer.library.service.notification.ServiceNotificationManager
import com.sftwr.cleandevelopment.musicplayer.library.service.receivers.ServiceBroadcastReceivers
import com.sftwr.cleandevelopment.musicplayer.library.service.session.ServiceSessionCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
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
    private var equalizerAudioFxManager: EqualizerAudioFxManager? = null
    private var soundEffectAudioFxManager: SoundEffectAudioFxManager? = null
    private var playerManager: PlayerManager? = null

    private var lockscreenControlsEnabled = true
    private var lockScreenPlayerEnabled = false
    private var lockScreenTurnScreenOnEnabled = false
    private var screenOffPlaybackEnabled = true
    private var headsetControlsEnabled = true
    private var allowExternalDevicePlayback = true
    private var isAlbumArtworkEnabled = true

    internal var isForegroundService: Boolean
        get() = notificationManagerHelper.isForegroundServiceState
        set(value) {
            notificationManagerHelper.isForegroundServiceState = value
        }

    internal var foregroundStartFailed: Boolean
        get() = notificationManagerHelper.foregroundStartFailedState
        set(value) {
            notificationManagerHelper.foregroundStartFailedState = value
        }

    private lateinit var notificationManagerHelper: ServiceNotificationManager
    private lateinit var broadcastReceiversHelper: ServiceBroadcastReceivers

    companion object {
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

        notificationManagerHelper = ServiceNotificationManager(
            service = this,
            playerManagerProvider = { playerManager },
            getLockscreenControlsEnabled = { lockscreenControlsEnabled },
            getMediaSession = { mediaSession }
        )
        notificationManagerHelper.createNotificationChannel()

        broadcastReceiversHelper = ServiceBroadcastReceivers(
            context = this,
            getMediaSession = { mediaSession },
            getScreenOffPlaybackEnabled = { screenOffPlaybackEnabled },
            getAllowExternalDevicePlayback = { allowExternalDevicePlayback },
            getLockScreenPlayerEnabled = { lockScreenPlayerEnabled },
            getLockScreenTurnScreenOnEnabled = { lockScreenTurnScreenOnEnabled }
        )
        broadcastReceiversHelper.registerReceivers()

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
                lockScreenPlayerEnabled = settings.lockScreenPlayerEnabled
                lockScreenTurnScreenOnEnabled = settings.lockScreenTurnScreenOnEnabled
                screenOffPlaybackEnabled = settings.screenOffPlaybackEnabled
                headsetControlsEnabled = settings.headsetControlsEnabled
                allowExternalDevicePlayback = settings.allowExternalDevicePlayback
            }
        }

        val bitmapLoader = ServiceBitmapLoader(
            context = applicationContext,
            isAlbumArtworkEnabled = { isAlbumArtworkEnabled }
        )

        val sessionCallback = ServiceSessionCallback(
            packageName = packageName,
            getHeadsetControlsEnabled = { headsetControlsEnabled },
            getAllowExternalDevicePlayback = { allowExternalDevicePlayback },
            playerManagerProvider = { playerManager }
        )

        val activityIntent = packageManager.getLaunchIntentForPackage(packageName)
        val sessionBuilder = MediaSession.Builder(this, player)
            .setCallback(sessionCallback)
            .setBitmapLoader(bitmapLoader)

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

        setMediaNotificationProvider(notificationManagerHelper.createMediaNotificationProvider())

        val serviceScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
        serviceScope.launch {
            playerManager?.currentSong
                ?.filterNotNull()
                ?.distinctUntilChangedBy { it.id }
                ?.collect { song ->
                    Log.d("MusicPlaybackService", "Observed track change: ${song.id} - ${song.title}")
                    notificationManagerHelper.updateCachedArtwork(song.id)
                    mediaSession?.let { session ->
                        onUpdateNotification(session, session.player.isPlaying)
                    }
                }
        }
        serviceScope.launch {
            playerManager?.isPlaying
                ?.collect { isPlaying ->
                    Log.d("MusicPlaybackService", "Observed isPlaying update: $isPlaying")
                    mediaSession?.let { session ->
                        onUpdateNotification(session, isPlaying)
                    }
                }
        }

        try {
            (applicationContext as? Application)?.registerActivityLifecycleCallbacks(
                activityLifecycleCallbacks
            )
        } catch (_: Throwable) {
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val inFg = isAppInForeground()
        Log.d(
            "MusicPlaybackService",
            "onStartCommand called with intent=$intent, flags=$flags, startId=$startId, isAppInForeground=$inFg"
        )
        if (inFg) {
            foregroundStartFailed = false
        }

        intent?.action?.let { action ->
            Log.d("MusicPlaybackService", "onStartCommand action=$action")
            when (action) {
                "ACTION_PLAY" -> playerManager?.play()
                "ACTION_PAUSE" -> playerManager?.pause()
                "ACTION_PREVIOUS" -> playerManager?.playPrevious()
                "ACTION_NEXT" -> playerManager?.playNext()
            }
        }

        val isPlaying = mediaSession?.player?.isPlaying == true
        if (isPlaying && !isForegroundService) {
            notificationManagerHelper.tryPromoteToForeground()
        }

        return try {
            super.onStartCommand(intent, flags, startId)
        } catch (e: Throwable) {
            if (ServiceNotificationManager.isForegroundStartNotAllowedException(e)) {
                Log.w(
                    "MusicPlaybackService",
                    "ForegroundServiceStartNotAllowedException caught in onStartCommand: ${e.message}"
                )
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
            val isPlaying = mediaSession?.player?.isPlaying == true
            if (isPlaying && !isForegroundService) {
                notificationManagerHelper.tryPromoteToForeground()
            }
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
            val activityManager =
                getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
                    ?: return false
            val appProcesses = activityManager.runningAppProcesses ?: return false
            appProcesses.any {
                it.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
                        it.processName == packageName
            }
        } catch (_: Exception) {
            false
        }
    }

    fun onMediaNotificationCreated(notification: Notification) {
        notificationManagerHelper.onMediaNotificationCreated(notification)
    }

    @OptIn(UnstableApi::class)
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        try {
            super.onUpdateNotification(session, startInForegroundRequired)
        } catch (e: Throwable) {
            if (ServiceNotificationManager.isForegroundStartNotAllowedException(e)) {
                Log.w("MusicPlaybackService", "ForegroundServiceStartNotAllowedException in super.onUpdateNotification: ${e.message}")
                foregroundStartFailed = true
            } else {
                Log.w("MusicPlaybackService", "Error updating notification via super: ${e.message}", e)
            }
            if (startInForegroundRequired) {
                notificationManagerHelper.tryPromoteToForeground()
            }
        }
        notificationManagerHelper.onUpdateNotification(startInForegroundRequired)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        Log.d("MusicPlaybackService", "onTaskRemoved called with rootIntent=$rootIntent")
        playerManager?.saveCurrentPlaybackState()
        val player = mediaSession?.player
        val isPlaying = player?.isPlaying == true || player?.playWhenReady == true
        if (!isPlaying) {
            Log.d("MusicPlaybackService", "onTaskRemoved: Playback paused/ended. Stopping service cleanly via stopSelf()")
            notificationManagerHelper.stopForegroundState()
            stopSelf()
        } else {
            Log.d("MusicPlaybackService", "onTaskRemoved: Playback active. Keeping foreground service running.")
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        Log.d(
            "MusicPlaybackService",
            "onDestroy called. isRunning=$isRunning, isForeground=$isForeground"
        )
        playerManager?.saveCurrentPlaybackState()
        playerManager?.release()
        equalizerAudioFxManager?.releaseEffects()
        soundEffectAudioFxManager?.releaseEffects()

        try {
            (applicationContext as? Application)?.unregisterActivityLifecycleCallbacks(
                activityLifecycleCallbacks
            )
        } catch (_: Throwable) {
        }

        broadcastReceiversHelper.unregisterReceivers()

        notificationManagerHelper.stopForegroundState()

        mediaSession?.run {
            release()
            mediaSession = null
        }
        isForegroundService = false
        isForeground = false
        isRunning = false
        super.onDestroy()
    }
}
