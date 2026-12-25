package com.sftwr.cleandevelopment.musicplayer.library.presentation.albums.viewmodel

import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.model.MultiSelectState
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption

/**
 * UI state for the Album Detail screen including songs, playlist dialog state, sorting options, and multi-selection mode.
 */
data class AlbumDetailUiState(
    val albumId: Long = -1L,
    val albumTitle: String = "",
    val artistName: String = "",
    val songs: List<SongUiModel> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val targetSongForPlaylist: SongUiModel? = null,
    val isLoading: Boolean = false,
    val isFavorite: Boolean = false,
    val sortOption: SongSortOption = SongSortOption(),
    val showAlphabetIndex: Boolean = true,
    val multiSelectState: MultiSelectState<String> = MultiSelectState(),
    val showBatchDeleteDialog: Boolean = false,
)
