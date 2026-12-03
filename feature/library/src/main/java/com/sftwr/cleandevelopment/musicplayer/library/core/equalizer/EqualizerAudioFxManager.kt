package com.sftwr.cleandevelopment.musicplayer.library.core.equalizer

import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerBand
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AudioEffectEngine
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetEqualizerSettingsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Audio Engine Manager managing native Android Equalizer, BassBoost, and Virtualizer effects.
 * Handles lifecycle, hardware capabilities discovery, state restoration, and safe resource releases.
 */
@Singleton
class EqualizerAudioFxManager @Inject constructor(
    private val getEqualizerSettingsUseCase: GetEqualizerSettingsUseCase
) : AudioEffectEngine {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val sessionHolder = EqualizerSessionHolder()

    private var activeState: EqualizerState = EqualizerState()

    init {
        scope.launch {
            getEqualizerSettingsUseCase().collectLatest { state ->
                activeState = state
                applyCurrentStateToHardware()
            }
        }
    }

    /**
     * Connects audio effects to the given [audioSessionId] of ExoPlayer.
     */
    @Synchronized
    fun attachAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (audioSessionId == sessionHolder.currentSessionId && sessionHolder.equalizerEffect != null && sessionHolder.currentBandCount == activeState.bandCount) return

        sessionHolder.attachSession(audioSessionId, activeState)
        applyCurrentStateToHardware()
    }

    override fun applyEqualizerSettings(audioSessionId: Int, state: EqualizerState) {
        activeState = state
        if (audioSessionId != sessionHolder.currentSessionId || sessionHolder.equalizerEffect == null || sessionHolder.currentBandCount != state.bandCount) {
            attachAudioSession(audioSessionId)
        } else {
            applyCurrentStateToHardware()
        }
    }

    /**
     * Applies the current active [EqualizerState] to underlying native AudioFX and DSP instances.
     */
    private fun applyCurrentStateToHardware() {
        if (sessionHolder.currentSessionId > 0 && sessionHolder.currentBandCount != activeState.bandCount) {
            sessionHolder.attachSession(sessionHolder.currentSessionId, activeState)
        }
        EqualizerHardwareApplier.applyStateToHardware(
            state = activeState,
            equalizerEffect = sessionHolder.equalizerEffect,
            bassBoostEffect = sessionHolder.bassBoostEffect,
            virtualizerEffect = sessionHolder.virtualizerEffect,
            dynamicsProcessingEffect = sessionHolder.dynamicsProcessingEffect
        )
    }

    /**
     * Discovers and retrieves frequency bands supported by hardware, or provides default 5-band configuration.
     */
    fun getHardwareBands(): List<EqualizerBand> {
        return EqualizerHardwareDiscoverer.getHardwareBands(sessionHolder.equalizerEffect)
    }

    /**
     * Discovers presets supported by native hardware combined with standard presets.
     */
    fun getHardwarePresets(): List<EqualizerPreset> {
        return EqualizerHardwareDiscoverer.getHardwarePresets(sessionHolder.equalizerEffect)
    }

    /**
     * Safely releases all underlying native audio effect resources.
     */
    @Synchronized
    fun releaseEffects() {
        sessionHolder.releaseEffects()
    }
}
