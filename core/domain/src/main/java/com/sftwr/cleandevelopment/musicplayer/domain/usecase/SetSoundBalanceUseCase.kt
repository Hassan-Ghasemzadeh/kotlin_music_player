package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.controller.SoundBalanceController
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import javax.inject.Inject

/**
 * UseCase to set the stereo sound balance ratio (-1.0f = full Left, 0.0f = Center, +1.0f = full Right).
 */
class SetSoundBalanceUseCase @Inject constructor(
    private val soundBalanceController: SoundBalanceController
) {
    suspend operator fun invoke(balance: Float): AudioEffectResult<Unit> {
        val clampedBalance = balance.coerceIn(-1f, 1f)
        return soundBalanceController.setBalance(clampedBalance)
    }

    suspend fun reset(): AudioEffectResult<Unit> {
        return soundBalanceController.resetBalance()
    }
}
