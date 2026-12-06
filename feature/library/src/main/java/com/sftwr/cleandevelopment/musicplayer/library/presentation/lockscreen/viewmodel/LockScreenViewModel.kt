package com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetLyricForSongUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerManager
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import androidx.core.net.toUri
import com.sftwr.cleandevelopment.musicplayer.library.core.util.extractAlbumArt
import com.sftwr.cleandevelopment.musicplayer.model.Lyric
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/**
 * ViewModel managing the state and interactions for the dedicated Lock Screen Player screen.
 * Handles state synchronization with [PlayerManager] and ensures no premature finish occurs right after onCreate.
 */
@OptIn(UnstableApi::class)
@HiltViewModel
class LockScreenViewModel @Inject constructor(
    private val playerManager: PlayerManager,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val getLyricForSongUseCase: GetLyricForSongUseCase,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    companion object {
        private const val TAG = "LockScreenViewModel"
    }

    private val _uiEvent = MutableSharedFlow<LockScreenUiEvent>()
    val uiEvent: SharedFlow<LockScreenUiEvent> = _uiEvent.asSharedFlow()

    val currentSong: StateFlow<SongUiModel?> = playerManager.currentSong
    val isPlaying: StateFlow<Boolean> = playerManager.isPlaying
    val isShuffleEnabled: StateFlow<Boolean> = playerManager.isShuffleEnabled
    val queue: StateFlow<List<SongUiModel>> = playerManager.queue

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    val exoPlayer = playerManager.exoPlayer

    val settings: StateFlow<AppSettings> = getSettingsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    val colorPalette: StateFlow<ColorPalette> = getSettingsUseCase()
        .map { it.colorPalette }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ColorPalette.NEON_DARK
        )

    val isLockScreenPlayerEnabled: StateFlow<Boolean> = getSettingsUseCase()
        .map { it.lockScreenPlayerEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val isTurnScreenOnEnabled: StateFlow<Boolean> = getSettingsUseCase()
        .map { it.lockScreenTurnScreenOnEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentLyric: StateFlow<Lyric?> = currentSong
        .flatMapLatest { song ->
            val songId = song?.id?.toLongOrNull() ?: -1L
            if (songId > 0) getLyricForSongUseCase(songId) else flowOf(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    val artworkModel: StateFlow<Bitmap?> = currentSong
        .map { song ->
            if (song == null) return@map null
            val songUriStr = song.uri
            if (songUriStr.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    runCatching { songUriStr.toUri().extractAlbumArt(context) }.getOrNull()
                        ?: song.albumArtUri?.let { artUri ->
                            runCatching { artUri.toUri().extractAlbumArt(context) }.getOrNull()
                        }
                }
            } else {
                null
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    init {
        Log.d(TAG, "LockScreenViewModel initialized.")
        startPositionUpdater()
        observeFinishConditions()
    }

    private fun startPositionUpdater() {
        viewModelScope.launch {
            isPlaying.collect { playing ->
                if (playing) {
                    while (isPlaying.value) {
                        _currentPosition.value = runCatching { exoPlayer.currentPosition }
                            .getOrDefault(0L).coerceAtLeast(0L)
                        delay(250L.milliseconds)
                    }
                } else {
                    _currentPosition.value = runCatching { exoPlayer.currentPosition }
                        .getOrDefault(0L).coerceAtLeast(0L)
                }
            }
        }
    }

    /**
     * Prevents premature finish right after onCreate.
     * Observes setting updates and playback termination after a brief stabilization grace period (1500 ms).
     */
    private fun observeFinishConditions() {
        viewModelScope.launch {
            // Grace period to allow state flows to connect and synchronize on launch
            delay(1500L)

            combine(
                isPlaying,
                currentSong,
                isLockScreenPlayerEnabled
            ) { playing, song, enabled ->
                Triple(playing, song, enabled)
            }.collect { (playing, song, enabled) ->
                if (!enabled) {
                    Log.d(
                        TAG,
                        "LockScreenPlayer setting disabled by user. Emitting FinishActivity."
                    )
                    _uiEvent.emit(LockScreenUiEvent.FinishActivity)
                } else if (song == null && !playing) {
                    Log.d(
                        TAG,
                        "Playback stopped/ended and song is null after grace period. Emitting FinishActivity."
                    )
                    _uiEvent.emit(LockScreenUiEvent.FinishActivity)
                }
            }
        }
    }

    fun togglePlayPause() {
        playerManager.togglePlayPause()
    }

    fun skipNext() {
        playerManager.playNext()
    }

    fun skipPrevious() {
        playerManager.playPrevious()
    }

    fun toggleShuffle() {
        playerManager.toggleShuffle()
    }

    fun playQueueItem(index: Int) {
        playerManager.playQueueItem(index)
    }

    fun removeFromQueue(index: Int) {
        playerManager.removeFromQueue(index)
    }

    fun toggleFavorite() {
        currentSong.value?.let { song ->
            song.id.toLongOrNull()?.let { songId ->
                playerManager.toggleFavorite(songId, !song.isFavorite)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        playerManager.seekTo(positionMs)
        _currentPosition.value = positionMs
    }

    fun unlockDevice() {
        viewModelScope.launch {
            Log.d(TAG, "User requested device unlock.")
            _uiEvent.emit(LockScreenUiEvent.DismissKeyguard)
        }
    }

    fun close() {
        viewModelScope.launch {
            Log.d(TAG, "User explicitly closed LockScreenActivity.")
            _uiEvent.emit(LockScreenUiEvent.FinishActivity)
        }
    }
}
