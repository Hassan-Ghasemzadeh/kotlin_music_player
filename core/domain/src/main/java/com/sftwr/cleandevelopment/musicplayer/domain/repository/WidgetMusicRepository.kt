package com.sftwr.cleandevelopment.musicplayer.domain.repository

import com.sftwr.cleandevelopment.musicplayer.domain.model.WidgetPlaybackState
import kotlinx.coroutines.flow.Flow

/**
 * Focused interface for widget playback state observation and queries.
 */
interface WidgetPlaybackStateRepository {
    fun getWidgetPlaybackState(): Flow<WidgetPlaybackState>
    suspend fun getWidgetPlaybackStateDirect(): WidgetPlaybackState
}

/**
 * Focused interface for widget player control actions and sync operations.
 */
interface WidgetPlaybackControlRepository {
    suspend fun togglePlayPause()
    suspend fun skipToNext()
    suspend fun skipToPrevious()
    suspend fun toggleShuffle()
    suspend fun toggleLike()
    suspend fun seekTo(positionMs: Long)
    suspend fun updatePlaybackPosition(positionMs: Long)
    suspend fun updateWidgetState(state: WidgetPlaybackState)
    suspend fun syncPlaybackState(
        songId: Long?,
        title: String?,
        artist: String?,
        album: String?,
        albumArtUri: String?,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        isShuffle: Boolean,
        isFavorite: Boolean,
        hasNext: Boolean = true,
        hasPrevious: Boolean = true,
    )
    suspend fun refreshLyricsForSong(songId: Long)
}

/**
 * Combined domain repository interface for AppWidget playback state and interactions.
 */
interface WidgetMusicRepository : WidgetPlaybackStateRepository, WidgetPlaybackControlRepository
