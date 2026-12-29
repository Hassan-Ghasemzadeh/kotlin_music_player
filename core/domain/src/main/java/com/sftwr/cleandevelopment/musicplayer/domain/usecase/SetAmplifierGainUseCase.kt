package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.controller.AmplifierController
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import javax.inject.Inject

/**
 * UseCase to adjust the gain percentage (0.0% to 100.0%) of the amplifier with automatic domain validation.
 */
class SetAmplifierGainUseCase @Inject constructor(
    private val amplifierController: AmplifierController
) {
    suspend operator fun invoke(gainPercent: Float): AudioEffectResult<Unit> {
        val clampedGain = gainPercent.coerceIn(0f, 100f)
        return amplifierController.setGainPercent(clampedGain)
    }
}
