package com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.SearchCategory
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AddSongToPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetAlbumsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetArtistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetDeviceSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetGenresUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SearchMediaUseCase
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
 * ViewModel responsible for managing search query inputs reactively across all 5 media entity types
 * (Songs, Albums, Artists, Genres, Playlists), category filtering, track deletion, playlists,
 * favorites, and mapping search result sets to UI models.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val getDeviceSongsUseCase: GetDeviceSongsUseCase,
    private val getAlbumsUseCase: GetAlbumsUseCase,
    private val getArtistsUseCase: GetArtistsUseCase,
    private val getGenresUseCase: GetGenresUseCase,
    private val getPlaylistsUseCase: GetPlaylistsUseCase,
    private val searchMediaUseCase: SearchMediaUseCase,
    private val addSongToPlaylistUseCase: AddSongToPlaylistUseCase,
    private val playlistRepository: PlaylistRepository,
    private val playerManager: PlayerController,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow(SearchCategory.ALL)
    private val _targetSongForPlaylist = MutableStateFlow<SongUiModel?>(null)

    private val _deleteEvent = Channel<SearchPlayerUiEvent>()
    val deleteEvent = _deleteEvent.receiveAsFlow()

    val currentPlayingSong = playerManager.currentSong
    val isPlayerPlaying = playerManager.isPlaying

    private val mediaDataFlow = combine(
        getDeviceSongsUseCase(),
        getAlbumsUseCase(),
        getArtistsUseCase(),
        getGenresUseCase(),
        getPlaylistsUseCase()
    ) { songs, albums, artists, genres, playlists ->
        MediaDataHolder(songs, albums, artists, genres, playlists)
    }

    val uiState: StateFlow<SearchUiState> = combine(
        _query,
        _selectedCategory,
        mediaDataFlow,
        _targetSongForPlaylist,
        combine(playerManager.currentSong, playerManager.isPlaying, ::Pair)
    ) { query, category, mediaData, targetSong, (currentSong, isPlaying) ->
        val (domainSongs, albums, artists, genres, playlists) = mediaData

        val searchResult = searchMediaUseCase(
            query = query,
            songs = domainSongs,
            albums = albums,
            artists = artists,
            genres = genres,
            playlists = playlists,
            category = category
        )

        val songUiModelMap = domainSongs.associate { song ->
            song.id to SongUiModel(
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

        val allSongUiModels = domainSongs.mapNotNull { songUiModelMap[it.id] }
        val matchingSongUiModels = searchResult.songs.mapNotNull { songUiModelMap[it.id] }

        SearchUiState(
            songs = allSongUiModels,
            query = query,
            selectedCategory = category,
            searchResults = matchingSongUiModels,
            matchingSongs = matchingSongUiModels,
            matchingAlbums = searchResult.albums,
            matchingArtists = searchResult.artists,
            matchingGenres = searchResult.genres,
            matchingPlaylists = searchResult.playlists,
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
        // Handled reactively by mediaDataFlow collection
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
     * Updates selected category filter chip.
     */
    fun onCategorySelected(category: SearchCategory) {
        _selectedCategory.value = category
    }

    /**
     * Handles Action Button clicks on the search header.
     */
    fun onActionButtonClicked() {
        viewModelScope.launch {
            _deleteEvent.send(SearchPlayerUiEvent.ActionButtonClicked)
        }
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

private data class MediaDataHolder(
    val songs: List<Song>,
    val albums: List<Album>,
    val artists: List<Artist>,
    val genres: List<GenreItem>,
    val playlists: List<Playlist>
)

/**
 * UI events related to search, action button, and file management actions.
 */
sealed interface SearchPlayerUiEvent {
    data class ShowDeletePermissionDialog(val intentSender: android.content.IntentSender) :
        SearchPlayerUiEvent

    data class ShowToast(val message: String) : SearchPlayerUiEvent

    data object ActionButtonClicked : SearchPlayerUiEvent
}
