package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.viewmodel

import com.sftwr.cleandevelopment.musicplayer.model.AudioWaveformData
import com.sftwr.cleandevelopment.musicplayer.model.SaveOption
import com.sftwr.cleandevelopment.musicplayer.model.TrackAudioInfo
import com.sftwr.cleandevelopment.musicplayer.model.TrimRange

/**
 * Immutable UI state model for the Audio Trimmer screen.
 */
data class AudioTrimmerUiState(
    val isLoading: Boolean = true,
    val isExtractingWaveform: Boolean = false,
    val extractionProgress: Float = 0.0f,
    val trackInfo: TrackAudioInfo? = null,
    val waveformData: AudioWaveformData = AudioWaveformData(),
    val trimRange: TrimRange = TrimRange(),
    val playbackPositionMs: Long = 0L,
    val isPlayingPreview: Boolean = false,
    val isLooping: Boolean = true,
    val zoomLevel: Float = 1.0f,
    val scrollOffsetFraction: Float = 0.0f,
    val autoFollowEnabled: Boolean = true,
    val isSaveDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
    val saveProgress: Float = 0.0f,
    val saveOption: SaveOption = SaveOption.NEW_FILE,
    val customFileName: String = "",
    val errorMessage: String? = null,
    val inlineHintMessage: String? = null
)

typealias TrimUiState = AudioTrimmerUiState
