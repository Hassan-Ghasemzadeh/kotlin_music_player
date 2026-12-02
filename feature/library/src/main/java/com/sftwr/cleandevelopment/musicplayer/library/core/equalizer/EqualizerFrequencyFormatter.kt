package com.sftwr.cleandevelopment.musicplayer.library.core.equalizer

/**
 * Helper for formatting center frequencies (in Hz) into human-readable string labels.
 */
object EqualizerFrequencyFormatter {

    fun formatFrequency(freqHz: Int): String {
        return if (freqHz >= 1000) {
            val kHz = freqHz / 1000f
            if (kHz % 1f == 0f) "${kHz.toInt()}kHz" else "${"%.1f".format(kHz)}kHz"
        } else {
            "${freqHz}Hz"
        }
    }
}
