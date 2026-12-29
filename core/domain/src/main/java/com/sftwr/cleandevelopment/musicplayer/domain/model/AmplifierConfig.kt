package com.sftwr.cleandevelopment.musicplayer.domain.model

/**
 * Immutable value object representing the configuration of the audio amplifier (LoudnessEnhancer).
 *
 * @property enabled Whether the amplifier enhancement is enabled.
 * @property gainPercent Gain percentage from 0.0% to 100.0%. Automatically clamped to [0f..100f].
 */
data class AmplifierConfig(
    val enabled: Boolean = false,
    val gainPercent: Float = 0f
) {
    val clampedGainPercent: Float = gainPercent.coerceIn(0f, 100f)

    /**
     * Converts the clamped gain percentage (0%..100%) to a target gain in millibels (0 mB..1000 mB).
     */
    val gainMb: Int get() = (clampedGainPercent / 100f * MAX_GAIN_MB).toInt().coerceIn(MIN_GAIN_MB, MAX_GAIN_MB)

    companion object {
        const val MIN_GAIN_MB = 0
        const val MAX_GAIN_MB = 1000
    }
}
