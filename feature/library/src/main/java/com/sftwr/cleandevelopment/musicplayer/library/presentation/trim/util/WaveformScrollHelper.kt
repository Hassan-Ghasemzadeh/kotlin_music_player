package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.util

import com.sftwr.cleandevelopment.musicplayer.model.TrimRange
import kotlin.math.max
import kotlin.math.roundToLong

object WaveformScrollHelper {

    /**
     * Maps tap X coordinate to target time in milliseconds using visible viewport bounds and zoom level.
     * Respects LTR and RTL layout directions.
     */
    fun calculateTargetMsFromTap(
        tapX: Float,
        totalDurationMs: Long,
        zoomLevel: Float,
        scrollOffsetFraction: Float,
        isRtl: Boolean,
        contentWidth: Float,
        contentStartX: Float = 0f
    ): Long {
        if (tapX.isNaN() || contentWidth.isNaN() || contentStartX.isNaN() ||
            scrollOffsetFraction.isNaN() || zoomLevel.isNaN() ||
            contentWidth <= 0f || totalDurationMs <= 0L
        ) {
            return 0L
        }

        val zoom = zoomLevel.coerceAtLeast(1f)
        val visibleSpan = 1f / zoom
        val maxStartFraction = (1f - visibleSpan).coerceAtLeast(0f)
        val visibleStartFraction = scrollOffsetFraction.coerceIn(0f, 1f) * maxStartFraction
        val localFraction = ((tapX - contentStartX) / contentWidth).coerceIn(0f, 1f)

        val songFraction = if (isRtl) {
            visibleStartFraction + (1f - localFraction) * visibleSpan
        } else {
            visibleStartFraction + localFraction * visibleSpan
        }.coerceIn(0f, 1f)

        return (songFraction * totalDurationMs).toLong().coerceIn(0L, totalDurationMs)
    }

    /**
     * Maps time in milliseconds to canvas X coordinate, respecting LTR and RTL layout directions.
     */
    fun timeToX(
        ms: Long,
        totalDurationMs: Long,
        contentWidthPx: Float,
        scrollOffsetPx: Float,
        isRtl: Boolean
    ): Float {
        if (contentWidthPx.isNaN() || scrollOffsetPx.isNaN() || totalDurationMs <= 0L) return 0f
        val safeDuration = max(1L, totalDurationMs)
        val fraction = (ms.toFloat() / safeDuration).coerceIn(0f, 1f)
        val safeContentWidth = max(1f, contentWidthPx)
        return if (isRtl) {
            safeContentWidth - (fraction * safeContentWidth) - scrollOffsetPx
        } else {
            (fraction * safeContentWidth) - scrollOffsetPx
        }
    }

    /**
     * Maps canvas X coordinate back to time in milliseconds using viewport-aware seek math.
     */
    fun xToTime(
        tapX: Float,
        totalDurationMs: Long,
        zoomLevel: Float,
        scrollOffsetFraction: Float,
        isRtl: Boolean,
        contentWidth: Float,
        contentStartX: Float = 0f
    ): Long = calculateTargetMsFromTap(
        tapX = tapX,
        totalDurationMs = totalDurationMs,
        zoomLevel = zoomLevel,
        scrollOffsetFraction = scrollOffsetFraction,
        isRtl = isRtl,
        contentWidth = contentWidth,
        contentStartX = contentStartX
    )

    /**
     * Backwards-compatibility wrapper mapping canvas X coordinate back to time in milliseconds
     * given full contentWidthPx and scrollOffsetPx.
     */
    fun xToTime(
        x: Float,
        totalDurationMs: Long,
        contentWidthPx: Float,
        scrollOffsetPx: Float,
        isRtl: Boolean
    ): Long {
        if (x.isNaN() || contentWidthPx.isNaN() || scrollOffsetPx.isNaN() || totalDurationMs <= 0L) return 0L
        val safeDuration = max(1L, totalDurationMs)
        val safeContentWidth = max(1f, contentWidthPx)
        val absoluteX = (x + scrollOffsetPx).coerceIn(0f, safeContentWidth)
        val fraction = if (isRtl) {
            (1.0f - (absoluteX / safeContentWidth)).coerceIn(0f, 1f)
        } else {
            (absoluteX / safeContentWidth).coerceIn(0f, 1f)
        }
        return (fraction * safeDuration).roundToLong().coerceIn(0L, safeDuration)
    }

