package com.sftwr.cleandevelopment.musicplayer.domain.repository

import com.sftwr.cleandevelopment.musicplayer.model.TrackAudioInfo
import com.sftwr.cleandevelopment.musicplayer.model.TrimRange
import com.sftwr.cleandevelopment.musicplayer.model.TrimResult
import kotlinx.coroutines.flow.Flow

/**
 * Domain repository contract for querying audio metadata and executing audio trimming operations.
 */
interface AudioTrimmerRepository {
    suspend fun getTrackAudioInfo(songId: Long): TrackAudioInfo?

    fun trimAudio(
        info: TrackAudioInfo,
        trimRange: TrimRange,
        outputFileName: String,
        setAsRingtone: Boolean = false
    ): Flow<TrimResult>
}
