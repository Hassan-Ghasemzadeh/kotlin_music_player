package com.sftwr.cleandevelopment.musicplayer.domain.repository

import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState
import kotlinx.coroutines.flow.Flow

/**
 * Focused interface for equalizer state observation and parameter tuning.
 */
interface EqualizerStateRepository {
    fun getEqualizerState(): Flow<EqualizerState>
    suspend fun saveEqualizerState(state: EqualizerState)
    suspend fun setEnabled(enabled: Boolean)
    suspend fun setPreset(preset: EqualizerPreset)
    suspend fun setBandCount(bandCount: Int)
    suspend fun setBandLevel(bandIndex: Short, levelMb: Short)
    suspend fun setBassBoostStrength(strength: Short)
    suspend fun setVirtualizerStrength(strength: Short)
}

/**
 * Focused interface for unlocking equalizer presets and band counts via rewarded ad rewards.
 */
interface EqualizerUnlockRepository {
    suspend fun unlockPreset(presetId: Short)
    suspend fun unlockBandCount(bandCount: Int)
    suspend fun lockPresets()
}

/**
 * Combined repository interface defining audio equalizer configurations.
 */
interface EqualizerRepository : EqualizerStateRepository, EqualizerUnlockRepository
