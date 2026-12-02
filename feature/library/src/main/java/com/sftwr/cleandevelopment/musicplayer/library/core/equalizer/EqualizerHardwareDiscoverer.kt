package com.sftwr.cleandevelopment.musicplayer.library.core.equalizer

import android.media.audiofx.Equalizer
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerBand
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset

/**
 * Discovers and queries hardware capabilities on native [Equalizer] instances.
 */
object EqualizerHardwareDiscoverer {

    /**
     * Discovers and retrieves frequency bands supported by hardware, or provides default configuration.
     */
    fun getHardwareBands(equalizer: Equalizer?): List<EqualizerBand> {
        val eq = equalizer ?: return EqualizerPreset.DEFAULT_BANDS
        return runCatching {
            val bandCount = eq.numberOfBands
            val range = eq.bandLevelRange
            val minMb: Short = if (range != null && range.size >= 2) range[0] else (-1500).toShort()
            val maxMb: Short = if (range != null && range.size >= 2) range[1] else 1500.toShort()

            (0 until bandCount).map { bandIdx ->
                val shortIdx = bandIdx.toShort()
                val centerHz = eq.getCenterFreq(shortIdx) / 1000
                val formattedLabel = EqualizerFrequencyFormatter.formatFrequency(centerHz)
                val currentLevel = eq.getBandLevel(shortIdx)

                EqualizerBand(
                    index = shortIdx,
                    centerFreqHz = centerHz,
                    label = formattedLabel,
                    minLevelMb = minMb,
                    maxLevelMb = maxMb,
                    currentLevelMb = currentLevel,
                )
            }
        }.getOrDefault(EqualizerPreset.DEFAULT_BANDS)
    }

    /**
     * Discovers presets supported by native hardware combined with standard presets.
     */
    fun getHardwarePresets(equalizer: Equalizer?): List<EqualizerPreset> {
        val eq = equalizer ?: return EqualizerPreset.DEFAULT_PRESETS
        return runCatching {
            val presetCount = eq.numberOfPresets
            if (presetCount <= 0) return EqualizerPreset.DEFAULT_PRESETS

            (0 until presetCount).map { presetIdx ->
                val shortIdx = presetIdx.toShort()
                EqualizerPreset.fromId(shortIdx)
            }
        }.getOrDefault(EqualizerPreset.DEFAULT_PRESETS)
    }
}
