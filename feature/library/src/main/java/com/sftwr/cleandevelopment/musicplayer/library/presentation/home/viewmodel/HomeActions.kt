package com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel

import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistMenuAction

// Encapsulate all user actions and callbacks for the Home screen
data class HomeActions(
    val onPlaylistClick: (String) -> Unit = {},
    val onPlaylistCardClick: (id: Long, title: String, typeName: String) -> Unit = { _, _, _ -> },
    val onSearchClick: () -> Unit = {},
    val onNavigateToTracks: () -> Unit = {},
    val onNavigateToAlbums: () -> Unit = {},
    val onNavigateToArtists: () -> Unit = {},
    val onNavigateToFavorites: () -> Unit = {},
    val onNavigateToFolders: () -> Unit = {},
    val onNavigateToGenres: () -> Unit = {},
    val onNavigateToPlaylists: () -> Unit = {},
    val onSongClick: (String) -> Unit = {},
    val onAddPlaylistClick: () -> Unit = {},
    val onDismissDialog: () -> Unit = {},
    val onPlaylistNameChanged: (String) -> Unit = {},
    val onProceedToTrackSelection: () -> Unit = {},
    val onToggleSongSelection: (Long) -> Unit = {},
    val onToggleSelectAll: (List<Long>) -> Unit = {},
    val onTrackSearchQueryChanged: (String) -> Unit = {},
    val onConfirmCreate: () -> Unit = {},
    val onPermissionGranted: () -> Unit = {},
    val onMenuClick: () -> Unit = {},
    val onConfigureBatteryOptimization: () -> Unit = {},
    val onDismissBatteryOptimizationPrompt: () -> Unit = {},
    val onOpenPlaylistMenu: (Long) -> Unit = {},
    val onDismissPlaylistMenu: () -> Unit = {},
    val onPlaylistActionSelected: (PlaylistUiItem, PlaylistMenuAction) -> Unit = { _, _ -> },
    val onRenameInputChanged: (String) -> Unit = {},
    val onConfirmRenamePlaylist: () -> Unit = {},
    val onDismissRenameDialog: () -> Unit = {},
    val onConfirmDeletePlaylist: () -> Unit = {},
    val onDismissDeleteDialog: () -> Unit = {}
)
