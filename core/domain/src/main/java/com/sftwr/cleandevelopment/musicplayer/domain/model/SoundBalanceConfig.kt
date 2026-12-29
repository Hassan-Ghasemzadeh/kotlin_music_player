package com.sftwr.cleandevelopment.musicplayer.domain.model

/**
 * Immutable value object representing stereo channel sound balance configuration.
 *
 * @property enabled Whether sound balance adjustment is enabled.
 * @property balance Balance ratio from -1.0f (full Left) to 0.0f (Center) to +1.0f (full Right).
 *                   Automatically clamped to [-1f..1f].
 */
data class SoundBalanceConfig(
    val enabled: Boolean = false,
    val balance: Float = 0f
) {
    val clampedBalance: Float = balance.coerceIn(-1f, 1f)

    /**
     * Computes the volume multiplier for the Left channel (0.0f to 1.0f).
     */
    val leftVolumeMultiplier: Float
        get() = if (clampedBalance > 0f) (1f - clampedBalance).coerceIn(0f, 1f) else 1f

    /**
     * Computes the volume multiplier for the Right channel (0.0f to 1.0f).
     */
    val rightVolumeMultiplier: Float
        get() = if (clampedBalance < 0f) (1f + clampedBalance).coerceIn(0f, 1f) else 1f

    /**
     * Effective Left volume multiplier considering enabled state.
     */
    val effectiveLeft: Float
        get() = if (enabled) leftVolumeMultiplier else 1f

    /**
     * Effective Right volume multiplier considering enabled state.
     */
    val effectiveRight: Float
        get() = if (enabled) rightVolumeMultiplier else 1f

    companion object {
        const val CENTER_BALANCE = 0f
        const val FULL_LEFT = -1f
        const val FULL_RIGHT = 1f
    }
}
