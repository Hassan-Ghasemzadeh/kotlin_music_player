package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.model.TrimRange
import javax.inject.Inject

sealed interface TrimValidationResult {
    data object Valid : TrimValidationResult
    data class Invalid(val reason: String) : TrimValidationResult
}

/**
 * Use case to validate the user-selected trim start and end boundaries.
 */
class ValidateTrimRangeUseCase @Inject constructor() {
    operator fun invoke(
        trimRange: TrimRange,
        totalDurationMs: Long,
        minRangeMs: Long = 1000L
    ): TrimValidationResult {
        val startMs = trimRange.startMs
        val endMs = trimRange.endMs

        if (startMs < 0) {
            return TrimValidationResult.Invalid("Start time cannot be negative")
        }
        if (totalDurationMs > 0 && endMs > totalDurationMs) {
            return TrimValidationResult.Invalid("End time cannot exceed track duration")
        }
        if (startMs >= endMs) {
            return TrimValidationResult.Invalid("Start time must be less than end time")
        }
        if ((endMs - startMs) < minRangeMs) {
            return TrimValidationResult.Invalid("Selected clip must be at least ${minRangeMs / 1000} second long")
        }
        return TrimValidationResult.Valid
    }
}
