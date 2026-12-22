package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.repository.AudioTrimmerRepository
import com.sftwr.cleandevelopment.musicplayer.model.TrackAudioInfo
import javax.inject.Inject

/**
 * Use case to query track audio info by song ID.
 */
class GetTrackAudioInfoUseCase @Inject constructor(
    private val audioTrimmerRepository: AudioTrimmerRepository
) {
    suspend operator fun invoke(songId: Long): TrackAudioInfo? {
        return audioTrimmerRepository.getTrackAudioInfo(songId)
    }
}
