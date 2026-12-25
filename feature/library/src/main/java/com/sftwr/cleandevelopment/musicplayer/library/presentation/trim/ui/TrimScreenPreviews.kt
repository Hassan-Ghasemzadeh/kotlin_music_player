package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.gradientBrush
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.viewmodel.TrimUiState
import com.sftwr.cleandevelopment.musicplayer.model.AudioWaveformData
import com.sftwr.cleandevelopment.musicplayer.model.SaveOption
import com.sftwr.cleandevelopment.musicplayer.model.TrackAudioInfo
import com.sftwr.cleandevelopment.musicplayer.model.TrimRange

@Preview(name = "Standard Phone - Normal State", widthDp = 412, heightDp = 915, showBackground = true)
@Preview(name = "Compact Phone (360x640)", widthDp = 360, heightDp = 640, showBackground = true)
@Preview(name = "Tall Phone (390x844)", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
fun TrimScreenNormalPreview() {
    val sampleInfo = TrackAudioInfo(
        songId = 1L,
        title = "Golaye Kaghazi",
        artist = "Masoud Bakhtiari",
        album = "Bakhtiari Songs",
        format = "MP3",
        sampleRate = 44100,
        bitrate = 320000,
        durationMs = 194000L,
        uri = "",
        path = ""
    )
    val sampleWaveform = AudioWaveformData(
        amplitudes = List(150) { (0.2f + 0.6f * kotlin.math.sin(it.toDouble() * 0.2).toFloat()).coerceIn(0.1f, 1.0f) }
    )
    val state = TrimUiState(
        isLoading = false,
        isExtractingWaveform = false,
        trackInfo = sampleInfo,
        waveformData = sampleWaveform,
        trimRange = TrimRange(startMs = 15000L, endMs = 75000L),
        playbackPositionMs = 30000L,
        zoomLevel = 1.0f
    )

    CompositionLocalProvider(
        LocalColorPalette provides ColorPalette.NEON_DARK
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ColorPalette.NEON_DARK.gradientBrush)
        ) {
            TrimScreen(
                state = state,
                onBackClick = {},
                onSaveClick = {},
                onStartMsChanged = {},
                onEndMsChanged = {},
                onAdjustStartMs = {},
                onAdjustEndMs = {},
                onSnapStartToCurrent = {},
                onSnapEndToCurrent = {},
                onTogglePlayPausePreview = {},
                onStepBack1s = {},
                onStepForward1s = {},
                onSeekPreviewTo = {},
                onToggleLooping = {},
                onZoomIn = {},
                onZoomOut = {},
                onScrollChanged = {},
                onSaveOptionSelected = {},
                onCustomFileNameChanged = {},
                onConfirmSave = {},
                onCloseSaveDialog = {}
            )
        }
    }
}

@Preview(name = "Zoomed Waveform (2.5x LTR)", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun TrimScreenZoomed25LtrPreview() {
    val sampleInfo = TrackAudioInfo(
        songId = 1L,
        title = "Golaye Kaghazi",
        artist = "Masoud Bakhtiari",
        album = "Bakhtiari Songs",
        format = "MP3",
        sampleRate = 44100,
        bitrate = 320000,
        durationMs = 194000L,
        uri = "",
        path = ""
    )
    val sampleWaveform = AudioWaveformData(
        amplitudes = List(150) { (0.2f + 0.6f * kotlin.math.sin(it.toDouble() * 0.2).toFloat()).coerceIn(0.1f, 1.0f) }
    )
    val state = TrimUiState(
        isLoading = false,
        isExtractingWaveform = false,
        trackInfo = sampleInfo,
        waveformData = sampleWaveform,
        trimRange = TrimRange(startMs = 45000L, endMs = 95000L),
        playbackPositionMs = 50000L,
        zoomLevel = 2.5f,
        scrollOffsetFraction = 0.3f
    )

    CompositionLocalProvider(
        LocalColorPalette provides ColorPalette.NEON_DARK,
        LocalLayoutDirection provides LayoutDirection.Ltr
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ColorPalette.NEON_DARK.gradientBrush)
        ) {
            TrimScreen(
                state = state,
                onBackClick = {},
                onSaveClick = {},
                onStartMsChanged = {},
                onEndMsChanged = {},
                onAdjustStartMs = {},
                onAdjustEndMs = {},
                onSnapStartToCurrent = {},
                onSnapEndToCurrent = {},
                onTogglePlayPausePreview = {},
                onStepBack1s = {},
                onStepForward1s = {},
                onSeekPreviewTo = {},
                onToggleLooping = {},
                onZoomIn = {},
                onZoomOut = {},
                onScrollChanged = {},
                onSaveOptionSelected = {},
                onCustomFileNameChanged = {},
                onConfirmSave = {},
                onCloseSaveDialog = {}
            )
        }
    }
}

