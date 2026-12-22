package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Domain interface defining basic audio playback control contract
 * following Clean Architecture and Dependency Inversion principles.
 */
interface PlayerController {
    val currentSong: StateFlow<SongUiModel?>
    val isPlaying: StateFlow<Boolean>
    val queue: StateFlow<List<SongUiModel>> get() = MutableStateFlow(emptyList())
    val hasNext: Boolean get() = false
    val hasPrevious: Boolean get() = false
    fun getCurrentPosition(): Long = 0L
    fun togglePlayPause()
    fun play() {}
    fun pause() {}
    fun playNext()
    fun playPrevious()
    fun playPrevious(forceToPreviousTrack: Boolean = false) {
        if (!forceToPreviousTrack) playPrevious()
    }
    fun playQueueItem(index: Int) {}
    fun removeFromQueue(index: Int) {}
    fun seekTo(positionMs: Long) {}
    fun setSkipSilenceEnabled(enabled: Boolean) {}
    fun setRepeatMode(repeatMode: Int) {}
}
