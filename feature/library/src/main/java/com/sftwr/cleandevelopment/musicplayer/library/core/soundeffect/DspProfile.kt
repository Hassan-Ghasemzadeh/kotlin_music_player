package com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect

import android.media.audiofx.PresetReverb
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundEffect

/**
 * Internal DSP contour specification for reference frequencies:
 * 60Hz (sub-bass), 230Hz (low-mid), 910Hz (mid), 3600Hz (upper-mid), 14000Hz (highs).
 */
data class DspProfile(
    val refEqGainsMb: DoubleArray, // 5 reference gains in mB (millibels, where 100mB = 1dB)
    val targetBassBoost: Int,      // 0..1000
    val targetVirtualizer: Int,    // 0..1000
    val targetLoudnessGainMb: Int, // 0..2000 mB
    val targetReverbPreset: Short, // PresetReverb PRESET_*
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DspProfile) return false
        return refEqGainsMb.contentEquals(other.refEqGainsMb) &&
                targetBassBoost == other.targetBassBoost &&
                targetVirtualizer == other.targetVirtualizer &&
                targetLoudnessGainMb == other.targetLoudnessGainMb &&
                targetReverbPreset == other.targetReverbPreset
    }

    override fun hashCode(): Int {
        var result = refEqGainsMb.contentHashCode()
        result = 31 * result + targetBassBoost
        result = 31 * result + targetVirtualizer
        result = 31 * result + targetLoudnessGainMb
        result = 31 * result + targetReverbPreset
        return result
    }

    companion object {
        fun forEffect(effect: SoundEffect): DspProfile {
            return when (effect) {
                // Vacuum Tube: Analog saturation feel, low-mid warmth, sub-bass roll-off, soft treble
                SoundEffect.ELECTRONIC_TUBE -> DspProfile(
                    refEqGainsMb = doubleArrayOf(-150.0, 400.0, 150.0, -200.0, -300.0),
                    targetBassBoost = 150,
                    targetVirtualizer = 50,
                    targetLoudnessGainMb = 150,
                    targetReverbPreset = PresetReverb.PRESET_SMALLROOM,
                )

                // 3D Rotation: Spatial/rotational stereo width, clear low-mids, airy treble cues
                SoundEffect.THREE_D_ROTATE -> DspProfile(
                    refEqGainsMb = doubleArrayOf(0.0, -150.0, 200.0, 300.0, 450.0),
                    targetBassBoost = 100,
                    targetVirtualizer = 1000,
                    targetLoudnessGainMb = 100,
                    targetReverbPreset = PresetReverb.PRESET_MEDIUMHALL,
                )

                // Deep Bass: Heavy low-end emphasis with headroom gain protection against clipping
                SoundEffect.TONE_LOW -> DspProfile(
                    refEqGainsMb = doubleArrayOf(700.0, 500.0, -100.0, -200.0, -250.0),
                    targetBassBoost = 950,
                    targetVirtualizer = 50,
                    targetLoudnessGainMb = 0, // 0 gain to protect headroom and avoid clipping
                    targetReverbPreset = PresetReverb.PRESET_NONE,
                )

                // Surround Sound: Multi-channel soundstage, depth scoop + sparkling top-end
                SoundEffect.SURROUND_SOUND -> DspProfile(
                    refEqGainsMb = doubleArrayOf(200.0, -100.0, -200.0, 350.0, 500.0),
                    targetBassBoost = 300,
                    targetVirtualizer = 900,
                    targetLoudnessGainMb = 150,
                    targetReverbPreset = PresetReverb.PRESET_LARGEHALL,
                )

                // Magic Sound: Dynamic V-shape smile curve, spatial width & psychoacoustic shine
                SoundEffect.MAGIC_SOUND -> DspProfile(
                    refEqGainsMb = doubleArrayOf(450.0, 100.0, -150.0, 400.0, 600.0),
                    targetBassBoost = 400,
                    targetVirtualizer = 650,
                    targetLoudnessGainMb = 250,
                    targetReverbPreset = PresetReverb.PRESET_PLATE,
                )

                // Live Treble: Crisp vocal/instrument transients, clean low roll-off, sparkling highs
                SoundEffect.LIVE_TREBLE -> DspProfile(
                    refEqGainsMb = doubleArrayOf(-200.0, -100.0, 250.0, 600.0, 750.0),
                    targetBassBoost = 0,
                    targetVirtualizer = 250,
                    targetLoudnessGainMb = 150,
                    targetReverbPreset = PresetReverb.PRESET_MEDIUMROOM,
                )
            }
        }
    }
}