@Preview(name = "Zoomed Waveform (2.5x RTL)", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun TrimScreenZoomed25RtlPreview() {
    val sampleInfo = TrackAudioInfo(
        songId = 1L,
        title = "Golaye Kaghazi",
        artist = "Masoud Bakhtiari",
        album = "Bakhtiari Songs",
        format = "MP3",
        sampleRate = 44100,
        bitrate = 320000,
        durationMs = 194000L,
        uri = "",
        path = ""
    )
    val sampleWaveform = AudioWaveformData(
        amplitudes = List(150) { (0.2f + 0.6f * kotlin.math.sin(it.toDouble() * 0.2).toFloat()).coerceIn(0.1f, 1.0f) }
    )
    val state = TrimUiState(
        isLoading = false,
        isExtractingWaveform = false,
        trackInfo = sampleInfo,
        waveformData = sampleWaveform,
        trimRange = TrimRange(startMs = 45000L, endMs = 95000L),
        playbackPositionMs = 50000L,
        zoomLevel = 2.5f,
        scrollOffsetFraction = 0.3f
    )

    CompositionLocalProvider(
        LocalColorPalette provides ColorPalette.NEON_DARK,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ColorPalette.NEON_DARK.gradientBrush)
        ) {
            TrimScreen(
                state = state,
                onBackClick = {},
                onSaveClick = {},
                onStartMsChanged = {},
                onEndMsChanged = {},
                onAdjustStartMs = {},
                onAdjustEndMs = {},
                onSnapStartToCurrent = {},
                onSnapEndToCurrent = {},
                onTogglePlayPausePreview = {},
                onStepBack1s = {},
                onStepForward1s = {},
                onSeekPreviewTo = {},
                onToggleLooping = {},
                onZoomIn = {},
                onZoomOut = {},
                onScrollChanged = {},
                onSaveOptionSelected = {},
                onCustomFileNameChanged = {},
                onConfirmSave = {},
                onCloseSaveDialog = {}
            )
        }
    }
}

@Preview(name = "Zoomed Waveform (3.0x LTR)", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun TrimScreenZoomed30LtrPreview() {
    val sampleInfo = TrackAudioInfo(
        songId = 1L,
        title = "Golaye Kaghazi",
        artist = "Masoud Bakhtiari",
        album = "Bakhtiari Songs",
        format = "MP3",
        sampleRate = 44100,
        bitrate = 320000,
        durationMs = 194000L,
        uri = "",
        path = ""
    )
    val sampleWaveform = AudioWaveformData(
        amplitudes = List(150) { (0.2f + 0.6f * kotlin.math.sin(it.toDouble() * 0.2).toFloat()).coerceIn(0.1f, 1.0f) }
    )
    val state = TrimUiState(
        isLoading = false,
        isExtractingWaveform = false,
        trackInfo = sampleInfo,
        waveformData = sampleWaveform,
        trimRange = TrimRange(startMs = 45000L, endMs = 95000L),
        playbackPositionMs = 70000L,
        zoomLevel = 3.0f,
        scrollOffsetFraction = 0.4f
    )

    CompositionLocalProvider(
        LocalColorPalette provides ColorPalette.NEON_DARK,
        LocalLayoutDirection provides LayoutDirection.Ltr
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ColorPalette.NEON_DARK.gradientBrush)
        ) {
            TrimScreen(
                state = state,
                onBackClick = {},
                onSaveClick = {},
                onStartMsChanged = {},
                onEndMsChanged = {},
                onAdjustStartMs = {},
                onAdjustEndMs = {},
                onSnapStartToCurrent = {},
                onSnapEndToCurrent = {},
                onTogglePlayPausePreview = {},
                onStepBack1s = {},
                onStepForward1s = {},
                onSeekPreviewTo = {},
                onToggleLooping = {},
                onZoomIn = {},
                onZoomOut = {},
                onScrollChanged = {},
                onSaveOptionSelected = {},
                onCustomFileNameChanged = {},
                onConfirmSave = {},
                onCloseSaveDialog = {}
            )
        }
    }
}

