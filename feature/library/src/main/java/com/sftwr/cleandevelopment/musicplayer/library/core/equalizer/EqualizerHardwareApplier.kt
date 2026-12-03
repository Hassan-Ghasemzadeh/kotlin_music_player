package com.sftwr.cleandevelopment.musicplayer.library.core.equalizer

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState
import com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect.EqGainInterpolator

/**
 * Applies active [EqualizerState] configurations directly to native Android AudioFX hardware and DSP objects.
 */
object EqualizerHardwareApplier {

    private const val TAG = "EqualizerHardwareApplier"

    fun applyStateToHardware(
        state: EqualizerState,
        equalizerEffect: Equalizer?,
        bassBoostEffect: BassBoost?,
        virtualizerEffect: Virtualizer?,
        dynamicsProcessingEffect: DynamicsProcessing? = null
    ) {
        val preset = EqualizerPreset.fromId(state.currentPresetId)
        val shouldEnable = state.isEnabled && preset != EqualizerPreset.OFF

        // 1. Apply to DynamicsProcessing (API 28+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && dynamicsProcessingEffect != null) {
            runCatching {
                val dp = dynamicsProcessingEffect
                if (shouldEnable) {
                    val bandCount = state.bands.size
                    val eq = DynamicsProcessing.Eq(true, true, bandCount)
                    for (i in 0 until bandCount) {
                        val band = state.bands[i]
                        val gainDb = band.currentLevelMb / 100f
                        val eqBand = DynamicsProcessing.EqBand(true, band.centerFreqHz.toFloat(), gainDb)
                        eq.setBand(i, eqBand)
                    }
                    dp.setPostEqAllChannelsTo(eq)
                    dp.enabled = true
                } else {
                    dp.enabled = false
                }
            }.onFailure { e ->
                Log.e(TAG, "Error applying DynamicsProcessing hardware settings: ${e.message}")
            }
        }

        // 2. Apply to Equalizer
        equalizerEffect?.let { eq ->
            runCatching {
                eq.enabled = shouldEnable
                if (shouldEnable) {
                    val range = eq.bandLevelRange
                    val minMb = range?.get(0)?.toInt() ?: -1500
                    val maxMb = range?.get(1)?.toInt() ?: 1500

                    for (b in 0 until eq.numberOfBands) {
                        val shortIdx = b.toShort()
                        val centerHz = eq.getCenterFreq(shortIdx) / 1000
                        val interpolatedGain = EqGainInterpolator.interpolateBandGainMb(centerHz, state.bands)
                        val clampedLevel = interpolatedGain.toInt().coerceIn(minMb, maxMb).toShort()
                        eq.setBandLevel(shortIdx, clampedLevel)
                    }
                }
            }.onFailure { e ->
                Log.e(TAG, "Error applying Equalizer hardware settings: ${e.message}")
            }
        }

        // 3. Apply to BassBoost
        bassBoostEffect?.let { bb ->
            runCatching {
                val shouldEnable = state.isEnabled && state.bassBoostStrength > 0
                bb.enabled = shouldEnable
                if (shouldEnable && bb.strengthSupported) {
                    bb.setStrength(state.bassBoostStrength.coerceIn(0, 1000))
                }
            }.onFailure { e ->
                Log.e(TAG, "Error applying BassBoost hardware settings: ${e.message}")
            }
        }

        // 4. Apply to Virtualizer
        virtualizerEffect?.let { virt ->
            runCatching {
                val shouldEnable = state.isEnabled && state.virtualizerStrength > 0
                virt.enabled = shouldEnable
                if (shouldEnable && virt.strengthSupported) {
                    virt.setStrength(state.virtualizerStrength.coerceIn(0, 1000))
                }
            }.onFailure { e ->
                Log.e(TAG, "Error applying Virtualizer hardware settings: ${e.message}")
            }
        }
    }
}
