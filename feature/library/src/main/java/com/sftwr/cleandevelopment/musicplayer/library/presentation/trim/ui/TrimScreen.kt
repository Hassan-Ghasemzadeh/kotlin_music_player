package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.gradientBrush
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.viewmodel.TrimUiState
import com.sftwr.cleandevelopment.musicplayer.model.SaveOption

@Composable
fun TrimScreen(
    state: TrimUiState,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    onStartMsChanged: (Long) -> Unit,
    onEndMsChanged: (Long) -> Unit,
    onAdjustStartMs: (Long) -> Unit,
    onAdjustEndMs: (Long) -> Unit,
    onSnapStartToCurrent: () -> Unit,
    onSnapEndToCurrent: () -> Unit,
    onTogglePlayPausePreview: () -> Unit,
    onStepBack1s: () -> Unit,
    onStepForward1s: () -> Unit,
    onSeekPreviewTo: (Long) -> Unit,
    onToggleLooping: () -> Unit,
    onZoomIn: (Float) -> Unit,
    onZoomOut: (Float) -> Unit,
    onScrollChanged: (Float) -> Unit,
    onSaveOptionSelected: (SaveOption) -> Unit,
    onCustomFileNameChanged: (String) -> Unit,
    onConfirmSave: () -> Unit,
    onCloseSaveDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalColorPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.gradientBrush)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Box(modifier = Modifier.statusBarsPadding()) {
                    TrimTopBar(
                        trackInfo = state.trackInfo,
                        onBackClick = onBackClick,
                        onSaveClick = onSaveClick
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (state.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = palette.accent)
                    }
                } else if (state.errorMessage != null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                    }
                } else {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                    ) {
                        val waveformHeight = max(240.dp, this.maxHeight * 0.68f)

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedVisibility(
                                visible = state.isExtractingWaveform,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Analyzing audio waveform...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                    LinearProgressIndicator(
                                        color = palette.accent,
                                        trackColor = Color.White.copy(alpha = 0.2f),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            TrackMetadataChip(info = state.trackInfo)

                            WaveformTimeline(
                                waveformData = state.waveformData,
                                totalDurationMs = state.trackInfo?.durationMs ?: 0L,
                                trimRange = state.trimRange,
                                playbackPositionMs = state.playbackPositionMs,
                                zoomLevel = state.zoomLevel,
                                scrollOffsetFraction = state.scrollOffsetFraction,
                                onStartMsChanged = onStartMsChanged,
                                onEndMsChanged = onEndMsChanged,
                                onSeekToPosition = onSeekPreviewTo,
                                onZoomIn = onZoomIn,
                                onZoomOut = onZoomOut,
                                onScrollChanged = onScrollChanged,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(waveformHeight)
                            )

                            TrimStepperRow(
                                trimRange = state.trimRange,
                                totalDurationMs = state.trackInfo?.durationMs ?: 0L,
                                inlineHintMessage = state.inlineHintMessage,
                                onAdjustStartMs = onAdjustStartMs,
                                onAdjustEndMs = onAdjustEndMs,
                                onSnapStartToCurrent = onSnapStartToCurrent,
                                onSnapEndToCurrent = onSnapEndToCurrent
                            )

                            TrimTransportControls(
                                isPlaying = state.isPlayingPreview,
                                isLooping = state.isLooping,
                                onTogglePlayPause = onTogglePlayPausePreview,
                                onStepBack1s = onStepBack1s,
                                onStepForward1s = onStepForward1s,
                                onToggleLooping = onToggleLooping,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }
                    }
                }

                if (state.isSaveDialogOpen) {
                    TrimSaveDialog(
                        selectedOption = state.saveOption,
                        customFileName = state.customFileName,
                        isSaving = state.isSaving,
                        saveProgress = state.saveProgress,
                        onOptionSelected = onSaveOptionSelected,
                        onFileNameChanged = onCustomFileNameChanged,
                        onConfirmSave = onConfirmSave,
                        onDismiss = onCloseSaveDialog
                    )
                }
            }
        }
    }
}
