package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
    onPlaySelection: () -> Unit = {},
    onResetRange: () -> Unit = {},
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
    AudioTrimmerScreen(
        state = state,
        onBackClick = onBackClick,
        onSaveClick = onSaveClick,
        onStartMsChanged = onStartMsChanged,
        onEndMsChanged = onEndMsChanged,
        onAdjustStartMs = onAdjustStartMs,
        onAdjustEndMs = onAdjustEndMs,
        onSnapStartToCurrent = onSnapStartToCurrent,
        onSnapEndToCurrent = onSnapEndToCurrent,
        onPlaySelection = onPlaySelection,
        onResetRange = onResetRange,
        onTogglePlayPausePreview = onTogglePlayPausePreview,
        onStepBack1s = onStepBack1s,
        onStepForward1s = onStepForward1s,
        onSeekPreviewTo = onSeekPreviewTo,
        onToggleLooping = onToggleLooping,
        onZoomIn = onZoomIn,
        onZoomOut = onZoomOut,
        onScrollChanged = onScrollChanged,
        onSaveOptionSelected = onSaveOptionSelected,
        onCustomFileNameChanged = onCustomFileNameChanged,
        onConfirmSave = onConfirmSave,
        onCloseSaveDialog = onCloseSaveDialog,
        modifier = modifier
    )
}
