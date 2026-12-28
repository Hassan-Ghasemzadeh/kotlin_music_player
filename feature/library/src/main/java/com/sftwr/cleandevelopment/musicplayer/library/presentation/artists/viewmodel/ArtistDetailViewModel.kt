package com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.viewmodel

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AddSongToPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetArtistAlbumsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetArtistSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSongSortOptionUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SaveSongSortOptionUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ShuffleTracksUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SortSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ToggleArtistFavoriteUseCase
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.core.util.ShareUtils
import com.sftwr.cleandevelopment.musicplayer.library.core.util.formatTime
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.model.MultiSelectState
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
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ArtistDetailViewModel @Inject constructor(
    getArtistSongsUseCase: GetArtistSongsUseCase,
    getArtistAlbumsUseCase: GetArtistAlbumsUseCase,
    getPlaylistsUseCase: GetPlaylistsUseCase,
    private val addSongToPlaylistUseCase: AddSongToPlaylistUseCase,
    private val toggleArtistFavoriteUseCase: ToggleArtistFavoriteUseCase,
    private val getSongSortOptionUseCase: GetSongSortOptionUseCase,
    private val saveSongSortOptionUseCase: SaveSongSortOptionUseCase,
    private val sortSongsUseCase: SortSongsUseCase,
    private val shuffleTracksUseCase: ShuffleTracksUseCase,
    private val playlistRepository: PlaylistRepository,
    private val playerManager: PlayerController,
    savedStateHandle: SavedStateHandle,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val savedArtistName: String = savedStateHandle.get<String>("artistName") ?: "Artist"
    val artistName: String get() = uiState.value.artistName.ifBlank { savedArtistName }

    private val _isLoading = MutableStateFlow(false)
    private val _targetSongForPlaylist = MutableStateFlow<SongUiModel?>(null)
    private val _multiSelectState = MutableStateFlow(MultiSelectState<String>())
    private val _showBatchDeleteDialog = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            _multiSelectState.collect {
                playerManager.setSelectionModeActive(it.isSelectionMode)
            }
        }
    }

    val currentSong: StateFlow<SongUiModel?> = playerManager.currentSong
    val isPlayingGlobal: StateFlow<Boolean> = playerManager.isPlaying

    private val _toastChannel = Channel<String>()
    val toastEvent = _toastChannel.receiveAsFlow()

    private val _deleteEvent = Channel<com.sftwr.cleandevelopment.musicplayer.library.presentation.common.PlayerUiEvent>()
    val deleteEvent = _deleteEvent.receiveAsFlow()

    private var pendingDeleteSongIds: List<Long>? = null

    val sortOption: StateFlow<SongSortOption> = getSongSortOptionUseCase("artist_detail")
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

    private val artistSongUiModels: StateFlow<List<SongUiModel>> = combine(
        getArtistSongsUseCase(savedArtistName),
        sortOption
    ) { rawSongs, option ->
        val sortedSongs = sortSongsUseCase(rawSongs, option)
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
    }
        .onEach { songUiModels ->
            _multiSelectState.update { it.pruneStale(songUiModels.map { song -> song.id }) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val uiState: StateFlow<ArtistDetailUiState> = combine(
        combine(artistSongUiModels, getArtistAlbumsUseCase(savedArtistName), getPlaylistsUseCase()) { songs, albums, playlists ->
            Triple(songs, albums, playlists)
        },
        combine(_targetSongForPlaylist, sortOption, _multiSelectState, _showBatchDeleteDialog) { targetSong, option, selectState, showDelete ->
            Quad(targetSong, option, selectState, showDelete)
        }
    ) { (songs, albums, playlists), (targetSong, option, selectState, showDelete) ->
        val dynamicArtistName = songs.firstOrNull()?.artist?.ifBlank { savedArtistName } ?: savedArtistName
        val isArtistFavorite = songs.isNotEmpty() && songs.all { it.isFavorite }
        ArtistDetailUiState(
            artistName = dynamicArtistName,
            albums = albums,
            songs = songs,
            playlists = playlists,
            targetSongForPlaylist = targetSong,
            isLoading = false,
            isFavorite = isArtistFavorite,
            sortOption = option,
            showAlphabetIndex = option.field == SongSortField.ALPHABETICAL,
            multiSelectState = selectState,
            showBatchDeleteDialog = showDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ArtistDetailUiState(artistName = savedArtistName, isLoading = true)
    )

    fun onSortFieldSelected(field: SongSortField) {
        viewModelScope.launch {
            val current = sortOption.value
            val newDirection = if (field == current.field) {
                if (current.direction == SortDirection.ASCENDING) SortDirection.DESCENDING else SortDirection.ASCENDING
            } else {
                SortDirection.ASCENDING
            }
            saveSongSortOptionUseCase("artist_detail", SongSortOption(field, newDirection))
        }
    }

    fun onToggleSortDirection() {
        viewModelScope.launch {
            val current = sortOption.value
            val newDirection = if (current.direction == SortDirection.ASCENDING) SortDirection.DESCENDING else SortDirection.ASCENDING
            saveSongSortOptionUseCase("artist_detail", SongSortOption(current.field, newDirection))
        }
    }

    fun onSongClicked(songId: String) {
        viewModelScope.launch {
            if (_multiSelectState.value.isSelectionMode) {
                onSongSelectToggle(songId)
            } else {
                playerManager.playSongById(songId, uiState.value.songs)
            }
        }
    }

    fun onSongLongClick(songId: String) {
        _multiSelectState.update { it.enterSelectionMode(songId) }
    }

    fun onSongSelectToggle(songId: String) {
        _multiSelectState.update { it.toggle(songId) }
    }

    fun onUpdateSelection(selectedIds: Set<String>) {
        _multiSelectState.update { it.updateSelection(selectedIds) }
    }

    fun onToggleSelectAll(visibleSongIds: List<String>) {
        _multiSelectState.update { it.toggleSelectAll(visibleSongIds) }
    }

    fun onClearSelection() {
        _multiSelectState.update { it.clear() }
    }

    fun onBatchPlaySelected() {
        val selectedIds = _multiSelectState.value.selectedIds
        val songsToPlay = uiState.value.songs.filter { it.id in selectedIds }
        if (songsToPlay.isNotEmpty()) {
            viewModelScope.launch {
                playerManager.setQueue(songsToPlay, startIndex = 0)
            }
        }
        onClearSelection()
    }

    fun onBatchAddSelectedToPlaylist() {
        val selectedIds = _multiSelectState.value.selectedIds
        val firstSong = uiState.value.songs.firstOrNull { it.id in selectedIds }
        if (firstSong != null) {
            _targetSongForPlaylist.value = firstSong.copy(
                title = "${selectedIds.size} ${context.getString(R.string.tracks)}"
            )
        }
    }

    fun onBatchShareSelected(context: Context) {
        val selectedIds = _multiSelectState.value.selectedIds
        val songsToShare = uiState.value.songs.filter { it.id in selectedIds }
        ShareUtils.shareSongs(context, songsToShare)
        onClearSelection()
    }

    fun onBatchDeleteClick() {
        _showBatchDeleteDialog.value = true
    }

    fun onEnterSelectionMode() {
        _multiSelectState.update { it.enterSelectionMode() }
    }

    fun onShuffleAll() {
        val songsToShuffle = uiState.value.songs
        if (songsToShuffle.isNotEmpty()) {
            viewModelScope.launch {
                val shuffled = shuffleTracksUseCase(songsToShuffle)
                playerManager.setQueue(shuffled, startIndex = 0)
            }
        }
    }

    fun onDismissBatchDeleteDialog() {
        _showBatchDeleteDialog.value = false
    }

    fun onConfirmBatchDeleteDevice() {
        val selectedIds = _multiSelectState.value.selectedIds.mapNotNull { it.toLongOrNull() }
        _showBatchDeleteDialog.value = false
        if (selectedIds.isEmpty()) return
        executeBatchDelete(selectedIds)
    }

    private fun executeBatchDelete(songIds: List<Long>) {
        pendingDeleteSongIds = songIds
        viewModelScope.launch {
            val result = playerManager.deleteSongs(songIds)
            handleDeleteResult(result)
        }
    }

    fun retryDeleteAfterPermission() {
        pendingDeleteSongIds?.let { ids ->
            executeBatchDelete(ids)
        }
    }

    private fun handleDeleteResult(result: DeleteResult) {
        viewModelScope.launch {
            when (result) {
                is DeleteResult.Success -> {
                    _deleteEvent.send(com.sftwr.cleandevelopment.musicplayer.library.presentation.common.PlayerUiEvent.ShowToast(context.getString(R.string.toast_song_deleted_successfully)))
                    onClearSelection()
                    pendingDeleteSongIds = null
                }

                is DeleteResult.RequiresPermission -> {
                    _deleteEvent.send(com.sftwr.cleandevelopment.musicplayer.library.presentation.common.PlayerUiEvent.ShowDeletePermissionDialog(result.intentSender as android.content.IntentSender))
                }

                is DeleteResult.Error -> {
                    _deleteEvent.send(com.sftwr.cleandevelopment.musicplayer.library.presentation.common.PlayerUiEvent.ShowToast(context.getString(R.string.toast_song_delete_error)))
                    pendingDeleteSongIds = null
                }
            }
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

    fun addSongToPlaylist(songId: Long, playlist: com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist) {
        viewModelScope.launch {
            val selectedIds = _multiSelectState.value.selectedIds.mapNotNull { it.toLongOrNull() }
            val idsToAdd = if (_multiSelectState.value.isSelectionMode && selectedIds.isNotEmpty()) {
                selectedIds
            } else {
                listOf(songId)
            }
            var successCount = 0
            idsToAdd.forEach { id ->
                val result = addSongToPlaylistUseCase(playlist.id, id)
                if (result.isSuccess) successCount++
            }
            if (successCount > 0) {
                _toastChannel.send(context.getString(R.string.toast_added_to_playlist, playlist.name))
            } else {
                _toastChannel.send(context.getString(R.string.toast_add_to_playlist_failed))
            }
            onClearSelection()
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

    fun toggleArtistFavorite(isFavorite: Boolean) {
        viewModelScope.launch {
            val result = toggleArtistFavoriteUseCase(artistName, isFavorite)
            if (result.isSuccess) {
                val msg = if (isFavorite) context.getString(R.string.toast_artist_added_to_favorites) else context.getString(R.string.toast_artist_removed_from_favorites)
                _toastChannel.send(msg)
            } else {
                _toastChannel.send(context.getString(R.string.toast_update_artist_favorites_failed))
            }
        }
    }

    fun deleteSong(songId: Long) {
        executeBatchDelete(listOf(songId))
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
