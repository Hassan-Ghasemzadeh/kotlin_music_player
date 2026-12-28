package com.sftwr.cleandevelopment.musicplayer.library.presentation.albums.navigation

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sftwr.cleandevelopment.musicplayer.library.core.util.ShareUtils
import com.sftwr.cleandevelopment.musicplayer.library.presentation.albums.ui.AlbumDetailScreen
import com.sftwr.cleandevelopment.musicplayer.library.presentation.albums.viewmodel.AlbumDetailViewModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.common.PlayerUiEvent
import kotlinx.coroutines.flow.collectLatest

/**
 * Stateful route wrapper for AlbumDetail screen.
 */
@Composable
fun AlbumDetailRoute(
    viewModel: AlbumDetailViewModel = hiltViewModel(),
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentSong by viewModel.currentSong.collectAsStateWithLifecycle()
    val isPlayingGlobal by viewModel.isPlayingGlobal.collectAsStateWithLifecycle()

    val deletePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.retryDeleteAfterPermission()
        } else {
            Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_delete_permission_denied), Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(key1 = true) {
        viewModel.toastEvent.collectLatest { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(key1 = true) {
        viewModel.deleteEvent.collect { event ->
            when (event) {
                is PlayerUiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }

                is PlayerUiEvent.ShowDeletePermissionDialog -> {
                    val intentSenderRequest = IntentSenderRequest.Builder(event.intentSender).build()
                    deletePermissionLauncher.launch(intentSenderRequest)
                }
            }
        }
    }

    AlbumDetailScreen(
        albumId = viewModel.albumId,
        albumTitle = uiState.albumTitle,
        artistName = uiState.artistName,
        songs = uiState.songs,
        playlists = uiState.playlists,
        targetSongForPlaylist = uiState.targetSongForPlaylist,
        isLoading = uiState.isLoading,
        currentPlayingSongId = currentSong?.id,
        isPlayingGlobal = isPlayingGlobal,
        sortOption = uiState.sortOption,
        showAlphabetIndex = uiState.showAlphabetIndex,
        multiSelectState = uiState.multiSelectState,
        showBatchDeleteDialog = uiState.showBatchDeleteDialog,
        onSortFieldSelected = { field -> viewModel.onSortFieldSelected(field) },
        onToggleSortDirection = { viewModel.onToggleSortDirection() },
        onSongClick = { songId -> viewModel.onSongClicked(songId) },
        onSongLongClick = { songId -> viewModel.onSongLongClick(songId) },
        onUpdateSelection = { newSelection -> viewModel.onUpdateSelection(newSelection) },
        onToggleSelect = { songId -> viewModel.onSongSelectToggle(songId) },
        onToggleSelectAll = { visibleIds -> viewModel.onToggleSelectAll(visibleIds) },
        onClearSelection = { viewModel.onClearSelection() },
        onBatchPlaySelected = { viewModel.onBatchPlaySelected() },
        onBatchAddSelectedToPlaylist = { viewModel.onBatchAddSelectedToPlaylist() },
        onBatchShareSelected = { viewModel.onBatchShareSelected(context) },
        onBatchDeleteClick = { viewModel.onBatchDeleteClick() },
        onConfirmBatchDeleteDevice = { viewModel.onConfirmBatchDeleteDevice() },
        onDismissBatchDeleteDialog = { viewModel.onDismissBatchDeleteDialog() },
        onPlayAllClick = { viewModel.playAll() },
        onBackClick = onBackClick,
        onSearchClick = onSearchClick,
        onAddToPlaylistClick = { song -> viewModel.openAddToPlaylistDialog(song) },
        onFavoriteClick = { song ->
            song.id.toLongOrNull()?.let { songId ->
                viewModel.toggleFavorite(songId, !song.isFavorite)
            }
        },
        onSelectPlaylistForAdd = { songId, playlist ->
            viewModel.addSongToPlaylist(songId, playlist)
        },
        onToggleFavoriteForAdd = { songId, isFav ->
            viewModel.toggleFavorite(songId, isFav)
        },
        onDismissAddToPlaylistDialog = {
            viewModel.closeAddToPlaylistDialog()
        },
        onInfoClick = onInfoClick,
        onTagEditClick = onTagEditClick,
        onShareClick = { song -> ShareUtils.shareSong(context, song) },
        onDeleteSongClick = { songId ->
            viewModel.deleteSong(songId)
        },
        isFavorite = uiState.isFavorite,
        onToggleAlbumFavorite = { fav ->
            viewModel.toggleAlbumFavorite(fav)
        },
        onSelectClick = { viewModel.onEnterSelectionMode() },
        onShuffleAllClick = { viewModel.onShuffleAll() }
    )
}
