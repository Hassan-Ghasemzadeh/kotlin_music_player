package com.sftwr.cleandevelopment.musicplayer.domain.controller

import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundBalanceConfig
import kotlinx.coroutines.flow.Flow

/**
 * Focused interface for observing, enabling, and adjusting stereo channel sound balance parameters.
 */
interface SoundBalanceController {
    /**
     * Observes real-time changes to the sound balance configuration.
     */
    fun observeConfig(): Flow<SoundBalanceConfig>

    /**
     * Toggles the active status of sound balance.
     */
    suspend fun setEnabled(enabled: Boolean): AudioEffectResult<Unit>

    /**
     * Sets the stereo balance (-1.0f = full Left, 0.0f = Center, +1.0f = full Right).
     */
    suspend fun setBalance(balance: Float): AudioEffectResult<Unit>

    /**
     * Resets the balance ratio back to center (0.0f).
     */
    suspend fun resetBalance(): AudioEffectResult<Unit>

    /**
     * Binds the sound balance parameters to the active playback backend.
     */
    fun attachAudioSession(sessionId: Int): AudioEffectResult<Unit>

    /**
     * Safely releases resources or resets channel balance.
     */
    fun release()
}
