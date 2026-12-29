package com.sftwr.cleandevelopment.musicplayer.domain.model

import kotlin.math.ln

/**
 * Represents a single frequency band of the audio equalizer.
 *
 * @property index Zero-based index of the band (0..N-1).
 * @property centerFreqHz Center frequency of the band in Hertz.
 * @property label Formatted frequency label for UI display.
 * @property minLevelMb Minimum supported level in millibels (typically -1500 mB = -15 dB).
 * @property maxLevelMb Maximum supported level in millibels (typically +1500 mB = +15 dB).
 * @property currentLevelMb Active level for this band in millibels.
 */
data class EqualizerBand(
    val index: Short,
    val centerFreqHz: Int,
    val label: String,
    val minLevelMb: Short = -1500,
    val maxLevelMb: Short = 1500,
    val currentLevelMb: Short = 0
)

/**
 * Represents an equalizer preset configuration (e.g. Normal, Pop, Rock, Custom).
 *
 * @property id Identifier for the preset (-1 for Custom, 0..N for standard or hardware presets).
 * @property displayName Human-readable name of the preset.
 * @property bandLevels Map of band index to gain level in millibels.
 */
enum class EqualizerPreset(
    val id: Short,
    val displayName: String,
    val bandLevels: Map<Short, Short> = emptyMap()
) {
    OFF(-2, "Off", emptyMap()),
    CUSTOM(-1, "Custom", emptyMap()),
    FLAT(1, "Flat", mapOf(0.toShort() to 0, 1.toShort() to 0, 2.toShort() to 0, 3.toShort() to 0, 4.toShort() to 0)),
    BASS_BOOSTER(2, "Bass Booster", mapOf(0.toShort() to 700, 1.toShort() to 500, 2.toShort() to 200, 3.toShort() to 0, 4.toShort() to 0)),
    TREBLE_BOOSTER(3, "Treble Booster", mapOf(0.toShort() to 0, 1.toShort() to 0, 2.toShort() to 200, 3.toShort() to 500, 4.toShort() to 700)),
    ROCK(4, "Rock", mapOf(0.toShort() to 600, 1.toShort() to 300, 2.toShort() to -200, 3.toShort() to 400, 4.toShort() to 600)),
    POP(5, "Pop", mapOf(0.toShort() to -100, 1.toShort() to 300, 2.toShort() to 500, 3.toShort() to 200, 4.toShort() to -200)),
    JAZZ(6, "Jazz", mapOf(0.toShort() to 400, 1.toShort() to 200, 2.toShort() to -200, 3.toShort() to 200, 4.toShort() to 500)),
    CLASSICAL(7, "Classical", mapOf(0.toShort() to 500, 1.toShort() to 300, 2.toShort() to -200, 3.toShort() to 400, 4.toShort() to 400)),
    VOCAL(8, "Vocal", mapOf(0.toShort() to -200, 1.toShort() to 100, 2.toShort() to 600, 3.toShort() to 400, 4.toShort() to -100)),
    ELECTRONIC(9, "Electronic", mapOf(0.toShort() to 600, 1.toShort() to 400, 2.toShort() to 0, 3.toShort() to 300, 4.toShort() to 600)),
    DANCE(10, "Dance", mapOf(0.toShort() to 800, 1.toShort() to 500, 2.toShort() to 100, 3.toShort() to 300, 4.toShort() to 0)),
    HIP_HOP(11, "Hip-Hop", mapOf(0.toShort() to 700, 1.toShort() to 500, 2.toShort() to 100, 3.toShort() to 300, 4.toShort() to 500)),
    ACOUSTIC(12, "Acoustic", mapOf(0.toShort() to 400, 1.toShort() to 300, 2.toShort() to 200, 3.toShort() to 300, 4.toShort() to 400));

    companion object {
        const val CUSTOM_PRESET_ID: Short = -1
        const val CUSTOM_PRESET_NAME = "Custom"

        val SUPPORTED_BAND_COUNTS = listOf(5, 10, 16, 24)

        val DEFAULT_PRESETS: List<EqualizerPreset> = entries.filter { it != OFF && it != CUSTOM }

        val DEFAULT_BANDS_5 = listOf(
            EqualizerBand(0, 60, "60Hz"),
            EqualizerBand(1, 230, "230Hz"),
            EqualizerBand(2, 910, "910Hz"),
            EqualizerBand(3, 3600, "3.6kHz"),
            EqualizerBand(4, 14000, "14kHz")
        )

        val DEFAULT_BANDS_10 = listOf(
            EqualizerBand(0, 31, "31Hz"),
            EqualizerBand(1, 62, "62Hz"),
            EqualizerBand(2, 125, "125Hz"),
            EqualizerBand(3, 250, "250Hz"),
            EqualizerBand(4, 500, "500Hz"),
            EqualizerBand(5, 1000, "1kHz"),
            EqualizerBand(6, 2000, "2kHz"),
            EqualizerBand(7, 4000, "4kHz"),
            EqualizerBand(8, 8000, "8kHz"),
            EqualizerBand(9, 16000, "16kHz")
        )

        val DEFAULT_BANDS_16 = listOf(
            EqualizerBand(0, 25, "25Hz"),
            EqualizerBand(1, 40, "40Hz"),
            EqualizerBand(2, 63, "63Hz"),
            EqualizerBand(3, 100, "100Hz"),
            EqualizerBand(4, 160, "160Hz"),
            EqualizerBand(5, 250, "250Hz"),
            EqualizerBand(6, 400, "400Hz"),
            EqualizerBand(7, 630, "630Hz"),
            EqualizerBand(8, 1000, "1kHz"),
            EqualizerBand(9, 1600, "1.6kHz"),
            EqualizerBand(10, 2500, "2.5kHz"),
            EqualizerBand(11, 4000, "4kHz"),
            EqualizerBand(12, 6300, "6.3kHz"),
            EqualizerBand(13, 10000, "10kHz"),
            EqualizerBand(14, 14000, "14kHz"),
            EqualizerBand(15, 18000, "18kHz")
        )

        val DEFAULT_BANDS_24 = listOf(
            EqualizerBand(0, 20, "20Hz"),
            EqualizerBand(1, 31, "31Hz"),
            EqualizerBand(2, 50, "50Hz"),
            EqualizerBand(3, 80, "80Hz"),
            EqualizerBand(4, 125, "125Hz"),
            EqualizerBand(5, 200, "200Hz"),
            EqualizerBand(6, 315, "315Hz"),
            EqualizerBand(7, 500, "500Hz"),
            EqualizerBand(8, 800, "800Hz"),
            EqualizerBand(9, 1250, "1.25kHz"),
            EqualizerBand(10, 2000, "2kHz"),
            EqualizerBand(11, 3150, "3.15kHz"),
            EqualizerBand(12, 4500, "4.5kHz"),
            EqualizerBand(13, 6000, "6kHz"),
            EqualizerBand(14, 8000, "8kHz"),
            EqualizerBand(15, 10000, "10kHz"),
            EqualizerBand(16, 12000, "12kHz"),
            EqualizerBand(17, 14000, "14kHz"),
            EqualizerBand(18, 16000, "16kHz"),
            EqualizerBand(19, 17500, "17.5kHz"),
            EqualizerBand(20, 18500, "18.5kHz"),
            EqualizerBand(21, 19500, "19.5kHz"),
            EqualizerBand(22, 20500, "20.5kHz"),
            EqualizerBand(23, 22000, "22kHz")
        )

        val DEFAULT_BANDS = DEFAULT_BANDS_5

        fun getBandsForCount(count: Int): List<EqualizerBand> {
            return when (count) {
                10 -> DEFAULT_BANDS_10
                16 -> DEFAULT_BANDS_16
                24 -> DEFAULT_BANDS_24
                else -> DEFAULT_BANDS_5
            }
        }

        fun fromName(name: String?): EqualizerPreset {
            if (name.isNullOrBlank()) return FLAT
            val normalized = name.trim().replace(" ", "_").uppercase()
            if (normalized == "NORMAL") return FLAT
            return entries.find {
                it.name == normalized ||
                it.displayName.equals(name, ignoreCase = true) ||
                it.name.equals(name, ignoreCase = true)
            } ?: FLAT
        }

        fun fromId(id: Short): EqualizerPreset {
            if (id == 0.toShort()) return FLAT
            return entries.find { it.id == id } ?: FLAT
        }
    }
}

