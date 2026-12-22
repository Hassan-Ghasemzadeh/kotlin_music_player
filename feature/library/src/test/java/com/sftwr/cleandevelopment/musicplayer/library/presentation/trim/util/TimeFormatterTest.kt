package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.util

import com.sftwr.cleandevelopment.musicplayer.model.TrackAudioInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimeFormatterTest {

    @Test
    fun `formatMsToTimestamp formats milliseconds to MM SS s accurately`() {
        assertEquals("00:00.0", TimeFormatter.formatMsToTimestamp(0L))
        assertEquals("01:05.4", TimeFormatter.formatMsToTimestamp(65400L))
        assertEquals("03:14.2", TimeFormatter.formatMsToTimestamp(194250L))
    }

    @Test
    fun `formatMsToMMSS formats milliseconds to MM SS accurately`() {
        assertEquals("00:00", TimeFormatter.formatMsToMMSS(0L))
        assertEquals("03:14", TimeFormatter.formatMsToMMSS(194000L))
    }

    @Test
    fun `parseTimestampToMs parses MM SS s into milliseconds`() {
        assertEquals(65400L, TimeFormatter.parseTimestampToMs("01:05.4"))
        assertEquals(0L, TimeFormatter.parseTimestampToMs("00:00.0"))
        assertNull(TimeFormatter.parseTimestampToMs("invalid"))
    }

    @Test
    fun `formatCompactMetadata formats technical track metadata correctly`() {
        val info = TrackAudioInfo(
            songId = 1L,
            title = "Test Song",
            artist = "Test Artist",
            format = "MP3",
            sampleRate = 44100,
            bitrate = 320000,
            durationMs = 194000L,
            uri = "content://media/external/audio/media/1"
        )

        val result = TimeFormatter.formatCompactMetadata(info)
        assertEquals("MP3, 44100Hz, 320kbps, 194.0 seconds", result)
    }
}
