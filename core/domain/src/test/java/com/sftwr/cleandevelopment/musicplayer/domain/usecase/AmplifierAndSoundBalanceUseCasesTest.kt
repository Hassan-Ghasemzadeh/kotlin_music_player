package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.controller.AmplifierController
import com.sftwr.cleandevelopment.musicplayer.domain.controller.SoundBalanceController
import com.sftwr.cleandevelopment.musicplayer.domain.model.AmplifierConfig
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundBalanceConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AmplifierAndSoundBalanceUseCasesTest {

    private lateinit var fakeAmplifierController: FakeAmplifierController
    private lateinit var fakeSoundBalanceController: FakeSoundBalanceController

    private lateinit var setAmplifierEnabledUseCase: SetAmplifierEnabledUseCase
    private lateinit var setAmplifierGainUseCase: SetAmplifierGainUseCase
    private lateinit var setSoundBalanceEnabledUseCase: SetSoundBalanceEnabledUseCase
    private lateinit var setSoundBalanceUseCase: SetSoundBalanceUseCase
    private lateinit var observeSoundEffectsConfigUseCase: ObserveSoundEffectsConfigUseCase

    @Before
    fun setUp() {
        fakeAmplifierController = FakeAmplifierController()
        fakeSoundBalanceController = FakeSoundBalanceController()

        setAmplifierEnabledUseCase = SetAmplifierEnabledUseCase(fakeAmplifierController)
        setAmplifierGainUseCase = SetAmplifierGainUseCase(fakeAmplifierController)
        setSoundBalanceEnabledUseCase = SetSoundBalanceEnabledUseCase(fakeSoundBalanceController)
        setSoundBalanceUseCase = SetSoundBalanceUseCase(fakeSoundBalanceController)
        observeSoundEffectsConfigUseCase = ObserveSoundEffectsConfigUseCase(fakeAmplifierController, fakeSoundBalanceController)
    }

    @Test
    fun setAmplifierEnabled_delegatesToController() = runTest {
        val result = setAmplifierEnabledUseCase(true)
        assertTrue(result is AudioEffectResult.Success)
        assertTrue(fakeAmplifierController.configFlow.value.enabled)
    }

    @Test
    fun setAmplifierGain_clampsAndDelegatesToController() = runTest {
        val result = setAmplifierGainUseCase(120f)
        assertTrue(result is AudioEffectResult.Success)
        assertEquals(100f, fakeAmplifierController.configFlow.value.gainPercent, 0.001f)
    }

    @Test
    fun setSoundBalanceEnabled_delegatesToController() = runTest {
        val result = setSoundBalanceEnabledUseCase(true)
        assertTrue(result is AudioEffectResult.Success)
        assertTrue(fakeSoundBalanceController.configFlow.value.enabled)
    }

    @Test
    fun setSoundBalance_clampsAndDelegatesToController() = runTest {
        val result = setSoundBalanceUseCase(-1.5f)
        assertTrue(result is AudioEffectResult.Success)
        assertEquals(-1.0f, fakeSoundBalanceController.configFlow.value.balance, 0.001f)

        setSoundBalanceUseCase.reset()
        assertEquals(0.0f, fakeSoundBalanceController.configFlow.value.balance, 0.001f)
    }

    @Test
    fun observeSoundEffectsConfig_combinesAmplifierAndSoundBalance() = runTest {
        setAmplifierEnabledUseCase(true)
        setAmplifierGainUseCase(30f)
        setSoundBalanceEnabledUseCase(true)
        setSoundBalanceUseCase(0.5f)

        val combinedConfig = observeSoundEffectsConfigUseCase().first()
        assertTrue(combinedConfig.amplifierConfig.enabled)
        assertEquals(30f, combinedConfig.amplifierConfig.gainPercent, 0.001f)
        assertTrue(combinedConfig.soundBalanceConfig.enabled)
        assertEquals(0.5f, combinedConfig.soundBalanceConfig.balance, 0.001f)
    }

    private class FakeAmplifierController : AmplifierController {
        val configFlow = MutableStateFlow(AmplifierConfig())
        override fun observeConfig(): Flow<AmplifierConfig> = configFlow

        override suspend fun setEnabled(enabled: Boolean): AudioEffectResult<Unit> {
            configFlow.value = configFlow.value.copy(enabled = enabled)
            return AudioEffectResult.Success(Unit)
        }

        override suspend fun setGainPercent(gainPercent: Float): AudioEffectResult<Unit> {
            configFlow.value = configFlow.value.copy(gainPercent = gainPercent.coerceIn(0f, 100f))
            return AudioEffectResult.Success(Unit)
        }

        override fun attachAudioSession(sessionId: Int): AudioEffectResult<Unit> {
            return AudioEffectResult.Success(Unit)
        }

        override fun release() {}
    }

    private class FakeSoundBalanceController : SoundBalanceController {
        val configFlow = MutableStateFlow(SoundBalanceConfig())
        override fun observeConfig(): Flow<SoundBalanceConfig> = configFlow

        override suspend fun setEnabled(enabled: Boolean): AudioEffectResult<Unit> {
            configFlow.value = configFlow.value.copy(enabled = enabled)
            return AudioEffectResult.Success(Unit)
        }

        override suspend fun setBalance(balance: Float): AudioEffectResult<Unit> {
            configFlow.value = configFlow.value.copy(balance = balance.coerceIn(-1f, 1f))
            return AudioEffectResult.Success(Unit)
        }

        override suspend fun resetBalance(): AudioEffectResult<Unit> {
            return setBalance(0f)
        }

        override fun attachAudioSession(sessionId: Int): AudioEffectResult<Unit> {
            return AudioEffectResult.Success(Unit)
        }

        override fun release() {}
    }
}
