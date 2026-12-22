package com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.sftwr.cleandevelopment.musicplayer.model.Screen

fun NavGraphBuilder.artistDetailGraph(
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onAlbumClick: (Long, String) -> Unit,
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit
) {
    composable<Screen.ArtistDetail> {
        ArtistDetailRoute(
            onBackClick = onBackClick,
            onSearchClick = onSearchClick,
            onAlbumClick = onAlbumClick,
            onInfoClick = onInfoClick,
            onTagEditClick = onTagEditClick
        )
    }
}
