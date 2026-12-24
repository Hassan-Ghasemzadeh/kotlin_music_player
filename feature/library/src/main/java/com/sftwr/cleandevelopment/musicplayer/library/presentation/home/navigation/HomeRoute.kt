package com.sftwr.cleandevelopment.musicplayer.library.presentation.home.navigation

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
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.ui.HomeScreen
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.HomeActions
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.HomeUiEvent
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.HomeViewModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.PlaylistsUiEffect
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.PlaylistsViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun HomeRoute(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
    playlistsViewModel: PlaylistsViewModel = hiltViewModel(),
    onNavigateToPlayer: (String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToTracks: () -> Unit,
    onNavigateToAlbums: () -> Unit,
    onNavigateToArtists: () -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToFolders: () -> Unit = {},
    onNavigateToGenres: () -> Unit = {},
    onNavigateToPlaylists: () -> Unit = {},
    onOpenPlaylist: (String) -> Unit,
    onOpenPlaylistDetail: (id: Long, title: String, typeName: String) -> Unit = { _, _, _ -> },
    onOpenDrawer: () -> Unit = {},
) {
    // Collect UI state safely with lifecycle awareness
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playlistsState by playlistsViewModel.uiState.collectAsStateWithLifecycle()
    val homeCounts by viewModel.homeCounts.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.checkBatteryOptimization(context)
    }

    // Handle one-time UI events (Navigation side-effects)
    LaunchedEffect(key1 = true) {
        viewModel.uiEvent.collectLatest { event ->
            when (event) {
                is HomeUiEvent.NavigateToPlayer -> onNavigateToPlayer(event.songId)
                is HomeUiEvent.NavigateToSearch -> onNavigateToSearch()
                is HomeUiEvent.OpenPlaylist -> onOpenPlaylist(event.playlistTitle)
            }
        }
    }

    // Handle playlist effects (Share audio files, Snackbar)
    LaunchedEffect(Unit) {
        playlistsViewModel.effect.collectLatest { effect ->
            when (effect) {
                is PlaylistsUiEffect.PlayPlaylist -> {
                    // Handled automatically via playerController when available
                }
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

    // Pass state and action callbacks down to the stateless UI screen
    HomeScreen(
        adManager = viewModel.adManager,
        uiState = uiState,
        playlistsState = playlistsState,
        actions = HomeActions(
            onPlaylistClick = { viewModel.onPlaylistClicked(it) },
            onPlaylistCardClick = { id, title, typeName ->
                onOpenPlaylistDetail(id, title, typeName)
            },
            onSearchClick = { viewModel.onSearchClicked() },
            onSongClick = { viewModel.onSongPlayClicked(it) },
            onAddPlaylistClick = { playlistsViewModel.onAddPlaylistClick() },
            onDismissDialog = { playlistsViewModel.onDismissDialog() },
            onPlaylistNameChanged = { playlistsViewModel.onPlaylistNameChanged(it) },
            onProceedToTrackSelection = { playlistsViewModel.onProceedToTrackSelection() },
            onToggleSongSelection = { songId -> playlistsViewModel.onToggleSongSelection(songId) },
            onToggleSelectAll = { songIds -> playlistsViewModel.onToggleSelectAll(songIds) },
            onTrackSearchQueryChanged = { query -> playlistsViewModel.onTrackSearchQueryChanged(query) },
            onConfirmCreate = { playlistsViewModel.confirmCreatePlaylist() },
            onNavigateToTracks = onNavigateToTracks,
            onNavigateToAlbums = onNavigateToAlbums,
            onNavigateToArtists = onNavigateToArtists,
            onNavigateToFavorites = onNavigateToFavorites,
            onNavigateToFolders = onNavigateToFolders,
            onNavigateToGenres = onNavigateToGenres,
            onNavigateToPlaylists = onNavigateToPlaylists,
            onPermissionGranted = { viewModel.syncDeviceSongs() },
            onMenuClick = onOpenDrawer,
            onConfigureBatteryOptimization = { viewModel.onBatteryOptimizationConfigured() },
            onDismissBatteryOptimizationPrompt = { viewModel.dismissBatteryOptimizationPrompt() },
            onOpenPlaylistMenu = { playlistsViewModel.onOpenPlaylistMenu(it) },
            onDismissPlaylistMenu = { playlistsViewModel.onDismissPlaylistMenu() },
            onPlaylistActionSelected = { item, action -> playlistsViewModel.onPlaylistActionSelected(item, action) },
            onRenameInputChanged = { playlistsViewModel.onRenameInputChanged(it) },
            onConfirmRenamePlaylist = { playlistsViewModel.confirmRenamePlaylist() },
            onDismissRenameDialog = { playlistsViewModel.dismissRenameDialog() },
            onConfirmDeletePlaylist = { playlistsViewModel.confirmDeletePlaylist() },
            onDismissDeleteDialog = { playlistsViewModel.dismissDeleteDialog() }
        ),
        modifier = modifier,
        tracksCount = homeCounts.tracks.toString(),
        albumsCount = homeCounts.albums.toString(),
        artistsCount = homeCounts.artists.toString(),
        favoriteCount = homeCounts.favorites.toString(),
        foldersCount = homeCounts.folders.toString(),
        genresCount = homeCounts.genres.toString()
    )
}
