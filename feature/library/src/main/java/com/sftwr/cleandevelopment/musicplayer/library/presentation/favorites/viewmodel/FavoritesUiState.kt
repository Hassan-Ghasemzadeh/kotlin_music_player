package com.sftwr.cleandevelopment.musicplayer.library.presentation.favorites.viewmodel

import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.model.MultiSelectState
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption

/**
 * UI State for the dedicated Favorites screen containing favorite tracks, albums, artists, genres, sort options, and multi-selection mode.
 */
data class FavoritesUiState(
    val selectedTabIndex: Int = 0,
    val favoriteSongs: List<SongUiModel> = emptyList(),
    val favoriteAlbums: List<Album> = emptyList(),
    val favoriteArtists: List<Artist> = emptyList(),
    val favoriteGenres: List<GenreItem> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val targetSongForPlaylist: SongUiModel? = null,
    val isLoading: Boolean = false,
    val sortOption: SongSortOption = SongSortOption(),
    val showAlphabetIndex: Boolean = true,
    val multiSelectState: MultiSelectState<String> = MultiSelectState(),
    val showBatchDeleteDialog: Boolean = false,
)
