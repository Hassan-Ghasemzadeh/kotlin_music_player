package com.sftwr.cleandevelopment.musicplayer.library.core.visualizer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioVisualizerHelperTest {

    @Test
    fun calculateBarCount_computesCorrectCountForDenseSlimBars() {
        val radiusPx = 200f // Circumference = 1256.6px

        // Slim bars with tight gap (thickness 4.2px, min gap 1.89px -> step 6.09px) -> 1256.6 / 6.09 = 206 -> clamped to maxBars (128)
        val denseBarsCount = AudioVisualizerHelper.calculateBarCount(
            ringRadiusPx = radiusPx,
            barThicknessPx = 4.2f,
            minGapPx = 1.89f,
            minBars = 32,
            maxBars = 128,
        )
        assertEquals(128, denseBarsCount)

        // Moderate density (thickness 8px, min gap 5px -> step 13px) -> 1256.6 / 13 = 96
        val moderateBarsCount = AudioVisualizerHelper.calculateBarCount(
            ringRadiusPx = radiusPx,
            barThicknessPx = 8f,
            minGapPx = 5f,
            minBars = 32,
            maxBars = 128,
        )
        assertEquals(96, moderateBarsCount)

        // Thick bars (thickness 14px, min gap 10px -> step 24px) -> 1256.6 / 24 = 52
        val thickerBarsCount = AudioVisualizerHelper.calculateBarCount(
            ringRadiusPx = radiusPx,
            barThicknessPx = 14f,
            minGapPx = 10f,
            minBars = 32,
            maxBars = 128,
        )
        assertEquals(52, thickerBarsCount)

        // Zero / negative radius or thickness guard -> returns minBars
        val zeroRadiusCount = AudioVisualizerHelper.calculateBarCount(
            ringRadiusPx = 0f,
            barThicknessPx = 10f,
            minBars = 32,
            maxBars = 128,
        )
        assertEquals(32, zeroRadiusCount)

        val zeroThicknessCount = AudioVisualizerHelper.calculateBarCount(
            ringRadiusPx = 200f,
            barThicknessPx = 0f,
            minBars = 32,
            maxBars = 128,
        )
        assertEquals(32, zeroThicknessCount)
    }

    @Test
    fun resampleSpectrum_resamplesCorrectlyForDownsamplingAndUpsampling() {
        val input64 = FloatArray(64) { idx -> idx / 63f }

        // Upsampling 64 -> 128
        val output128 = FloatArray(128)
        AudioVisualizerHelper.resampleSpectrum(input64, 64, output128, 128)
        assertEquals(0f, output128[0], 0.001f)
        assertEquals(1f, output128[127], 0.001f)
        assertTrue("Midpoint value should be near 0.5f", (output128[63] >= 0.45f) && (output128[63] <= 0.55f))

        // Downsampling 64 -> 48
        val output48 = FloatArray(48)
        AudioVisualizerHelper.resampleSpectrum(input64, 64, output48, 48)
        assertEquals(0f, output48[0], 0.001f)
        assertEquals(1f, output48[47], 0.001f)

        // 1:1 mapping
        val output64 = FloatArray(64)
        AudioVisualizerHelper.resampleSpectrum(input64, 64, output64, 64)
        for (i in 0 until 64) {
            assertEquals(input64[i], output64[i], 0.0001f)
        }

        // Empty / zero count guard
        val emptyOutput = FloatArray(64) { 0.5f }
        AudioVisualizerHelper.resampleSpectrum(FloatArray(0), 0, emptyOutput, 0)
        assertEquals(0.5f, emptyOutput[0], 0.0001f)
    }

    @Test
    fun processFft_handlesNullOrEmptyArrayGracefully() {
        val outArray = FloatArray(128) { 0.5f }

        AudioVisualizerHelper.processFft(null, 128, outArray)

        for (v in outArray) {
            assertEquals(0f, v, 0.0001f)
        }

        AudioVisualizerHelper.processFft(ByteArray(2), 128, outArray)
        for (v in outArray) {
            assertEquals(0f, v, 0.0001f)
        }
    }

    @Test
    fun processFft_normalizesAndClampsAmplitudes() {
        val bandsCount = 128
        val rawFftBytes = ByteArray(256) { idx -> if ((idx % 2) == 0) 64.toByte() else 32.toByte() }
        val outArray = FloatArray(bandsCount)

        AudioVisualizerHelper.processFft(rawFftBytes, bandsCount, outArray)

        for (i in 0 until bandsCount) {
            val v = outArray[i]
            assertTrue("Value at index $i should be >= 0f", v >= 0f)
            assertTrue("Value at index $i should be <= 1f", v <= 1f)
            assertTrue("Value at index $i should not be NaN", !v.isNaN())
            assertTrue("Value at index $i should not be Infinite", !v.isInfinite())
        }
    }

    @Test
    fun interpolateSpectrum_appliesFastAttackAndControlledDecay() {
        val current = floatArrayOf(0.1f, 0.8f)
        val target = floatArrayOf(0.9f, 0.2f)
        val outArray = FloatArray(2)

        AudioVisualizerHelper.interpolateSpectrum(
            current = current,
            target = target,
            outArray = outArray,
            attackFactor = 0.65f,
            decayFactor = 0.25f,
        )

        // Index 0: Attack (target 0.9 > current 0.1) -> 0.1 + (0.9 - 0.1) * 0.65 = 0.62
        assertEquals(0.62f, outArray[0], 0.001f)

        // Index 1: Decay (target 0.2 < current 0.8) -> 0.8 + (0.2 - 0.8) * 0.25 = 0.65
        assertEquals(0.65f, outArray[1], 0.001f)
    }

    @Test
    fun decayToZero_convergesToRestingStateWithinDecayBudget() {
        val current = FloatArray(128) { 0.8f }
        val outArray = FloatArray(128)

        // Simulate ~15 frames of decay (~250ms at 60fps)
        var buffer = current.copyOf()
        repeat(15) {
            AudioVisualizerHelper.decayToZero(buffer, outArray, decayFactor = 0.25f)
            buffer = outArray.copyOf()
        }

        // All values should converge to 0f cleanly within ~180-250ms
        for (i in 0 until 128) {
            assertEquals("Value at bin $i should converge to 0f after decay", 0f, outArray[i], 0.02f)
        }
    }

    @Test
    fun sanitize_guardsAgainstNaNAndInfinity() {
        assertEquals(0f, AudioVisualizerHelper.sanitize(Float.NaN), 0.0001f)
        assertEquals(0f, AudioVisualizerHelper.sanitize(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(0f, AudioVisualizerHelper.sanitize(Float.NEGATIVE_INFINITY), 0.0001f)
        assertEquals(0.42f, AudioVisualizerHelper.sanitize(0.42f), 0.0001f)
    }
}
