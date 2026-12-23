package com.sftwr.cleandevelopment.musicplayer.model

/**
 * Immutable value object encapsulating a song sort field and direction.
 */
data class SongSortOption(
    val field: SongSortField = SongSortField.ALPHABETICAL,
    val direction: SortDirection = SortDirection.ASCENDING
)
