package com.sftwr.cleandevelopment.musicplayer.library.presentation.search.navigation

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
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
            Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_delete_permission_denied), Toast.LENGTH_SHORT).show()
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
            }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.refreshSearch()
    }
    val actions = remember(viewModel, onNavigateBack, onNavigateToPlayer) {
        SearchActions(
            onQueryChange = { viewModel.onQueryChanged(it) },
            onClearQueryClick = { viewModel.onClearQuery() },
            onCancelClick = onNavigateBack,
            onSongClick = { songId ->
                viewModel.onSongClicked(songId)
            },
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
        onFavoriteClick = { song ->
            song.id.toLongOrNull()?.let { songId ->
                viewModel.toggleFavorite(songId, !song.isFavorite)
            }
        },
    )
}
