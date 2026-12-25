package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface providing read-only playback state and current track information.
 */
interface PlayerStateProvider {
    val currentSong: StateFlow<SongUiModel?>
    val isPlaying: StateFlow<Boolean>
    val isShuffleEnabled: StateFlow<Boolean>
    val audioSessionId: StateFlow<Int>
    val volume: StateFlow<Float>
    val canSkipPrevious: StateFlow<Boolean>
    val canSkipNext: StateFlow<Boolean>
    fun getCurrentPosition(): Long
}
