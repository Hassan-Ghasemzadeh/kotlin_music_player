package com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel

import com.sftwr.cleandevelopment.musicplayer.domain.model.SearchCategory
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel

/**
 * Encapsulates all user interactions and callbacks for SearchScreen.
 */
data class SearchActions(
    val onQueryChange: (String) -> Unit = {},
    val onClearQueryClick: () -> Unit = {},
    val onCategorySelect: (SearchCategory) -> Unit = {},
    val onActionButtonClick: () -> Unit = {},
    val onCancelClick: () -> Unit = {},
    val onDeleteClick: (id: Long) -> Unit = {},
    val onSongClick: (String) -> Unit = {},
    val onAlbumClick: (albumId: Long, albumTitle: String) -> Unit = { _, _ -> },
    val onArtistClick: (artistName: String) -> Unit = {},
    val onGenreClick: (genreName: String) -> Unit = {},
    val onPlaylistClick: (id: Long, title: String, typeName: String) -> Unit = { _, _, _ -> },
    val onInfoClick: (Long) -> Unit = {},
    val onTagEditClick: (Long) -> Unit = {},
    val onShareClick: (song: SongUiModel) -> Unit = {},
)
