package com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect

import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundEffectState
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSoundEffectsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Native AudioFX Engine Manager managing real-time Android audio effects:
 * Equalizer, BassBoost, Virtualizer, LoudnessEnhancer (API 19+), and PresetReverb.
 *
 * Implements 6 distinct, audible, non-clipping DSP profiles for each sound preset
 * scaled dynamically by user enhancement intensity (0% to 100%).
 */
@Singleton
class SoundEffectAudioFxManager @Inject constructor(
    private val getSoundEffectsUseCase: GetSoundEffectsUseCase,
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val sessionHolder = SoundEffectSessionHolder()

    private var activeState: SoundEffectState = SoundEffectState()

    init {
        scope.launch {
            getSoundEffectsUseCase().collectLatest { state ->
                activeState = state
                applyCurrentStateToHardware()
            }
        }
    }

    /**
     * Binds native AudioFX instances to the given [audioSessionId] of ExoPlayer.
     */
    @Synchronized
    fun attachAudioSession(audioSessionId: Int) {
        val attached = sessionHolder.attachSession(audioSessionId, activeState)
        if (attached) {
            applyCurrentStateToHardware()
        }
    }

    /**
     * Applies the current active [SoundEffectState] and DSP profile scaled by intensity to native AudioFX.
     */
    @Synchronized
    private fun applyCurrentStateToHardware() {
        SoundEffectHardwareApplier.applyStateToHardware(
            state = activeState,
            sessionHolder = sessionHolder,
            onReattachRequired = { sessionId -> attachAudioSession(sessionId) },
            onReleaseRequired = { releaseEffects() }
        )
    }

    @Synchronized
    fun releaseEffects() {
        sessionHolder.releaseEffects()
    }
}
