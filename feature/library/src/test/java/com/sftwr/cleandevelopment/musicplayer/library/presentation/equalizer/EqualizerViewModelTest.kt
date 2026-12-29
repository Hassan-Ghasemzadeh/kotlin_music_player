package com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer

import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.controller.AmplifierController
import com.sftwr.cleandevelopment.musicplayer.domain.controller.SoundBalanceController
import com.sftwr.cleandevelopment.musicplayer.domain.model.AmplifierConfig
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundBalanceConfig
import com.sftwr.cleandevelopment.musicplayer.domain.model.getBandsForCount
import com.sftwr.cleandevelopment.musicplayer.domain.repository.EqualizerRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetEqualizerSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ObserveSoundEffectsConfigUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SaveEqualizerSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SetAmplifierEnabledUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SetAmplifierGainUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SetSoundBalanceEnabledUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SetSoundBalanceUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.equalizer.EqualizerAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.viewmodel.EqualizerViewModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EqualizerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepository: FakeEqualizerRepository
    private lateinit var getUseCase: GetEqualizerSettingsUseCase
    private lateinit var saveUseCase: SaveEqualizerSettingsUseCase
    private lateinit var fakePlayerController: FakePlayerController
    private lateinit var fakeAdManager: FakeAdManager

    private lateinit var fakeAmpController: FakeAmplifierController
    private lateinit var fakeBalanceController: FakeSoundBalanceController

    private lateinit var setAmplifierEnabledUseCase: SetAmplifierEnabledUseCase
    private lateinit var setAmplifierGainUseCase: SetAmplifierGainUseCase
    private lateinit var setSoundBalanceEnabledUseCase: SetSoundBalanceEnabledUseCase
    private lateinit var setSoundBalanceUseCase: SetSoundBalanceUseCase
    private lateinit var observeSoundEffectsConfigUseCase: ObserveSoundEffectsConfigUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeEqualizerRepository()
        getUseCase = GetEqualizerSettingsUseCase(fakeRepository)
        saveUseCase = SaveEqualizerSettingsUseCase(fakeRepository, FakeSettingsRepository())
        fakePlayerController = FakePlayerController()
        fakeAdManager = FakeAdManager()

        fakeAmpController = FakeAmplifierController()
        fakeBalanceController = FakeSoundBalanceController()

        setAmplifierEnabledUseCase = SetAmplifierEnabledUseCase(fakeAmpController)
        setAmplifierGainUseCase = SetAmplifierGainUseCase(fakeAmpController)
        setSoundBalanceEnabledUseCase = SetSoundBalanceEnabledUseCase(fakeBalanceController)
        setSoundBalanceUseCase = SetSoundBalanceUseCase(fakeBalanceController)
        observeSoundEffectsConfigUseCase = ObserveSoundEffectsConfigUseCase(fakeAmpController, fakeBalanceController)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): EqualizerViewModel {
        val fxManager = EqualizerAudioFxManager(getUseCase)
        return EqualizerViewModel(
            getEqualizerSettingsUseCase = getUseCase,
            saveEqualizerSettingsUseCase = saveUseCase,
            equalizerAudioFxManager = fxManager,
            playerController = fakePlayerController,
            adManager = fakeAdManager,
            setAmplifierEnabledUseCase = setAmplifierEnabledUseCase,
            setAmplifierGainUseCase = setAmplifierGainUseCase,
            setSoundBalanceEnabledUseCase = setSoundBalanceEnabledUseCase,
            setSoundBalanceUseCase = setSoundBalanceUseCase,
            observeSoundEffectsConfigUseCase = observeSoundEffectsConfigUseCase
        )
    }

    @Test
    fun uiState_reflectsRepositoryUpdates() = runTest {
        val viewModel = createViewModel()

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEnabled(true)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isEnabled)
    }

    @Test
    fun setAmplifierAndSoundBalance_updatesUiStateAndController() = runTest {
        val viewModel = createViewModel()

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.setAmplifierEnabled(true)
        viewModel.setAmplifierGainPercent(30f)
        viewModel.setSoundBalanceEnabled(true)
        viewModel.setSoundBalance(-0.5f)

        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.amplifierConfig.enabled)
        assertEquals(30f, viewModel.uiState.value.amplifierConfig.gainPercent, 0.001f)
        assertTrue(viewModel.uiState.value.soundBalanceConfig.enabled)
        assertEquals(-0.5f, viewModel.uiState.value.soundBalanceConfig.balance, 0.001f)

        viewModel.resetSoundBalance()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0.0f, viewModel.uiState.value.soundBalanceConfig.balance, 0.001f)
    }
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
    override fun attachAudioSession(sessionId: Int): AudioEffectResult<Unit> = AudioEffectResult.Success(Unit)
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
    override fun attachAudioSession(sessionId: Int): AudioEffectResult<Unit> = AudioEffectResult.Success(Unit)
    override fun release() {}
}

private class FakePlayerController : PlayerController {
    override val currentSong: StateFlow<SongUiModel?> = MutableStateFlow(null)
    override val isPlaying: StateFlow<Boolean> = MutableStateFlow(false)
    override fun togglePlayPause() {}
    override fun playNext() {}
    override fun playPrevious() {}
}

