package com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.viewmodel

import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.model.MultiSelectState
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption

data class ArtistDetailUiState(
    val artistName: String,
    val albums: List<Album> = emptyList(),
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
