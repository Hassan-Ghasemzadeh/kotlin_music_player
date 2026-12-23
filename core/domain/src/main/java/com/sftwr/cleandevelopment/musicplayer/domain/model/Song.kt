package com.sftwr.cleandevelopment.musicplayer.domain.model

/**
 * Domain entity representing a music track.
 */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val duration: Long,
    val path: String = "",
    val size: Long = 0L,
    val dateAdded: Long = 0L,
    val year: String = "",
    val genre: String = "",
    val contentUri: String = "",
    val albumArtUri: String? = null,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
)
