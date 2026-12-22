package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.domain.repository.EqualizerRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import com.sftwr.cleandevelopment.musicplayer.domain.model.isFree
import com.sftwr.cleandevelopment.musicplayer.domain.model.isPresetUnlocked
import com.sftwr.cleandevelopment.musicplayer.domain.model.getBandsForCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EqualizerUseCaseTest {

    private lateinit var fakeRepository: FakeEqualizerRepository
    private lateinit var getUseCase: GetEqualizerSettingsUseCase
    private lateinit var saveUseCase: SaveEqualizerSettingsUseCase
    private lateinit var applyUseCase: ApplyEqualizerUseCase

    @Before
    fun setUp() {
        fakeRepository = FakeEqualizerRepository()
        getUseCase = GetEqualizerSettingsUseCase(fakeRepository)
        saveUseCase = SaveEqualizerSettingsUseCase(fakeRepository, FakeSettingsRepository())
        applyUseCase = ApplyEqualizerUseCase(fakeRepository)
    }

    @Test
    fun getEqualizerSettings_returnsInitialState() {
        runTest {
            val state = getUseCase().first()
            assertEquals(false, state.isEnabled)
            assertEquals(1.toShort(), state.currentPresetId)
        }
    }

    @Test
    fun setEnabled_updatesRepositoryState() {
        runTest {
            saveUseCase.setEnabled(true)
            val state = getUseCase().first()
            assertTrue(state.isEnabled)
        }
    }

    @Test
    fun setPreset_updatesActivePresetAndBandGains() {
        runTest {
            val rockPreset = EqualizerPreset.ROCK
            saveUseCase.setPreset(rockPreset)
            val state = getUseCase().first()
            assertEquals(rockPreset.id, state.currentPresetId)
            assertEquals("Rock", state.currentPresetName)
            assertEquals(600.toShort(), state.bands[0].currentLevelMb)
            assertEquals(300.toShort(), state.bands[1].currentLevelMb)
            assertEquals((-200).toShort(), state.bands[2].currentLevelMb)

            saveUseCase.setBandCount(10)
            saveUseCase.setPreset(EqualizerPreset.BASS_BOOSTER)
            val state10 = getUseCase().first()
            assertEquals(EqualizerPreset.BASS_BOOSTER.id, state10.currentPresetId)
            assertEquals(10, state10.bands.size)
            assertTrue(state10.bands[0].currentLevelMb > 0)
        }
    }

    @Test
    fun setBandLevel_switchesToCustomPreset() {
        runTest {
            saveUseCase.setBandLevel(0, 300)
            val state = getUseCase().first()
            assertEquals(EqualizerPreset.CUSTOM_PRESET_ID, state.currentPresetId)
            assertEquals(EqualizerPreset.CUSTOM_PRESET_NAME, state.currentPresetName)
            val band0 = state.bands.first { it.index == 0.toShort() }
            assertEquals(300.toShort(), band0.currentLevelMb)
        }
    }

    @Test
    fun setBassBoostAndVirtualizer_updatesStrengths() {
        runTest {
            saveUseCase.setBassBoost(600)
            saveUseCase.setVirtualizer(800)
            val state = getUseCase().first()
            assertEquals(600.toShort(), state.bassBoostStrength)
            assertEquals(800.toShort(), state.virtualizerStrength)
        }
    }

    @Test
    fun setBandCount_updatesBandCountAndAdaptsBands() {
        runTest {
            saveUseCase.setBandCount(10)
            val state = getUseCase().first()
            assertEquals(10, state.bandCount)
            assertEquals(10, state.bands.size)

            saveUseCase.setBandCount(16)
            val state16 = getUseCase().first()
            assertEquals(16, state16.bandCount)
            assertEquals(16, state16.bands.size)

            saveUseCase.setBandCount(24)
            val state24 = getUseCase().first()
            assertEquals(24, state24.bandCount)
            assertEquals(24, state24.bands.size)
        }
    }

    @Test
    fun unlockPreset_setsSingleActiveUnlockedPreset() {
        runTest {
            saveUseCase.unlockPreset(EqualizerPreset.ROCK.id)
            val state = getUseCase().first()
            assertEquals(EqualizerPreset.ROCK.id, state.unlockedPresetId)
            assertTrue(state.isPresetUnlocked(EqualizerPreset.ROCK, isAdFree = false))
            assertFalse(state.isPresetUnlocked(EqualizerPreset.POP, isAdFree = false))
        }
    }

    @Test
    fun applyEqualizer_deliversStateToEngine() {
        runTest {
            saveUseCase.setEnabled(true)
            var appliedSessionId = -1
            var appliedState: EqualizerState? = null

            val engine = AudioEffectEngine { sessionId, state ->
                appliedSessionId = sessionId
                appliedState = state
            }

            applyUseCase(101, engine)
            assertEquals(101, appliedSessionId)
            assertTrue(appliedState?.isEnabled == true)
        }
    }

    @Test
    fun setDefaultEqualizerPreset_off_disablesEqualizer() {
        runTest {
            val settingsRepo = FakeSettingsRepository()
            val equalizerRepo = FakeEqualizerRepository()
            val saveUseCase = SaveEqualizerSettingsUseCase(equalizerRepo, settingsRepo)
            val updateAudioSettingsUseCase = UpdateAudioSettingsUseCase(settingsRepo, saveUseCase)

            updateAudioSettingsUseCase.setDefaultEqualizerPreset(EqualizerPreset.OFF)

            val eqState = equalizerRepo.getEqualizerState().first()
            assertEquals(false, eqState.isEnabled)
            assertEquals(EqualizerPreset.OFF, settingsRepo.getSettings().first().defaultEqualizerPreset)
        }
    }

    @Test
    fun setDefaultEqualizerPreset_flat_enablesEqualizer() {
        runTest {
            val settingsRepo = FakeSettingsRepository()
            val equalizerRepo = FakeEqualizerRepository()
            val saveUseCase = SaveEqualizerSettingsUseCase(equalizerRepo, settingsRepo)
            val updateAudioSettingsUseCase = UpdateAudioSettingsUseCase(settingsRepo, saveUseCase)

            updateAudioSettingsUseCase.setDefaultEqualizerPreset(EqualizerPreset.FLAT)

            val eqState = equalizerRepo.getEqualizerState().first()
            assertEquals(true, eqState.isEnabled)
            assertEquals(EqualizerPreset.FLAT, settingsRepo.getSettings().first().defaultEqualizerPreset)
        }
    }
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
    override suspend fun updateDefaultEqualizerPreset(preset: EqualizerPreset) {
        settingsFlow.value = settingsFlow.value.copy(defaultEqualizerPreset = preset)
    }
    override suspend fun updateDefaultEqualizerPreset(preset: String) {
        updateDefaultEqualizerPreset(EqualizerPreset.fromName(preset))
    }
    override suspend fun updateEqualizerBandCount(bandCount: Int) {
        settingsFlow.value = settingsFlow.value.copy(equalizerBandCount = bandCount)
    }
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

private class FakeEqualizerRepository : EqualizerRepository {
    private val stateFlow = MutableStateFlow(EqualizerState())

    override fun getEqualizerState(): Flow<EqualizerState> = stateFlow

    override suspend fun saveEqualizerState(state: EqualizerState) {
        stateFlow.value = state
    }

    override suspend fun setEnabled(enabled: Boolean) {
        stateFlow.value = stateFlow.value.copy(isEnabled = enabled)
    }

    override suspend fun setPreset(preset: EqualizerPreset) {
        val updatedBands = preset.getBandsForCount(stateFlow.value.bandCount)
        stateFlow.value = stateFlow.value.copy(
            currentPresetId = preset.id,
            currentPresetName = preset.displayName,
            bands = updatedBands
        )
    }

    override suspend fun setBandCount(bandCount: Int) {
        val adaptedBands = com.sftwr.cleandevelopment.musicplayer.domain.model.adaptBandsToCount(stateFlow.value.bands, bandCount)
        stateFlow.value = stateFlow.value.copy(
            bandCount = bandCount,
            bands = adaptedBands
        )
    }

    override suspend fun setBandLevel(bandIndex: Short, levelMb: Short) {
        val updatedBands = stateFlow.value.bands.map { band ->
            if (band.index == bandIndex) band.copy(currentLevelMb = levelMb) else band
        }
        stateFlow.value = stateFlow.value.copy(
            currentPresetId = EqualizerPreset.CUSTOM_PRESET_ID,
            currentPresetName = EqualizerPreset.CUSTOM_PRESET_NAME,
            bands = updatedBands
        )
    }

    override suspend fun setBassBoostStrength(strength: Short) {
        stateFlow.value = stateFlow.value.copy(bassBoostStrength = strength)
    }

    override suspend fun setVirtualizerStrength(strength: Short) {
        stateFlow.value = stateFlow.value.copy(virtualizerStrength = strength)
    }

    override suspend fun unlockPreset(presetId: Short) {
        stateFlow.value = stateFlow.value.copy(unlockedPresetId = presetId)
    }

    override suspend fun unlockBandCount(bandCount: Int) {
        stateFlow.value = stateFlow.value.copy(unlockedBandCount = bandCount)
    }

    override suspend fun lockPresets() {
        stateFlow.value = stateFlow.value.copy(unlockedPresetId = null)
    }
}
