package com.sftwr.cleandevelopment.musicplayer.library.presentation.genres.viewmodel

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AddSongToPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetGenreSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ToggleGenreFavoriteUseCase
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.core.util.formatTime
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing tracks belonging to a specific genre.
 */
@HiltViewModel
class GenreDetailViewModel @Inject constructor(
    getGenreSongsUseCase: GetGenreSongsUseCase,
    getPlaylistsUseCase: GetPlaylistsUseCase,
    private val addSongToPlaylistUseCase: AddSongToPlaylistUseCase,
    private val toggleGenreFavoriteUseCase: ToggleGenreFavoriteUseCase,
    private val playlistRepository: PlaylistRepository,
    private val playerManager: PlayerController,
    savedStateHandle: SavedStateHandle,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val savedGenreName: String = savedStateHandle.get<String>("genreName") ?: "Genre"
    val genreName: String get() = uiState.value.genreName.ifBlank { savedGenreName }

    private val _isLoading = MutableStateFlow(false)
    private val _targetSongForPlaylist = MutableStateFlow<SongUiModel?>(null)

    val currentSong: StateFlow<SongUiModel?> = playerManager.currentSong
    val isPlayingGlobal: StateFlow<Boolean> = playerManager.isPlaying

    private val _toastChannel = Channel<String>()
    val toastEvent = _toastChannel.receiveAsFlow()

    val uiState: StateFlow<GenreDetailUiState> = combine(
        getGenreSongsUseCase(savedGenreName),
        getPlaylistsUseCase(),
        _targetSongForPlaylist,
        _isLoading
    ) { songs, playlists, targetSong, isLoading ->
        val songUiModels = songs.map { song ->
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
        val dynamicGenreName = songUiModels.firstOrNull()?.genre?.ifBlank { savedGenreName } ?: savedGenreName
        val isGenreFavorite = songUiModels.isNotEmpty() && songUiModels.all { it.isFavorite }
        GenreDetailUiState(
            genreName = dynamicGenreName,
            songs = songUiModels,
            playlists = playlists,
            targetSongForPlaylist = targetSong,
            isLoading = isLoading,
            isFavorite = isGenreFavorite
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GenreDetailUiState(genreName = savedGenreName, isLoading = true)
    )

    fun onSongClicked(songId: String) {
        viewModelScope.launch {
            playerManager.playSongById(songId, uiState.value.songs)
        }
    }

    fun playAll() {
        val songs = uiState.value.songs
        if (songs.isNotEmpty()) {
            viewModelScope.launch {
                playerManager.setQueue(songs, startIndex = 0)
            }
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

    fun toggleFavorite(songId: Long, isFavorite: Boolean) {
        viewModelScope.launch {
            playlistRepository.toggleFavorite(songId, isFavorite)
            val msg = if (isFavorite) context.getString(R.string.toast_added_to_favorites) else context.getString(R.string.toast_removed_from_favorites)
            _toastChannel.send(msg)
            closeAddToPlaylistDialog()
        }
    }

    fun toggleGenreFavorite(isFavorite: Boolean) {
        viewModelScope.launch {
            val result = toggleGenreFavoriteUseCase(genreName, isFavorite)
            if (result.isSuccess) {
                val msg = if (isFavorite) context.getString(R.string.toast_added_to_favorites) else context.getString(R.string.toast_removed_from_favorites)
                _toastChannel.send(msg)
            } else {
                _toastChannel.send(context.getString(R.string.toast_update_genre_favorites_failed))
            }
        }
    }

    fun deleteSong(songId: Long) {
        viewModelScope.launch {
            playerManager.deleteSong(songId)
        }
    }
}
