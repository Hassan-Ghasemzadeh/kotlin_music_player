package com.sftwr.cleandevelopment.musicplayer.library.presentation.playlist_detail.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.sftwr.cleandevelopment.musicplayer.model.Screen

fun NavGraphBuilder.playlistDetailGraph(
    onBackClick: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit,
) {
    composable<Screen.PlaylistDetail> {
        PlaylistDetailRoute(
            onBackClick = onBackClick,
            onNavigateToSearch = onNavigateToSearch,
            onInfoClick = onInfoClick,
            onTagEditClick = onTagEditClick
        )
    }
}
