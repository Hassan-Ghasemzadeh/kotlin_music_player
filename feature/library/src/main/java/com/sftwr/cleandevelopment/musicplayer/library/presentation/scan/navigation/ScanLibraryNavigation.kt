package com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.ui.ScanLibraryScreen
import com.sftwr.cleandevelopment.musicplayer.model.Screen

/**
 * Navigates to the full-screen [Screen.ScanLibrary] destination.
 */
fun NavController.navigateToScanLibrary() {
    navigate(Screen.ScanLibrary)
}

/**
 * Builds the navigation graph for the full-screen [Screen.ScanLibrary] destination.
 */
fun NavGraphBuilder.scanLibraryGraph(
    onBackClick: () -> Unit
) {
    composable<Screen.ScanLibrary> {
        ScanLibraryScreen(
            onBackClick = onBackClick
        )
    }
}
