package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.repository.AudioTrimmerRepository
import com.sftwr.cleandevelopment.musicplayer.model.TrackAudioInfo
import com.sftwr.cleandevelopment.musicplayer.model.TrimRange
import com.sftwr.cleandevelopment.musicplayer.model.TrimResult
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Use case to execute non-blocking audio track trimming.
 */
class TrimAudioUseCase @Inject constructor(
    private val audioTrimmerRepository: AudioTrimmerRepository
) {
    operator fun invoke(
        info: TrackAudioInfo,
        trimRange: TrimRange,
        outputFileName: String,
        setAsRingtone: Boolean = false
    ): Flow<TrimResult> {
        return audioTrimmerRepository.trimAudio(info, trimRange, outputFileName, setAsRingtone)
    }
}
