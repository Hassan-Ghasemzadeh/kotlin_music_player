package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sftwr.cleandevelopment.musicplayer.model.TrackAudioInfo

@Composable
fun TrimTopBar(
    trackInfo: TrackAudioInfo?,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AudioTrimmerTopBar(
        trackInfo = trackInfo,
        onBackClick = onBackClick,
        onSaveClick = onSaveClick,
        modifier = modifier
    )
}
