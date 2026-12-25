package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sftwr.cleandevelopment.musicplayer.model.TrimRange

@Composable
fun TrimStepperRow(
    trimRange: TrimRange,
    totalDurationMs: Long,
    inlineHintMessage: String?,
    onAdjustStartMs: (Long) -> Unit,
    onAdjustEndMs: (Long) -> Unit,
    onSnapStartToCurrent: () -> Unit,
    onSnapEndToCurrent: () -> Unit,
    modifier: Modifier = Modifier
) {
    TrimRangeControls(
        trimRange = trimRange,
        totalDurationMs = totalDurationMs,
        inlineHintMessage = inlineHintMessage,
        onAdjustStartMs = onAdjustStartMs,
        onAdjustEndMs = onAdjustEndMs,
        onSnapStartToCurrent = onSnapStartToCurrent,
        onSnapEndToCurrent = onSnapEndToCurrent,
        onPlaySelection = {},
        onResetRange = {},
        modifier = modifier
    )
}
