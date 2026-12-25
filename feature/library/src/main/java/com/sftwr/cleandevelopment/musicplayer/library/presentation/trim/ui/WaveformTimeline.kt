package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sftwr.cleandevelopment.musicplayer.model.AudioWaveformData
import com.sftwr.cleandevelopment.musicplayer.model.TrimRange

@Composable
fun WaveformTimeline(
    waveformData: AudioWaveformData,
    totalDurationMs: Long,
    trimRange: TrimRange,
    playbackPositionMs: Long,
    zoomLevel: Float,
    scrollOffsetFraction: Float,
    onStartMsChanged: (Long) -> Unit,
    onEndMsChanged: (Long) -> Unit,
    onSeekToPosition: (Long) -> Unit,
    onZoomIn: (Float) -> Unit,
    onZoomOut: (Float) -> Unit,
    onScrollChanged: (Float) -> Unit,
    onInteractionStateChanged: (Boolean) -> Unit = {},
    isPlaying: Boolean = false,
    autoFollowEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    WaveformTrimmerSection(
        waveformData = waveformData,
        totalDurationMs = totalDurationMs,
        trimRange = trimRange,
        playbackPositionMs = playbackPositionMs,
        zoomLevel = zoomLevel,
        scrollOffsetFraction = scrollOffsetFraction,
        onStartMsChanged = onStartMsChanged,
        onEndMsChanged = onEndMsChanged,
        onSeekToPosition = onSeekToPosition,
        onZoomIn = onZoomIn,
        onZoomOut = onZoomOut,
        onScrollChanged = onScrollChanged,
        onInteractionStateChanged = onInteractionStateChanged,
        isPlaying = isPlaying,
        autoFollowEnabled = autoFollowEnabled,
        modifier = modifier
    )
}
