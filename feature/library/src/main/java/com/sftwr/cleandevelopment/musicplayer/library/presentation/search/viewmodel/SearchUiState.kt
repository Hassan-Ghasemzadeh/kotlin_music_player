package com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel

import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel

/**
 * Represents the UI state for the Search screen.
 */
data class SearchUiState(
    val songs: List<SongUiModel> = emptyList(),
    val query: String = "",
    val searchResults: List<SongUiModel> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val targetSongForPlaylist: SongUiModel? = null,
    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val currentPlayingSongId: String? = null,
    val isPlayingGlobal: Boolean = false,
)
