package com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetEqualizerSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SaveEqualizerSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.equalizer.EqualizerAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing reactive audio equalizer states and user effect controls.
 */
@HiltViewModel
class EqualizerViewModel @Inject constructor(
    getEqualizerSettingsUseCase: GetEqualizerSettingsUseCase,
    private val saveEqualizerSettingsUseCase: SaveEqualizerSettingsUseCase,
    private val equalizerAudioFxManager: EqualizerAudioFxManager,
    private val playerController: PlayerController,
    val adManager: AdManager
) : ViewModel() {

    val uiState: StateFlow<EqualizerState> = getEqualizerSettingsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = EqualizerState()
        )

    fun toggleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            saveEqualizerSettingsUseCase.setEnabled(enabled)
        }
    }

    fun selectPreset(preset: EqualizerPreset) {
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
        viewModelScope.launch {
            saveEqualizerSettingsUseCase.setBandLevel(bandIndex, levelMb)
        }
    }

    fun setBassBoostStrength(strength: Short) {
        viewModelScope.launch {
            saveEqualizerSettingsUseCase.setBassBoost(strength)
        }
    }

    fun setVirtualizerStrength(strength: Short) {
        viewModelScope.launch {
            saveEqualizerSettingsUseCase.setVirtualizer(strength)
        }
    }
}
