package com.sftwr.cleandevelopment.musicplayer.domain.controller

import com.sftwr.cleandevelopment.musicplayer.domain.model.AmplifierConfig
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import kotlinx.coroutines.flow.Flow

/**
 * Focused interface for observing, enabling, and adjusting the LoudnessEnhancer amplifier parameters.
 */
interface AmplifierController {
    /**
     * Observes real-time changes to the amplifier configuration.
     */
    fun observeConfig(): Flow<AmplifierConfig>

    /**
     * Toggles the active status of the amplifier.
     */
    suspend fun setEnabled(enabled: Boolean): AudioEffectResult<Unit>

    /**
     * Sets the target gain percentage (0% to 100%).
     */
    suspend fun setGainPercent(gainPercent: Float): AudioEffectResult<Unit>

    /**
     * Binds the amplifier effect instance to the specified [audioSessionId].
     */
    fun attachAudioSession(sessionId: Int): AudioEffectResult<Unit>

    /**
     * Safely releases underlying hardware resources.
     */
    fun release()
}
