package com.sftwr.cleandevelopment.musicplayer.model

/**
 * Immutable model representing the start and end selection range for audio trimming in milliseconds.
 */
data class TrimRange(
    val startMs: Long = 0L,
    val endMs: Long = 0L
) {
    val durationMs: Long
        get() = (endMs - startMs).coerceAtLeast(0L)
}