private class FakeAdManager : AdManager {
    override val isAdFree: StateFlow<Boolean> = MutableStateFlow(false)
    override val isInitialized: StateFlow<Boolean> = MutableStateFlow(true)
    override fun initialize() {}
    override fun setUserConsent(activityContext: android.content.Context?, userConsent: Boolean) {}
    override fun setAdFree(isAdFree: Boolean) {}
    override fun requestBannerAd(zoneId: String, activityContext: android.content.Context?, onSuccess: (adId: String) -> Unit, onFailure: (error: String) -> Unit) {}
    override fun requestNativeAd(zoneId: String, activityContext: android.content.Context?, onSuccess: (adId: String) -> Unit, onFailure: (error: String) -> Unit) {}
    override fun requestRewardedAd(zoneId: String, activityContext: android.content.Context?, onSuccess: (adId: String) -> Unit, onFailure: (error: String) -> Unit) {}
    override fun showRewardedAd(adId: String, activityContext: android.content.Context?, onRewarded: () -> Unit, onError: (error: String) -> Unit, onClosed: () -> Unit) {}
    override fun destroyBannerAd(zoneId: String) {}
    override fun destroyNativeAd(zoneId: String) {}
}

private class FakeEqualizerRepository : EqualizerRepository {
    private val stateFlow = MutableStateFlow(EqualizerState())
    override fun getEqualizerState(): Flow<EqualizerState> = stateFlow
    override suspend fun saveEqualizerState(state: EqualizerState) { stateFlow.value = state }
    override suspend fun setEnabled(enabled: Boolean) { stateFlow.value = stateFlow.value.copy(isEnabled = enabled) }
    override suspend fun setPreset(preset: EqualizerPreset) {
        val updatedBands = preset.getBandsForCount(stateFlow.value.bandCount)
        stateFlow.value = stateFlow.value.copy(currentPresetId = preset.id, currentPresetName = preset.displayName, bands = updatedBands)
    }
    override suspend fun setBandCount(bandCount: Int) {
        val adaptedBands = com.sftwr.cleandevelopment.musicplayer.domain.model.adaptBandsToCount(stateFlow.value.bands, bandCount)
        stateFlow.value = stateFlow.value.copy(bandCount = bandCount, bands = adaptedBands)
    }
    override suspend fun setBandLevel(bandIndex: Short, levelMb: Short) {
        val updatedBands = stateFlow.value.bands.map { band -> if (band.index == bandIndex) band.copy(currentLevelMb = levelMb) else band }
        stateFlow.value = stateFlow.value.copy(currentPresetId = EqualizerPreset.CUSTOM_PRESET_ID, currentPresetName = EqualizerPreset.CUSTOM_PRESET_NAME, bands = updatedBands)
    }
    override suspend fun setBassBoostStrength(strength: Short) { stateFlow.value = stateFlow.value.copy(bassBoostStrength = strength) }
    override suspend fun setVirtualizerStrength(strength: Short) { stateFlow.value = stateFlow.value.copy(virtualizerStrength = strength) }
    override suspend fun unlockPreset(presetId: Short) { stateFlow.value = stateFlow.value.copy(unlockedPresetId = presetId) }
    override suspend fun unlockBandCount(bandCount: Int) { stateFlow.value = stateFlow.value.copy(unlockedBandCount = bandCount) }
    override suspend fun lockPresets() { stateFlow.value = stateFlow.value.copy(unlockedPresetId = null) }
}

private class FakeSettingsRepository : SettingsRepository {
    private val settingsFlow = MutableStateFlow(AppSettings())
    override fun getSettings(): Flow<AppSettings> = settingsFlow
    override fun getInitialSettings(): AppSettings = settingsFlow.value
    override suspend fun updateLanguage(language: AppLanguage) {}
    override suspend fun updateColorPalette(palette: ColorPalette) {}
    override suspend fun updateGlassmorphicStyle(enabled: Boolean) {}
    override suspend fun updateAlbumArtworkEnabled(enabled: Boolean) {}
    override suspend fun updateShowAlbumArt(enabled: Boolean) {}
    override suspend fun updatePlaybackSpeed(speed: Float) {}
    override suspend fun updatePlaybackPitch(pitch: Float) {}
    override suspend fun updateCrossfadeDuration(seconds: Int) {}
    override suspend fun updateSkipSilence(enabled: Boolean) {}
    override suspend fun updateDefaultEqualizerPreset(preset: EqualizerPreset) { settingsFlow.value = settingsFlow.value.copy(defaultEqualizerPreset = preset) }
    override suspend fun updateDefaultEqualizerPreset(preset: String) { updateDefaultEqualizerPreset(EqualizerPreset.fromName(preset)) }
    override suspend fun updateEqualizerBandCount(bandCount: Int) { settingsFlow.value = settingsFlow.value.copy(equalizerBandCount = bandCount) }
    override suspend fun updateCircularVisualizerType(typeKey: String) {}
    override suspend fun updateReplayGainMode(mode: ReplayGainMode) {}
    override suspend fun addExcludedFolder(path: String) {}
    override suspend fun removeExcludedFolder(path: String) {}
    override suspend fun updateMinTrackDuration(seconds: Int) {}
    override suspend fun updateLockscreenControls(enabled: Boolean) {}
    override suspend fun updateScreenOffPlayback(enabled: Boolean) {}
    override suspend fun updateHeadsetControls(enabled: Boolean) {}
    override suspend fun updateAllowExternalDevicePlayback(enabled: Boolean) {}
    override suspend fun updateShakeToSkip(enabled: Boolean) {}
    override suspend fun updateSwipeArtworkToSkip(enabled: Boolean) {}
}
