package com.sftwr.cleandevelopment.musicplayer.library.presentation.player.viewmodel

import android.content.Context
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.media3.common.PlaybackParameters
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.UpdateAudioSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SaveVisualizerConfigUseCase
import androidx.media3.common.util.UnstableApi
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AddSongToPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetDeviceSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.model.VisualizerStyle
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerManager
import com.sftwr.cleandevelopment.musicplayer.library.core.util.ShareUtils
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetLyricForSongUseCase
import com.sftwr.cleandevelopment.musicplayer.model.Lyric
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

import com.sftwr.cleandevelopment.musicplayer.library.core.manager.MediaControllerManager

/**
 * PlayerViewModel manages the audio playback states, transport controls (play, pause, skip, seek),
 * repeat/shuffle configurations, favorites, sharing, custom playlist adding, and periodic progress tracking.
 */
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val playerManager: PlayerManager,
    private val mediaControllerManager: MediaControllerManager,
    private val getDeviceSongsUseCase: GetDeviceSongsUseCase,
    getPlaylistsUseCase: GetPlaylistsUseCase,
    private val addSongToPlaylistUseCase: AddSongToPlaylistUseCase,
    getSettingsUseCase: GetSettingsUseCase,
    private val updateAudioSettingsUseCase: UpdateAudioSettingsUseCase,
    private val saveVisualizerConfigUseCase: SaveVisualizerConfigUseCase,
    private val getLyricForSongUseCase: GetLyricForSongUseCase,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    // Expose underlying ExoPlayer instance for audio session management
    val exoPlayer = playerManager.exoPlayer

    val queue: StateFlow<List<SongUiModel>> = playerManager.queue

    val volume: StateFlow<Float> = playerManager.volume

    val playbackPitch: StateFlow<Float> = getSettingsUseCase()
        .map { it.playbackPitch }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 1.0f
        )

    val playbackSpeed: StateFlow<Float> = getSettingsUseCase()
        .map { it.playbackSpeed }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 1.0f
        )

    fun setVolume(vol: Float) {
        playerManager.setVolume(vol)
    }

    fun setPlaybackPitch(pitch: Float) {
        val safePitch = if (pitch.isNaN() || pitch <= 0f) 1.0f else pitch.coerceIn(0.25f, 4.0f)
        viewModelScope.launch {
            updateAudioSettingsUseCase.setPlaybackPitch(safePitch)
            val speed = playbackSpeed.value
            playerManager.setSpeedAndPitch(speed, safePitch)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = if (speed.isNaN() || speed <= 0f) 1.0f else speed.coerceIn(0.25f, 4.0f)
        viewModelScope.launch {
            updateAudioSettingsUseCase.setPlaybackSpeed(safeSpeed)
            val pitch = playbackPitch.value
            playerManager.setSpeedAndPitch(safeSpeed, pitch)
        }
    }

    fun setCircularVisualizerType(typeKey: String) {
        viewModelScope.launch {
            updateAudioSettingsUseCase.setCircularVisualizerType(typeKey)
        }
    }



    fun playQueueItem(index: Int) {
        val controller = mediaControllerManager.mediaController
        if (controller != null && index in 0 until controller.mediaItemCount) {
            controller.seekTo(index, 0L)
            controller.play()
        }
        playerManager.playQueueItem(index)
    }

    fun removeFromQueue(index: Int) {
        playerManager.removeFromQueue(index)
    }

    val swipeArtworkToSkip: StateFlow<Boolean> = getSettingsUseCase()
        .map { it.swipeArtworkToSkipEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val shakeToSkip: StateFlow<Boolean> = getSettingsUseCase()
        .map { it.shakeToSkipEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    private class ShakeDetector(
        context: Context,
        private val onShake: () -> Unit
    ) : android.hardware.SensorEventListener {
        private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? android.hardware.SensorManager
        private val accelerometer = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
        private var lastShakeTime = 0L

        fun start() {
            accelerometer?.let {
                sensorManager?.registerListener(this, it, android.hardware.SensorManager.SENSOR_DELAY_NORMAL)
            }
        }

        fun stop() {
            sensorManager?.unregisterListener(this)
        }

        override fun onSensorChanged(event: android.hardware.SensorEvent?) {
            if (event?.sensor?.type == android.hardware.Sensor.TYPE_ACCELEROMETER) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                val gX = x / android.hardware.SensorManager.GRAVITY_EARTH
                val gY = y / android.hardware.SensorManager.GRAVITY_EARTH
                val gZ = z / android.hardware.SensorManager.GRAVITY_EARTH

                val gForce = kotlin.math.sqrt((gX * gX + gY * gY + gZ * gZ).toDouble()).toFloat()

                if (gForce > 2.7f) {
                    val currentTime = System.currentTimeMillis()
                    if (currentTime - lastShakeTime > 1500) {
                        lastShakeTime = currentTime
                        onShake()
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) {}
    }

    private val shakeDetector = ShakeDetector(context) {
        if (shakeToSkip.value && isPlaying.value) {
            skipNext()
        }
    }

    // Safely retrieve the active audio session ID for visualizers
    val audioSessionId: StateFlow<Int> = playerManager.audioSessionId

    // States are directly driven by PlayerManager or connected StateFlows
    val isPlaying: StateFlow<Boolean> = playerManager.isPlaying
    val currentSong: StateFlow<SongUiModel?> = playerManager.currentSong

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentLyric: StateFlow<Lyric?> = playerManager.currentSong
        .flatMapLatest { song ->
            val songId = song?.id?.toLongOrNull() ?: -1L
            if (songId > 0) {
                getLyricForSongUseCase(songId)
            } else {
                flowOf(null)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val visualizerStyle: StateFlow<VisualizerStyle> = getSettingsUseCase()
        .map { settings ->
            VisualizerStyle.fromId(settings.selectedVisualizer.ifEmpty { settings.circularVisualizerType })
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = VisualizerStyle.fromId(getSettingsUseCase.getInitialSettings().selectedVisualizer)
        )

    // Only custom playlists are shown in the Add to Playlist dialog
    val playlists: StateFlow<List<Playlist>> = getPlaylistsUseCase()
        .map { list -> list.filter { it is Playlist.Custom } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isAddToPlaylistDialogVisible = MutableStateFlow(false)
    val isAddToPlaylistDialogVisible: StateFlow<Boolean> = _isAddToPlaylistDialogVisible.asStateFlow()

    private val _toastChannel = Channel<String>()
    val toastEvent = _toastChannel.receiveAsFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    // List of device songs loaded from storage repository
    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    // Shuffle and repeat state flow streams
    val isShuffleEnabled: StateFlow<Boolean> = playerManager.isShuffleEnabled

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    init {
        mediaControllerManager.connect()
        loadDeviceSongs()
        startPositionUpdater()
        observeCurrentSong()
        observeShakeToSkip()
    }

    private fun observeShakeToSkip() {
        viewModelScope.launch {
            shakeToSkip.collect { enabled ->
                if (enabled) {
                    shakeDetector.start()
                } else {
                    shakeDetector.stop()
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        shakeDetector.stop()
        mediaControllerManager.release()
    }

    private fun observeCurrentSong() {
        viewModelScope.launch {
            currentSong.collect { song ->
                if (song != null) {
                    _currentPosition.value = runCatching { exoPlayer.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
                } else {
                    _currentPosition.value = 0L
                }
            }
        }
    }

    /**
     * Periodically updates the playback position of the currently playing track.
     */
    private fun startPositionUpdater() {
        viewModelScope.launch {
            isPlaying.collect { playing ->
                if (playing) {
                    while (isPlaying.value) {
                        _currentPosition.value = runCatching { exoPlayer.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
                        delay(200L.milliseconds)
                    }
                } else {
                    _currentPosition.value = runCatching { exoPlayer.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
                }
            }
        }
    }

    /**
     * Loads local audio tracks from device storage using the use case.
     */
    private fun loadDeviceSongs() {
        viewModelScope.launch {
            getDeviceSongsUseCase().collect { deviceSongs ->
                _songs.value = deviceSongs
            }
        }
    }

    fun toggleFavorite() {
        currentSong.value?.let { song ->
            song.id.toLongOrNull()?.let { songId ->
                val newFavoriteState = !song.isFavorite
                playerManager.toggleFavorite(songId, newFavoriteState)
                viewModelScope.launch {
                    val msg = if (newFavoriteState) context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_added_to_favorites) else context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_removed_from_favorites)
                    _toastChannel.send(msg)
                }
            }
        }
    }

    fun openAddToPlaylistDialog() {
        _isAddToPlaylistDialogVisible.value = true
    }

    fun closeAddToPlaylistDialog() {
        _isAddToPlaylistDialogVisible.value = false
    }

    fun addSongToPlaylist(playlist: Playlist) {
        currentSong.value?.let { song ->
            song.id.toLongOrNull()?.let { songId ->
                viewModelScope.launch {
                    val result = addSongToPlaylistUseCase(playlist.id, songId)
                    if (result.isSuccess) {
                        _toastChannel.send("به لیست ${playlist.name} اضافه شد")
                    } else {
                        _toastChannel.send("خطا در افزودن به لیست پخش")
                    }
                    closeAddToPlaylistDialog()
                }
            }
        }
    }

    fun shareSong(context: Context) {
        currentSong.value?.let { song ->
            ShareUtils.shareSong(context, song)
        }
    }

    /**
     * Toggles playback between play and pause states via MediaController when connected,
     * falling back to playerManager if not connected.
     */
    fun togglePlayPause() {
        val controller = mediaControllerManager.mediaController
        if (controller != null) {
            if (controller.isPlaying || controller.playWhenReady) {
                controller.pause()
            } else {
                controller.play()
            }
        } else {
            playerManager.togglePlayPause()
        }
    }

    /**
     * Skips playback to the next track in the active queue via MediaController when connected,
     * falling back to playerManager if not connected.
     */
    fun skipNext() {
        val controller = mediaControllerManager.mediaController
        if (controller != null) {
            controller.seekToNextMediaItem()
        } else {
            playerManager.playNext()
        }
    }

    /**
     * Skips playback to the previous track in the active queue via MediaController when connected,
     * falling back to playerManager if not connected.
     */
    fun skipPrevious() {
        val controller = mediaControllerManager.mediaController
        if (controller != null) {
            controller.seekToPreviousMediaItem()
        } else {
            playerManager.playPrevious()
        }
    }

    /**
     * Toggles shuffle mode state across MediaController and player manager.
     */
    fun toggleShuffle() {
        val controller = mediaControllerManager.mediaController
        if (controller != null) {
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        }
        playerManager.toggleShuffle()
    }

    /**
     * Cycles through available playback repeat modes (OFF, ALL, ONE).
     */
    fun toggleRepeat() {
        val nextMode = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _repeatMode.value = nextMode
        val targetMedia3RepeatMode = when (nextMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        val controller = mediaControllerManager.mediaController
        if (controller != null) {
            controller.repeatMode = targetMedia3RepeatMode
        }
        runOnMainThread {
            exoPlayer.repeatMode = targetMedia3RepeatMode
        }
    }

    private inline fun runOnMainThread(crossinline action: () -> Unit) {
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            action()
        } else {
            android.os.Handler(android.os.Looper.getMainLooper()).post { action() }
        }
    }

    /**
     * Seeks playback position to the specified target time in milliseconds via MediaController when connected.
     */
    fun seekTo(position: Long) {
        val controller = mediaControllerManager.mediaController
        if (controller != null) {
            controller.seekTo(position)
        } else {
            playerManager.seekTo(position)
        }
        _currentPosition.value = position
    }
}

/**
 * Playback repeat modes for the media player.
 */
enum class RepeatMode { OFF, ALL, ONE }
