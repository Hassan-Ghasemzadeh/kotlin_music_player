package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.sftwr.cleandevelopment.musicplayer.domain.model.LastPlayedSongState
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SongPreferencesRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.DeleteSongUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetDeviceSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.equalizer.EqualizerAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect.SoundEffectAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.core.util.formatTime
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.library.service.MusicPlaybackService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.sftwr.cleandevelopment.musicplayer.domain.player.PlayerControlBridge
import com.sftwr.cleandevelopment.musicplayer.domain.repository.WidgetMusicRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

@Singleton
@OptIn(UnstableApi::class)
class PlayerManager @Inject constructor(
    @param:Named("playerA") private val playerA: ExoPlayer,
    @param:Named("playerB") private val playerB: ExoPlayer,
    private val deleteSongUseCase: DeleteSongUseCase,
    private val getDeviceSongsUseCase: GetDeviceSongsUseCase,
    private val songPreferencesRepository: SongPreferencesRepository,
    private val playlistRepository: PlaylistRepository,
    val musicRepository: MusicRepository,
    val equalizerAudioFxManager: EqualizerAudioFxManager,
    val soundEffectAudioFxManager: SoundEffectAudioFxManager,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val widgetMusicRepository: WidgetMusicRepository,
    @param:ApplicationContext private val context: Context,
) : PlayerController, PlayerControlBridge {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    @Volatile
    private var resumeOnFocusGain = false

    private var audioFocusRequest: AudioFocusRequest? = null
    private var becomingNoisyReceiver: BroadcastReceiver? = null
    private var telephonyCallback: Any? = null

    private var isAlbumArtworkEnabled = true

    @Volatile
    private var crossfadeDurationSeconds = 0

    private var currentPlayer: ExoPlayer = playerA
    private var nextPlayer: ExoPlayer = playerB

    val exoPlayer = CrossfadeForwardingPlayer(playerA)

    @Volatile
    private var isCrossfading = false
    private var crossfadeJob: Job? = null
    private var crossfadeRampJob: Job? = null

    private var currentReplayGainMode = ReplayGainMode.OFF

    private val _volume = MutableStateFlow(1.0f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private var userMasterVolume = 1.0f

    fun setVolume(vol: Float) {
        runOnMainThread {
            val clamped = vol.coerceIn(0f, 1f)
            userMasterVolume = clamped
            _volume.value = clamped
            setPlayerVolume(currentPlayer, 1.0f)
            if (isCrossfading) {
                setPlayerVolume(nextPlayer, 1.0f)
            }
        }
    }

    private val replayGainMultiplier: Float
        get() = when (currentReplayGainMode) {
            ReplayGainMode.OFF -> 1.0f
            ReplayGainMode.TRACK -> 0.90f
            ReplayGainMode.ALBUM -> 0.85f
        }

    private fun setPlayerVolume(player: ExoPlayer, volume: Float) {
        player.volume = (volume * userMasterVolume * replayGainMultiplier).coerceIn(0f, 1f)
    }

    private fun isCallActive(): Boolean {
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

    private fun isExternalMediaPlaying(): Boolean {
        val isOurPlayerPlaying = _isPlaying.value || isPlayerActive(currentPlayer) || (isCrossfading && isPlayerActive(nextPlayer))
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
        Log.d("PlayerManager", "isExternalMediaPlaying: $externalActive (isMusicActive=$isMusicActive, isExternalPlaybackActive=$isExternalPlaybackActive)")
        return externalActive
    }

    private var resumeFallbackJob: Job? = null

    private fun setResumeOnFocusGain(value: Boolean, reason: String) {
        val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
        val inCall = isCallActive()
        Log.d("PlayerManager", "setResumeOnFocusGain: $resumeOnFocusGain -> $value | Reason: $reason (isCallActive=$inCall, audioMode=$audioMode)")
        resumeOnFocusGain = value
        if (!value) {
            cancelResumeFallback("resumeOnFocusGain set to false ($reason)")
        }
    }

    private fun cancelResumeFallback(reason: String) {
        if (resumeFallbackJob?.isActive == true) {
            val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
            val inCall = isCallActive()
            Log.d("PlayerManager", "cancelResumeFallback: Reason: $reason (isCallActive=$inCall, audioMode=$audioMode)")
            resumeFallbackJob?.cancel()
            resumeFallbackJob = null
        }
    }

    private fun startResumeFallback() {
        cancelResumeFallback("Restarting ResumeFallback")
        val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
        val inCall = isCallActive()
        Log.d("PlayerManager", "startResumeFallback started (resumeOnFocusGain=$resumeOnFocusGain, isCallActive=$inCall, audioMode=$audioMode)")
        resumeFallbackJob = playerScope.launch {
            var attempts = 0
            var consecutiveStoppedTicks = 0
            while (isActive && resumeOnFocusGain) {
                delay(1500L.milliseconds)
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
                    Log.d("PlayerManager", "ResumeFallback attempt #$attempts: External video/media is STILL active. Waiting...")
                    continue
                } else {
                    consecutiveStoppedTicks++
                    Log.d("PlayerManager", "ResumeFallback attempt #$attempts: External media stopped (consecutiveStoppedTicks=$consecutiveStoppedTicks).")
                }

                if (consecutiveStoppedTicks < 2) {
                    Log.d("PlayerManager", "ResumeFallback attempt #$attempts: External media stopped for $consecutiveStoppedTicks tick(s). Waiting for 2 consecutive stopped ticks...")
                    continue
                }

                val inFg = isAppInForeground()
                val isServiceAlive = MusicPlaybackService.isRunning
                if (!isServiceAlive && !inFg && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Log.w("PlayerManager", "ResumeFallback attempt #$attempts: Service is not running and app is in background on SDK ${Build.VERSION.SDK_INT}. Cannot safely resume without FGS launch violation. Aborting fallback.")
                    setResumeOnFocusGain(false, "Service dead in background on Android 12+")
                    break
                }

                if (resumeOnFocusGain && !isCallActive() && currentAudioMode == AudioManager.MODE_NORMAL) {
                    val granted = requestAudioFocus(forceRebuild = true)
                    if (granted) {
                        Log.d("PlayerManager", "ResumeFallback successfully acquired or queued AudioFocus on attempt #$attempts after 2 consecutive stopped ticks. Auto-resuming via playInternal(requestFocus=false).")
                        setResumeOnFocusGain(false, "ResumeFallback focus acquired/queued")
                        if (!_isPlaying.value) {
                            runCatching {
                                playInternal(requestFocus = false, reason = "ResumeFallback Focus Granted")
                            }.onFailure { e ->
                                Log.e("PlayerManager", "Error auto-resuming playback in ResumeFallback: ${e.message}", e)
                            }
                        }
                        break
                    } else {
                        Log.d("PlayerManager", "ResumeFallback requestAudioFocus returned 0 (denied) on attempt #$attempts while external media is stopped. Keeping resumeOnFocusGain=true and leaving playback safely paused without killing process. Retrying on next tick...")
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
                val wasPlaying = _isPlaying.value ||
                        isPlayerActive(currentPlayer) ||
                        (isCrossfading && isPlayerActive(nextPlayer)) ||
                        currentPlayer.playWhenReady ||
                        nextPlayer.playWhenReady ||
                        playerA.isPlaying ||
                        playerB.isPlaying

                Log.d("PlayerManager", "OnAudioFocusChangeListener focusChange=$focusChange (wasPlaying=$wasPlaying, isCallActive=$inCall, audioMode=$audioMode)")
                when (focusChange) {
                    AudioManager.AUDIOFOCUS_LOSS,
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                        // 1. Unconditionally stop audio rendering on all players immediately
                        Log.d("PlayerManager", "Audio focus lost ($focusChange). Pausing all players immediately.")
                        playerA.playWhenReady = false
                        playerB.playWhenReady = false
                        playerA.pause()
                        playerB.pause()
                        if (isCrossfading) {
                            nextPlayer.playWhenReady = false
                            nextPlayer.pause()
                        }
                        updateIsPlayingState()
                        saveCurrentPlaybackState()

                        // 2. Classify interruption: Call vs Video/Media
                        if (inCall || audioMode != AudioManager.MODE_NORMAL) {
                            // Phone call interruption: pause and stay PAUSED after call
                            setResumeOnFocusGain(false, "Phone call active on focus loss (audioMode=$audioMode, isCallActive=true)")
                            abandonAudioFocus()
                        } else {
                            // Video / Movie / Media playback interruption (Instagram, YouTube, Chrome, Aparat, etc.)
                            if (wasPlaying) {
                                setResumeOnFocusGain(true, "Video/Media interruption while playing (focusChange=$focusChange, audioMode=$audioMode)")
                                startResumeFallback()
                            } else {
                                setResumeOnFocusGain(false, "Video/Media interruption but was not playing (focusChange=$focusChange, audioMode=$audioMode)")
                            }
                        }
                    }

                    AudioManager.AUDIOFOCUS_GAIN -> {
                        setPlayerVolume(currentPlayer, 1.0f)
                        if (isCrossfading) {
                            setPlayerVolume(nextPlayer, 1.0f)
                        }
                        if (resumeOnFocusGain && !isCallActive() && audioMode == AudioManager.MODE_NORMAL) {
                            Log.d("PlayerManager", "AUDIOFOCUS_GAIN received. Auto-resuming video/media playback.")
                            setResumeOnFocusGain(false, "AUDIOFOCUS_GAIN received")
                            if (!_isPlaying.value) {
                                playInternal(requestFocus = false, reason = "AUDIOFOCUS_GAIN auto-resume")
                            }
                        }
                    }
                }
            }.onFailure { e ->
                Log.e("PlayerManager", "Error handling audio focus change ($focusChange): ${e.message}", e)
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
            Log.d("PlayerManager", "requestAudioFocus result=$result (granted=$granted, delayed=$delayed, forceRebuild=$forceRebuild)")
            granted || delayed
        } catch (e: Exception) {
            Log.e("PlayerManager", "Error in requestAudioFocus: ${e.message}", e)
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
            Log.d("PlayerManager", "abandonAudioFocus executed cleanly")
        } catch (e: Exception) {
            Log.e("PlayerManager", "Error abandoning audio focus: ${e.message}", e)
            audioFocusRequest = null
        }
    }

    private fun registerTelephonyAndNoisyReceivers() {
        becomingNoisyReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                    runOnMainThread {
                        Log.d("PlayerManager", "Audio becoming noisy - pausing playback")
                        setResumeOnFocusGain(false, "Audio becoming noisy")
                        pause()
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
            Log.e("PlayerManager", "Failed to register becoming noisy receiver", e)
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
                Log.d("PlayerManager", "Telephony manager call state listener registration skipped: ${e.message}")
            }
        } else {
            Log.d("PlayerManager", "Telephony manager call state listener skipped (no READ_PHONE_STATE permission or telephony manager unavailable). Relying on AudioFocus for call state changes.")
        }
    }

    private fun handleCallStateChange(state: Int) {
        runOnMainThread {
            val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
            val inCall = isCallActive()
            Log.d("PlayerManager", "handleCallStateChange state=$state (isCallActive=$inCall, audioMode=$audioMode)")
            when (state) {
                TelephonyManager.CALL_STATE_RINGING,
                TelephonyManager.CALL_STATE_OFFHOOK -> {
                    setResumeOnFocusGain(false, "handleCallStateChange (state=$state)")
                    playerA.playWhenReady = false
                    playerB.playWhenReady = false
                    playerA.pause()
                    playerB.pause()
                    if (isCrossfading) {
                        nextPlayer.playWhenReady = false
                        nextPlayer.pause()
                    }
                    updateIsPlayingState()
                    saveCurrentPlaybackState()
                    abandonAudioFocus()
                }

                TelephonyManager.CALL_STATE_IDLE -> {
                    setResumeOnFocusGain(false, "handleCallStateChange (state=IDLE)")
                }
            }
        }
    }

    private fun isPlayerActive(player: ExoPlayer): Boolean {
        val state = player.playbackState
        return player.playWhenReady && state != Player.STATE_ENDED && state != Player.STATE_IDLE
    }

    private fun updateIsPlayingState() {
        runOnMainThread {
            val playing = isPlayerActive(currentPlayer) || (isCrossfading && isPlayerActive(nextPlayer))
            if (_isPlaying.value != playing) {
                _isPlaying.value = playing
            }
        }
    }

    init {
        registerTelephonyAndNoisyReceivers()
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            getSettingsUseCase().collect { settings ->
                val prev = isAlbumArtworkEnabled
                isAlbumArtworkEnabled = settings.isAlbumArtworkEnabled
                if (prev != isAlbumArtworkEnabled) {
                    runOnMainThread {
                        val count = exoPlayer.mediaItemCount
                        if (count > 0) {
                            val currentItems = (0 until count).map { exoPlayer.getMediaItemAt(it) }
                            val newItems = currentItems.map { item ->
                                val id = item.mediaId
                                val song = activeQueue.find { it.id == id }
                                    ?: _allSongs.value.find { it.id == id }
                                song?.toMediaItem(artworkCache[song.id]) ?: item
                            }
                            val idx = exoPlayer.currentMediaItemIndex
                            val pos = exoPlayer.currentPosition
                            exoPlayer.setMediaItems(newItems.toMutableList(), idx, pos)
                            exoPlayer.prepare()
                        }
                    }
                }
            }
        }
    }

    private inline fun runOnMainThread(crossinline action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post { action() }
        }
    }

    private val _currentSong = MutableStateFlow<SongUiModel?>(null)
    override val currentSong: StateFlow<SongUiModel?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _queue = MutableStateFlow<List<SongUiModel>>(emptyList())
    override val queue: StateFlow<List<SongUiModel>> = _queue.asStateFlow()

    private var activeQueue: List<SongUiModel> = emptyList()
    val hasNext: Boolean
        get() {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                if (exoPlayer.repeatMode == Player.REPEAT_MODE_ONE || exoPlayer.repeatMode == Player.REPEAT_MODE_ALL) {
                    val songs = if (activeQueue.isNotEmpty()) activeQueue else _allSongs.value
                    return songs.isNotEmpty()
                }
                if (exoPlayer.hasNextMediaItem()) return true
            }
            val songs = if (activeQueue.isNotEmpty()) activeQueue else _allSongs.value
            val current = _currentSong.value ?: return false
            val index = songs.indexOfFirst { it.id == current.id }
            if (currentPlayer.repeatMode == Player.REPEAT_MODE_ALL || currentPlayer.repeatMode == Player.REPEAT_MODE_ONE) {
                return songs.isNotEmpty()
            }
            if (_isShuffleEnabled.value && songs.size > 1) return true
            return index != -1 && index < songs.size - 1
        }
    val hasPrevious: Boolean
        get() {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                if (exoPlayer.repeatMode == Player.REPEAT_MODE_ONE || exoPlayer.repeatMode == Player.REPEAT_MODE_ALL) {
                    val songs = if (activeQueue.isNotEmpty()) activeQueue else _allSongs.value
                    return songs.isNotEmpty()
                }
                if (exoPlayer.hasPreviousMediaItem()) return true
            }
            val songs = if (activeQueue.isNotEmpty()) activeQueue else _allSongs.value
            val current = _currentSong.value ?: return false
            val index = songs.indexOfFirst { it.id == current.id }
            if (currentPlayer.repeatMode == Player.REPEAT_MODE_ALL || currentPlayer.repeatMode == Player.REPEAT_MODE_ONE) {
                return songs.isNotEmpty()
            }
            if (_isShuffleEnabled.value && songs.size > 1) return true
            return index > 0
        }

    private val editedSongsCache = mutableMapOf<String, SongUiModel>()
    private val artworkScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val playerScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var isRestoredOnStartup = false
    private var restoredPositionMs: Long = 0L
    private var isQueuePreparedForRestoredSong = false
    private var artworkJob: Job? = null
    private var queueJob: Job? = null
    private var isSettingQueue = false

    fun saveCurrentPlaybackState() {
        runOnMainThread {
            val song = _currentSong.value ?: return@runOnMainThread
            val positionMs = runCatching { currentPlayer.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
            val isPlayingState = _isPlaying.value
            val isShuffleState = _isShuffleEnabled.value || runCatching { exoPlayer.shuffleModeEnabled }.getOrDefault(false)
            val songIdLong = song.id.toLongOrNull() ?: -1L
            val durMs = if (song.durationInMs > 0L) song.durationInMs else runCatching { currentPlayer.duration }.getOrDefault(0L)
            val hasNextState = hasNext
            val hasPreviousState = hasPrevious

            playerScope.launch(Dispatchers.IO) {
                songPreferencesRepository.saveLastPlayedSong(
                    LastPlayedSongState(
                        songId = song.id,
                        title = song.title,
                        artist = song.artist,
                        uri = song.uri,
                        duration = song.duration,
                        durationInMs = song.durationInMs,
                        positionMs = positionMs,
                        album = song.album,
                        albumId = song.albumId,
                        albumArtUri = song.albumArtUri.orEmpty(),
                        year = song.year,
                        genre = song.genre
                    )
                )

                runCatching {
                    widgetMusicRepository.syncPlaybackState(
                        songId = songIdLong,
                        title = song.title,
                        artist = song.artist,
                        album = song.album,
                        albumArtUri = song.albumArtUri,
                        isPlaying = isPlayingState,
                        positionMs = positionMs,
                        durationMs = if (durMs > 1L) durMs else 0L,
                        isShuffle = isShuffleState,
                        isFavorite = song.isFavorite,
                        hasNext = hasNextState,
                        hasPrevious = hasPreviousState
                    )
                }
            }
        }
    }

    init {
        playerScope.launch(Dispatchers.IO) {
            runCatching {
                musicRepository.syncWithDevice()
            }
        }

        playerScope.launch {
            val savedState = withContext(Dispatchers.IO) {
                songPreferencesRepository.getLastPlayedSong()
            }
            if (savedState != null && _currentSong.value == null) {
                val restoredSong = SongUiModel(
                    id = savedState.songId,
                    title = savedState.title,
                    artist = savedState.artist,
                    duration = savedState.duration,
                    uri = savedState.uri,
                    year = savedState.year,
                    album = savedState.album,
                    genre = savedState.genre,
                    albumId = savedState.albumId,
                    albumArtUri = savedState.albumArtUri.ifEmpty { null },
                    isFavorite = false,
                    durationInMs = savedState.durationInMs
                )
                withContext(Dispatchers.Main.immediate) {
                    if (_currentSong.value == null) {
                        _currentSong.value = restoredSong
                        restoredPositionMs = savedState.positionMs
                    }
                    isRestoredOnStartup = true
                    attachRestoredQueueAndPreparePlayerIfNeeded()
                }
            } else {
                isRestoredOnStartup = true
            }
        }

        playerScope.launch {
            getDeviceSongsUseCase().collect { domainSongs ->
                val songUiModels = domainSongs.map { song ->
                    SongUiModel(
                        id = song.id.toString(),
                        title = song.title,
                        artist = song.artist,
                        duration = song.duration.formatTime(),
                        uri = song.path,
                        year = song.year,
                        album = song.album,
                        genre = song.genre,
                        albumId = song.albumId,
                        albumArtUri = song.albumArtUri,
                        isFavorite = song.isFavorite,
                        durationInMs = song.duration,
                    )
                }
                setSongs(songUiModels)
            }
        }

        playerScope.launch {
            _currentSong.collect { song ->
                if (song != null) {
                    saveCurrentPlaybackState()
                } else {
                    songPreferencesRepository.clearLastPlayedSongId()
                }
            }
        }

        playerScope.launch {
            getSettingsUseCase().collect { settings ->
                runOnMainThread {
                    val params = PlaybackParameters(settings.playbackSpeed, settings.playbackPitch)
                    playerA.playbackParameters = params
                    playerB.playbackParameters = params
                    playerA.skipSilenceEnabled = settings.skipSilenceEnabled
                    playerB.skipSilenceEnabled = settings.skipSilenceEnabled
                    currentReplayGainMode = settings.replayGainMode
                    setPlayerVolume(
                        currentPlayer,
                        if (isPlaying.value) 1.0f else currentPlayer.volume
                    )
                    if (isCrossfading) {
                        setPlayerVolume(nextPlayer, 1.0f)
                    }

                    val changed = crossfadeDurationSeconds != settings.crossfadeDurationSeconds
                    crossfadeDurationSeconds = settings.crossfadeDurationSeconds
                    if (changed) {
                        if (isPlaying.value && crossfadeDurationSeconds > 0) {
                            startCrossfadeVolumeMonitor()
                        } else if (crossfadeDurationSeconds == 0) {
                            cancelCrossfade()
                        }
                    }
                }
            }
        }

        playerScope.launch {
            isPlaying.collect { playing ->
                if (playing && crossfadeDurationSeconds > 0) {
                    startCrossfadeVolumeMonitor()
                } else if (!playing) {
                    crossfadeJob?.cancel()
                    if (!isCrossfading) {
                        runOnMainThread {
                            setPlayerVolume(currentPlayer, 1.0f)
                            setPlayerVolume(nextPlayer, 1.0f)
                        }
                    }
                }
            }
        }

        val sleepTimerFilter =
            IntentFilter(com.sftwr.cleandevelopment.musicplayer.data.worker.SleepTimerWorker.ACTION_STOP_SLEEP_TIMER_PLAYBACK)
        val sleepTimerReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == com.sftwr.cleandevelopment.musicplayer.data.worker.SleepTimerWorker.ACTION_STOP_SLEEP_TIMER_PLAYBACK) {
                    runOnMainThread {
                        if (exoPlayer.isPlaying) {
                            currentPlayer.pause()
                            if (isCrossfading) nextPlayer.pause()
                        }
                    }
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            sleepTimerReceiver,
            sleepTimerFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        var lastRecordedId: String? = null

        exoPlayer.addListener(object : Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Log.e("PlayerManager", "ExoPlayer playback error caught cleanly: ${error.message}", error)
                runOnMainThread {
                    _isPlaying.value = false
                    runCatching {
                        currentPlayer.prepare()
                    }
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId > 0) {
                    equalizerAudioFxManager.attachAudioSession(audioSessionId)
                    soundEffectAudioFxManager.attachAudioSession(audioSessionId)
                }
            }

            override fun onIsPlayingChanged(isPlayingState: Boolean) {
                updateIsPlayingState()
                saveCurrentPlaybackState()
                if (isPlayingState) {
                    val sessionId = exoPlayer.audioSessionId
                    if (sessionId > 0) {
                        equalizerAudioFxManager.attachAudioSession(sessionId)
                        soundEffectAudioFxManager.attachAudioSession(sessionId)
                    }
                    _currentSong.value?.let { song ->
                        if (lastRecordedId != song.id) {
                            lastRecordedId = song.id
                            song.id.toLongOrNull()?.let { songId ->
                                playerScope.launch(Dispatchers.IO) {
                                    playlistRepository.recordSongPlayed(songId)
                                }
                            }
                        }
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (isSettingQueue || isCrossfading) return
                val sessionId = exoPlayer.audioSessionId
                if (sessionId > 0) {
                    equalizerAudioFxManager.attachAudioSession(sessionId)
                    soundEffectAudioFxManager.attachAudioSession(sessionId)
                }
                val currentIndex = exoPlayer.currentMediaItemIndex
                if (currentIndex in activeQueue.indices) {
                    val song = activeQueue[currentIndex]
                    val isSongChanged = _currentSong.value?.id != song.id
                    _currentSong.value = song
                    if (isSongChanged) {
                        loadArtworkForIndex(currentIndex)
                        saveCurrentPlaybackState()
                    }
                    if (exoPlayer.isPlaying && lastRecordedId != song.id) {
                        lastRecordedId = song.id
                        song.id.toLongOrNull()?.let { songId ->
                            playerScope.launch(Dispatchers.IO) {
                                playlistRepository.recordSongPlayed(songId)
                            }
                        }
                    }
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                updateIsPlayingState()
                saveCurrentPlaybackState()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                updateIsPlayingState()
                saveCurrentPlaybackState()
                if (playbackState == Player.STATE_ENDED && !isCrossfading) {
                    checkAndPlayNextOrStop()
                }
            }
        })
    }

    override fun toggleFavorite(songId: Long, isFavorite: Boolean) {
        runOnMainThread {
            updateSongFavoriteState(songId, isFavorite)
            saveCurrentPlaybackState()
            playerScope.launch(Dispatchers.IO) {
                runCatching {
                    playlistRepository.toggleFavorite(songId, isFavorite)
                }
            }
        }
    }

    private fun updateSongFavoriteState(songIdLong: Long, isFavorite: Boolean) {
        val songIdStr = songIdLong.toString()
        _currentSong.value?.let { current ->
            if (current.id == songIdStr || current.id.toLongOrNull() == songIdLong) {
                _currentSong.value = current.copy(isFavorite = isFavorite)
            }
        }
        activeQueue = activeQueue.map { song ->
            if (song.id == songIdStr || song.id.toLongOrNull() == songIdLong) {
                song.copy(isFavorite = isFavorite)
            } else song
        }
        _queue.value = activeQueue
        _allSongs.value = _allSongs.value.map { song ->
            if (song.id == songIdStr || song.id.toLongOrNull() == songIdLong) {
                song.copy(isFavorite = isFavorite)
            } else song
        }
    }

    override fun toggleShuffle() {
        runOnMainThread {
            val nextState = !exoPlayer.shuffleModeEnabled
            exoPlayer.shuffleModeEnabled = nextState
            _isShuffleEnabled.value = nextState
            saveCurrentPlaybackState()
        }
    }

    private fun cancelCrossfade() {
        crossfadeRampJob?.cancel()
        crossfadeRampJob = null
        if (isCrossfading) {
            isCrossfading = false
            runOnMainThread {
                nextPlayer.pause()
                nextPlayer.clearMediaItems()
                setPlayerVolume(nextPlayer, 1.0f)
                setPlayerVolume(currentPlayer, 1.0f)
                updateIsPlayingState()
            }
        } else {
            runOnMainThread {
                setPlayerVolume(currentPlayer, 1.0f)
                setPlayerVolume(nextPlayer, 1.0f)
                updateIsPlayingState()
            }
        }
    }

    private fun getNextTrackIndex(): Int {
        if (activeQueue.isEmpty()) return -1
        if (currentPlayer.repeatMode == Player.REPEAT_MODE_ONE) {
            return currentPlayer.currentMediaItemIndex
        }
        val nextIdx = currentPlayer.nextMediaItemIndex
        return if (nextIdx != C.INDEX_UNSET && nextIdx in activeQueue.indices) {
            nextIdx
        } else {
            -1
        }
    }

    private fun startCrossfadeVolumeMonitor() {
        crossfadeJob?.cancel()
        if (crossfadeDurationSeconds <= 0) {
            cancelCrossfade()
            return
        }
        crossfadeJob = playerScope.launch {
            while (isPlaying.value && crossfadeDurationSeconds > 0) {
                runOnMainThread {
                    if (currentPlayer.isPlaying && !isCrossfading) {
                        val durationMs = currentPlayer.duration
                        val positionMs = currentPlayer.currentPosition
                        val crossfadeDurationMs = crossfadeDurationSeconds * 1000L

                        if (durationMs > 0L && crossfadeDurationMs > 0L) {
                            val remainingMs = durationMs - positionMs
                            val effectiveCrossfadeMs = minOf(crossfadeDurationMs, durationMs / 2)

                            if (remainingMs in 1..effectiveCrossfadeMs) {
                                val nextIndex = getNextTrackIndex()
                                if (nextIndex != -1 && nextIndex in activeQueue.indices) {
                                    triggerCrossfade(nextIndex, effectiveCrossfadeMs)
                                }
                            }
                        }
                    }
                }
                delay(100.milliseconds)
            }
        }
    }

    private fun triggerCrossfade(nextIndex: Int, fadeDurationMs: Long) {
        if (isCrossfading) return
        val nextSong = activeQueue.getOrNull(nextIndex) ?: return
        isCrossfading = true

        val mediaItems = activeQueue.map { song ->
            val artBytes = artworkCache[song.id]
            song.toMediaItem(artBytes)
        }

        runOnMainThread {
            requestAudioFocus()
            setPlayerVolume(nextPlayer, 0.0f)
            nextPlayer.setMediaItems(mediaItems, nextIndex, 0L)
            nextPlayer.prepare()
            nextPlayer.play()
            startPlaybackService()

            val fadingOutPlayer = currentPlayer
            currentPlayer = nextPlayer
            nextPlayer = fadingOutPlayer

            exoPlayer.setDelegate(currentPlayer)

            _currentSong.value = nextSong
            updateIsPlayingState()
            loadArtworkForIndex(nextIndex)

            val sessionId = try {
                currentPlayer.audioSessionId
            } catch (_: Exception) {
                0
            }
            if (sessionId > 0) {
                equalizerAudioFxManager.attachAudioSession(sessionId)
                soundEffectAudioFxManager.attachAudioSession(sessionId)
            }

            crossfadeRampJob?.cancel()
            crossfadeRampJob = playerScope.launch {
                val startTime = System.currentTimeMillis()
                while (isCrossfading) {
                    val elapsed = System.currentTimeMillis() - startTime
                    val progress = (elapsed.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)

                    runOnMainThread {
                        setPlayerVolume(fadingOutPlayer, 1.0f - progress)
                        setPlayerVolume(currentPlayer, progress)
                        updateIsPlayingState()
                    }

                    if (progress >= 1.0f) break
                    delay(20.milliseconds)
                }

                runOnMainThread {
                    if (isCrossfading) {
                        completeCrossfadeTransition(fadingOutPlayer)
                    }
                }
            }
        }
    }

    private fun completeCrossfadeTransition(fadingOutPlayer: ExoPlayer) {
        setPlayerVolume(fadingOutPlayer, 0.0f)
        fadingOutPlayer.pause()
        fadingOutPlayer.clearMediaItems()
        setPlayerVolume(fadingOutPlayer, 1.0f)

        setPlayerVolume(currentPlayer, 1.0f)
        isCrossfading = false

        updateIsPlayingState()

        val sessionId = try {
            currentPlayer.audioSessionId
        } catch (_: Exception) {
            0
        }
        if (sessionId > 0) {
            equalizerAudioFxManager.attachAudioSession(sessionId)
            soundEffectAudioFxManager.attachAudioSession(sessionId)
        }
    }

    private val artworkCache = mutableMapOf<String, ByteArray>()

    private fun loadArtworkBytes(song: SongUiModel): ByteArray? {
        artworkCache[song.id]?.let { return it }

        return runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, song.uri.toUri())
                retriever.embeddedPicture
            } finally {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    retriever.close()
                } else {
                    retriever.release()
                }
            }
        }.getOrNull()?.also { bytes ->
            artworkCache[song.id] = bytes
        }
    }

    private fun loadArtworkForIndex(index: Int) {
        artworkJob?.cancel()
        val song = activeQueue.getOrNull(index) ?: return
        if (artworkCache.containsKey(song.id)) return
        artworkJob = artworkScope.launch {
            val artBytes = loadArtworkBytes(song)
            if (artBytes != null) {
                val updatedMediaItem = song.toMediaItem(artBytes)
                withContext(Dispatchers.Main) {
                    if (activeQueue.getOrNull(index) == song && exoPlayer.currentMediaItemIndex == index) {
                        exoPlayer.replaceMediaItem(index, updatedMediaItem)
                    }
                }
            }
        }
    }

    private val _allSongs = MutableStateFlow<List<SongUiModel>>(emptyList())
    val allSongs: StateFlow<List<SongUiModel>> = _allSongs.asStateFlow()

    fun setSongs(songs: List<SongUiModel>) {
        val mergedSongs = songs.map { song -> editedSongsCache[song.id] ?: song }
        if (mergedSongs.isNotEmpty() || _allSongs.value.isEmpty()) {
            _allSongs.value = mergedSongs
        }
        if (activeQueue.isEmpty()) {
            _queue.value = mergedSongs
        }
        _currentSong.value?.let { current ->
            val updatedCurrent = mergedSongs.find { it.id == current.id }
            if (updatedCurrent != null) {
                _currentSong.value = updatedCurrent
            }
        }
        attachRestoredQueueAndPreparePlayerIfNeeded()
    }

    suspend fun getSavedLastPlayedSongId(): String? {
        return songPreferencesRepository.getLastPlayedSongId()
    }

    private fun attachRestoredQueueAndPreparePlayerIfNeeded() {
        if (isQueuePreparedForRestoredSong) return
        val current = _currentSong.value ?: return
        val all = _allSongs.value
        if (all.isEmpty()) return

        val matchingIndex = all.indexOfFirst { it.id == current.id }
        val targetQueue = if (matchingIndex >= 0) all else listOf(current)
        val startIndex = if (matchingIndex >= 0) matchingIndex else 0

        activeQueue = targetQueue
        _queue.value = targetQueue
        val mediaItems = targetQueue.map { song ->
            val artBytes = artworkCache[song.id]
            song.toMediaItem(artBytes)
        }
        val pos = restoredPositionMs
        runOnMainThread {
            if (currentPlayer.currentMediaItem == null) {
                currentPlayer.setMediaItems(mediaItems, startIndex, pos)
                currentPlayer.prepare()
                loadArtworkForIndex(startIndex)
            }
        }
        isQueuePreparedForRestoredSong = true
    }

    private fun checkAndPlayNextOrStop() {
        runOnMainThread {
            if (exoPlayer.hasNextMediaItem()) {
                exoPlayer.seekToNextMediaItem()
                exoPlayer.play()
            } else {
                exoPlayer.seekTo(0)
                exoPlayer.pause()
            }
        }
    }

    suspend fun stopPlayback() {
        queueJob?.cancel()
        artworkJob?.cancel()
        cancelCrossfade()
        crossfadeJob?.cancel()
        withContext(Dispatchers.Main) {
            setResumeOnFocusGain(false, "stopPlayback")
            abandonAudioFocus()
            equalizerAudioFxManager.releaseEffects()
            soundEffectAudioFxManager.releaseEffects()
            playerA.stop()
            playerA.clearMediaItems()
            setPlayerVolume(playerA, 1.0f)
            playerB.stop()
            playerB.clearMediaItems()
            setPlayerVolume(playerB, 1.0f)
            _currentSong.value = null
            _isPlaying.value = false
            activeQueue = emptyList()
        }
    }

    suspend fun deleteSong(songId: Long): DeleteResult {
        val result = deleteSongUseCase(songId)
        if (result is DeleteResult.Success) {
            val targetIdStr = songId.toString()

            // 1. Clear artwork and edit memory caches
            artworkCache.remove(targetIdStr)
            editedSongsCache.remove(targetIdStr)

            // 2. Remove from active queue and all songs list
            val updatedQueue =
                activeQueue.filter { it.id.toLongOrNull() != songId && it.id != targetIdStr }
            activeQueue = updatedQueue
            _queue.value = updatedQueue

            _allSongs.value =
                _allSongs.value.filter { it.id.toLongOrNull() != songId && it.id != targetIdStr }

            // 3. Handle player state, active queue edge cases, and ExoPlayer items on main thread
            runOnMainThread {
                val current = _currentSong.value
                val isCurrentSongDeleted =
                    current?.id?.toLongOrNull() == songId || current?.id == targetIdStr

                // Find index of deleted song in ExoPlayer media items by mediaId
                val count = exoPlayer.mediaItemCount
                var deletedIndex = -1
                for (i in 0 until count) {
                    val mediaItem = exoPlayer.getMediaItemAt(i)
                    if (mediaItem.mediaId == targetIdStr) {
                        deletedIndex = i
                        break
                    }
                }

                if (isCurrentSongDeleted) {
                    if (updatedQueue.isNotEmpty()) {
                        playNext()
                    } else {
                        playerScope.launch {
                            stopPlayback()
                        }
                    }
                } else if (deletedIndex != -1) {
                    try {
                        exoPlayer.removeMediaItem(deletedIndex)
                    } catch (_: Exception) {
                    }
                }
            }
        }
        return result
    }

    override fun playNext() {
        runOnMainThread {
            if (!hasNext) return@runOnMainThread
            setResumeOnFocusGain(false, "playNext")
            cancelCrossfade()
            if (exoPlayer.hasNextMediaItem()) {
                if (!requestAudioFocus()) return@runOnMainThread
                exoPlayer.seekToNextMediaItem()
                exoPlayer.play()
            } else {
                val songs = if (activeQueue.isNotEmpty()) activeQueue else _allSongs.value
                val current = _currentSong.value
                if (songs.isNotEmpty() && current != null) {
                    val currentIndex = songs.indexOfFirst { it.id == current.id }
                    if (currentIndex != -1 && currentIndex + 1 in songs.indices) {
                        val nextSong = songs[currentIndex + 1]
                        val nextIndex = currentIndex + 1
                        activeQueue = songs
                        _queue.value = songs
                        val mediaItems =
                            songs.map { artworkCache[it.id].let { art -> it.toMediaItem(art) } }
                        _currentSong.value = nextSong
                        currentPlayer.setMediaItems(mediaItems, nextIndex, 0L)
                        currentPlayer.prepare()
                        if (!requestAudioFocus()) return@runOnMainThread
                        currentPlayer.play()
                        startPlaybackService()
                        loadArtworkForIndex(nextIndex)
                    }
                }
            }
        }
    }

    override fun playPrevious() {
        runOnMainThread {
            if (!hasPrevious) return@runOnMainThread
            setResumeOnFocusGain(false, "playPrevious")
            cancelCrossfade()
            if (exoPlayer.hasPreviousMediaItem()) {
                if (!requestAudioFocus()) return@runOnMainThread
                exoPlayer.seekToPreviousMediaItem()
                exoPlayer.play()
            } else {
                val songs = if (activeQueue.isNotEmpty()) activeQueue else _allSongs.value
                val current = _currentSong.value
                if (songs.isNotEmpty() && current != null) {
                    val currentIndex = songs.indexOfFirst { it.id == current.id }
                    if (currentIndex != -1 && currentIndex - 1 in songs.indices) {
                        val prevSong = songs[currentIndex - 1]
                        val prevIndex = currentIndex - 1
                        activeQueue = songs
                        _queue.value = songs
                        val mediaItems =
                            songs.map { artworkCache[it.id].let { art -> it.toMediaItem(art) } }
                        _currentSong.value = prevSong
                        currentPlayer.setMediaItems(mediaItems, prevIndex, 0L)
                        currentPlayer.prepare()
                        if (!requestAudioFocus()) return@runOnMainThread
                        currentPlayer.play()
                        startPlaybackService()
                        loadArtworkForIndex(prevIndex)
                    }
                }
            }
        }
    }

    override fun seekTo(positionMs: Long) {
        runOnMainThread {
            cancelCrossfade()
            currentPlayer.seekTo(positionMs)
            saveCurrentPlaybackState()
        }
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        val safeSpeed = if (speed.isNaN() || speed <= 0f) 1.0f else speed.coerceIn(0.25f, 4.0f)
        val safePitch = if (pitch.isNaN() || pitch <= 0f) 1.0f else pitch.coerceIn(0.25f, 4.0f)
        runOnMainThread {
            runCatching {
                exoPlayer.playbackParameters = PlaybackParameters(safeSpeed, safePitch)
                if (isCrossfading) {
                    nextPlayer.playbackParameters = PlaybackParameters(safeSpeed, safePitch)
                }
                android.util.Log.d(
                    "PlayerManager",
                    "Successfully updated playback parameters: speed=$safeSpeed, pitch=$safePitch"
                )
            }.onFailure { e ->
                android.util.Log.e(
                    "PlayerManager",
                    "Failed to update playback parameters: speed=$safeSpeed, pitch=$safePitch",
                    e
                )
            }
        }
    }

    fun setPlaybackParameters(speed: Float, pitch: Float) {
        setSpeedAndPitch(speed, pitch)
    }

    private fun isAppInForeground(): Boolean {
        return try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager ?: return false
            val appProcesses = activityManager.runningAppProcesses ?: return false
            val packageName = context.packageName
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

    private fun startPlaybackService() {
        if (MusicPlaybackService.isRunning) {
            Log.d("PlayerManager", "MusicPlaybackService is already running (isForeground=${MusicPlaybackService.isForeground}). Skipping startService call.")
            return
        }

        val inForeground = isAppInForeground()
        Log.d("PlayerManager", "startPlaybackService called. isAppInForeground=$inForeground, SDK=${Build.VERSION.SDK_INT}")

        if (!inForeground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Log.w("PlayerManager", "App is in background on SDK ${Build.VERSION.SDK_INT} and MusicPlaybackService is not running. Skipping startForegroundService to prevent OS process kill (PROCESS ENDED).")
            return
        }

        try {
            val intent = Intent(context, MusicPlaybackService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    ContextCompat.startForegroundService(context, intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Throwable) {
                if (isForegroundStartNotAllowedException(e)) {
                    Log.w("PlayerManager", "ForegroundServiceStartNotAllowedException in startPlaybackService: ${e.message}")
                } else {
                    Log.w("PlayerManager", "Failed to start playback service: ${e.message}")
                }
            }
        } catch (e: Throwable) {
            Log.w("PlayerManager", "Failed to start playback service: ${e.message}")
        }
    }

    private fun SongUiModel.toMediaItem(artworkBytes: ByteArray? = null): MediaItem {
        val artUri = if (isAlbumArtworkEnabled) uri.toUri() else null
        val effectiveArtworkBytes = if (isAlbumArtworkEnabled) artworkBytes else null

        return MediaItem.Builder()
            .setUri(uri.toUri())
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .apply {
                        if (effectiveArtworkBytes != null) {
                            setArtworkData(
                                effectiveArtworkBytes,
                                MediaMetadata.PICTURE_TYPE_FRONT_COVER
                            )
                        } else if (artUri != null) {
                            setArtworkUri(artUri)
                        }
                    }
                    .build()
            )
            .build()
    }

    suspend fun setQueue(songs: List<SongUiModel>, startIndex: Int = 0) {
        queueJob?.cancel()
        cancelCrossfade()

        val (processedQueue, isSameQueue) = withContext(Dispatchers.Default) {
            val mapped = songs.map { song -> editedSongsCache[song.id] ?: song }
            val same = activeQueue.size == mapped.size &&
                    activeQueue.map { it.id } == mapped.map { it.id }
            Pair(mapped, same)
        }

        if (processedQueue.isEmpty() || startIndex !in processedQueue.indices) {
            return
        }

        activeQueue = processedQueue
        _queue.value = processedQueue
        val clickedSong = processedQueue[startIndex]

        val mediaItems = withContext(Dispatchers.Default) {
            processedQueue.map { song ->
                val artBytes = artworkCache[song.id]
                song.toMediaItem(artBytes)
            }
        }

        withContext(Dispatchers.Main) {
            setResumeOnFocusGain(false, "setQueue")
            if (!requestAudioFocus()) {
                Log.w("PlayerManager", "Audio focus request denied in setQueue.")
                return@withContext
            }
            if (isSameQueue && currentPlayer.mediaItemCount > 0) {
                try {
                    isSettingQueue = true
                    _currentSong.value = clickedSong
                    currentPlayer.seekTo(startIndex, 0L)
                    currentPlayer.play()
                } finally {
                    isSettingQueue = false
                }
            } else {
                try {
                    isSettingQueue = true
                    currentPlayer.setMediaItems(mediaItems, startIndex, 0L)
                    currentPlayer.prepare()
                    currentPlayer.play()
                    _currentSong.value = clickedSong
                } finally {
                    isSettingQueue = false
                }
            }
            startPlaybackService()
            loadArtworkForIndex(startIndex)
            saveCurrentPlaybackState()
        }
    }

    suspend fun playSongById(songId: String, songsList: List<SongUiModel>? = null) {
        val targetSongs = songsList ?: _allSongs.value
        val index = targetSongs.indexOfFirst { it.id == songId }

        if (index != -1) {
            val currentPlaying = currentSong.value
            if (currentPlaying?.id == songId) {
                withContext(Dispatchers.Main) {
                    togglePlayPause()
                }
                return
            }
            setQueue(targetSongs, startIndex = index)
        }
    }

    fun playSong(song: SongUiModel) {
        cancelCrossfade()
        startPlaybackService()
        val finalSong = editedSongsCache[song.id] ?: song
        _currentSong.value = finalSong
        activeQueue = listOf(finalSong)
        _queue.value = listOf(finalSong)

        val mediaItem = finalSong.toMediaItem()
        runOnMainThread {
            setResumeOnFocusGain(false, "playSong")
            if (!requestAudioFocus()) return@runOnMainThread
            currentPlayer.setMediaItem(mediaItem)
            currentPlayer.prepare()
            currentPlayer.play()
            saveCurrentPlaybackState()
        }
    }

    override fun playQueueItem(index: Int) {
        runOnMainThread {
            val songs = if (activeQueue.isNotEmpty()) activeQueue else _allSongs.value
            if (index in songs.indices) {
                playerScope.launch {
                    setQueue(songs, index)
                }
            }
        }
    }

    override fun removeFromQueue(index: Int) {
        runOnMainThread {
            val currentQueue =
                if (activeQueue.isNotEmpty()) activeQueue.toMutableList() else _allSongs.value.toMutableList()
            if (index in currentQueue.indices) {
                currentQueue.removeAt(index)
                activeQueue = currentQueue
                _queue.value = currentQueue
                try {
                    exoPlayer.removeMediaItem(index)
                } catch (_: Exception) {
                }
            }
        }
    }

    fun updateSongMetadata(
        songId: Long,
        newTitle: String,
        newArtist: String,
        newAlbum: String,
        newYear: String,
        newGenre: String
    ) {
        val targetIdStr = songId.toString()
        val updatedSong =
            (_allSongs.value.find { it.id == targetIdStr } ?: currentSong.value)?.copy(
                title = newTitle,
                artist = newArtist,
                album = newAlbum,
                year = newYear,
                genre = newGenre
            ) ?: SongUiModel(
                id = targetIdStr,
                title = newTitle,
                artist = newArtist,
                album = newAlbum,
                duration = "",
                uri = "",
                year = newYear,
                genre = newGenre
            )

        editedSongsCache[targetIdStr] = updatedSong

        var found = false
        _allSongs.value = _allSongs.value.map { song ->
            if (song.id.toLongOrNull() == songId || song.id == targetIdStr) {
                found = true
                updatedSong
            } else {
                song
            }
        }

        if (!found) {
            _allSongs.value += updatedSong
        }

        activeQueue = activeQueue.map { song ->
            if (song.id.toLongOrNull() == songId || song.id == targetIdStr) updatedSong else song
        }

        val current = _currentSong.value
        if (current?.id?.toLongOrNull() == songId || current?.id == targetIdStr) {
            _currentSong.value = updatedSong
        }

        runOnMainThread {
            val currentIndex = currentPlayer.currentMediaItemIndex
            if (currentIndex in activeQueue.indices) {
                val activeSong = activeQueue[currentIndex]
                if (activeSong.id.toLongOrNull() == songId || activeSong.id == targetIdStr) {
                    val isPlayingNow = currentPlayer.isPlaying
                    val currentPosition = currentPlayer.currentPosition

                    val updatedMediaItem = activeSong.toMediaItem()
                    currentPlayer.replaceMediaItem(currentIndex, updatedMediaItem)
                    currentPlayer.seekTo(currentIndex, currentPosition)
                    if (isPlayingNow) {
                        currentPlayer.play()
                    }
                }
            }
        }
    }

    override fun togglePlayPause() {
        runOnMainThread {
            val currentlyPlaying = isPlayerActive(currentPlayer) || (isCrossfading && isPlayerActive(nextPlayer))
            if (currentlyPlaying) {
                pause()
            } else {
                play()
            }
        }
    }

    override fun play() {
        playInternal(requestFocus = true, reason = "play")
    }

    fun checkResumeOnForeground() {
        runOnMainThread {
            val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
            val inCall = isCallActive()
            val externalPlaying = isExternalMediaPlaying()
            Log.d(
                "PlayerManager",
                "checkResumeOnForeground called: resumeOnFocusGain=$resumeOnFocusGain, isCallActive=$inCall, audioMode=$audioMode, isExternalMediaPlaying=$externalPlaying"
            )
            if (resumeOnFocusGain && !inCall && audioMode == AudioManager.MODE_NORMAL && !externalPlaying) {
                setResumeOnFocusGain(false, "App returned to foreground")
                playInternal(requestFocus = true, reason = "App returned to foreground")
            }
        }
    }

    fun playInternal(requestFocus: Boolean = true, reason: String = "playInternal") {
        runOnMainThread {
            val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
            if (isCallActive() || audioMode != AudioManager.MODE_NORMAL) {
                Log.w("PlayerManager", "playInternal blocked: Phone call active or audioMode is not MODE_NORMAL (isCallActive=${isCallActive()}, audioMode=$audioMode).")
                setResumeOnFocusGain(false, "Call active or non-normal audioMode during playInternal")
                return@runOnMainThread
            }

            setResumeOnFocusGain(false, reason)
            val currentlyPlaying = isPlayerActive(currentPlayer) || (isCrossfading && isPlayerActive(nextPlayer))
            Log.d("PlayerManager", "playInternal ($reason) starting. requestFocus=$requestFocus, currentlyPlaying=$currentlyPlaying, isServiceRunning=${MusicPlaybackService.isRunning}")
            if (!currentlyPlaying) {
                if (requestFocus) {
                    if (!requestAudioFocus()) {
                        Log.w("PlayerManager", "Audio focus request denied. Playback not started ($reason).")
                        return@runOnMainThread
                    }
                } else {
                    Log.d("PlayerManager", "playInternal ($reason): Skipping requestAudioFocus gate for fallback auto-resume.")
                }
                val state = currentPlayer.playbackState
                if (state == Player.STATE_ENDED) {
                    val index = currentPlayer.currentMediaItemIndex.coerceAtLeast(0)
                    currentPlayer.seekTo(index, 0L)
                    currentPlayer.prepare()
                    currentPlayer.play()
                } else if (currentPlayer.currentMediaItem == null && _currentSong.value != null) {
                    val song = _currentSong.value!!
                    val targetQueue =
                        if (activeQueue.isNotEmpty()) activeQueue else if (_allSongs.value.isNotEmpty()) _allSongs.value else listOf(
                            song
                        )
                    val index = targetQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                    activeQueue = targetQueue
                    _queue.value = targetQueue
                    val mediaItems =
                        targetQueue.map { artworkCache[it.id].let { art -> it.toMediaItem(art) } }
                    val pos = if (restoredPositionMs > 0L) restoredPositionMs else 0L
                    currentPlayer.setMediaItems(mediaItems, index, pos)
                    restoredPositionMs = 0L
                    currentPlayer.prepare()
                    currentPlayer.play()
                } else {
                    if (state == Player.STATE_IDLE) {
                        currentPlayer.prepare()
                    }
                    currentPlayer.play()
                    if (isCrossfading) {
                        nextPlayer.play()
                    }
                }
                startPlaybackService()
                updateIsPlayingState()
                saveCurrentPlaybackState()
                val sessionId = try { currentPlayer.audioSessionId } catch (_: Exception) { 0 }
                if (sessionId > 0) {
                    equalizerAudioFxManager.attachAudioSession(sessionId)
                    soundEffectAudioFxManager.attachAudioSession(sessionId)
                }
                Log.d("PlayerManager", "playInternal ($reason) completed. playWhenReady=${currentPlayer.playWhenReady}, isPlaying=${currentPlayer.isPlaying}, _isPlaying=${_isPlaying.value}, isServiceRunning=${MusicPlaybackService.isRunning}, isServiceForeground=${MusicPlaybackService.isForeground}")
            }
        }
    }

    override fun pause() {
        runOnMainThread {
            setResumeOnFocusGain(false, "pause")
            abandonAudioFocus()
            val currentlyPlaying = isPlayerActive(currentPlayer) || (isCrossfading && isPlayerActive(nextPlayer))
            if (currentlyPlaying) {
                currentPlayer.pause()
                if (isCrossfading) {
                    nextPlayer.pause()
                }
                updateIsPlayingState()
                saveCurrentPlaybackState()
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

    fun resumePlayback() {
        runOnMainThread {
            if (!isPlayerActive(currentPlayer)) {
                togglePlayPause()
            }
        }
    }

    fun shuffleAll() {
        playerScope.launch {
            var songs = _allSongs.value
            if (songs.isEmpty()) {
                val domainSongs = runCatching { getDeviceSongsUseCase().first() }.getOrDefault(emptyList())
                songs = domainSongs.map { song ->
                    SongUiModel(
                        id = song.id.toString(),
                        title = song.title,
                        artist = song.artist,
                        duration = song.duration.formatTime(),
                        uri = song.path,
                        year = song.year,
                        album = song.album,
                        genre = song.genre,
                        albumId = song.albumId,
                        albumArtUri = song.albumArtUri,
                        isFavorite = song.isFavorite,
                        durationInMs = song.duration,
                    )
                }
            }
            if (songs.isNotEmpty()) {
                val shuffled = songs.shuffled()
                setQueue(shuffled, startIndex = 0)
            }
        }
    }
}
