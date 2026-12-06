package com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen

/**
 * UI events dispatched by [com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.viewmodel.LockScreenViewModel] to [LockScreenActivity].
 */
sealed interface LockScreenUiEvent {
    /**
     * Finishes [LockScreenActivity] cleanly.
     */
    data object FinishActivity : LockScreenUiEvent

    /**
     * Triggers keyguard dismissal on the Android activity.
     */
    data object DismissKeyguard : LockScreenUiEvent
}