@Preview(name = "Zoomed Waveform (3.0x RTL)", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun TrimScreenZoomed30RtlPreview() {
    val sampleInfo = TrackAudioInfo(
        songId = 1L,
        title = "Golaye Kaghazi",
        artist = "Masoud Bakhtiari",
        album = "Bakhtiari Songs",
        format = "MP3",
        sampleRate = 44100,
        bitrate = 320000,
        durationMs = 194000L,
        uri = "",
        path = ""
    )
    val sampleWaveform = AudioWaveformData(
        amplitudes = List(150) { (0.2f + 0.6f * kotlin.math.sin(it.toDouble() * 0.2).toFloat()).coerceIn(0.1f, 1.0f) }
    )
    val state = TrimUiState(
        isLoading = false,
        isExtractingWaveform = false,
        trackInfo = sampleInfo,
        waveformData = sampleWaveform,
        trimRange = TrimRange(startMs = 45000L, endMs = 95000L),
        playbackPositionMs = 70000L,
        zoomLevel = 3.0f,
        scrollOffsetFraction = 0.4f
    )

    CompositionLocalProvider(
        LocalColorPalette provides ColorPalette.NEON_DARK,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ColorPalette.NEON_DARK.gradientBrush)
        ) {
            TrimScreen(
                state = state,
                onBackClick = {},
                onSaveClick = {},
                onStartMsChanged = {},
                onEndMsChanged = {},
                onAdjustStartMs = {},
                onAdjustEndMs = {},
                onSnapStartToCurrent = {},
                onSnapEndToCurrent = {},
                onTogglePlayPausePreview = {},
                onStepBack1s = {},
                onStepForward1s = {},
                onSeekPreviewTo = {},
                onToggleLooping = {},
                onZoomIn = {},
                onZoomOut = {},
                onScrollChanged = {},
                onSaveOptionSelected = {},
                onCustomFileNameChanged = {},
                onConfirmSave = {},
                onCloseSaveDialog = {}
            )
        }
    }
}

@Preview(name = "Extracting Waveform State", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun TrimScreenExtractingPreview() {
    val sampleInfo = TrackAudioInfo(
        songId = 1L,
        title = "Golaye Kaghazi",
        artist = "Masoud Bakhtiari",
        album = "Bakhtiari Songs",
        format = "MP3",
        sampleRate = 44100,
        bitrate = 320000,
        durationMs = 194000L,
        uri = "",
        path = ""
    )
    val state = TrimUiState(
        isLoading = false,
        isExtractingWaveform = true,
        trackInfo = sampleInfo,
        trimRange = TrimRange(startMs = 0L, endMs = 194000L),
        zoomLevel = 1.0f
    )

    CompositionLocalProvider(
        LocalColorPalette provides ColorPalette.NEON_DARK
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ColorPalette.NEON_DARK.gradientBrush)
        ) {
            TrimScreen(
                state = state,
                onBackClick = {},
                onSaveClick = {},
                onStartMsChanged = {},
                onEndMsChanged = {},
                onAdjustStartMs = {},
                onAdjustEndMs = {},
                onSnapStartToCurrent = {},
                onSnapEndToCurrent = {},
                onTogglePlayPausePreview = {},
                onStepBack1s = {},
                onStepForward1s = {},
                onSeekPreviewTo = {},
                onToggleLooping = {},
                onZoomIn = {},
                onZoomOut = {},
                onScrollChanged = {},
                onSaveOptionSelected = {},
                onCustomFileNameChanged = {},
                onConfirmSave = {},
                onCloseSaveDialog = {}
            )
        }
    }
}

