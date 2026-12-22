package com.sftwr.cleandevelopment.musicplayer.library.presentation.folders.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.sftwr.cleandevelopment.musicplayer.model.Screen

/**
 * Navigation extension registering FolderDetail screen destination in NavGraphBuilder.
 */
fun NavGraphBuilder.folderDetailGraph(
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit
) {
    composable<Screen.FolderDetail> {
        FolderDetailRoute(
            onBackClick = onBackClick,
            onSearchClick = onSearchClick,
            onInfoClick = onInfoClick,
            onTagEditClick = onTagEditClick
        )
    }
}
