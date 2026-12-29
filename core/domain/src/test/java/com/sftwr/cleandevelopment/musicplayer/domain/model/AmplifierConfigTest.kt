package com.sftwr.cleandevelopment.musicplayer.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AmplifierConfigTest {

    @Test
    fun clampedGainPercent_clampsValuesWithinValidRange() {
        val negativeGain = AmplifierConfig(enabled = true, gainPercent = -20f)
        assertEquals(0f, negativeGain.clampedGainPercent, 0.001f)

        val excessiveGain = AmplifierConfig(enabled = true, gainPercent = 150f)
        assertEquals(100f, excessiveGain.clampedGainPercent, 0.001f)

        val validGain = AmplifierConfig(enabled = true, gainPercent = 45.5f)
        assertEquals(45.5f, validGain.clampedGainPercent, 0.001f)
    }

    @Test
    fun gainMb_calculatesTargetMillibelsCorrectly() {
        val zeroGain = AmplifierConfig(enabled = true, gainPercent = 0f)
        assertEquals(0, zeroGain.gainMb)

        val thirtyPercentGain = AmplifierConfig(enabled = true, gainPercent = 30f)
        assertEquals(300, thirtyPercentGain.gainMb)

        val maxGain = AmplifierConfig(enabled = true, gainPercent = 100f)
        assertEquals(1000, maxGain.gainMb)
    }
}
