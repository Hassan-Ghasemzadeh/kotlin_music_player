package com.sftwr.cleandevelopment.musicplayer.model

/**
 * Immutable data structure containing normalized audio amplitude values (range 0.0f to 1.0f)
 * used to render the visual waveform canvas.
 */
data class AudioWaveformData(
    val amplitudes: List<Float> = emptyList()
)
