package com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel

import android.content.Context
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AddSongToPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetDeviceSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.core.util.formatTime
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel responsible for managing search query inputs reactively, executing song search,
 * handling audio track deletions, playlists, favorites, and mapping query result sets to UI models.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val getDeviceSongsUseCase: GetDeviceSongsUseCase,
    private val getPlaylistsUseCase: GetPlaylistsUseCase,
    private val addSongToPlaylistUseCase: AddSongToPlaylistUseCase,
    private val playlistRepository: PlaylistRepository,
    private val playerManager: PlayerController,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _targetSongForPlaylist = MutableStateFlow<SongUiModel?>(null)

    private val _deleteEvent = Channel<SearchPlayerUiEvent>()
    val deleteEvent = _deleteEvent.receiveAsFlow()

    val currentPlayingSong = playerManager.currentSong
    val isPlayerPlaying = playerManager.isPlaying

    private val allSongUiModels: StateFlow<List<SongUiModel>> = getDeviceSongsUseCase()
        .map { domainSongs ->
            domainSongs.map { song ->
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
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val uiState: StateFlow<SearchUiState> = combine(
        _query,
        allSongUiModels,
        getPlaylistsUseCase(),
        _targetSongForPlaylist,
        combine(playerManager.currentSong, playerManager.isPlaying, ::Pair)
    ) { query, songUiModels, playlists, targetSong, (currentSong, isPlaying) ->
        val searchResults = if (query.isBlank()) {
            emptyList()
        } else {
            val trimmed = query.trim().lowercase()
            songUiModels.filter { song ->
                song.title.lowercase().contains(trimmed) ||
                        song.artist.lowercase().contains(trimmed) ||
                        song.album.lowercase().contains(trimmed)
            }
        }

        SearchUiState(
            songs = songUiModels,
            query = query,
            searchResults = searchResults,
            playlists = playlists,
            targetSongForPlaylist = targetSong,
            isLoading = false,
            isSearching = query.isNotBlank(),
            currentPlayingSongId = currentSong?.id,
            isPlayingGlobal = isPlaying
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SearchUiState(isLoading = true)
    )

    private var pendingDeleteSongId: Long? = null
    private var pendingDeleteSongStringId: String? = null

    fun openAddToPlaylistDialog(song: SongUiModel) {
        _targetSongForPlaylist.value = song
    }

    fun closeAddToPlaylistDialog() {
        _targetSongForPlaylist.value = null
    }

    fun addSongToPlaylist(songId: Long, playlist: Playlist) {
        viewModelScope.launch {
            val result = addSongToPlaylistUseCase(playlist.id, songId)
            val msg = if (result.isSuccess) context.getString(
                R.string.toast_added_to_playlist,
                playlist.name
            ) else context.getString(R.string.toast_add_to_playlist_failed)
            _deleteEvent.send(SearchPlayerUiEvent.ShowToast(msg))
            closeAddToPlaylistDialog()
        }
    }

    fun toggleFavorite(songId: Long, isFavorite: Boolean) {
        viewModelScope.launch {
            playlistRepository.toggleFavorite(songId, isFavorite)
            val msg =
                if (isFavorite) context.getString(R.string.toast_added_to_favorites) else context.getString(
                    R.string.toast_removed_from_favorites
                )
            _deleteEvent.send(SearchPlayerUiEvent.ShowToast(msg))
        }
    }

    /**
     * Initiates deletion workflow for the selected track and caches its identifiers for permission handling.
     */
    fun deleteCurrentOrSelectedSong(songId: Long) {
        pendingDeleteSongId = songId
        pendingDeleteSongStringId = songId.toString()
        viewModelScope.launch {
            val result = playerManager.deleteSong(songId)
            handleDeleteResult(result)
        }
    }

    /**
     * Retries song deletion after system write/delete permission is granted by the user.
     */
    fun retryDeleteAfterPermission() {
        pendingDeleteSongId?.let { id ->
            deleteCurrentOrSelectedSong(id)
            pendingDeleteSongId = null
        }
    }

    /**
     * Refreshes search cache and re-fetches device tracks list asynchronously.
     */
    fun refreshSearch() {
        // Handled reactively by getDeviceSongsUseCase flow collection
    }

    /**
     * Processes file deletion results and updates search result states or triggers permission dialogues.
     */
    private fun handleDeleteResult(result: DeleteResult) {
        viewModelScope.launch {
            when (result) {
                is DeleteResult.Success -> {
                    _deleteEvent.send(SearchPlayerUiEvent.ShowToast(context.getString(R.string.toast_song_deleted_successfully)))
                    pendingDeleteSongId = null
                    pendingDeleteSongStringId = null
                }

                is DeleteResult.RequiresPermission -> {
                    _deleteEvent.send(SearchPlayerUiEvent.ShowDeletePermissionDialog(result.intentSender as android.content.IntentSender))
                }

                is DeleteResult.Error -> {
                    _deleteEvent.send(SearchPlayerUiEvent.ShowToast(context.getString(R.string.toast_song_delete_error)))
                }
            }
        }
    }

    /**
     * Handles text changes in the search input query field.
     */
    fun onQueryChanged(query: String) {
        _query.value = query
    }

    /**
     * Clears active search query input and resets search results.
     */
    fun onClearQuery() {
        _query.value = ""
    }

    /**
     * Handles search result item selection, sets active queue, and prepares playback.
     */
    fun onSongClicked(songId: String) {
        viewModelScope.launch {
            playerManager.playSongById(songId, uiState.value.songs)
        }
    }
}

/**
 * UI events related to search and file management actions.
 */
sealed interface SearchPlayerUiEvent {
    data class ShowDeletePermissionDialog(val intentSender: android.content.IntentSender) :
        SearchPlayerUiEvent

    data class ShowToast(val message: String) : SearchPlayerUiEvent
}
