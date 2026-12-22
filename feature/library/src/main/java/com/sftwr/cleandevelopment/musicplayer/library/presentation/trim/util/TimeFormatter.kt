package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.util

import com.sftwr.cleandevelopment.musicplayer.model.TrackAudioInfo
import java.util.Locale

object TimeFormatter {

    /**
     * Formats milliseconds into MM:SS.s string format (e.g., 65400L -> "01:05.4").
     */
    fun formatMsToTimestamp(ms: Long): String {
        val totalMs = ms.coerceAtLeast(0L)
        val totalSeconds = totalMs / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val tenths = (totalMs % 1000) / 100

        return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
    }

    /**
     * Formats milliseconds into standard MM:SS string format for total duration (e.g., 194000L -> "03:14").
     */
    fun formatMsToMMSS(ms: Long): String {
        val totalSeconds = ms.coerceAtLeast(0L) / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60

        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    /**
     * Formats time ticks for waveform ruler (e.g. 0L -> "0:00", 2000L -> "0:02", 124000L -> "2:04").
     */
    fun formatTimeRulerTick(ms: Long): String {
        val totalSeconds = ms.coerceAtLeast(0L) / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    /**
     * Parses a MM:SS.s or MM:SS string into milliseconds, returning null if invalid.
     */
    fun parseTimestampToMs(timestamp: String): Long? {
        val trimmed = timestamp.trim()
        if (trimmed.isEmpty()) return null

        return try {
            val parts = trimmed.split(":")
            if (parts.size != 2) return null

            val minutes = parts[0].toLongOrNull() ?: return null
            val secParts = parts[1].split(".")
            val seconds = secParts[0].toLongOrNull() ?: return null

            val tenths = if (secParts.size > 1) {
                val rawTenths = secParts[1]
                if (rawTenths.length == 1) {
                    rawTenths.toLongOrNull()?.times(100) ?: 0L
                } else if (rawTenths.length >= 2) {
                    rawTenths.take(2).toLongOrNull()?.times(10) ?: 0L
                } else {
                    0L
                }
            } else {
                0L
            }

            (minutes * 60 * 1000L) + (seconds * 1000L) + tenths
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Formats compact track technical metadata summary matching video reference:
     * e.g. "MP3, 44100Hz, 320kbps, 194.0 seconds"
     */
    fun formatCompactMetadata(info: TrackAudioInfo?): String {
        if (info == null) return ""

        val formatStr = info.format.uppercase()
        val sampleRateStr = if (info.sampleRate > 0) "${info.sampleRate}Hz" else "44100Hz"

        val bitrateKbps = if (info.bitrate > 1000) info.bitrate / 1000 else info.bitrate
        val bitrateStr = if (bitrateKbps > 0) "${bitrateKbps}kbps" else "320kbps"

        val secondsVal = String.format(Locale.US, "%.1f seconds", info.durationMs / 1000.0f)

        return listOf(formatStr, sampleRateStr, bitrateStr, secondsVal)
            .filter { it.isNotBlank() }
            .joinToString(", ")
    }
}
