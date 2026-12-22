package com.sftwr.cleandevelopment.musicplayer.model

/**
 * Sealed interface representing the outcome of an audio trimming operation.
 */
sealed interface TrimResult {
    data class Success(
        val outputUri: String,
        val filePath: String,
        val isRingtone: Boolean = false
    ) : TrimResult

    data class Error(
        val message: String,
        val cause: Throwable? = null
    ) : TrimResult

    data class InProgress(
        val progress: Float
    ) : TrimResult
}

/**
 * Save destination option selected in the trim save dialog.
 */
enum class SaveOption {
    NEW_FILE,
    RINGTONE,
    SHARE
}
