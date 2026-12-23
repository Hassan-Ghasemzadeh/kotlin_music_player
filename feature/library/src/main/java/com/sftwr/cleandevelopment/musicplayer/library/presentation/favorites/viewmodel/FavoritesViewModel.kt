package com.sftwr.cleandevelopment.musicplayer.library.presentation.favorites.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AddSongToPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetFavoriteAlbumsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetFavoriteArtistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetFavoriteGenresUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSongSortOptionUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SaveSongSortOptionUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SortSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.core.util.formatTime
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import com.sftwr.cleandevelopment.musicplayer.model.SortDirection
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing favorite tracks, favorite albums, favorite artists, favorite genres, and sorting state.
 */
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    getPlaylistSongsUseCase: GetPlaylistSongsUseCase,
    getFavoriteAlbumsUseCase: GetFavoriteAlbumsUseCase,
    getFavoriteArtistsUseCase: GetFavoriteArtistsUseCase,
    getFavoriteGenresUseCase: GetFavoriteGenresUseCase,
    getPlaylistsUseCase: GetPlaylistsUseCase,
    private val addSongToPlaylistUseCase: AddSongToPlaylistUseCase,
    private val getSongSortOptionUseCase: GetSongSortOptionUseCase,
    private val saveSongSortOptionUseCase: SaveSongSortOptionUseCase,
    private val sortSongsUseCase: SortSongsUseCase,
    private val playlistRepository: PlaylistRepository,
    private val playerManager: PlayerController,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val _selectedTabIndex = MutableStateFlow(0)
    private val _targetSongForPlaylist = MutableStateFlow<SongUiModel?>(null)
    private val _isLoading = MutableStateFlow(false)

    val currentSong: StateFlow<SongUiModel?> = playerManager.currentSong
    val isPlayingGlobal: StateFlow<Boolean> = playerManager.isPlaying

    private val _toastChannel = Channel<String>()
    val toastEvent = _toastChannel.receiveAsFlow()

    val sortOption: StateFlow<SongSortOption> = getSongSortOptionUseCase("favorites")
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SongSortOption()
        )

    val showAlphabetIndex: StateFlow<Boolean> = sortOption
        .map { it.field == SongSortField.ALPHABETICAL }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    private val favoriteSongUiModels: StateFlow<List<SongUiModel>> = combine(
        getPlaylistSongsUseCase(-4L, PlaylistType.FAVORITES),
        sortOption
    ) { domainSongs, option ->
        val sortedSongs = sortSongsUseCase(domainSongs, option)
        sortedSongs.map { song ->
            SongUiModel(
                id = song.id.toString(),
                title = song.title,
                artist = song.artist,
                duration = song.duration.formatTime(),
                uri = song.path,
                year = song.year,
                album = song.album,
                genre = song.genre,
                albumId = song.albumId,
                albumArtUri = song.albumArtUri,
                isFavorite = song.isFavorite,
                durationInMs = song.duration
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private data class FavoriteData(
        val songs: List<SongUiModel>,
        val albums: List<Album>,
        val artists: List<Artist>,
        val genres: List<GenreItem>
    )

    private val favoriteDataFlow = combine(
        favoriteSongUiModels,
        getFavoriteAlbumsUseCase(),
        getFavoriteArtistsUseCase(),
        getFavoriteGenresUseCase(),
        ::FavoriteData
    )

    val uiState: StateFlow<FavoritesUiState> = combine(
        _selectedTabIndex,
        favoriteDataFlow,
        getPlaylistsUseCase(),
        _targetSongForPlaylist,
        sortOption
    ) { tabIndex, favData, playlists, targetSong, option ->
        FavoritesUiState(
            selectedTabIndex = tabIndex,
            favoriteSongs = favData.songs,
            favoriteAlbums = favData.albums,
            favoriteArtists = favData.artists,
            favoriteGenres = favData.genres,
            playlists = playlists,
            targetSongForPlaylist = targetSong,
            isLoading = false,
            sortOption = option,
            showAlphabetIndex = option.field == SongSortField.ALPHABETICAL
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FavoritesUiState(isLoading = true)
    )

    fun onSortFieldSelected(field: SongSortField) {
        viewModelScope.launch {
            val current = sortOption.value
            val newDirection = if (field == current.field) {
                if (current.direction == SortDirection.ASCENDING) SortDirection.DESCENDING else SortDirection.ASCENDING
            } else {
                SortDirection.ASCENDING
            }
            saveSongSortOptionUseCase("favorites", SongSortOption(field, newDirection))
        }
    }

    fun onToggleSortDirection() {
        viewModelScope.launch {
            val current = sortOption.value
            val newDirection = if (current.direction == SortDirection.ASCENDING) SortDirection.DESCENDING else SortDirection.ASCENDING
            saveSongSortOptionUseCase("favorites", SongSortOption(current.field, newDirection))
        }
    }

    fun onTabSelected(index: Int) {
        _selectedTabIndex.value = index
    }

    fun onSongClicked(songId: String) {
        viewModelScope.launch {
            playerManager.playSongById(songId, uiState.value.favoriteSongs)
        }
    }

    fun playAllFavoriteSongs() {
        val songs = uiState.value.favoriteSongs
        if (songs.isNotEmpty()) {
            viewModelScope.launch {
                playerManager.setQueue(songs, startIndex = 0)
            }
        }
    }

    fun toggleFavorite(songId: Long, isFavorite: Boolean) {
        viewModelScope.launch {
            playlistRepository.toggleFavorite(songId, isFavorite)
            val msg = if (isFavorite) context.getString(R.string.toast_added_to_favorites) else context.getString(R.string.toast_removed_from_favorites)
            _toastChannel.send(msg)
            closeAddToPlaylistDialog()
        }
    }

    fun openAddToPlaylistDialog(song: SongUiModel) {
        _targetSongForPlaylist.value = song
    }

    fun closeAddToPlaylistDialog() {
        _targetSongForPlaylist.value = null
    }

    fun addSongToPlaylist(songId: Long, playlist: Playlist) {
        viewModelScope.launch {
            val result = addSongToPlaylistUseCase(playlist.id, songId)
            if (result.isSuccess) {
                _toastChannel.send(context.getString(R.string.toast_added_to_playlist, playlist.name))
            } else {
                _toastChannel.send(context.getString(R.string.toast_add_to_playlist_failed))
            }
            closeAddToPlaylistDialog()
        }
    }

    fun deleteSong(songId: Long) {
        viewModelScope.launch {
            playerManager.deleteSong(songId)
        }
    }
}
