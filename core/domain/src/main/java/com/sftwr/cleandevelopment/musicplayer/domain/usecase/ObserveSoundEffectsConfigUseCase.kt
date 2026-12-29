package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.controller.AmplifierController
import com.sftwr.cleandevelopment.musicplayer.domain.controller.SoundBalanceController
import com.sftwr.cleandevelopment.musicplayer.domain.model.AmplifierConfig
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundBalanceConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * Data class representing combined sound effects configuration (Amplifier & Sound Balance).
 */
data class SoundEffectsConfig(
    val amplifierConfig: AmplifierConfig = AmplifierConfig(),
    val soundBalanceConfig: SoundBalanceConfig = SoundBalanceConfig()
)

/**
 * UseCase to observe combined real-time updates for Amplifier and Sound Balance.
 */
class ObserveSoundEffectsConfigUseCase @Inject constructor(
    private val amplifierController: AmplifierController,
    private val soundBalanceController: SoundBalanceController
) {
    operator fun invoke(): Flow<SoundEffectsConfig> {
        return combine(
            amplifierController.observeConfig(),
            soundBalanceController.observeConfig()
        ) { amp, balance ->
            SoundEffectsConfig(amp, balance)
        }
    }
}
