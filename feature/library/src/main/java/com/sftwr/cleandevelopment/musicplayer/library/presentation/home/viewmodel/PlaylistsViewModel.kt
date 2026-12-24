package com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistActionPolicy
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistMenuAction
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.CreateCustomPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.DeletePlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetDeviceSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistSortOptionUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.PlayPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.RenamePlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SavePlaylistSortOptionUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SharePlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SortPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.core.util.formatTime
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.model.PlaylistSortOption
import com.sftwr.cleandevelopment.musicplayer.model.SortDirection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing playlist state, custom playlist creation flow,
 * track multi-selection, overflow context menu actions, and real-time Room database updates.
 */
@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    getPlaylistsUseCase: GetPlaylistsUseCase,
    getDeviceSongsUseCase: GetDeviceSongsUseCase,
    private val createCustomPlaylistUseCase: CreateCustomPlaylistUseCase,
    private val renamePlaylistUseCase: RenamePlaylistUseCase? = null,
    private val deletePlaylistUseCase: DeletePlaylistUseCase? = null,
    private val playPlaylistUseCase: PlayPlaylistUseCase? = null,
    private val sharePlaylistUseCase: SharePlaylistUseCase? = null,
    private val playerController: PlayerController? = null,
    private val sortPlaylistsUseCase: SortPlaylistsUseCase = SortPlaylistsUseCase(),
    private val getPlaylistSortOptionUseCase: GetPlaylistSortOptionUseCase? = null,
    private val savePlaylistSortOptionUseCase: SavePlaylistSortOptionUseCase? = null
) : ViewModel() {

    private val _dialogState = MutableStateFlow(DialogState())
    private val _localSortOption = MutableStateFlow(PlaylistSortOption(field = PlaylistSortOption.Field.ALPHABETICAL, direction = SortDirection.ASCENDING))

    val sortOption: StateFlow<PlaylistSortOption> = getPlaylistSortOptionUseCase?.invoke()
        ?.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PlaylistSortOption(field = PlaylistSortOption.Field.ALPHABETICAL, direction = SortDirection.ASCENDING)
        ) ?: _localSortOption.asStateFlow()

    private val _effectChannel = Channel<PlaylistsUiEffect>(Channel.BUFFERED)
    val effect: Flow<PlaylistsUiEffect> = _effectChannel.receiveAsFlow()

    private data class DialogState(
        val isNameDialogVisible: Boolean = false,
        val isTrackSelectionVisible: Boolean = false,
        val name: String = "",
        val error: String? = null,
        val selectedSongIds: Set<Long> = emptySet(),
        val searchQuery: String = "",
        val activeMenuPlaylistId: Long? = null,
        val renameTargetPlaylist: PlaylistUiItem? = null,
        val renameInputName: String = "",
        val renameError: String? = null,
        val deleteTargetPlaylist: PlaylistUiItem? = null,
        val showBackupRestoreDialog: Boolean = false
    )

    val uiState: StateFlow<PlaylistsUiState> = combine(
        getPlaylistsUseCase(),
        getDeviceSongsUseCase(),
        _dialogState,
        sortOption
    ) { playlists, domainSongs, dialog, option ->
        val sortedDomainPlaylists = sortPlaylistsUseCase(playlists, option)
        val items = sortedDomainPlaylists.map { it.toUiItem() }
        val songModels = domainSongs.map { song ->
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
                durationInMs = song.duration,
            )
        }
        val filteredSongs = if (dialog.searchQuery.isBlank()) {
            songModels
        } else {
            songModels.filter {
                it.title.contains(dialog.searchQuery, ignoreCase = true) ||
                        it.artist.contains(dialog.searchQuery, ignoreCase = true)
            }
        }

        PlaylistsUiState(
            playlists = items,
            totalPlaylistCount = items.size,
            isLoading = false,
            isNameDialogVisible = dialog.isNameDialogVisible,
            isTrackSelectionVisible = dialog.isTrackSelectionVisible,
            newPlaylistName = dialog.name,
            nameError = dialog.error,
            availableSongs = filteredSongs,
            selectedSongIds = dialog.selectedSongIds,
            trackSearchQuery = dialog.searchQuery,
            activeMenuPlaylistId = dialog.activeMenuPlaylistId,
            renameTargetPlaylist = dialog.renameTargetPlaylist,
            renameInputName = dialog.renameInputName,
            renameError = dialog.renameError,
            deleteTargetPlaylist = dialog.deleteTargetPlaylist,
            sortOption = option,
            showAlphabetIndex = option.field == PlaylistSortOption.Field.ALPHABETICAL,
            showBackupRestoreDialog = dialog.showBackupRestoreDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlaylistsUiState(isLoading = true)
    )

    fun onSortOptionSelected(field: PlaylistSortOption.Field) {
        val current = sortOption.value
        val newDirection = if (field == current.field) {
            if (current.direction == SortDirection.ASCENDING) SortDirection.DESCENDING else SortDirection.ASCENDING
        } else {
            SortDirection.ASCENDING
        }
        val newOption = PlaylistSortOption(field, newDirection)
        _localSortOption.value = newOption
        if (savePlaylistSortOptionUseCase != null) {
            viewModelScope.launch {
                savePlaylistSortOptionUseCase.invoke(newOption)
            }
        }
    }

    fun onToggleSortDirection() {
        val current = sortOption.value
        val newDirection = if (current.direction == SortDirection.ASCENDING) SortDirection.DESCENDING else SortDirection.ASCENDING
        val newOption = PlaylistSortOption(current.field, newDirection)
        _localSortOption.value = newOption
        if (savePlaylistSortOptionUseCase != null) {
            viewModelScope.launch {
                savePlaylistSortOptionUseCase.invoke(newOption)
            }
        }
    }

    fun onBackupClick() {
        _dialogState.update { it.copy(showBackupRestoreDialog = true) }
    }

    fun onRestoreClick() {
        _dialogState.update { it.copy(showBackupRestoreDialog = true) }
    }

    fun onDismissBackupRestoreDialog() {
        _dialogState.update { it.copy(showBackupRestoreDialog = false) }
    }

    fun onOpenPlaylistMenu(playlistId: Long) {
        _dialogState.update { it.copy(activeMenuPlaylistId = playlistId) }
    }

    fun onDismissPlaylistMenu() {
        _dialogState.update { it.copy(activeMenuPlaylistId = null) }
    }

    fun onPlaylistActionSelected(playlistItem: PlaylistUiItem, action: PlaylistMenuAction) {
        onDismissPlaylistMenu()
        when (action) {
            PlaylistMenuAction.PLAY -> playPlaylist(playlistItem)
            PlaylistMenuAction.RENAME -> {
                if (playlistItem.capabilities.canRename) {
                    _dialogState.update {
                        it.copy(
                            renameTargetPlaylist = playlistItem,
                            renameInputName = playlistItem.title,
                            renameError = null
                        )
                    }
                }
            }
            PlaylistMenuAction.DELETE -> {
                if (playlistItem.capabilities.canDelete) {
                    _dialogState.update {
                        it.copy(deleteTargetPlaylist = playlistItem)
                    }
                }
            }
            PlaylistMenuAction.SHARE -> sharePlaylist(playlistItem)
        }
    }

    fun playPlaylist(playlistItem: PlaylistUiItem) {
        if (playlistItem.trackCount == 0) {
            _effectChannel.trySend(PlaylistsUiEffect.ShowSnackbar("Playlist is empty"))
            return
        }
        viewModelScope.launch {
            if (playPlaylistUseCase != null) {
                val result = playPlaylistUseCase.invoke(playlistItem.id, playlistItem.type, playlistItem.trackCount)
                result.onSuccess { domainSongs ->
                    val songUiModels = domainSongs.map { song ->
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
                            durationInMs = song.duration,
                        )
                    }
                    if (playerController != null) {
                        playerController.setQueue(songUiModels, startIndex = 0)
                    } else {
                        _effectChannel.send(PlaylistsUiEffect.PlayPlaylist(songUiModels))
                    }
                }.onFailure {
                    _effectChannel.send(PlaylistsUiEffect.ShowSnackbar(it.message ?: "Failed to play playlist"))
                }
            }
        }
    }

    fun sharePlaylist(playlistItem: PlaylistUiItem) {
        if (playlistItem.trackCount == 0) {
            _effectChannel.trySend(PlaylistsUiEffect.ShowSnackbar("Cannot share an empty playlist"))
            return
        }
        viewModelScope.launch {
            if (sharePlaylistUseCase != null) {
                val result = sharePlaylistUseCase.invoke(playlistItem.id, playlistItem.title, playlistItem.type, playlistItem.trackCount)
                result.onSuccess { payload ->
                    _effectChannel.send(PlaylistsUiEffect.SharePlaylist(payload.title, payload.uris))
                }.onFailure { error ->
                    _effectChannel.send(PlaylistsUiEffect.ShowSnackbar(error.message ?: "Cannot share empty playlist"))
                }
            }
        }
    }

    fun onRenameInputChanged(newName: String) {
        val error = if (newName.isNotBlank() && newName.length > 50) {
            "Playlist name must be under 50 characters"
        } else {
            null
        }
        _dialogState.update { it.copy(renameInputName = newName, renameError = error) }
    }

    fun confirmRenamePlaylist() {
        val target = _dialogState.value.renameTargetPlaylist ?: return
        val newName = _dialogState.value.renameInputName.trim()
        if (newName.isBlank()) {
            _dialogState.update { it.copy(renameError = "Playlist name cannot be empty") }
            return
        }
        viewModelScope.launch {
            if (renamePlaylistUseCase != null) {
                val result = renamePlaylistUseCase.invoke(target.id, !target.isDefault, newName)
                result.onSuccess {
                    _dialogState.update {
                        it.copy(
                            renameTargetPlaylist = null,
                            renameInputName = "",
                            renameError = null
                        )
                    }
                    _effectChannel.send(PlaylistsUiEffect.ShowSnackbar("Playlist renamed"))
                }.onFailure { error ->
                    _dialogState.update { it.copy(renameError = error.message ?: "Failed to rename playlist") }
                }
            } else {
                _dialogState.update {
                    it.copy(
                        renameTargetPlaylist = null,
                        renameInputName = "",
                        renameError = null
                    )
                }
            }
        }
    }

    fun dismissRenameDialog() {
        _dialogState.update {
            it.copy(
                renameTargetPlaylist = null,
                renameInputName = "",
                renameError = null
            )
        }
    }

    fun confirmDeletePlaylist() {
        val target = _dialogState.value.deleteTargetPlaylist ?: return
        viewModelScope.launch {
            if (deletePlaylistUseCase != null) {
                val result = deletePlaylistUseCase.invoke(target.id, !target.isDefault)
                result.onSuccess {
                    _dialogState.update { it.copy(deleteTargetPlaylist = null) }
                    _effectChannel.send(PlaylistsUiEffect.ShowSnackbar("Playlist deleted"))
                }.onFailure { error ->
                    _dialogState.update { it.copy(deleteTargetPlaylist = null) }
                    _effectChannel.send(PlaylistsUiEffect.ShowSnackbar(error.message ?: "Failed to delete playlist"))
                }
            } else {
                _dialogState.update { it.copy(deleteTargetPlaylist = null) }
            }
        }
    }

    fun dismissDeleteDialog() {
        _dialogState.update { it.copy(deleteTargetPlaylist = null) }
    }

    fun onAddPlaylistClick() {
        _dialogState.update {
            it.copy(
                isNameDialogVisible = true,
                isTrackSelectionVisible = false,
                name = "",
                error = null,
                selectedSongIds = emptySet(),
                searchQuery = ""
            )
        }
    }

    fun onDismissDialog() {
        _dialogState.update {
            it.copy(
                isNameDialogVisible = false,
                isTrackSelectionVisible = false,
                name = "",
                error = null,
                selectedSongIds = emptySet(),
                searchQuery = ""
            )
        }
    }

    fun onPlaylistNameChanged(name: String) {
        val error = if (name.isNotBlank() && name.length > 50) {
            "Playlist name must be under 50 characters"
        } else {
            null
        }
        _dialogState.update { it.copy(name = name, error = error) }
    }

    fun onProceedToTrackSelection() {
        val name = _dialogState.value.name.trim()
        if (name.isBlank()) {
            _dialogState.update { it.copy(error = "Playlist name cannot be empty") }
            return
        }
        _dialogState.update {
            it.copy(
                isNameDialogVisible = false,
                isTrackSelectionVisible = true,
                error = null
            )
        }
    }

    fun onToggleSongSelection(songId: Long) {
        _dialogState.update { state ->
            val updatedSet = if (state.selectedSongIds.contains(songId)) {
                state.selectedSongIds - songId
            } else {
                state.selectedSongIds + songId
            }
            state.copy(selectedSongIds = updatedSet)
        }
    }

    fun onToggleSelectAll(allSongIds: List<Long>) {
        _dialogState.update { state ->
            val isAllSelected = state.selectedSongIds.containsAll(allSongIds)
            val updatedSet = if (isAllSelected) {
                emptySet()
            } else {
                allSongIds.toSet()
            }
            state.copy(selectedSongIds = updatedSet)
        }
    }

    fun onTrackSearchQueryChanged(query: String) {
        _dialogState.update { it.copy(searchQuery = query) }
    }

    fun confirmCreatePlaylist() {
        val name = _dialogState.value.name.trim()
        if (name.isBlank()) {
            _dialogState.update { it.copy(error = "Playlist name cannot be empty") }
            return
        }
        val selectedIds = _dialogState.value.selectedSongIds.toList()

        viewModelScope.launch {
            val result = createCustomPlaylistUseCase(name, selectedIds)
            if (result.isSuccess) {
                onDismissDialog()
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: "Failed to create playlist"
                _dialogState.update { it.copy(error = errorMsg) }
            }
        }
    }
}

private fun Playlist.toUiItem(): PlaylistUiItem {
    val icon = when (type) {
        PlaylistType.RECENTLY_ADDED -> Icons.Default.LibraryAdd
        PlaylistType.RECENTLY_PLAYED -> Icons.Default.History
        PlaylistType.MOST_PLAYED -> Icons.AutoMirrored.Filled.TrendingUp
        PlaylistType.FAVORITES -> Icons.Default.Favorite
        PlaylistType.CUSTOM -> Icons.AutoMirrored.Filled.QueueMusic
    }
    return PlaylistUiItem(
        id = id,
        title = name,
        subtitle = "$trackCount Tracks",
        icon = icon,
        isDefault = isSmart,
        type = type,
        trackCount = trackCount,
        capabilities = PlaylistActionPolicy.getCapabilities(this),
        availableActions = PlaylistActionPolicy.getAvailableActions(this)
    )
}
