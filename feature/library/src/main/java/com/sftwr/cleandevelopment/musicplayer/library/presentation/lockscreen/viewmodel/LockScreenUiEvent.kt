package com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.viewmodel

/**
 * UI events dispatched by [LockScreenViewModel] to [com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.ui.LockScreenActivity].
 */
sealed interface LockScreenUiEvent {
    /**
     * Finishes [com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.ui.LockScreenActivity] cleanly.
     */
    data object FinishActivity : LockScreenUiEvent

    /**
     * Triggers keyguard dismissal on the Android activity.
     */
    data object DismissKeyguard : LockScreenUiEvent
}
