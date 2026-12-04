package com.sftwr.cleandevelopment.musicplayer.library.presentation.soundeffect.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundEffect
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundEffectState
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSoundEffectsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SaveSoundEffectConfigUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect.SoundEffectAudioFxManager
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
 * ViewModel managing reactive sound effect states and user audio controls.
 * Provides immediate UI slider feedback while debouncing persistence and AudioFx updates.
 */
@OptIn(FlowPreview::class)
@HiltViewModel
class SoundEffectViewModel @Inject constructor(
    getSoundEffectsUseCase: GetSoundEffectsUseCase,
    private val saveSoundEffectConfigUseCase: SaveSoundEffectConfigUseCase,
    private val soundEffectAudioFxManager: SoundEffectAudioFxManager,
    private val playerController: PlayerController,
    val adManager: AdManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SoundEffectState())
    val uiState: StateFlow<SoundEffectState> = _uiState.asStateFlow()

    private val volumeBoostUpdates = MutableSharedFlow<Float>(extraBufferCapacity = 64)

    init {
        viewModelScope.launch {
            getSoundEffectsUseCase().collect { state ->
                _uiState.value = state
            }
        }

        viewModelScope.launch {
            volumeBoostUpdates
                .debounce(150L)
                .collect { value ->
                    saveSoundEffectConfigUseCase.setVolumeOrBoost(value)
                }
        }
    }

    fun toggleEnabled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(isEnabled = enabled)
        viewModelScope.launch {
            saveSoundEffectConfigUseCase.setEnabled(enabled)
        }
    }

    fun selectEffect(effect: SoundEffect) {
        _uiState.value = _uiState.value.copy(currentEffect = effect)
        viewModelScope.launch {
            saveSoundEffectConfigUseCase.setCurrentEffect(effect)
        }
    }

    fun unlockAndSelectEffect(effect: SoundEffect) {
        _uiState.value = _uiState.value.copy(currentEffect = effect, unlockedEffectId = effect.id)
        viewModelScope.launch {
            saveSoundEffectConfigUseCase.unlockAndSelectEffect(effect)
        }
    }

    fun unlockEffect(effect: SoundEffect) {
        _uiState.value = _uiState.value.copy(unlockedEffectId = effect.id)
        viewModelScope.launch {
            saveSoundEffectConfigUseCase.unlockEffect(effect.id)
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
        if (wasPlaying && !playerController.isPlaying.value) {
            playerController.play()
        }
    }

    fun setVolumeOrBoost(value: Float) {
        _uiState.value = _uiState.value.copy(volumeOrBoost = value.coerceIn(0f, 1f))
        volumeBoostUpdates.tryEmit(value)
    }
}
