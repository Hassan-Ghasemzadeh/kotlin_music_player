package com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState
import com.sftwr.cleandevelopment.musicplayer.domain.model.getBandsForCount
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetEqualizerSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ObserveSoundEffectsConfigUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SaveEqualizerSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SetAmplifierEnabledUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SetAmplifierGainUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SetSoundBalanceEnabledUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SetSoundBalanceUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.equalizer.EqualizerAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing reactive audio equalizer, amplifier, and sound balance controls.
 * Provides immediate UI slider feedback while debouncing persistence and AudioFx updates.
 */
@OptIn(FlowPreview::class)
@HiltViewModel
class EqualizerViewModel @Inject constructor(
    getEqualizerSettingsUseCase: GetEqualizerSettingsUseCase,
    private val saveEqualizerSettingsUseCase: SaveEqualizerSettingsUseCase,
    private val equalizerAudioFxManager: EqualizerAudioFxManager,
    private val playerController: PlayerController,
    val adManager: AdManager,
    private val setAmplifierEnabledUseCase: SetAmplifierEnabledUseCase,
    private val setAmplifierGainUseCase: SetAmplifierGainUseCase,
    private val setSoundBalanceEnabledUseCase: SetSoundBalanceEnabledUseCase,
    private val setSoundBalanceUseCase: SetSoundBalanceUseCase,
    private val observeSoundEffectsConfigUseCase: ObserveSoundEffectsConfigUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EqualizerState())
    val uiState: StateFlow<EqualizerState> = _uiState.asStateFlow()

    private val bandLevelUpdates = MutableSharedFlow<Pair<Short, Short>>(extraBufferCapacity = 64)
    private val bassBoostUpdates = MutableSharedFlow<Short>(extraBufferCapacity = 64)
    private val virtualizerUpdates = MutableSharedFlow<Short>(extraBufferCapacity = 64)
    private val amplifierGainUpdates = MutableSharedFlow<Float>(extraBufferCapacity = 64)
    private val soundBalanceUpdates = MutableSharedFlow<Float>(extraBufferCapacity = 64)

    init {
        viewModelScope.launch {
            getEqualizerSettingsUseCase().collect { state ->
                _uiState.value = _uiState.value.copy(
                    isEnabled = state.isEnabled,
                    currentPresetId = state.currentPresetId,
                    currentPresetName = state.currentPresetName,
                    bandCount = state.bandCount,
                    bands = state.bands,
                    bassBoostStrength = state.bassBoostStrength,
                    virtualizerStrength = state.virtualizerStrength,
                    availablePresets = state.availablePresets,
                    unlockedPresetId = state.unlockedPresetId,
                    unlockedBandCount = state.unlockedBandCount,
                    isBassBoostSupported = state.isBassBoostSupported,
                    isVirtualizerSupported = state.isVirtualizerSupported
                )
            }
        }

        viewModelScope.launch {
            observeSoundEffectsConfigUseCase().collect { soundEffectsConfig ->
                _uiState.value = _uiState.value.copy(
                    amplifierConfig = soundEffectsConfig.amplifierConfig,
                    soundBalanceConfig = soundEffectsConfig.soundBalanceConfig
                )
            }
        }

        viewModelScope.launch {
            bandLevelUpdates
                .debounce(150L)
                .collect { (bandIndex, levelMb) ->
                    saveEqualizerSettingsUseCase.setBandLevel(bandIndex, levelMb)
                }
        }

        viewModelScope.launch {
            bassBoostUpdates
                .debounce(150L)
                .collect { strength ->
                    saveEqualizerSettingsUseCase.setBassBoost(strength)
                }
        }

        viewModelScope.launch {
            virtualizerUpdates
                .debounce(150L)
                .collect { strength ->
                    saveEqualizerSettingsUseCase.setVirtualizer(strength)
                }
        }

        viewModelScope.launch {
            amplifierGainUpdates
                .debounce(150L)
                .collect { gainPercent ->
                    setAmplifierGainUseCase(gainPercent)
                }
        }

        viewModelScope.launch {
            soundBalanceUpdates
                .debounce(150L)
                .collect { balance ->
                    setSoundBalanceUseCase(balance)
                }
        }
    }

    fun toggleEnabled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(isEnabled = enabled)
        viewModelScope.launch {
            saveEqualizerSettingsUseCase.setEnabled(enabled)
        }
    }

    fun selectPreset(preset: EqualizerPreset) {
        val updatedBands = preset.getBandsForCount(_uiState.value.bandCount)
        _uiState.value = _uiState.value.copy(
            currentPresetId = preset.id,
            currentPresetName = preset.displayName,
            bands = updatedBands
        )
        viewModelScope.launch {
            saveEqualizerSettingsUseCase.setPreset(preset)
        }
    }

    fun setBandCount(bandCount: Int) {
        viewModelScope.launch {
            saveEqualizerSettingsUseCase.setBandCount(bandCount)
        }
    }

    fun unlockAndSetEqualizerBandCount(bandCount: Int) {
        viewModelScope.launch {
            saveEqualizerSettingsUseCase.unlockBandCount(bandCount)
            saveEqualizerSettingsUseCase.setBandCount(bandCount)
        }
    }

    fun unlockAndSelectPreset(preset: EqualizerPreset) {
        viewModelScope.launch {
            saveEqualizerSettingsUseCase.unlockPreset(preset.id)
            saveEqualizerSettingsUseCase.setPreset(preset)
        }
    }

    fun pausePlaybackIfPlaying(): Boolean {
        val playing = playerController.isPlaying.value
        if (playing) {
            playerController.pause()
        }
        return playing
    }

    fun resumePlaybackIfWasPlaying(wasPlaying: Boolean) {
        if (wasPlaying) {
            playerController.play()
        }
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        val current = _uiState.value
        val updatedBands = current.bands.map { band ->
            if (band.index == bandIndex) band.copy(currentLevelMb = levelMb) else band
        }
        _uiState.value = current.copy(
            currentPresetId = EqualizerPreset.CUSTOM_PRESET_ID,
            currentPresetName = EqualizerPreset.CUSTOM_PRESET_NAME,
            unlockedPresetId = null,
            bands = updatedBands
        )
        bandLevelUpdates.tryEmit(bandIndex to levelMb)
    }

    fun setBassBoostStrength(strength: Short) {
        _uiState.value = _uiState.value.copy(bassBoostStrength = strength)
        bassBoostUpdates.tryEmit(strength)
    }

    fun setVirtualizerStrength(strength: Short) {
        _uiState.value = _uiState.value.copy(virtualizerStrength = strength)
        virtualizerUpdates.tryEmit(strength)
    }

    fun setAmplifierEnabled(enabled: Boolean) {
        val currentAmp = _uiState.value.amplifierConfig
        _uiState.value = _uiState.value.copy(amplifierConfig = currentAmp.copy(enabled = enabled))
        viewModelScope.launch {
            setAmplifierEnabledUseCase(enabled)
        }
    }

    fun setAmplifierGainPercent(gainPercent: Float) {
        val clamped = gainPercent.coerceIn(0f, 100f)
        val currentAmp = _uiState.value.amplifierConfig
        _uiState.value = _uiState.value.copy(amplifierConfig = currentAmp.copy(gainPercent = clamped))
        amplifierGainUpdates.tryEmit(clamped)
    }

    fun setSoundBalanceEnabled(enabled: Boolean) {
        val currentBalance = _uiState.value.soundBalanceConfig
        _uiState.value = _uiState.value.copy(soundBalanceConfig = currentBalance.copy(enabled = enabled))
        viewModelScope.launch {
            setSoundBalanceEnabledUseCase(enabled)
        }
    }

    fun setSoundBalance(balance: Float) {
        val clamped = balance.coerceIn(-1f, 1f)
        val currentBalance = _uiState.value.soundBalanceConfig
        _uiState.value = _uiState.value.copy(soundBalanceConfig = currentBalance.copy(balance = clamped))
        soundBalanceUpdates.tryEmit(clamped)
    }

    fun resetSoundBalance() {
        val currentBalance = _uiState.value.soundBalanceConfig
        _uiState.value = _uiState.value.copy(soundBalanceConfig = currentBalance.copy(balance = 0f))
        viewModelScope.launch {
            setSoundBalanceUseCase.reset()
        }
    }
}
