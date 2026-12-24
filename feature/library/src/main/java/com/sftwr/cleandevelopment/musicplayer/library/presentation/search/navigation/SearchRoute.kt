package com.sftwr.cleandevelopment.musicplayer.library.presentation.search.navigation

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sftwr.cleandevelopment.musicplayer.library.core.util.ShareUtils
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.SearchScreen
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel.SearchActions
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel.SearchPlayerUiEvent
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel.SearchViewModel

@Composable
fun SearchRoute(
    onNavigateBack: () -> Unit,
    onNavigateToPlayer: (String) -> Unit,
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit,
    onAlbumClick: (albumId: Long, albumTitle: String) -> Unit = { _, _ -> },
    onArtistClick: (artistName: String) -> Unit = {},
    onGenreClick: (genreName: String) -> Unit = {},
    onPlaylistClick: (playlistId: Long, playlistName: String, playlistTypeString: String) -> Unit = { _, _, _ -> },
    viewModel: SearchViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val deletePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.retryDeleteAfterPermission()
        } else {
            Toast.makeText(
                context,
                context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_delete_permission_denied),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(key1 = true) {
        viewModel.deleteEvent.collect { event ->
            when (event) {
                is SearchPlayerUiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }

                is SearchPlayerUiEvent.ShowDeletePermissionDialog -> {
                    val intentSenderRequest =
                        IntentSenderRequest.Builder(event.intentSender).build()
                    deletePermissionLauncher.launch(intentSenderRequest)
                }

                is SearchPlayerUiEvent.ActionButtonClicked -> {
                    onNavigateBack()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshSearch()
    }

    val actions = remember(
        viewModel,
        onNavigateBack,
        onNavigateToPlayer,
        onAlbumClick,
        onArtistClick,
        onGenreClick,
        onPlaylistClick
    ) {
        SearchActions(
            onQueryChange = { viewModel.onQueryChanged(it) },
            onClearQueryClick = { viewModel.onClearQuery() },
            onCategorySelect = { viewModel.onCategorySelected(it) },
            onActionButtonClick = { viewModel.onActionButtonClicked() },
            onCancelClick = onNavigateBack,
            onSongClick = { songId ->
                viewModel.onSongClicked(songId)
            },
            onAlbumClick = onAlbumClick,
            onArtistClick = onArtistClick,
            onGenreClick = onGenreClick,
            onPlaylistClick = onPlaylistClick,
            onDeleteClick = { id ->
                viewModel.deleteCurrentOrSelectedSong(songId = id)
            },
            onInfoClick = onInfoClick,
            onTagEditClick = onTagEditClick,
            onShareClick = { song ->
                ShareUtils.shareSong(context, song)
            },
        )
    }

    SearchScreen(
        uiState = uiState,
        actions = actions,
        onAddToPlaylistClick = { song -> viewModel.openAddToPlaylistDialog(song) },
        onAddSongToPlaylist = { songId, playlist -> viewModel.addSongToPlaylist(songId, playlist) },
        onDismissAddToPlaylistDialog = { viewModel.closeAddToPlaylistDialog() },
        onFavoriteClick = { song ->
            song.id.toLongOrNull()?.let { songId ->
                viewModel.toggleFavorite(songId, !song.isFavorite)
            }
        },
    )
}
