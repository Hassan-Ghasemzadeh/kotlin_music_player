package com.sftwr.cleandevelopment.musicplayer.model

/**
 * Encapsulates playlist sorting criteria.
 * Explicitly starts from ALPHABETICAL (A-Z) onward and contains NO Default option.
 */
data class PlaylistSortOption(
    val field: Field = Field.ALPHABETICAL,
    val direction: SortDirection = SortDirection.ASCENDING
) {
    enum class Field {
        ALPHABETICAL,
        DATE_ADDED,
        TRACK_COUNT
    }
}
