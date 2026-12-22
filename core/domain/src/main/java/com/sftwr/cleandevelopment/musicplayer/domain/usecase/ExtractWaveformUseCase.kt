package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.repository.WaveformExtractor
import com.sftwr.cleandevelopment.musicplayer.model.AudioWaveformData
import javax.inject.Inject

/**
 * Use case to extract downsampled audio waveform amplitude data for visual rendering.
 */
class ExtractWaveformUseCase @Inject constructor(
    private val waveformExtractor: WaveformExtractor
) {
    suspend operator fun invoke(uri: String, sampleCount: Int = 200): AudioWaveformData {
        return waveformExtractor.extractWaveform(uri, sampleCount)
    }
}
