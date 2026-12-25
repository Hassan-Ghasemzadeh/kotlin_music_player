package com.sftwr.cleandevelopment.musicplayer.library.presentation.common

import android.content.IntentSender

/**
 * Common UI side-effect events emitted by ViewModels during media operations.
 */
sealed interface PlayerUiEvent {
    data class ShowToast(val message: String) : PlayerUiEvent
    data class ShowDeletePermissionDialog(val intentSender: IntentSender) : PlayerUiEvent
}
