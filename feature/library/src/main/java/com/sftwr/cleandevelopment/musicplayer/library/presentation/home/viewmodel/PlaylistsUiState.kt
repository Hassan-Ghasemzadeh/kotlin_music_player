package com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel

import androidx.compose.ui.graphics.vector.ImageVector
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistActionPolicy
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistCapabilities
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistMenuAction
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.model.PlaylistSortOption
import com.sftwr.cleandevelopment.musicplayer.model.SortDirection

/**
 * UI representation of a playlist item for display in the Home screen list.
 */
data class PlaylistUiItem(
    val id: Long,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isDefault: Boolean = false,
    val type: PlaylistType = PlaylistType.CUSTOM,
    val trackCount: Int = 0,
    val capabilities: PlaylistCapabilities = PlaylistActionPolicy.getCapabilities(!isDefault, trackCount),
    val availableActions: List<PlaylistMenuAction> = PlaylistActionPolicy.getAvailableActions(!isDefault)
)

/**
 * One-shot UI effects emitted by PlaylistsViewModel for side-effects (Playback, Share, Toast/Snackbar).
 */
sealed interface PlaylistsUiEffect {
    data class PlayPlaylist(val songs: List<SongUiModel>) : PlaylistsUiEffect
    data class SharePlaylist(val title: String, val uris: List<String>) : PlaylistsUiEffect
    data class ShowSnackbar(val message: String) : PlaylistsUiEffect
}

/**
 * Reactive UI state representing the playlist section, creation dialog, overflow context menu, and dialogs.
 */
data class PlaylistsUiState(
    val playlists: List<PlaylistUiItem> = emptyList(),
    val totalPlaylistCount: Int = 0,
    val isLoading: Boolean = false,
    val isNameDialogVisible: Boolean = false,
    val isTrackSelectionVisible: Boolean = false,
    val newPlaylistName: String = "",
    val nameError: String? = null,
    val availableSongs: List<SongUiModel> = emptyList(),
    val selectedSongIds: Set<Long> = emptySet(),
    val trackSearchQuery: String = "",
    val error: String? = null,
    val activeMenuPlaylistId: Long? = null,
    val renameTargetPlaylist: PlaylistUiItem? = null,
    val renameInputName: String = "",
    val renameError: String? = null,
    val deleteTargetPlaylist: PlaylistUiItem? = null,
    val sortOption: PlaylistSortOption = PlaylistSortOption(field = PlaylistSortOption.Field.ALPHABETICAL, direction = SortDirection.ASCENDING),
    val showAlphabetIndex: Boolean = true,
    val showBackupRestoreDialog: Boolean = false
)
