package com.sftwr.cleandevelopment.musicplayer.library.presentation.playlists.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.AlphabetIndexMapper
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.AlphabetIndexerBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.PlaylistSortBottomSheet
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.gradientBrush
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistMenuAction
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.library.core.util.rememberPlayerAwareBottomPadding
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.BannerAdView
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.ui.components.CreatePlaylistNameDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.ui.components.DeletePlaylistDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.ui.components.PlaylistCard
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.ui.components.RenamePlaylistDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.ui.components.TrackSelectionDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.PlaylistUiItem
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.PlaylistsUiState
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.backup.ui.PlaylistBackupRestoreDialog
import com.sftwr.cleandevelopment.musicplayer.model.PlaylistSortOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Dedicated Playlists screen rendering all user and default playlists,
 * top bar with Search + Overflow options (Sort, Backup, Restore),
 * floating action button for playlist creation, and filtered Sort sheet.
 */
@Composable
fun PlaylistsScreen(
    modifier: Modifier = Modifier,
    adManager: AdManager? = null,
    uiState: PlaylistsUiState,
    onBackClick: (() -> Unit)? = null,
    onSearchClick: () -> Unit = {},
    onPlaylistCardClick: (id: Long, title: String, typeName: String) -> Unit,
    onAddPlaylistClick: () -> Unit = {},
    onSortOptionSelected: (PlaylistSortOption.Field) -> Unit = {},
    onToggleSortDirection: () -> Unit = {},
    onBackupClick: () -> Unit = {},
    onRestoreClick: () -> Unit = {},
    onDismissBackupRestoreDialog: () -> Unit = {},
    onOpenPlaylistMenu: (Long) -> Unit = {},
    onDismissPlaylistMenu: () -> Unit = {},
    onPlaylistActionSelected: (PlaylistUiItem, PlaylistMenuAction) -> Unit = { _, _ -> },
    onDismissDialog: () -> Unit = {},
    onPlaylistNameChanged: (String) -> Unit = {},
    onProceedToTrackSelection: () -> Unit = {},
    onToggleSongSelection: (Long) -> Unit = {},
    onToggleSelectAll: (List<Long>) -> Unit = {},
    onTrackSearchQueryChanged: (String) -> Unit = {},
    onConfirmCreate: () -> Unit = {},
    onRenameInputChanged: (String) -> Unit = {},
    onConfirmRenamePlaylist: () -> Unit = {},
    onDismissRenameDialog: () -> Unit = {},
    onConfirmDeletePlaylist: () -> Unit = {},
    onDismissDeleteDialog: () -> Unit = {}
) {
    val bottomPadding = rememberPlayerAwareBottomPadding()
    var showSortBottomSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val alphabet = remember { ('A'..'Z').map { it.toString() } }
    val coroutineScope = rememberCoroutineScope()
    val accent = LocalColorPalette.current.accent
    val gradientBrush = LocalColorPalette.current.gradientBrush

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            val adjustedBottomPadding = (bottomPadding - 50.dp).coerceAtLeast(8.dp)

            FloatingActionButton(
                onClick = onAddPlaylistClick,
                containerColor = accent,
                contentColor = Color.Black,
                shape = CircleShape,
                modifier = Modifier
                    .padding(bottom = adjustedBottomPadding)
                    .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create Playlist"
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradientBrush)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                // Top App Bar for Playlists
                PlaylistsTopBar(
                    title = "Playlist",
                    onBackClick = onBackClick,
                    onSearchClick = onSearchClick,
                    onSortClick = { showSortBottomSheet = true },
                    onBackupClick = onBackupClick,
                    onRestoreClick = onRestoreClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = if (uiState.showAlphabetIndex) 28.dp else 0.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = bottomPadding)
                    ) {
                        items(uiState.playlists, key = { it.id }) { playlist ->
                            PlaylistCard(
                                title = playlist.title,
                                subtitle = playlist.subtitle,
                                icon = playlist.icon,
                                capabilities = playlist.capabilities,
                                availableActions = playlist.availableActions,
                                isMenuExpanded = uiState.activeMenuPlaylistId == playlist.id,
                                onMenuToggle = {
                                    if (uiState.activeMenuPlaylistId == playlist.id) {
                                        onDismissPlaylistMenu()
                                    } else {
                                        onOpenPlaylistMenu(playlist.id)
                                    }
                                },
                                onDismissMenu = onDismissPlaylistMenu,
                                onActionSelect = { action -> onPlaylistActionSelected(playlist, action) },
                                onCardClick = {
                                    onPlaylistCardClick(
                                        playlist.id,
                                        playlist.title,
                                        playlist.type.name
                                    )
                                }
                            )
                        }

                        if (adManager != null) {
                            item {
                                Spacer(modifier = Modifier.height(8.dp))
                                BannerAdView(adManager = adManager)
                            }
                        }
                    }

                    // Alphabet Indexer Bar (shown ONLY when sorted by A-Z)
                    if (uiState.showAlphabetIndex) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(bottom = bottomPadding)
                                .padding(end = 2.dp)
                        ) {
                            val currentPlaylists by rememberUpdatedState(uiState.playlists)
                            var scrollJob by remember { mutableStateOf<Job?>(null) }

                            AlphabetIndexerBar(
                                letters = alphabet,
                                onLetterSelected = { targetLetter ->
                                    scrollJob?.cancel()
                                    scrollJob = coroutineScope.launch {
                                        val playlistIndex = AlphabetIndexMapper.findSongIndexForLetter(currentPlaylists, targetLetter) { it.title }
                                        if (playlistIndex != null) {
                                            listState.scrollToItem(playlistIndex)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Playlist creation name dialog
            if (uiState.isNameDialogVisible) {
                CreatePlaylistNameDialog(
                    playlistName = uiState.newPlaylistName,
                    nameError = uiState.nameError,
                    onNameChanged = onPlaylistNameChanged,
                    onNextClick = onProceedToTrackSelection,
                    onDismissRequest = onDismissDialog
                )
            }

            // Track selection dialog
            if (uiState.isTrackSelectionVisible) {
                TrackSelectionDialog(
                    playlistName = uiState.newPlaylistName,
                    availableSongs = uiState.availableSongs,
                    selectedSongIds = uiState.selectedSongIds,
                    searchQuery = uiState.trackSearchQuery,
                    onSearchQueryChanged = onTrackSearchQueryChanged,
                    onToggleSongSelection = onToggleSongSelection,
                    onToggleSelectAll = onToggleSelectAll,
                    onSavePlaylistClick = onConfirmCreate,
                    onDismissRequest = onDismissDialog
                )
            }

            // Rename playlist dialog
            if (uiState.renameTargetPlaylist != null) {
                RenamePlaylistDialog(
                    currentName = uiState.renameInputName,
                    nameError = uiState.renameError,
                    onNameChanged = onRenameInputChanged,
                    onConfirmClick = onConfirmRenamePlaylist,
                    onDismissRequest = onDismissRenameDialog
                )
            }

            // Delete playlist dialog
            if (uiState.deleteTargetPlaylist != null) {
                DeletePlaylistDialog(
                    playlistName = uiState.deleteTargetPlaylist.title,
                    trackCount = uiState.deleteTargetPlaylist.trackCount,
                    onConfirmClick = onConfirmDeletePlaylist,
                    onDismissRequest = onDismissDeleteDialog
                )
            }

            // Playlist Backup & Restore Modal Bottom Sheet
            if (uiState.showBackupRestoreDialog) {
                PlaylistBackupRestoreDialog(
                    onDismiss = onDismissBackupRestoreDialog
                )
            }

            // Filtered Sort-by Bottom Sheet
            if (showSortBottomSheet) {
                PlaylistSortBottomSheet(
                    currentOption = uiState.sortOption,
                    onSortOptionSelected = { field -> onSortOptionSelected(field) },
                    onToggleSortDirection = { onToggleSortDirection() },
                    onDismissRequest = { showSortBottomSheet = false }
                )
            }
        }
    }
}
