package com.sftwr.cleandevelopment.musicplayer.library.core.soundbalance

import android.util.Log
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundBalanceConfig
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/**
 * Sound balance engine managing per-channel stereo volume adjustment cleanly without breaking AudioAttributes or focus.
 */
@Singleton
class SoundBalanceAudioEngine @Inject constructor(
    private val playerControllerProvider: Provider<PlayerController>
) {
    companion object {
        private const val TAG = "SoundBalanceAudioEngine"
    }

    private var currentSessionId: Int = -1
    private var activeConfig: SoundBalanceConfig = SoundBalanceConfig()

    /**
     * Applies stereo channel sound balance [config] to the active audio output backend.
     */
    @Synchronized
    fun applyConfig(sessionId: Int, config: SoundBalanceConfig): AudioEffectResult<Unit> {
        activeConfig = config
        currentSessionId = sessionId

        return runCatching {
            val left = config.effectiveLeft
            val right = config.effectiveRight
            Log.d(TAG, "Applying sound balance: enabled=${config.enabled}, balance=${config.clampedBalance}, L=$left, R=$right")

            // Delegate stereo channel balance cleanly to PlayerController if supported
            playerControllerProvider.get().setStereoVolumeBalance(left, right)
            AudioEffectResult.Success(Unit)
        }.getOrElse { e ->
            Log.w(TAG, "Stereo sound balance warning/error: ${e.message}", e)
            AudioEffectResult.Error.HardwareFailure(e, e.message ?: "Failed to apply stereo balance")
        }
    }

    @Synchronized
    fun release() {
        runCatching {
            playerControllerProvider.get().setStereoVolumeBalance(1.0f, 1.0f)
        }
        currentSessionId = -1
    }
}
