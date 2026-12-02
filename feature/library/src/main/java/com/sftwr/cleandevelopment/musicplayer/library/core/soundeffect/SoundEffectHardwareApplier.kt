package com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect

import android.media.audiofx.PresetReverb
import android.os.Build
import android.util.Log
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundEffectState

/**
 * Applies current active [SoundEffectState] and DSP profile scaled by intensity to native AudioFX instances.
 */
object SoundEffectHardwareApplier {

    private const val TAG = "SoundEffectHardwareApplier"

    fun applyStateToHardware(
        state: SoundEffectState,
        sessionHolder: SoundEffectSessionHolder,
        onReattachRequired: (Int) -> Unit,
        onReleaseRequired: () -> Unit,
    ) {
        val isEnabled = state.isEnabled
        val intensity = state.volumeOrBoost.coerceIn(0f, 1f)
        val effect = state.currentEffect

        if (!isEnabled) {
            onReleaseRequired()
            return
        }

        if (!sessionHolder.hasActiveEffects() && sessionHolder.lastSessionId > 0) {
            onReattachRequired(sessionHolder.lastSessionId)
            return
        }

        val dspProfile = DspProfile.forEffect(effect)

        // 1. Apply to Equalizer
        sessionHolder.equalizer?.let { eq ->
            runCatching {
                eq.enabled = true
                val bandCount = eq.numberOfBands
                val range = eq.bandLevelRange
                val minMb = range?.get(0)?.toInt() ?: -1500
                val maxMb = range?.get(1)?.toInt() ?: 1500

                for (b in 0 until bandCount) {
                    val shortIdx = b.toShort()
                    val centerHz = runCatching { eq.getCenterFreq(shortIdx) / 1000 }.getOrDefault(1000)
                    val targetGainMb = EqGainInterpolator.interpolateEqGainMb(centerHz, dspProfile.refEqGainsMb)
                    val scaledGainMb = (targetGainMb * intensity).toInt().coerceIn(minMb, maxMb).toShort()
                    eq.setBandLevel(shortIdx, scaledGainMb)
                }
            }.onFailure { e ->
                Log.e(TAG, "Error applying Equalizer for effect ${effect.name}: ${e.message}")
            }
        }

        // 2. Apply to BassBoost
        sessionHolder.bassBoost?.let { bb ->
            runCatching {
                val isSupported = runCatching { bb.strengthSupported }.getOrDefault(false)
                if (isSupported && dspProfile.targetBassBoost > 0) {
                    val strength = (dspProfile.targetBassBoost * intensity).toInt().coerceIn(0, 1000).toShort()
                    bb.setStrength(strength)
                    bb.enabled = true
                } else {
                    bb.enabled = false
                }
            }.onFailure { e ->
                Log.e(TAG, "Error applying BassBoost for effect ${effect.name}: ${e.message}")
                runCatching { bb.enabled = false }
            }
        }

        // 3. Apply to Virtualizer
        sessionHolder.virtualizer?.let { virt ->
            runCatching {
                val isSupported = runCatching { virt.strengthSupported }.getOrDefault(false)
                if (isSupported && dspProfile.targetVirtualizer > 0) {
                    val strength = (dspProfile.targetVirtualizer * intensity).toInt().coerceIn(0, 1000).toShort()
                    virt.setStrength(strength)
                    virt.enabled = true
                } else {
                    virt.enabled = false
                }
            }.onFailure { e ->
                Log.e(TAG, "Error applying Virtualizer for effect ${effect.name}: ${e.message}")
                runCatching { virt.enabled = false }
            }
        }

        // 4. Apply to LoudnessEnhancer (API 19+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            sessionHolder.loudnessEnhancer?.let { le ->
                runCatching {
                    if (dspProfile.targetLoudnessGainMb > 0) {
                        val gainMb = (dspProfile.targetLoudnessGainMb * intensity).toInt().coerceIn(0, 2000)
                        le.setTargetGain(gainMb)
                        le.enabled = true
                    } else {
                        le.enabled = false
                    }
                }.onFailure { e ->
                    Log.e(TAG, "Error applying LoudnessEnhancer for effect ${effect.name}: ${e.message}")
                    runCatching { le.enabled = false }
                }
            }
        }

        // 5. Apply to PresetReverb
        sessionHolder.presetReverb?.let { rev ->
            runCatching {
                if (dspProfile.targetReverbPreset != PresetReverb.PRESET_NONE) {
                    runCatching { rev.preset = dspProfile.targetReverbPreset }
                        .onFailure {
                            Log.w(TAG, "Reverb preset ${dspProfile.targetReverbPreset} unsupported, falling back to SMALLROOM")
                            runCatching { rev.preset = PresetReverb.PRESET_SMALLROOM }
                        }
                    rev.enabled = true
                } else {
                    rev.enabled = false
                }
            }.onFailure { e ->
                Log.e(TAG, "Error applying PresetReverb for effect ${effect.name}: ${e.message}")
                runCatching { rev.enabled = false }
            }
        }
    }
}
