package com.sftwr.cleandevelopment.musicplayer.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SoundBalanceConfigTest {

    @Test
    fun clampedBalance_clampsValuesWithinValidRange() {
        val negativeOverflow = SoundBalanceConfig(enabled = true, balance = -2.5f)
        assertEquals(-1.0f, negativeOverflow.clampedBalance, 0.001f)

        val positiveOverflow = SoundBalanceConfig(enabled = true, balance = 3.0f)
        assertEquals(1.0f, positiveOverflow.clampedBalance, 0.001f)

        val validBalance = SoundBalanceConfig(enabled = true, balance = -0.4f)
        assertEquals(-0.4f, validBalance.clampedBalance, 0.001f)
    }

    @Test
    fun channelMultipliers_calculateLeftAndRightVolumeCorrectly() {
        // Center balance (0.0f)
        val center = SoundBalanceConfig(enabled = true, balance = 0.0f)
        assertEquals(1.0f, center.leftVolumeMultiplier, 0.001f)
        assertEquals(1.0f, center.rightVolumeMultiplier, 0.001f)
        assertEquals(1.0f, center.effectiveLeft, 0.001f)
        assertEquals(1.0f, center.effectiveRight, 0.001f)

        // Full Left (-1.0f)
        val fullLeft = SoundBalanceConfig(enabled = true, balance = -1.0f)
        assertEquals(1.0f, fullLeft.leftVolumeMultiplier, 0.001f)
        assertEquals(0.0f, fullLeft.rightVolumeMultiplier, 0.001f)
        assertEquals(1.0f, fullLeft.effectiveLeft, 0.001f)
        assertEquals(0.0f, fullLeft.effectiveRight, 0.001f)

        // Full Right (+1.0f)
        val fullRight = SoundBalanceConfig(enabled = true, balance = 1.0f)
        assertEquals(0.0f, fullRight.leftVolumeMultiplier, 0.001f)
        assertEquals(1.0f, fullRight.rightVolumeMultiplier, 0.001f)
        assertEquals(0.0f, fullRight.effectiveLeft, 0.001f)
        assertEquals(1.0f, fullRight.effectiveRight, 0.001f)

        // Partial Left (-0.3f) -> Left 1.0, Right 0.7
        val partialLeft = SoundBalanceConfig(enabled = true, balance = -0.3f)
        assertEquals(1.0f, partialLeft.leftVolumeMultiplier, 0.001f)
        assertEquals(0.7f, partialLeft.rightVolumeMultiplier, 0.001f)

        // Disabled state resets effective channels to 1.0f
        val disabledFullLeft = SoundBalanceConfig(enabled = false, balance = -1.0f)
        assertEquals(1.0f, disabledFullLeft.effectiveLeft, 0.001f)
        assertEquals(1.0f, disabledFullLeft.effectiveRight, 0.001f)
    }
}
