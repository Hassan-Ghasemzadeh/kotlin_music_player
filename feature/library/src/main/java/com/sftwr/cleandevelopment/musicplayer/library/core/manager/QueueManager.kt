package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface managing active playback queue items and track selection.
 */
interface QueueManager {
    val queue: StateFlow<List<SongUiModel>>
    val allSongs: StateFlow<List<SongUiModel>>
    suspend fun setQueue(songs: List<SongUiModel>, startIndex: Int = 0)
    fun playQueueItem(index: Int)
    fun removeFromQueue(index: Int)
    fun shuffleAll()
}
