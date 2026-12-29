package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Domain interface defining basic audio playback control contract
 * following Clean Architecture and Dependency Inversion principles.
 */
interface PlayerController : PlayerStateProvider, QueueManager {
    override val currentSong: StateFlow<SongUiModel?>
    override val isPlaying: StateFlow<Boolean>
    override val queue: StateFlow<List<SongUiModel>> get() = MutableStateFlow(emptyList())
    override val allSongs: StateFlow<List<SongUiModel>> get() = MutableStateFlow(emptyList())
    override val isShuffleEnabled: StateFlow<Boolean> get() = MutableStateFlow(false)
    override val audioSessionId: StateFlow<Int> get() = MutableStateFlow(0)
    override val volume: StateFlow<Float> get() = MutableStateFlow(1.0f)
    override val canSkipPrevious: StateFlow<Boolean> get() = MutableStateFlow(false)
    override val canSkipNext: StateFlow<Boolean> get() = MutableStateFlow(false)
    val isSelectionModeActive: StateFlow<Boolean> get() = MutableStateFlow(false)
    val hasNext: Boolean get() = canSkipNext.value
    val hasPrevious: Boolean get() = canSkipPrevious.value
    override fun getCurrentPosition(): Long = 0L

    fun togglePlayPause()
    fun play() {}
    fun pause() {}
    fun resumePlayback() {}
    fun playNext()
    fun playPrevious()
    fun playPrevious(forceToPreviousTrack: Boolean = false) {
        if (!forceToPreviousTrack) playPrevious()
    }
    override fun playQueueItem(index: Int) {}
    override fun removeFromQueue(index: Int) {}
    override fun shuffleAll() {}
    override suspend fun setQueue(songs: List<SongUiModel>, startIndex: Int) {}
    fun setSongs(songs: List<SongUiModel>) {}
    suspend fun playSongById(songId: String, songsList: List<SongUiModel>? = null) {}
    suspend fun deleteSong(songId: Long): DeleteResult = DeleteResult.Error
    suspend fun deleteSongs(songIds: List<Long>): DeleteResult = DeleteResult.Error
    fun toggleFavorite(songId: Long, isFavorite: Boolean) {}
    fun toggleShuffle() {}
    fun seekTo(positionMs: Long) {}
    fun setVolume(vol: Float) {}
    fun setStereoVolumeBalance(left: Float, right: Float) {}
    fun setSpeedAndPitch(speed: Float, pitch: Float) {}
    fun setSkipSilenceEnabled(enabled: Boolean) {}
    fun setRepeatMode(repeatMode: Int) {}
    fun setSelectionModeActive(active: Boolean) {}
}
