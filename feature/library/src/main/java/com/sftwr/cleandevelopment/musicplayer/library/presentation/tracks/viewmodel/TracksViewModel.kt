package com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.viewmodel

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AddSongToPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSongSortOptionUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SaveSongSortOptionUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ShuffleTracksUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SortSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.core.util.ShareUtils
import com.sftwr.cleandevelopment.musicplayer.library.core.util.formatTime
import com.sftwr.cleandevelopment.musicplayer.library.presentation.common.PlayerUiEvent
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

import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager

@HiltViewModel
class TracksViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository,
    private val getPlaylistsUseCase: GetPlaylistsUseCase,
    private val addSongToPlaylistUseCase: AddSongToPlaylistUseCase,
    private val getSongSortOptionUseCase: GetSongSortOptionUseCase,
    private val saveSongSortOptionUseCase: SaveSongSortOptionUseCase,
    private val sortSongsUseCase: SortSongsUseCase,
    private val shuffleTracksUseCase: ShuffleTracksUseCase,
    private val playerManager: PlayerController,
    private val savedStateHandle: SavedStateHandle,
    val adManager: AdManager,
) : ViewModel() {

    var scrollIndex: Int
        get() = savedStateHandle.get<Int>("scroll_index") ?: 0
        set(value) {
            savedStateHandle["scroll_index"] = value
        }

    var scrollOffset: Int
        get() = savedStateHandle.get<Int>("scroll_offset") ?: 0
        set(value) {
            savedStateHandle["scroll_offset"] = value
        }

    private val _isLoading = MutableStateFlow(true)
    private val _isRefreshing = MutableStateFlow(false)
    private val _targetSongForPlaylist = MutableStateFlow<SongUiModel?>(null)
    private val _multiSelectState = MutableStateFlow(MultiSelectState<String>())
    private val _showBatchDeleteDialog = MutableStateFlow(false)

    val sortOption: StateFlow<SongSortOption> = getSongSortOptionUseCase("tracks")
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

    private val allSongUiModels: StateFlow<List<SongUiModel>> = combine(
        musicRepository.getDeviceSongs(),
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
                durationInMs = song.duration,
            )
        }
    }
        .onEach { songUiModels ->
            playerManager.setSongs(songUiModels)
            _multiSelectState.update { it.pruneStale(songUiModels.map { song -> song.id }) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val uiState: StateFlow<TracksUiState> = combine(
        combine(allSongUiModels, getPlaylistsUseCase(), _targetSongForPlaylist) { songs, playlists, target ->
            Triple(songs, playlists, target)
        },
        combine(_isLoading, sortOption, _multiSelectState, _showBatchDeleteDialog) { loading, option, selectState, showDelete ->
            Quad(loading, option, selectState, showDelete)
        }
    ) { (songs, playlists, target), (loading, option, selectState, showDelete) ->
        TracksUiState(
            songs = songs,
            playlists = playlists,
            customPlaylists = playlists.filterIsInstance<Playlist.Custom>(),
            targetSongForPlaylist = target,
            isLoading = loading,
            sortOption = option,
            showAlphabetIndex = option.field == SongSortField.ALPHABETICAL,
            multiSelectState = selectState,
            showBatchDeleteDialog = showDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TracksUiState(isLoading = true)
    )

    private val _uiEvent = Channel<TracksUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    private val _deleteEvent = Channel<PlayerUiEvent>()
    val deleteEvent = _deleteEvent.receiveAsFlow()

    val currentPlayingSong = playerManager.currentSong
    val isPlayerPlaying = playerManager.isPlaying

    init {
        syncTracks()
        viewModelScope.launch {
            _multiSelectState.collect {
                playerManager.setSelectionModeActive(it.isSelectionMode)
            }
        }
    }

    private var pendingDeleteSongIds: List<Long>? = null

    fun onSortFieldSelected(field: SongSortField) {
        viewModelScope.launch {
            val current = sortOption.value
            val newDirection = if (field == current.field) {
                if (current.direction == SortDirection.ASCENDING) SortDirection.DESCENDING else SortDirection.ASCENDING
            } else {
                SortDirection.ASCENDING
            }
            saveSongSortOptionUseCase("tracks", SongSortOption(field, newDirection))
        }
    }

    fun onToggleSortDirection() {
        viewModelScope.launch {
            val current = sortOption.value
            val newDirection = if (current.direction == SortDirection.ASCENDING) SortDirection.DESCENDING else SortDirection.ASCENDING
            saveSongSortOptionUseCase("tracks", SongSortOption(current.field, newDirection))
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
                _deleteEvent.send(PlayerUiEvent.ShowToast(context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_added_to_playlist, playlist.name)))
            } else {
                _deleteEvent.send(PlayerUiEvent.ShowToast(context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_add_to_playlist_failed)))
            }
            onClearSelection()
            closeAddToPlaylistDialog()
        }
    }

    fun toggleFavorite(songId: Long, isFavorite: Boolean) {
        viewModelScope.launch {
            playlistRepository.toggleFavorite(songId, isFavorite)
            val msg = if (isFavorite) context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_added_to_favorites) else context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_removed_from_favorites)
            _deleteEvent.send(PlayerUiEvent.ShowToast(msg))
            closeAddToPlaylistDialog()
        }
    }

    fun deleteCurrentOrSelectedSong(songId: Long) {
        executeBatchDelete(listOf(songId))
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

    fun onAppResumed() {
        viewModelScope.launch {
            musicRepository.syncWithDevice()
        }
    }

    private fun syncTracks() {
        viewModelScope.launch {
            _isLoading.value = true
            musicRepository.syncWithDevice()
            _isLoading.value = false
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
                title = "${selectedIds.size} ${context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.tracks)}"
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

    fun onDismissBatchDeleteDialog() {
        _showBatchDeleteDialog.value = false
    }

    private fun handleDeleteResult(result: DeleteResult) {
        viewModelScope.launch {
            when (result) {
                is DeleteResult.Success -> {
                    _deleteEvent.send(PlayerUiEvent.ShowToast(context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_song_deleted_successfully)))
                    onClearSelection()
                    pendingDeleteSongIds = null
                }

                is DeleteResult.RequiresPermission -> {
                    _deleteEvent.send(PlayerUiEvent.ShowDeletePermissionDialog(result.intentSender as android.content.IntentSender))
                }

                is DeleteResult.Error -> {
                    _deleteEvent.send(PlayerUiEvent.ShowToast(context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_song_delete_error)))
                    pendingDeleteSongIds = null
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

sealed interface TracksUiEvent {
    object NavigateToSearch : TracksUiEvent
}
