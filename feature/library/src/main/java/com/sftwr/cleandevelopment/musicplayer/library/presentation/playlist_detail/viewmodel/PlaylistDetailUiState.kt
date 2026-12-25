package com.sftwr.cleandevelopment.musicplayer.library.presentation.playlist_detail.viewmodel

import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.model.MultiSelectState
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption

/**
 * UI state for the detailed playlist view including multi-selection tracking and batch operations.
 */
data class PlaylistDetailUiState(
    val playlistId: Long = -1L,
    val playlistName: String = "",
    val playlistType: PlaylistType = PlaylistType.CUSTOM,
    val songs: List<SongUiModel> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val customPlaylists: List<Playlist> = emptyList(),
    val targetSongForPlaylist: SongUiModel? = null,
    val isLoading: Boolean = false,
    val isCustomPlaylist: Boolean = false,
    val sortOption: SongSortOption = SongSortOption(),
    val showAlphabetIndex: Boolean = true,
    val error: String? = null,
    val multiSelectState: MultiSelectState<String> = MultiSelectState(),
    val showBatchDeleteDialog: Boolean = false,
)