    /**
     * Calculates the target scroll offset fraction [0f, 1f] needed to position [targetMs]
     * at [targetViewportFraction] (e.g. 0.5f for center) of the visible viewport.
     */
    fun calculateScrollFractionForPosition(
        targetMs: Long,
        totalDurationMs: Long,
        zoomLevel: Float,
        viewportWidthPx: Float,
        targetViewportFraction: Float = 0.5f,
        isRtl: Boolean = false
    ): Float {
        if (zoomLevel <= 1.0f || viewportWidthPx <= 0f) return 0f

        val safeDuration = max(1L, totalDurationMs)
        val safeViewport = max(1f, viewportWidthPx)
        val safeZoom = max(1.0f, zoomLevel)
        val contentWidthPx = max(1f, safeViewport * safeZoom)
        val maxScrollPx = max(0f, contentWidthPx - safeViewport)

        if (maxScrollPx <= 0f) return 0f

        val fraction = (targetMs.toFloat() / safeDuration).coerceIn(0f, 1f)
        val targetX = if (isRtl) {
            contentWidthPx - (fraction * contentWidthPx)
        } else {
            fraction * contentWidthPx
        }

        val desiredScrollPx = targetX - (safeViewport * targetViewportFraction)
        return (desiredScrollPx / maxScrollPx).coerceIn(0f, 1f)
    }

    /**
     * Calculates scroll fraction upon preview/track restart (full-track restart to 0L or selection loop restart to trimRange.startMs).
     */
    fun calculateRestartScrollFraction(
        isLooping: Boolean,
        trimRange: TrimRange,
        totalDurationMs: Long,
        zoomLevel: Float,
        viewportWidthPx: Float,
        isRtl: Boolean = false
    ): Float {
        val targetMs = if (isLooping) trimRange.startMs else 0L
        return calculateScrollFractionForPosition(
            targetMs = targetMs,
            totalDurationMs = totalDurationMs,
            zoomLevel = zoomLevel,
            viewportWidthPx = viewportWidthPx,
            targetViewportFraction = 0.0f, // Align restart to start of viewport
            isRtl = isRtl
        )
    }

    /**
     * Determines whether follow-playhead auto-scroll should be active.
     */
    fun shouldAutoFollowPlayhead(
        zoomLevel: Float,
        isPlaying: Boolean,
        autoFollowEnabled: Boolean,
        isGesturing: Boolean,
        lastInteractionTimeMs: Long,
        cooldownMs: Long = 1200L
    ): Boolean {
        if (!autoFollowEnabled || !isPlaying || zoomLevel <= 1.0f || isGesturing) {
            return false
        }
        val elapsed = System.currentTimeMillis() - lastInteractionTimeMs
        return elapsed >= cooldownMs
    }

    /**
     * Determines whether the viewport should immediately center on the playhead upon zoom-in while playing
     * if the playhead is outside or near the edges of the visible viewport.
     */
    fun shouldCenterOnZoomIn(
        zoomLevel: Float,
        isPlaying: Boolean,
        playbackPositionMs: Long,
        totalDurationMs: Long,
        viewportWidthPx: Float,
        scrollOffsetPx: Float,
        isRtl: Boolean
    ): Boolean {
        if (zoomLevel <= 1.0f || !isPlaying || viewportWidthPx <= 0f) return false
        val contentWidthPx = max(1f, viewportWidthPx * zoomLevel)
        val posX = timeToX(playbackPositionMs, totalDurationMs, contentWidthPx, scrollOffsetPx, isRtl)
        return posX < viewportWidthPx * 0.15f || posX > viewportWidthPx * 0.85f
    }
}
