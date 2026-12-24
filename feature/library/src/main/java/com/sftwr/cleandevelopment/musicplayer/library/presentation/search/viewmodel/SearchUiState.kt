package com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel

import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.SearchCategory
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel

/**
 * Represents the UI state for the Search screen, supporting multi-category media search across
 * Songs, Albums, Artists, Genres, and Playlists.
 */
data class SearchUiState(
    val songs: List<SongUiModel> = emptyList(),
    val query: String = "",
    val selectedCategory: SearchCategory = SearchCategory.ALL,
    val searchResults: List<SongUiModel> = emptyList(),
    val matchingSongs: List<SongUiModel> = emptyList(),
    val matchingAlbums: List<Album> = emptyList(),
    val matchingArtists: List<Artist> = emptyList(),
    val matchingGenres: List<GenreItem> = emptyList(),
    val matchingPlaylists: List<Playlist> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val targetSongForPlaylist: SongUiModel? = null,
    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val currentPlayingSongId: String? = null,
    val isPlayingGlobal: Boolean = false,
) {
    val totalResultCount: Int
        get() = matchingSongs.size + matchingAlbums.size + matchingArtists.size + matchingGenres.size + matchingPlaylists.size

    val hasResults: Boolean
        get() = totalResultCount > 0
}
