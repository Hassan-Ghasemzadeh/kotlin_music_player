package com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundEffectState

/**
 * Manages native Android [Equalizer], [BassBoost], [Virtualizer], [LoudnessEnhancer], and [PresetReverb]
 * instances attached to a specific audio session ID.
 */
class SoundEffectSessionHolder {

    private val tag = "SoundEffectSessionHolder"

    @Volatile
    var lastSessionId: Int = -1
        private set

    var currentSessionId: Int = -1
        private set

    var equalizer: Equalizer? = null
        private set

    var bassBoost: BassBoost? = null
        private set

    var virtualizer: Virtualizer? = null
        private set

    var loudnessEnhancer: LoudnessEnhancer? = null
        private set

    var presetReverb: PresetReverb? = null
        private set

    fun hasActiveEffects(): Boolean {
        return equalizer != null || bassBoost != null || virtualizer != null ||
                loudnessEnhancer != null || presetReverb != null
    }

    /**
     * Binds native AudioFX instances to the given [audioSessionId].
     */
    fun attachSession(audioSessionId: Int, activeState: SoundEffectState): Boolean {
        if (audioSessionId <= 0) return false
        lastSessionId = audioSessionId

        if (!activeState.isEnabled) {
            releaseEffects()
            return false
        }

        if (audioSessionId == currentSessionId && hasActiveEffects()) {
            return true
        }

        releaseEffects()
        currentSessionId = audioSessionId

        // Initialize Equalizer
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            eq.enabled = activeState.isEnabled
            equalizer = eq
            Log.d(tag, "Equalizer initialized for session $audioSessionId with ${eq.numberOfBands} bands")
        }.onFailure { e ->
            Log.w(tag, "Failed to initialize native Equalizer for session $audioSessionId: ${e.message}")
            equalizer = null
        }

        // Initialize BassBoost
        runCatching {
            val bb = BassBoost(0, audioSessionId)
            bb.enabled = activeState.isEnabled
            bassBoost = bb
            Log.d(tag, "BassBoost initialized for session $audioSessionId")
        }.onFailure { e ->
            Log.w(tag, "Failed to initialize native BassBoost for session $audioSessionId: ${e.message}")
            bassBoost = null
        }

        // Initialize Virtualizer
        runCatching {
            @Suppress("DEPRECATION")
            val virt = Virtualizer(0, audioSessionId)
            virt.enabled = activeState.isEnabled
            virtualizer = virt
            Log.d(tag, "Virtualizer initialized for session $audioSessionId")
        }.onFailure { e ->
            Log.w(tag, "Failed to initialize native Virtualizer for session $audioSessionId: ${e.message}")
            virtualizer = null
        }

        // Initialize LoudnessEnhancer (API 19+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            runCatching {
                val le = LoudnessEnhancer(audioSessionId)
                le.enabled = activeState.isEnabled
                loudnessEnhancer = le
                Log.d(tag, "LoudnessEnhancer initialized for session $audioSessionId")
            }.onFailure { e ->
                Log.w(tag, "Failed to initialize native LoudnessEnhancer for session $audioSessionId: ${e.message}")
                loudnessEnhancer = null
            }
        }

        // Initialize PresetReverb
        runCatching {
            @Suppress("DEPRECATION")
            val rev = PresetReverb(0, audioSessionId)
            rev.enabled = activeState.isEnabled
            presetReverb = rev
            Log.d(tag, "PresetReverb initialized for session $audioSessionId")
        }.onFailure { e ->
            Log.w(tag, "Failed to initialize native PresetReverb for session $audioSessionId: ${e.message}")
            presetReverb = null
        }

        return true
    }

    /**
     * Safely releases all underlying native audio effect resources.
     */
    fun releaseEffects() {
        equalizer?.let { eq ->
            runCatching { eq.enabled = false }
            runCatching { eq.release() }
        }
        equalizer = null

        bassBoost?.let { bb ->
            runCatching { bb.enabled = false }
            runCatching { bb.release() }
        }
        bassBoost = null

        virtualizer?.let { virt ->
            runCatching { virt.enabled = false }
            runCatching { virt.release() }
        }
        virtualizer = null

        loudnessEnhancer?.let { le ->
            runCatching { le.enabled = false }
            runCatching { le.release() }
        }
        loudnessEnhancer = null

        presetReverb?.let { rev ->
            runCatching { rev.enabled = false }
            runCatching { rev.release() }
        }
        presetReverb = null

        currentSessionId = -1
        runCatching { Log.d(tag, "Sound effects cleanly released") }
    }
}
