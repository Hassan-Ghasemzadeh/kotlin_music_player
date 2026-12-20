package com.sftwr.cleandevelopment.musicplayer.data.repository

import com.sftwr.cleandevelopment.musicplayer.domain.model.Song

/**
 * Isolated provider for initial sample/mock playlist entries for widget preview and fallback state.
 */
object WidgetSampleDataProvider {
    val samplePlaylist = listOf(
        Song(
            id = 101L,
            title = "TRIALS",
            artist = "Starset",
            album = "DIVISIONS",
            albumId = 1L,
            contentUri = "content://media/external/audio/media/101",
            duration = 233000L,
            isFavorite = true
        ),
        Song(
            id = 102L,
            title = "Echoes",
            artist = "Starset",
            album = "DIVISIONS",
            albumId = 1L,
            contentUri = "content://media/external/audio/media/102",
            duration = 215000L,
            isFavorite = false
        ),
        Song(
            id = 103L,
            title = "MANIFEST",
            artist = "Starset",
            album = "DIVISIONS",
            albumId = 1L,
            contentUri = "content://media/external/audio/media/103",
            duration = 267000L,
            isFavorite = true
        )
    )
}
