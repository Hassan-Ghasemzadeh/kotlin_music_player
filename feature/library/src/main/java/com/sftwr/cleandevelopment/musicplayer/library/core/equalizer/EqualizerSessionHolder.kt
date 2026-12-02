package com.sftwr.cleandevelopment.musicplayer.library.core.equalizer

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState

/**
 * Manages native Android [Equalizer], [BassBoost], and [Virtualizer] instances attached to a specific audio session ID.
 */
class EqualizerSessionHolder {

    private val tag = "EqualizerSessionHolder"

    var currentSessionId: Int = -1
        private set

    var equalizerEffect: Equalizer? = null
        private set

    var bassBoostEffect: BassBoost? = null
        private set

    var virtualizerEffect: Virtualizer? = null
        private set

    /**
     * Connects audio effects to the given [audioSessionId].
     */
    fun attachSession(audioSessionId: Int, activeState: EqualizerState) {
        if (audioSessionId <= 0 || (audioSessionId == currentSessionId && equalizerEffect != null)) return

        releaseEffects()
        currentSessionId = audioSessionId

        // Initialize Equalizer
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            eq.enabled = activeState.isEnabled
            equalizerEffect = eq
            Log.d(tag, "Equalizer initialized for session $audioSessionId with ${eq.numberOfBands} bands")
        }.onFailure { e ->
            Log.e(tag, "Failed to initialize native Equalizer: ${e.message}")
            equalizerEffect = null
        }

        // Initialize BassBoost
        runCatching {
            val bb = BassBoost(0, audioSessionId)
            bb.enabled = activeState.isEnabled && activeState.bassBoostStrength > 0
            if (bb.strengthSupported) {
                bb.setStrength(activeState.bassBoostStrength.coerceIn(0, 1000))
            }
            bassBoostEffect = bb
            Log.d(tag, "BassBoost initialized for session $audioSessionId")
        }.onFailure { e ->
            Log.e(tag, "Failed to initialize native BassBoost: ${e.message}")
            bassBoostEffect = null
        }

        // Initialize Virtualizer
        runCatching {
            val virt = Virtualizer(0, audioSessionId)
            virt.enabled = activeState.isEnabled && activeState.virtualizerStrength > 0
            if (virt.strengthSupported) {
                virt.setStrength(activeState.virtualizerStrength.coerceIn(0, 1000))
            }
            virtualizerEffect = virt
            Log.d(tag, "Virtualizer initialized for session $audioSessionId")
        }.onFailure { e ->
            Log.e(tag, "Failed to initialize native Virtualizer: ${e.message}")
            virtualizerEffect = null
        }
    }

    /**
     * Safely releases all underlying native audio effect resources.
     */
    fun releaseEffects() {
        equalizerEffect?.let { eq ->
            runCatching { eq.enabled = false }
            runCatching { eq.release() }
        }
        equalizerEffect = null

        bassBoostEffect?.let { bb ->
            runCatching { bb.enabled = false }
            runCatching { bb.release() }
        }
        bassBoostEffect = null

        virtualizerEffect?.let { virt ->
            runCatching { virt.enabled = false }
            runCatching { virt.release() }
        }
        virtualizerEffect = null

        currentSessionId = -1
        Log.d(tag, "Audio effects cleanly released")
    }
}
