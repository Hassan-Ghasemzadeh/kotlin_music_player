package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.util

import org.junit.Assert.assertEquals
import org.junit.Test

class WaveformScrollHelperTest {

    private val totalDurationMs = 100_000L // 100 seconds
    private val viewportWidth = 1000f

    @Test
    fun `calculateTargetMsFromTap at 1_0x zoom LTR maps viewport coordinates to full track duration`() {
        val zoom = 1.0f

        // Start scroll offset (0.0f)
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.0f, false, viewportWidth))
        assertEquals(50_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.0f, false, viewportWidth))
        assertEquals(100_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.0f, false, viewportWidth))

        // Middle scroll offset (0.5f) - scroll offset has no effect at 1.0x zoom
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.5f, false, viewportWidth))
        assertEquals(50_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.5f, false, viewportWidth))
        assertEquals(100_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.5f, false, viewportWidth))

        // End scroll offset (1.0f)
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 1.0f, false, viewportWidth))
        assertEquals(50_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 1.0f, false, viewportWidth))
        assertEquals(100_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 1.0f, false, viewportWidth))
    }

    @Test
    fun `calculateTargetMsFromTap at 1_0x zoom RTL maps viewport coordinates inversely`() {
        val zoom = 1.0f

        // Start scroll offset (0.0f)
        assertEquals(100_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.0f, true, viewportWidth))
        assertEquals(50_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.0f, true, viewportWidth))
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.0f, true, viewportWidth))

        // Middle scroll offset (0.5f)
        assertEquals(100_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.5f, true, viewportWidth))
        assertEquals(50_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.5f, true, viewportWidth))
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.5f, true, viewportWidth))

        // End scroll offset (1.0f)
        assertEquals(100_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 1.0f, true, viewportWidth))
        assertEquals(50_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 1.0f, true, viewportWidth))
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 1.0f, true, viewportWidth))
    }

    @Test
    fun `calculateTargetMsFromTap at 5_0x zoom LTR maps visible window correctly at start, middle, and end scroll offsets`() {
        val zoom = 5.0f // visibleSpan = 0.2, maxStartFraction = 0.8

        // Start scroll offset (0.0f) -> visible window: 0%..20% (0s..20s)
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.0f, false, viewportWidth))
        assertEquals(10_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.0f, false, viewportWidth))
        assertEquals(20_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.0f, false, viewportWidth))

        // Middle scroll offset (0.5f) -> visible window: 40%..60% (40s..60s)
        assertEquals(40_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.5f, false, viewportWidth))
        assertEquals(50_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.5f, false, viewportWidth))
        assertEquals(60_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.5f, false, viewportWidth))

        // End scroll offset (1.0f) -> visible window: 80%..100% (80s..100s)
        assertEquals(80_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 1.0f, false, viewportWidth))
        assertEquals(90_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 1.0f, false, viewportWidth))
        assertEquals(100_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 1.0f, false, viewportWidth))
    }

    @Test
    fun `calculateTargetMsFromTap at 5_0x zoom RTL maps visible window correctly at start, middle, and end scroll offsets`() {
        val zoom = 5.0f // visibleSpan = 0.2, maxStartFraction = 0.8

        // Start scroll offset (0.0f) -> visible window: 0%..20% (0s..20s)
        assertEquals(20_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.0f, true, viewportWidth))
        assertEquals(10_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.0f, true, viewportWidth))
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.0f, true, viewportWidth))

        // Middle scroll offset (0.5f) -> visible window: 40%..60% (40s..60s)
        assertEquals(60_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.5f, true, viewportWidth))
        assertEquals(50_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.5f, true, viewportWidth))
        assertEquals(40_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.5f, true, viewportWidth))

        // End scroll offset (1.0f) -> visible window: 80%..100% (80s..100s)
        assertEquals(100_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 1.0f, true, viewportWidth))
        assertEquals(90_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 1.0f, true, viewportWidth))
        assertEquals(80_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 1.0f, true, viewportWidth))
    }

    @Test
    fun `calculateTargetMsFromTap handles edge cases and invalid parameters safely`() {
        // Zero or negative totalDurationMs
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(500f, 0L, 5.0f, 0.5f, false, viewportWidth))
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(500f, -1000L, 5.0f, 0.5f, false, viewportWidth))

        // Zero or negative viewportWidth
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, 5.0f, 0.5f, false, 0f))
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, 5.0f, 0.5f, false, -100f))

        // NaN inputs
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(Float.NaN, totalDurationMs, 5.0f, 0.5f, false, viewportWidth))
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, Float.NaN, 0.5f, false, viewportWidth))
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, 5.0f, Float.NaN, false, viewportWidth))
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, 5.0f, 0.5f, false, Float.NaN))

        // Out of bounds tap coordinates clamp to 0..totalDurationMs
        assertEquals(40_000L, WaveformScrollHelper.calculateTargetMsFromTap(-200f, totalDurationMs, 5.0f, 0.5f, false, viewportWidth))
        assertEquals(60_000L, WaveformScrollHelper.calculateTargetMsFromTap(1500f, totalDurationMs, 5.0f, 0.5f, false, viewportWidth))
    }
}
