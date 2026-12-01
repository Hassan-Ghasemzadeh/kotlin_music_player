package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.exoplayer.ExoPlayer
import com.sftwr.cleandevelopment.musicplayer.library.service.MusicPlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Manages system Audio Focus, audio interruption handling (noisy audio broadcast receiver),
 * telephony call states, and auto-resume fallback logic for playback.
 */
internal class PlayerAudioFocusManager(
    private val context: Context,
    private val playerScope: CoroutineScope,
    private val mainHandler: Handler,
    private val runOnMainThread: (() -> Unit) -> Unit,
) {
    companion object {
        private const val TAG = "PlayerAudioFocusManager"
        private const val RESUME_FALLBACK_DELAY_MS = 1500L
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    @Volatile
    var resumeOnFocusGain = false
        private set

    private var audioFocusRequest: AudioFocusRequest? = null
    private var becomingNoisyReceiver: BroadcastReceiver? = null
    private var telephonyCallback: Any? = null
    private var resumeFallbackJob: Job? = null

    private var onPauseAllPlayersInternal: (() -> Unit)? = null
    private var onUpdateIsPlayingState: (() -> Unit)? = null
    private var onSaveCurrentPlaybackState: (() -> Unit)? = null
    private var isPlayingSupplier: (() -> Boolean)? = null
    private var isPlayerActiveSupplier: ((ExoPlayer) -> Boolean)? = null
    private var currentPlayerSupplier: (() -> ExoPlayer)? = null
    private var nextPlayerSupplier: (() -> ExoPlayer)? = null
    private var isCrossfadingSupplier: (() -> Boolean)? = null
    private var onRestoreVolume: (() -> Unit)? = null
    private var onAutoResumePlayback: ((reason: String) -> Unit)? = null

    fun initialize(
        onPauseAllPlayersInternal: () -> Unit,
        onUpdateIsPlayingState: () -> Unit,
        onSaveCurrentPlaybackState: () -> Unit,
        isPlayingSupplier: () -> Boolean,
        isPlayerActiveSupplier: (ExoPlayer) -> Boolean,
        currentPlayerSupplier: () -> ExoPlayer,
        nextPlayerSupplier: () -> ExoPlayer,
        isCrossfadingSupplier: () -> Boolean,
        onRestoreVolume: () -> Unit,
        onAutoResumePlayback: (reason: String) -> Unit,
        onPauseRequested: () -> Unit,
    ) {
        this.onPauseAllPlayersInternal = onPauseAllPlayersInternal
        this.onUpdateIsPlayingState = onUpdateIsPlayingState
        this.onSaveCurrentPlaybackState = onSaveCurrentPlaybackState
        this.isPlayingSupplier = isPlayingSupplier
        this.isPlayerActiveSupplier = isPlayerActiveSupplier
        this.currentPlayerSupplier = currentPlayerSupplier
        this.nextPlayerSupplier = nextPlayerSupplier
        this.isCrossfadingSupplier = isCrossfadingSupplier
        this.onRestoreVolume = onRestoreVolume
        this.onAutoResumePlayback = onAutoResumePlayback

        registerTelephonyAndNoisyReceivers(onPauseRequested = onPauseRequested)
    }

    fun isCallActive(): Boolean {
        val mode = audioManager?.mode ?: AudioManager.MODE_NORMAL
        val isAudioInCall = mode == AudioManager.MODE_RINGTONE ||
                mode == AudioManager.MODE_IN_CALL ||
                mode == AudioManager.MODE_IN_COMMUNICATION
        val isTelephonyCall = try {
            @Suppress("DEPRECATION")
            telephonyManager?.callState != TelephonyManager.CALL_STATE_IDLE
        } catch (_: Exception) {
            false
        }
        return isAudioInCall || isTelephonyCall
    }

    fun isExternalMediaPlaying(): Boolean {
        val isPlaying = isPlayingSupplier?.invoke() == true
        val curPlayer = currentPlayerSupplier?.invoke()
        val nxtPlayer = nextPlayerSupplier?.invoke()
        val crossfading = isCrossfadingSupplier?.invoke() == true
        val activeSupplier = isPlayerActiveSupplier

        val isOurPlayerPlaying = isPlaying ||
                (curPlayer != null && activeSupplier?.invoke(curPlayer) == true) ||
                (crossfading && nxtPlayer != null && activeSupplier?.invoke(nxtPlayer) == true)

        if (isOurPlayerPlaying) {
            return false
        }

        val isMusicActive = try {
            @Suppress("DEPRECATION")
            audioManager?.isMusicActive == true
        } catch (_: Exception) {
            false
        }

        val isExternalPlaybackActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val configs = audioManager?.activePlaybackConfigurations ?: emptyList()
                configs.any { config ->
                    val usage = config.audioAttributes?.usage ?: AudioAttributes.USAGE_UNKNOWN
                    usage == AudioAttributes.USAGE_MEDIA || usage == AudioAttributes.USAGE_GAME
                }
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }

        val externalActive = isMusicActive || isExternalPlaybackActive
        Log.d(TAG, "isExternalMediaPlaying: $externalActive (isMusicActive=$isMusicActive, isExternalPlaybackActive=$isExternalPlaybackActive)")
        return externalActive
    }

    fun setResumeOnFocusGain(value: Boolean, reason: String) {
        val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
        val inCall = isCallActive()
        Log.d(TAG, "setResumeOnFocusGain: $resumeOnFocusGain -> $value | Reason: $reason (isCallActive=$inCall, audioMode=$audioMode)")
        resumeOnFocusGain = value
        if (!value) {
            cancelResumeFallback("resumeOnFocusGain set to false ($reason)")
        }
    }

    fun cancelResumeFallback(reason: String) {
        if (resumeFallbackJob?.isActive == true) {
            val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
            val inCall = isCallActive()
            Log.d(TAG, "cancelResumeFallback: Reason: $reason (isCallActive=$inCall, audioMode=$audioMode)")
            resumeFallbackJob?.cancel()
            resumeFallbackJob = null
        }
    }

    fun startResumeFallback() {
        cancelResumeFallback("Restarting ResumeFallback")
        val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
        val inCall = isCallActive()
        Log.d(TAG, "startResumeFallback started (resumeOnFocusGain=$resumeOnFocusGain, isCallActive=$inCall, audioMode=$audioMode)")
        resumeFallbackJob = playerScope.launch {
            var attempts = 0
            var consecutiveStoppedTicks = 0
            while (isActive && resumeOnFocusGain) {
                delay(RESUME_FALLBACK_DELAY_MS.milliseconds)
                attempts++
                val currentAudioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
                val currentInCall = isCallActive()
                if (currentInCall || currentAudioMode != AudioManager.MODE_NORMAL) {
                    setResumeOnFocusGain(false, "Call became active during ResumeFallback (audioMode=$currentAudioMode, isCallActive=$currentInCall)")
                    break
                }

                val externalActive = isExternalMediaPlaying()
                if (externalActive) {
                    consecutiveStoppedTicks = 0
                    Log.d(TAG, "ResumeFallback attempt #$attempts: External video/media is STILL active. Waiting...")
                    continue
                } else {
                    consecutiveStoppedTicks++
                    Log.d(TAG, "ResumeFallback attempt #$attempts: External media stopped (consecutiveStoppedTicks=$consecutiveStoppedTicks).")
                }

                if (consecutiveStoppedTicks < 2) {
                    Log.d(TAG, "ResumeFallback attempt #$attempts: External media stopped for $consecutiveStoppedTicks tick(s). Waiting for 2 consecutive stopped ticks...")
                    continue
                }

                val inFg = isAppInForeground()
                val isServiceAlive = MusicPlaybackService.isRunning
                if (!isServiceAlive && !inFg && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Log.w(TAG, "ResumeFallback attempt #$attempts: Service is not running and app is in background on SDK ${Build.VERSION.SDK_INT}. Cannot safely resume without FGS launch violation. Aborting fallback.")
                    setResumeOnFocusGain(false, "Service dead in background on Android 12+")
                    break
                }

                if (resumeOnFocusGain && !isCallActive() && currentAudioMode == AudioManager.MODE_NORMAL) {
                    val granted = requestAudioFocus(forceRebuild = true)
                    if (granted) {
                        Log.d(TAG, "ResumeFallback successfully acquired or queued AudioFocus on attempt #$attempts after 2 consecutive stopped ticks. Auto-resuming via playInternal(requestFocus=false).")
                        setResumeOnFocusGain(false, "ResumeFallback focus acquired/queued")
                        if (isPlayingSupplier?.invoke() != true) {
                            runCatching {
                                onAutoResumePlayback?.invoke("ResumeFallback Focus Granted")
                            }.onFailure { e ->
                                Log.e(TAG, "Error auto-resuming playback in ResumeFallback: ${e.message}", e)
                            }
                        }
                        break
                    } else {
                        Log.d(TAG, "ResumeFallback requestAudioFocus returned 0 (denied) on attempt #$attempts while external media is stopped. Keeping resumeOnFocusGain=true and leaving playback safely paused without killing process. Retrying on next tick...")
                    }
                }
            }
        }
    }

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        runOnMainThread {
            runCatching {
                val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
                val inCall = isCallActive()
                val curPlayer = currentPlayerSupplier?.invoke()
                val nxtPlayer = nextPlayerSupplier?.invoke()
                val crossfading = isCrossfadingSupplier?.invoke() == true
                val activeSupplier = isPlayerActiveSupplier

                val wasPlaying = isPlayingSupplier?.invoke() == true ||
                        (curPlayer != null && activeSupplier?.invoke(curPlayer) == true) ||
                        (crossfading && nxtPlayer != null && activeSupplier?.invoke(nxtPlayer) == true) ||
                        (curPlayer != null && curPlayer.playWhenReady) ||
                        (nxtPlayer != null && nxtPlayer.playWhenReady) ||
                        (curPlayer != null && curPlayer.isPlaying) ||
                        (nxtPlayer != null && nxtPlayer.isPlaying)

                Log.d(TAG, "OnAudioFocusChangeListener focusChange=$focusChange (wasPlaying=$wasPlaying, isCallActive=$inCall, audioMode=$audioMode)")
                when (focusChange) {
                    AudioManager.AUDIOFOCUS_LOSS,
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
                    -> {
                        Log.d(TAG, "Audio focus lost ($focusChange). Pausing all players immediately.")
                        onPauseAllPlayersInternal?.invoke()
                        onUpdateIsPlayingState?.invoke()
                        onSaveCurrentPlaybackState?.invoke()

                        if (inCall || audioMode != AudioManager.MODE_NORMAL) {
                            setResumeOnFocusGain(false, "Phone call active on focus loss (audioMode=$audioMode, isCallActive=true)")
                            abandonAudioFocus()
                        } else {
                            if (wasPlaying) {
                                setResumeOnFocusGain(true, "Video/Media interruption while playing (focusChange=$focusChange, audioMode=$audioMode)")
                                startResumeFallback()
                            } else {
                                setResumeOnFocusGain(false, "Video/Media interruption but was not playing (focusChange=$focusChange, audioMode=$audioMode)")
                            }
                        }
                    }

                    AudioManager.AUDIOFOCUS_GAIN -> {
                        onRestoreVolume?.invoke()
                        if (resumeOnFocusGain && !isCallActive() && audioMode == AudioManager.MODE_NORMAL) {
                            Log.d(TAG, "AUDIOFOCUS_GAIN received. Auto-resuming video/media playback.")
                            setResumeOnFocusGain(false, "AUDIOFOCUS_GAIN received")
                            if (isPlayingSupplier?.invoke() != true) {
                                onAutoResumePlayback?.invoke("AUDIOFOCUS_GAIN auto-resume")
                            }
                        }
                    }
                }
            }.onFailure { e ->
                Log.e(TAG, "Error handling audio focus change ($focusChange): ${e.message}", e)
            }
        }
    }

    fun requestAudioFocus(forceRebuild: Boolean = false): Boolean {
        if (audioManager == null) return true
        return try {
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (forceRebuild && audioFocusRequest != null) {
                    try {
                        audioManager.abandonAudioFocusRequest(audioFocusRequest!!)
                    } catch (_: Exception) {}
                    audioFocusRequest = null
                }
                if (audioFocusRequest == null) {
                    val focusAttributes = AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                    audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                        .setAudioAttributes(focusAttributes)
                        .setWillPauseWhenDucked(true)
                        .setAcceptsDelayedFocusGain(true)
                        .setOnAudioFocusChangeListener(audioFocusChangeListener, mainHandler)
                        .build()
                }
                audioManager.requestAudioFocus(audioFocusRequest!!)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    audioFocusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
            val granted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            val delayed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && result == AudioManager.AUDIOFOCUS_REQUEST_DELAYED
            Log.d(TAG, "requestAudioFocus result=$result (granted=$granted, delayed=$delayed, forceRebuild=$forceRebuild)")
            granted || delayed
        } catch (e: Exception) {
            Log.e(TAG, "Error in requestAudioFocus: ${e.message}", e)
            false
        }
    }

    fun abandonAudioFocus() {
        if (audioManager == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let {
                    audioManager.abandonAudioFocusRequest(it)
                }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(audioFocusChangeListener)
            }
            Log.d(TAG, "abandonAudioFocus executed cleanly")
        } catch (e: Exception) {
            Log.e(TAG, "Error abandoning audio focus: ${e.message}", e)
            audioFocusRequest = null
        }
    }

    private fun registerTelephonyAndNoisyReceivers(onPauseRequested: () -> Unit) {
        becomingNoisyReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                    runOnMainThread {
                        Log.d(TAG, "Audio becoming noisy - pausing playback")
                        setResumeOnFocusGain(false, "Audio becoming noisy")
                        onPauseRequested()
                    }
                }
            }
        }
        try {
            val noisyFilter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            ContextCompat.registerReceiver(
                context,
                becomingNoisyReceiver!!,
                noisyFilter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register becoming noisy receiver", e)
        }

        val hasPhoneStatePermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_PHONE_STATE
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (hasPhoneStatePermission && telephonyManager != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                        override fun onCallStateChanged(state: Int) {
                            handleCallStateChange(state)
                        }
                    }
                    telephonyCallback = callback
                    telephonyManager.registerTelephonyCallback(context.mainExecutor, callback)
                } else {
                    @Suppress("DEPRECATION")
                    val listener = object : PhoneStateListener() {
                        @Deprecated("Deprecated in Java")
                        override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                            handleCallStateChange(state)
                        }
                    }
                    telephonyCallback = listener
                    @Suppress("DEPRECATION")
                    telephonyManager.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
                }
            } catch (e: Throwable) {
                Log.d(TAG, "Telephony manager call state listener registration skipped: ${e.message}")
            }
        } else {
            Log.d(TAG, "Telephony manager call state listener skipped (no READ_PHONE_STATE permission or telephony manager unavailable). Relying on AudioFocus for call state changes.")
        }
    }

    private fun handleCallStateChange(state: Int) {
        runOnMainThread {
            val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
            val inCall = isCallActive()
            Log.d(TAG, "handleCallStateChange state=$state (isCallActive=$inCall, audioMode=$audioMode)")
            when (state) {
                TelephonyManager.CALL_STATE_RINGING,
                TelephonyManager.CALL_STATE_OFFHOOK -> {
                    setResumeOnFocusGain(false, "handleCallStateChange (state=$state)")
                    onPauseAllPlayersInternal?.invoke()
                    onUpdateIsPlayingState?.invoke()
                    onSaveCurrentPlaybackState?.invoke()
                    abandonAudioFocus()
                }

                TelephonyManager.CALL_STATE_IDLE -> {
                    setResumeOnFocusGain(false, "handleCallStateChange (state=IDLE)")
                }
            }
        }
    }

    fun isAppInForeground(): Boolean {
        return try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
            val appProcesses = activityManager.runningAppProcesses ?: return false
            val packageName = context.packageName
            appProcesses.any {
                it.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
                        it.processName == packageName
            }
        } catch (_: Exception) {
            false
        }
    }

    fun checkResumeOnForeground() {
        runOnMainThread {
            val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
            val inCall = isCallActive()
            val externalPlaying = isExternalMediaPlaying()
            Log.d(
                TAG,
                "checkResumeOnForeground called: resumeOnFocusGain=$resumeOnFocusGain, isCallActive=$inCall, audioMode=$audioMode, isExternalMediaPlaying=$externalPlaying"
            )
            if (resumeOnFocusGain && !inCall && audioMode == AudioManager.MODE_NORMAL && !externalPlaying) {
                setResumeOnFocusGain(false, "App returned to foreground")
                onAutoResumePlayback?.invoke("App returned to foreground")
            }
        }
    }

    fun release() {
        runOnMainThread {
            setResumeOnFocusGain(false, "release")
            abandonAudioFocus()
            becomingNoisyReceiver?.let {
                try {
                    context.unregisterReceiver(it)
                } catch (_: Exception) {}
                becomingNoisyReceiver = null
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    telephonyCallback?.let {
                        telephonyManager?.unregisterTelephonyCallback(it as TelephonyCallback)
                    }
                } else {
                    telephonyCallback?.let {
                        @Suppress("DEPRECATION")
                        telephonyManager?.listen(it as PhoneStateListener, PhoneStateListener.LISTEN_NONE)
                    }
                }
                telephonyCallback = null
            } catch (_: Exception) {}
        }
    }
}
