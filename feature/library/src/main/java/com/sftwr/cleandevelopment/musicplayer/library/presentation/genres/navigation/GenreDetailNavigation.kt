package com.sftwr.cleandevelopment.musicplayer.library.presentation.genres.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.sftwr.cleandevelopment.musicplayer.model.Screen

/**
 * Navigation extension registering GenreDetail screen destination in NavGraphBuilder.
 */
fun NavGraphBuilder.genreDetailGraph(
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit
) {
    composable<Screen.GenreDetail> {
        GenreDetailRoute(
            onBackClick = onBackClick,
            onSearchClick = onSearchClick,
            onInfoClick = onInfoClick,
            onTagEditClick = onTagEditClick
        )
    }
}
