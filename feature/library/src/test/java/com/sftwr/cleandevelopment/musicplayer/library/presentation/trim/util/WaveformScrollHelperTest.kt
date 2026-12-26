package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.util

import com.sftwr.cleandevelopment.musicplayer.model.TrimRange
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
        assertEquals(50_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.5f, true, viewportWidth))
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 1.0f, true, viewportWidth))
    }

    @Test
    fun `calculateTargetMsFromTap at 2_5x zoom LTR maps visible window correctly at start, middle, and end scroll offsets`() {
        val zoom = 2.5f // visibleSpan = 0.4, maxStartFraction = 0.6

        // Start scroll offset (0.0f) -> visible window: 0%..40% (0s..40s)
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.0f, false, viewportWidth))
        assertEquals(20_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.0f, false, viewportWidth))
        assertEquals(40_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.0f, false, viewportWidth))

        // Middle scroll offset (0.5f) -> visible window: 30%..70% (30s..70s)
        assertEquals(30_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.5f, false, viewportWidth))
        assertEquals(50_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.5f, false, viewportWidth))
        assertEquals(70_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.5f, false, viewportWidth))

        // End scroll offset (1.0f) -> visible window: 60%..100% (60s..100s)
        assertEquals(60_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 1.0f, false, viewportWidth))
        assertEquals(80_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 1.0f, false, viewportWidth))
        assertEquals(100_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 1.0f, false, viewportWidth))
    }

    @Test
    fun `calculateTargetMsFromTap at 2_5x zoom RTL maps visible window correctly at start, middle, and end scroll offsets`() {
        val zoom = 2.5f // visibleSpan = 0.4, maxStartFraction = 0.6

        // Start scroll offset (0.0f) -> visible window: 0%..40% (0s..40s)
        assertEquals(40_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.0f, true, viewportWidth))
        assertEquals(20_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.0f, true, viewportWidth))
        assertEquals(0L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.0f, true, viewportWidth))

        // Middle scroll offset (0.5f) -> visible window: 30%..70% (30s..70s)
        assertEquals(70_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 0.5f, true, viewportWidth))
        assertEquals(50_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 0.5f, true, viewportWidth))
        assertEquals(30_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 0.5f, true, viewportWidth))

        // End scroll offset (1.0f) -> visible window: 60%..100% (60s..100s)
        assertEquals(100_000L, WaveformScrollHelper.calculateTargetMsFromTap(0f, totalDurationMs, zoom, 1.0f, true, viewportWidth))
        assertEquals(80_000L, WaveformScrollHelper.calculateTargetMsFromTap(500f, totalDurationMs, zoom, 1.0f, true, viewportWidth))
        assertEquals(60_000L, WaveformScrollHelper.calculateTargetMsFromTap(1000f, totalDurationMs, zoom, 1.0f, true, viewportWidth))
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
    fun `timeToX and calculateTargetMsFromTap form perfect inverse identity in LTR and RTL across zoom levels`() {
        val zooms = listOf(1.0f, 2.5f, 5.0f)
        val scrollFractions = listOf(0.0f, 0.5f, 1.0f)
        val isRtlModes = listOf(false, true)
        val sampleTapXs = listOf(0f, 250f, 500f, 750f, 1000f)

        for (isRtl in isRtlModes) {
            for (zoom in zooms) {
                val contentWidthPx = viewportWidth * zoom
                val maxScrollPx = (contentWidthPx - viewportWidth).coerceAtLeast(0f)

                for (scrollFraction in scrollFractions) {
                    val scrollOffsetPx = scrollFraction * maxScrollPx

                    for (tapX in sampleTapXs) {
                        val mappedMs = WaveformScrollHelper.calculateTargetMsFromTap(
                            tapX = tapX,
                            totalDurationMs = totalDurationMs,
                            zoomLevel = zoom,
                            scrollOffsetFraction = scrollFraction,
                            isRtl = isRtl,
                            contentWidth = viewportWidth
                        )

                        val computedX = WaveformScrollHelper.timeToX(
                            ms = mappedMs,
                            totalDurationMs = totalDurationMs,
                            contentWidthPx = contentWidthPx,
                            scrollOffsetPx = scrollOffsetPx,
                            isRtl = isRtl,
                            viewportWidthPx = viewportWidth
                        )

                        assertEquals("Round-trip parity failed for isRtl=$isRtl zoom=$zoom scrollFraction=$scrollFraction tapX=$tapX", tapX, computedX, 1.0f)
                    }
                }
            }
        }
    }

    @Test
    fun `calculateScrollFractionForPosition and calculateRestartScrollFraction compute accurate viewport centering in LTR and RTL`() {
        val zoom = 2.5f

        // Centering target 50s (middle of track) in LTR and RTL
        val ltrCenterScroll = WaveformScrollHelper.calculateScrollFractionForPosition(
            targetMs = 50_000L,
            totalDurationMs = totalDurationMs,
            zoomLevel = zoom,
            viewportWidthPx = viewportWidth,
            targetViewportFraction = 0.5f,
            isRtl = false
        )
        assertEquals(0.5f, ltrCenterScroll, 0.01f)

        val rtlCenterScroll = WaveformScrollHelper.calculateScrollFractionForPosition(
            targetMs = 50_000L,
            totalDurationMs = totalDurationMs,
            zoomLevel = zoom,
            viewportWidthPx = viewportWidth,
            targetViewportFraction = 0.5f,
            isRtl = true
        )
        assertEquals(0.5f, rtlCenterScroll, 0.01f)

        // Restart scroll in LTR vs RTL for trim selection start at 20s
        val trimRange = TrimRange(startMs = 20_000L, endMs = 80_000L)
        val ltrRestartScroll = WaveformScrollHelper.calculateRestartScrollFraction(
            isLooping = true,
            trimRange = trimRange,
            totalDurationMs = totalDurationMs,
            zoomLevel = zoom,
            viewportWidthPx = viewportWidth,
            isRtl = false
        )
        assertEquals(0.333f, ltrRestartScroll, 0.01f)

        val rtlRestartScroll = WaveformScrollHelper.calculateRestartScrollFraction(
            isLooping = true,
            trimRange = trimRange,
            totalDurationMs = totalDurationMs,
            zoomLevel = zoom,
            viewportWidthPx = viewportWidth,
            isRtl = true
        )
        assertEquals(0.333f, rtlRestartScroll, 0.01f)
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
