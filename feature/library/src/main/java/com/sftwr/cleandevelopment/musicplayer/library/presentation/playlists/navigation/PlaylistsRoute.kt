package com.sftwr.cleandevelopment.musicplayer.library.presentation.playlists.navigation

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.PlaylistsUiEffect
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.PlaylistsViewModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.playlists.ui.PlaylistsScreen
import kotlinx.coroutines.flow.collectLatest

@Composable
fun PlaylistsRoute(
    modifier: Modifier = Modifier,
    viewModel: PlaylistsViewModel = hiltViewModel(),
    onBackClick: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onOpenPlaylistDetail: (id: Long, title: String, typeName: String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is PlaylistsUiEffect.PlayPlaylist -> {}
                is PlaylistsUiEffect.SharePlaylist -> {
                    if (effect.uris.isEmpty()) {
                        Toast.makeText(context, "No audio files available to share", Toast.LENGTH_SHORT).show()
                        return@collectLatest
                    }
                    try {
                        val parsedUris = ArrayList(effect.uris.map { Uri.parse(it) })
                        val shareIntent = if (parsedUris.size == 1) {
                            Intent(Intent.ACTION_SEND).apply {
                                type = "audio/*"
                                putExtra(Intent.EXTRA_STREAM, parsedUris.first())
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                clipData = ClipData.newRawUri("audio", parsedUris.first())
                            }
                        } else {
                            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                type = "audio/*"
                                putParcelableArrayListExtra(Intent.EXTRA_STREAM, parsedUris)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                val clip = ClipData.newRawUri("audio", parsedUris.first())
                                for (i in 1 until parsedUris.size) {
                                    clip.addItem(ClipData.Item(parsedUris[i]))
                                }
                                clipData = clip
                            }
                        }
                        val chooser = Intent.createChooser(shareIntent, effect.title).apply {
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(chooser)
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, "No app available to share audio files", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Failed to share audio files: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
                is PlaylistsUiEffect.ShowSnackbar -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    PlaylistsScreen(
        modifier = modifier,
        uiState = uiState,
        onBackClick = onBackClick,
        onSearchClick = onNavigateToSearch,
        onPlaylistCardClick = onOpenPlaylistDetail,
        onAddPlaylistClick = { viewModel.onAddPlaylistClick() },
        onSortOptionSelected = { field -> viewModel.onSortOptionSelected(field) },
        onToggleSortDirection = { viewModel.onToggleSortDirection() },
        onBackupClick = { viewModel.onBackupClick() },
        onRestoreClick = { viewModel.onRestoreClick() },
        onDismissBackupRestoreDialog = { viewModel.onDismissBackupRestoreDialog() },
        onOpenPlaylistMenu = { id -> viewModel.onOpenPlaylistMenu(id) },
        onDismissPlaylistMenu = { viewModel.onDismissPlaylistMenu() },
        onPlaylistActionSelected = { item, action -> viewModel.onPlaylistActionSelected(item, action) },
        onDismissDialog = { viewModel.onDismissDialog() },
        onPlaylistNameChanged = { name -> viewModel.onPlaylistNameChanged(name) },
        onProceedToTrackSelection = { viewModel.onProceedToTrackSelection() },
        onToggleSongSelection = { songId -> viewModel.onToggleSongSelection(songId) },
        onToggleSelectAll = { songIds -> viewModel.onToggleSelectAll(songIds) },
        onTrackSearchQueryChanged = { query -> viewModel.onTrackSearchQueryChanged(query) },
        onConfirmCreate = { viewModel.confirmCreatePlaylist() },
        onRenameInputChanged = { newName -> viewModel.onRenameInputChanged(newName) },
        onConfirmRenamePlaylist = { viewModel.confirmRenamePlaylist() },
        onDismissRenameDialog = { viewModel.dismissRenameDialog() },
        onConfirmDeletePlaylist = { viewModel.confirmDeletePlaylist() },
        onDismissDeleteDialog = { viewModel.dismissDeleteDialog() }
    )
}
