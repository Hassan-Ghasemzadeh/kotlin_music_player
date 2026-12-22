package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.model.TrimRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateTrimRangeUseCaseTest {

    private val validator = ValidateTrimRangeUseCase()

    @Test
    fun `valid range returns Valid result`() {
        val range = TrimRange(startMs = 5000L, endMs = 25000L)
        val result = validator(range, totalDurationMs = 180000L)

        assertEquals(TrimValidationResult.Valid, result)
    }

    @Test
    fun `negative start time returns Invalid`() {
        val range = TrimRange(startMs = -100L, endMs = 5000L)
        val result = validator(range, totalDurationMs = 180000L)

        assertTrue(result is TrimValidationResult.Invalid)
        assertEquals("Start time cannot be negative", (result as TrimValidationResult.Invalid).reason)
    }

    @Test
    fun `end time exceeding total duration returns Invalid`() {
        val range = TrimRange(startMs = 0L, endMs = 200000L)
        val result = validator(range, totalDurationMs = 180000L)

        assertTrue(result is TrimValidationResult.Invalid)
        assertEquals("End time cannot exceed track duration", (result as TrimValidationResult.Invalid).reason)
    }

    @Test
    fun `start time greater than or equal to end time returns Invalid`() {
        val range = TrimRange(startMs = 10000L, endMs = 10000L)
        val result = validator(range, totalDurationMs = 180000L)

        assertTrue(result is TrimValidationResult.Invalid)
        assertEquals("Start time must be less than end time", (result as TrimValidationResult.Invalid).reason)
    }

    @Test
    fun `clip duration less than minimum returns Invalid`() {
        val range = TrimRange(startMs = 1000L, endMs = 1500L)
        val result = validator(range, totalDurationMs = 180000L, minRangeMs = 1000L)

        assertTrue(result is TrimValidationResult.Invalid)
    }
}
