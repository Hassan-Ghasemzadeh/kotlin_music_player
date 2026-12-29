package com.sftwr.cleandevelopment.musicplayer.library.core.soundbalance

import com.sftwr.cleandevelopment.musicplayer.data.repository.SoundBalanceRepositoryImpl
import com.sftwr.cleandevelopment.musicplayer.domain.controller.SoundBalanceController
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundBalanceConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SoundBalanceControllerImpl @Inject constructor(
    private val repository: SoundBalanceRepositoryImpl,
    private val engine: SoundBalanceAudioEngine
) : SoundBalanceController {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var activeSessionId: Int = -1
    private var latestConfig: SoundBalanceConfig = SoundBalanceConfig()

    init {
        scope.launch {
            repository.getSoundBalanceConfig().collectLatest { config ->
                latestConfig = config
                if (activeSessionId > 0) {
                    engine.applyConfig(activeSessionId, config)
                }
            }
        }
    }

    override fun observeConfig(): Flow<SoundBalanceConfig> {
        return repository.getSoundBalanceConfig()
    }

    override suspend fun setEnabled(enabled: Boolean): AudioEffectResult<Unit> {
        val result = repository.setEnabled(enabled)
        if (result is AudioEffectResult.Success && activeSessionId > 0) {
            engine.applyConfig(activeSessionId, latestConfig.copy(enabled = enabled))
        }
        return result
    }

    override suspend fun setBalance(balance: Float): AudioEffectResult<Unit> {
        val clamped = balance.coerceIn(-1f, 1f)
        val result = repository.setBalance(clamped)
        if (result is AudioEffectResult.Success && activeSessionId > 0) {
            engine.applyConfig(activeSessionId, latestConfig.copy(balance = clamped))
        }
        return result
    }

    override suspend fun resetBalance(): AudioEffectResult<Unit> {
        return setBalance(0f)
    }

    override fun attachAudioSession(sessionId: Int): AudioEffectResult<Unit> {
        activeSessionId = sessionId
        return if (sessionId > 0) {
            engine.applyConfig(sessionId, latestConfig)
        } else {
            AudioEffectResult.Error.InvalidSession(sessionId)
        }
    }

    override fun release() {
        activeSessionId = -1
        engine.release()
    }
}