@Preview(name = "Save Dialog Open State", widthDp = 412, heightDp = 915, showBackground = true)
@Preview(name = "Large Font (Scale 1.3)", widthDp = 412, heightDp = 915, fontScale = 1.3f, showBackground = true)
@Composable
fun TrimScreenSaveDialogPreview() {
    val sampleInfo = TrackAudioInfo(
        songId = 1L,
        title = "Golaye Kaghazi",
        artist = "Masoud Bakhtiari",
        album = "Bakhtiari Songs",
        format = "MP3",
        sampleRate = 44100,
        bitrate = 320000,
        durationMs = 194000L,
        uri = "",
        path = ""
    )
    val sampleWaveform = AudioWaveformData(
        amplitudes = List(150) { (0.2f + 0.6f * kotlin.math.sin(it.toDouble() * 0.2).toFloat()).coerceIn(0.1f, 1.0f) }
    )
    val state = TrimUiState(
        isLoading = false,
        isExtractingWaveform = false,
        trackInfo = sampleInfo,
        waveformData = sampleWaveform,
        trimRange = TrimRange(startMs = 15000L, endMs = 75000L),
        playbackPositionMs = 30000L,
        zoomLevel = 1.0f,
        isSaveDialogOpen = true,
        saveOption = SaveOption.NEW_FILE,
        customFileName = "Golaye_Kaghazi_trimmed"
    )

    CompositionLocalProvider(
        LocalColorPalette provides ColorPalette.NEON_DARK
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ColorPalette.NEON_DARK.gradientBrush)
        ) {
            TrimScreen(
                state = state,
                onBackClick = {},
                onSaveClick = {},
                onStartMsChanged = {},
                onEndMsChanged = {},
                onAdjustStartMs = {},
                onAdjustEndMs = {},
                onSnapStartToCurrent = {},
                onSnapEndToCurrent = {},
                onTogglePlayPausePreview = {},
                onStepBack1s = {},
                onStepForward1s = {},
                onSeekPreviewTo = {},
                onToggleLooping = {},
                onZoomIn = {},
                onZoomOut = {},
                onScrollChanged = {},
                onSaveOptionSelected = {},
                onCustomFileNameChanged = {},
                onConfirmSave = {},
                onCloseSaveDialog = {}
            )
        }
    }
}
@Preview(
    name = "Galaxy A51",
    widthDp = 412,
    heightDp = 915,
    showSystemUi = true,
    showBackground = true
)
@Composable
fun TrimScreenGalaxyA51Preview() {
    val sampleInfo = TrackAudioInfo(
        songId = 1L,
        title = "Golaye Kaghazi",
        artist = "Masoud Bakhtiari",
        album = "Bakhtiari Songs",
        format = "MP3",
        sampleRate = 44100,
        bitrate = 320000,
        durationMs = 194000L,
        uri = "",
        path = ""
    )
    val sampleWaveform = AudioWaveformData(
        amplitudes = List(150) {
            (0.2f + 0.6f * kotlin.math.sin(it.toDouble() * 0.2).toFloat()).coerceIn(0.1f, 1.0f)
        }
    )
    val state = TrimUiState(
        isLoading = false,
        isExtractingWaveform = false,
        trackInfo = sampleInfo,
        waveformData = sampleWaveform,
        trimRange = TrimRange(startMs = 15000L, endMs = 75000L),
        playbackPositionMs = 30000L,
        zoomLevel = 1.0f,
        isSaveDialogOpen = true,
        saveOption = SaveOption.NEW_FILE,
        customFileName = "Golaye_Kaghazi_trimmed"
    )

    CompositionLocalProvider(
        LocalColorPalette provides ColorPalette.NEON_DARK
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ColorPalette.NEON_DARK.gradientBrush)
        ) {
            TrimScreen(
                state = state,
                onBackClick = {},
                onSaveClick = {},
                onStartMsChanged = {},
                onEndMsChanged = {},
                onAdjustStartMs = {},
                onAdjustEndMs = {},
                onSnapStartToCurrent = {},
                onSnapEndToCurrent = {},
                onTogglePlayPausePreview = {},
                onStepBack1s = {},
                onStepForward1s = {},
                onSeekPreviewTo = {},
                onToggleLooping = {},
                onZoomIn = {},
                onZoomOut = {},
                onScrollChanged = {},
                onSaveOptionSelected = {},
                onCustomFileNameChanged = {},
                onConfirmSave = {},
                onCloseSaveDialog = {}
            )
        }
    }
}
@Preview(
    name = "Zoomed Waveform (2.5x LTR - Galaxy A51)",
    widthDp = 412,
    heightDp = 915,
    showSystemUi = true,
    showBackground = true
)
@Composable
fun TrimScreenA51Zoomed25LtrPreview() {
    val sampleInfo = TrackAudioInfo(
        songId = 1L,
        title = "Golaye Kaghazi",
        artist = "Masoud Bakhtiari",
        album = "Bakhtiari Songs",
        format = "MP3",
        sampleRate = 44100,
        bitrate = 320000,
        durationMs = 194000L,
        uri = "",
        path = ""
    )
    val sampleWaveform = AudioWaveformData(
        amplitudes = List(150) { index ->
            (0.2f + 0.6f * kotlin.math.sin(index.toDouble() * 0.2).toFloat()).coerceIn(0.1f, 1.0f)
        }
    )
    val state = TrimUiState(
        isLoading = false,
        isExtractingWaveform = false,
        trackInfo = sampleInfo,
        waveformData = sampleWaveform,
        trimRange = TrimRange(startMs = 45000L, endMs = 95000L),
        playbackPositionMs = 50000L,
        zoomLevel = 2.5f,
        scrollOffsetFraction = 0.3f
    )

    CompositionLocalProvider(
        LocalColorPalette provides ColorPalette.NEON_DARK,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ColorPalette.NEON_DARK.gradientBrush)
        ) {
            TrimScreen(
                state = state,
                onBackClick = {},
                onSaveClick = {},
                onStartMsChanged = {},
                onEndMsChanged = {},
                onAdjustStartMs = {},
                onAdjustEndMs = {},
                onSnapStartToCurrent = {},
                onSnapEndToCurrent = {},
                onTogglePlayPausePreview = {},
                onStepBack1s = {},
                onStepForward1s = {},
                onSeekPreviewTo = {},
                onToggleLooping = {},
                onZoomIn = {},
                onZoomOut = {},
                onScrollChanged = {},
                onSaveOptionSelected = {},
                onCustomFileNameChanged = {},
                onConfirmSave = {},
                onCloseSaveDialog = {}
            )
        }
    }
}
