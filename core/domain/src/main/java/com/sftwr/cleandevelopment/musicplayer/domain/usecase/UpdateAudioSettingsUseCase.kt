package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * Use case to update general audio & playback settings, delegating equalizer operations
 * to [SaveEqualizerSettingsUseCase] as the single source of truth.
 */
class UpdateAudioSettingsUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val saveEqualizerSettingsUseCase: SaveEqualizerSettingsUseCase
) {
    suspend fun setPlaybackSpeed(speed: Float) {
        settingsRepository.updatePlaybackSpeed(speed)
    }

    suspend fun setPlaybackPitch(pitch: Float) {
        settingsRepository.updatePlaybackPitch(pitch)
    }

    suspend fun setCrossfadeDuration(seconds: Int) {
        settingsRepository.updateCrossfadeDuration(seconds)
    }

    suspend fun setSkipSilence(enabled: Boolean) {
        settingsRepository.updateSkipSilence(enabled)
    }

    suspend fun setEqualizerBandCount(bandCount: Int) {
        saveEqualizerSettingsUseCase.setBandCount(bandCount)
    }

    suspend fun setDefaultEqualizerPreset(preset: EqualizerPreset) {
        saveEqualizerSettingsUseCase.setPreset(preset)
    }

    suspend fun unlockPreset(presetId: Short) {
        saveEqualizerSettingsUseCase.unlockPreset(presetId)
    }

    suspend fun unlockBandCount(bandCount: Int) {
        saveEqualizerSettingsUseCase.unlockBandCount(bandCount)
    }

    suspend fun setDefaultEqualizerPreset(preset: String) {
        setDefaultEqualizerPreset(EqualizerPreset.fromName(preset))
    }

    suspend fun setCircularVisualizerType(typeKey: String) {
        settingsRepository.updateCircularVisualizerType(typeKey)
    }

    suspend fun setReplayGainMode(mode: ReplayGainMode) {
        settingsRepository.updateReplayGainMode(mode)
    }
}
