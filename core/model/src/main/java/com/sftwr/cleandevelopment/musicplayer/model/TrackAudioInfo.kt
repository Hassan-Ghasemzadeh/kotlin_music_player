package com.sftwr.cleandevelopment.musicplayer.model

/**
 * Immutable model containing detailed audio track technical metadata.
 */
data class TrackAudioInfo(
    val songId: Long,
    val title: String,
    val artist: String,
    val album: String = "",
    val format: String, // e.g., "MP3", "AAC", "FLAC", "WAV"
    val sampleRate: Int, // e.g., 44100
    val bitrate: Int, // in bps (e.g., 320000) or kbps (e.g., 320)
    val durationMs: Long,
    val uri: String,
    val path: String = "",
    val albumArtUri: String? = null
)