/**
 * Maps a preset's frequency gain curve to a target band count (5, 10, 16, or 24 bands).
 */
fun EqualizerPreset.getBandsForCount(count: Int): List<EqualizerBand> {
    val templateBands = EqualizerPreset.getBandsForCount(count)
    if (this == EqualizerPreset.OFF || this == EqualizerPreset.FLAT || bandLevels.isEmpty()) {
        return templateBands
    }

    val ref5Bands = EqualizerPreset.DEFAULT_BANDS_5
    val refPairs = ref5Bands.map { refBand ->
        val gain = bandLevels[refBand.index] ?: 0.toShort()
        refBand.centerFreqHz to gain
    }

    return templateBands.map { targetBand ->
        val interpolatedGain = interpolateGainFromPairs(targetBand.centerFreqHz, refPairs)
        targetBand.copy(currentLevelMb = interpolatedGain)
    }
}

/**
 * Interpolates gains from existing band levels to a target band count.
 */
fun adaptBandsToCount(currentBands: List<EqualizerBand>, targetCount: Int): List<EqualizerBand> {
    val targetTemplate = EqualizerPreset.getBandsForCount(targetCount)
    if (currentBands.isEmpty()) return targetTemplate
    if (currentBands.size == targetCount) return currentBands

    val sourcePairs = currentBands.map { it.centerFreqHz to it.currentLevelMb }
    return targetTemplate.map { targetBand ->
        val interpolatedGain = interpolateGainFromPairs(targetBand.centerFreqHz, sourcePairs)
        targetBand.copy(currentLevelMb = interpolatedGain)
    }
}

