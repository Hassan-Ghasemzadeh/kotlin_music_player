package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.viewmodel

/**
 * Single-shot UI events emitted by [TrimViewModel].
 */
sealed interface TrimUiEvent {
    data class ShowToast(val message: String) : TrimUiEvent
    data class ShareAudio(val uri: String, val title: String) : TrimUiEvent
    data object NavigateBack : TrimUiEvent
    data object RequestWriteSettingsPermission : TrimUiEvent
}
