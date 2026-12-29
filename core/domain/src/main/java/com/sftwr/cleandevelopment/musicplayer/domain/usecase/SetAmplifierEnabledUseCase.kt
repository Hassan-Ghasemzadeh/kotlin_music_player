package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.controller.AmplifierController
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import javax.inject.Inject

/**
 * UseCase to enable or disable the amplifier (LoudnessEnhancer) effect.
 */
class SetAmplifierEnabledUseCase @Inject constructor(
    private val amplifierController: AmplifierController
) {
    suspend operator fun invoke(enabled: Boolean): AudioEffectResult<Unit> {
        return amplifierController.setEnabled(enabled)
    }
}
