package com.sftwr.cleandevelopment.musicplayer.library.core.equalizer

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState

/**
 * Applies active [EqualizerState] configurations directly to native Android AudioFX hardware objects.
 */
object EqualizerHardwareApplier {

    private const val TAG = "EqualizerHardwareApplier"

    fun applyStateToHardware(
        state: EqualizerState,
        equalizerEffect: Equalizer?,
        bassBoostEffect: BassBoost?,
        virtualizerEffect: Virtualizer?,
    ) {
        val preset = EqualizerPreset.fromId(state.currentPresetId)

        // Apply to Equalizer
        equalizerEffect?.let { eq ->
            runCatching {
                val shouldEnable = state.isEnabled && preset != EqualizerPreset.OFF
                eq.enabled = shouldEnable
                if (shouldEnable) {
                    val range = eq.bandLevelRange
                    val minMb = range?.get(0)?.toInt() ?: -1500
                    val maxMb = range?.get(1)?.toInt() ?: 1500

                    if (preset == EqualizerPreset.CUSTOM) {
                        state.bands.forEach { band ->
                            if (band.index in 0 until eq.numberOfBands) {
                                val clampedLevel = band.currentLevelMb.toInt().coerceIn(minMb, maxMb).toShort()
                                eq.setBandLevel(band.index, clampedLevel)
                            }
                        }
                    } else if (preset.id >= 0 && preset.id < eq.numberOfPresets) {
                        val hwResult = runCatching { eq.usePreset(preset.id) }
                        if (hwResult.isFailure && preset.bandLevels.isNotEmpty()) {
                            preset.bandLevels.forEach { (bandIdx, level) ->
                                if (bandIdx in 0 until eq.numberOfBands) {
                                    val clampedLevel = level.toInt().coerceIn(minMb, maxMb).toShort()
                                    eq.setBandLevel(bandIdx, clampedLevel)
                                }
                            }
                        }
                    } else if (preset.bandLevels.isNotEmpty()) {
                        preset.bandLevels.forEach { (bandIdx, level) ->
                            if (bandIdx in 0 until eq.numberOfBands) {
                                val clampedLevel = level.toInt().coerceIn(minMb, maxMb).toShort()
                                eq.setBandLevel(bandIdx, clampedLevel)
                            }
                        }
                    } else {
                        state.bands.forEach { band ->
                            if (band.index in 0 until eq.numberOfBands) {
                                val clampedLevel = band.currentLevelMb.toInt().coerceIn(minMb, maxMb).toShort()
                                eq.setBandLevel(band.index, clampedLevel)
                            }
                        }
                    }
                }
            }.onFailure { e ->
                Log.e(TAG, "Error applying Equalizer hardware settings: ${e.message}")
            }
        }

        // Apply to BassBoost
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

        // Apply to Virtualizer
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
