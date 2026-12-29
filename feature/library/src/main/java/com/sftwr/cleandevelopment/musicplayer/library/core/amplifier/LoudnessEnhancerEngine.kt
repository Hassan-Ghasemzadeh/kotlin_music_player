package com.sftwr.cleandevelopment.musicplayer.library.core.amplifier

import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.util.Log
import com.sftwr.cleandevelopment.musicplayer.domain.model.AmplifierConfig
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Low-level engine wrapping Android's native [LoudnessEnhancer] audio effect with lifecycle safety,
 * OEM fallback handling, and zero memory leaks.
 */
@Singleton
class LoudnessEnhancerEngine @Inject constructor() {

    companion object {
        private const val TAG = "LoudnessEnhancerEngine"
    }

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = -1

    /**
     * Binds or updates the native [LoudnessEnhancer] instance with the specified [sessionId] and [config].
     */
    @Synchronized
    fun applyConfig(sessionId: Int, config: AmplifierConfig): AudioEffectResult<Unit> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT) {
            return AudioEffectResult.Error.Unsupported("LoudnessEnhancer requires API level 19+")
        }

        if (sessionId <= 0 || sessionId == AudioEffect.ERROR_BAD_VALUE) {
            return AudioEffectResult.Error.InvalidSession(sessionId)
        }

        if (!config.enabled) {
            release()
            return AudioEffectResult.Success(Unit)
        }

        // Recreate only if audio session ID changed or effect was released
        if (loudnessEnhancer == null || currentSessionId != sessionId) {
            release()
            val initResult = initializeEnhancer(sessionId)
            if (initResult is AudioEffectResult.Error) {
                return initResult
            }
        }

        val enhancer = loudnessEnhancer ?: return AudioEffectResult.Error.Unsupported("LoudnessEnhancer instance unavailable")

        return runCatching {
            enhancer.setTargetGain(config.gainMb)
            enhancer.enabled = config.enabled
            Log.d(TAG, "Applied gain ${config.gainMb} mB (${config.clampedGainPercent}%) to session $sessionId")
            AudioEffectResult.Success(Unit)
        }.getOrElse { e ->
            Log.e(TAG, "Failed to apply LoudnessEnhancer configuration: ${e.message}", e)
            release()
            AudioEffectResult.Error.HardwareFailure(e, e.message ?: "Failed to set LoudnessEnhancer target gain")
        }
    }

    private fun initializeEnhancer(sessionId: Int): AudioEffectResult<Unit> {
        return runCatching {
            val le = LoudnessEnhancer(sessionId)
            currentSessionId = sessionId
            loudnessEnhancer = le
            Log.d(TAG, "Successfully initialized LoudnessEnhancer for session $sessionId")
            AudioEffectResult.Success(Unit)
        }.getOrElse { e ->
            currentSessionId = -1
            loudnessEnhancer = null
            Log.w(TAG, "LoudnessEnhancer initialization failed on device hardware: ${e.message}")
            if (e is UnsupportedOperationException) {
                AudioEffectResult.Error.Unsupported("LoudnessEnhancer is unsupported by device hardware")
            } else {
                AudioEffectResult.Error.HardwareFailure(e, "LoudnessEnhancer init error: ${e.message}")
            }
        }
    }

    /**
     * Safely releases underlying native audio effect resources.
     */
    @Synchronized
    fun release() {
        loudnessEnhancer?.let { le ->
            runCatching { le.enabled = false }
            runCatching { le.release() }
            Log.d(TAG, "Released LoudnessEnhancer effect for session $currentSessionId")
        }
        loudnessEnhancer = null
        currentSessionId = -1
    }
}
