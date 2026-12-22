package com.sftwr.cleandevelopment.musicplayer.domain.repository

import com.sftwr.cleandevelopment.musicplayer.model.AudioWaveformData

/**
 * Domain contract for background waveform amplitude extraction from audio files.
 */
interface WaveformExtractor {
    suspend fun extractWaveform(uri: String, sampleCount: Int = 200): AudioWaveformData
}
