package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.controller.SoundBalanceController
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import javax.inject.Inject

/**
 * UseCase to enable or disable stereo channel sound balance.
 */
class SetSoundBalanceEnabledUseCase @Inject constructor(
    private val soundBalanceController: SoundBalanceController
) {
    suspend operator fun invoke(enabled: Boolean): AudioEffectResult<Unit> {
        return soundBalanceController.setEnabled(enabled)
    }
}
