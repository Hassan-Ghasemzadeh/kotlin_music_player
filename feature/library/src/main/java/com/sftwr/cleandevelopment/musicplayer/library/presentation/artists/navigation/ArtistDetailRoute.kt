package com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.navigation

import com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.ui.ArtistDetailScreen
import com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.viewmodel.ArtistDetailViewModel

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sftwr.cleandevelopment.musicplayer.library.core.util.ShareUtils
import kotlinx.coroutines.flow.collectLatest

/**
 * Stateful route wrapper for ArtistDetail screen.
 */
@Composable
fun ArtistDetailRoute(
    viewModel: ArtistDetailViewModel = hiltViewModel(),
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onAlbumClick: (Long, String) -> Unit,
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentSong by viewModel.currentSong.collectAsStateWithLifecycle()
    val isPlayingGlobal by viewModel.isPlayingGlobal.collectAsStateWithLifecycle()

    LaunchedEffect(key1 = true) {
        viewModel.toastEvent.collectLatest { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    ArtistDetailScreen(
        artistName = uiState.artistName,
        albums = uiState.albums,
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
        onToggleSelectAll = { visibleIds -> viewModel.onToggleSelectAll(visibleIds) },
        onClearSelection = { viewModel.onClearSelection() },
        onBatchPlaySelected = { viewModel.onBatchPlaySelected() },
        onBatchAddSelectedToPlaylist = { viewModel.onBatchAddSelectedToPlaylist() },
        onBatchShareSelected = { viewModel.onBatchShareSelected(context) },
        onBatchDeleteClick = { viewModel.onBatchDeleteClick() },
        onConfirmBatchDeleteDevice = { viewModel.onConfirmBatchDeleteDevice() },
        onDismissBatchDeleteDialog = { viewModel.onDismissBatchDeleteDialog() },
        onPlayAllClick = { viewModel.playAll() },
        onAlbumClick = onAlbumClick,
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
        onToggleArtistFavorite = { fav ->
            viewModel.toggleArtistFavorite(fav)
        }
    )
}
