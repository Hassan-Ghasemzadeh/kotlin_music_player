package com.sftwr.cleandevelopment.musicplayer.library.core.amplifier

import com.sftwr.cleandevelopment.musicplayer.data.repository.AmplifierRepositoryImpl
import com.sftwr.cleandevelopment.musicplayer.domain.controller.AmplifierController
import com.sftwr.cleandevelopment.musicplayer.domain.model.AmplifierConfig
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AmplifierControllerImpl @Inject constructor(
    private val repository: AmplifierRepositoryImpl,
    private val engine: LoudnessEnhancerEngine
) : AmplifierController {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var activeSessionId: Int = -1
    private var latestConfig: AmplifierConfig = AmplifierConfig()

    init {
        scope.launch {
            repository.getAmplifierConfig().collectLatest { config ->
                latestConfig = config
                if (activeSessionId > 0) {
                    engine.applyConfig(activeSessionId, config)
                }
            }
        }
    }

    override fun observeConfig(): Flow<AmplifierConfig> {
        return repository.getAmplifierConfig()
    }

    override suspend fun setEnabled(enabled: Boolean): AudioEffectResult<Unit> {
        val result = repository.setEnabled(enabled)
        if (result is AudioEffectResult.Success && activeSessionId > 0) {
            engine.applyConfig(activeSessionId, latestConfig.copy(enabled = enabled))
        }
        return result
    }

    override suspend fun setGainPercent(gainPercent: Float): AudioEffectResult<Unit> {
        val clamped = gainPercent.coerceIn(0f, 100f)
        val result = repository.setGainPercent(clamped)
        if (result is AudioEffectResult.Success && activeSessionId > 0) {
            engine.applyConfig(activeSessionId, latestConfig.copy(gainPercent = clamped))
        }
        return result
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