internal fun interpolateGainFromPairs(targetHz: Int, pairs: List<Pair<Int, Short>>): Short {
    if (pairs.isEmpty()) return 0
    val sorted = pairs.sortedBy { it.first }
    val hz = targetHz.toDouble()

    if (hz <= sorted.first().first) return sorted.first().second
    if (hz >= sorted.last().first) return sorted.last().second

    for (i in 0 until sorted.lastIndex) {
        val (f0Hz, g0Short) = sorted[i]
        val (f1Hz, g1Short) = sorted[i + 1]
        if (targetHz in f0Hz..f1Hz) {
            val f0 = f0Hz.toDouble()
            val f1 = f1Hz.toDouble()
            val g0 = g0Short.toDouble()
            val g1 = g1Short.toDouble()

            val logF0 = ln(f0)
            val logF1 = ln(f1)
            val logHz = ln(hz)

            val ratio = if (logF1 != logF0) (logHz - logF0) / (logF1 - logF0) else 0.0
            val gain = g0 + ratio * (g1 - g0)
            return gain.toInt().coerceIn(-1500, 1500).toShort()
        }
    }
    return 0
}

/**
 * Returns true if the preset is available freely without watching a rewarded ad.
 */
fun EqualizerPreset.isFree(): Boolean =
    this == EqualizerPreset.FLAT || this == EqualizerPreset.OFF || this == EqualizerPreset.CUSTOM

/**
 * Domain model representing the full state of audio equalizer and sound effects.
 *
 * @property isEnabled Whether audio equalizer effect is active.
 * @property currentPresetId Active preset ID (-1 for Custom).
 * @property currentPresetName Active preset display name.
 * @property bandCount Active band count (5, 10, 16, 24).
 * @property bands List of frequency bands and their active gain levels.
 * @property bassBoostStrength Bass Boost effect strength (0..1000).
 * @property virtualizerStrength Virtualizer effect strength (0..1000).
 * @property availablePresets List of selectable presets.
 * @property unlockedPresetId Single currently active/unlocked paid preset ID (null if no paid preset is unlocked).
 * @property unlockedBandCount Single currently active/unlocked paid band count (null if no paid band count is unlocked).
 * @property isBassBoostSupported Whether BassBoost is hardware-supported.
 * @property isVirtualizerSupported Whether Virtualizer is hardware-supported.
 */
data class EqualizerState(
    val isEnabled: Boolean = false,
    val currentPresetId: Short = 1,
    val currentPresetName: String = "Flat",
    val bandCount: Int = 5,
    val bands: List<EqualizerBand> = EqualizerPreset.DEFAULT_BANDS_5,
    val bassBoostStrength: Short = 0,
    val virtualizerStrength: Short = 0,
    val availablePresets: List<EqualizerPreset> = EqualizerPreset.DEFAULT_PRESETS,
    val unlockedPresetId: Short? = null,
    val unlockedBandCount: Int? = null,
    val isBassBoostSupported: Boolean = true,
    val isVirtualizerSupported: Boolean = true,
    val amplifierConfig: AmplifierConfig = AmplifierConfig(),
    val soundBalanceConfig: SoundBalanceConfig = SoundBalanceConfig()
)

/**
 * Returns true if the given preset is unlocked (either free, VIP/ad-free, or the single active unlocked preset).
 */
fun EqualizerState.isPresetUnlocked(preset: EqualizerPreset, isAdFree: Boolean): Boolean {
    if (isAdFree || preset.isFree()) return true
    return preset.id == unlockedPresetId
}

/**
 * Returns true if the band count is free (5 bands).
 */
fun isBandCountFree(count: Int): Boolean = count == 5

/**
 * Returns true if the given band count is unlocked (either free, VIP/ad-free, or the single active unlocked band count).
 */
fun EqualizerState.isBandCountUnlocked(count: Int, isAdFree: Boolean): Boolean {
    if (isAdFree || isBandCountFree(count)) return true
    return count == unlockedBandCount
}

