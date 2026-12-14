package com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.sftwr.cleandevelopment.musicplayer.model.Screen

/**
 * Navigation extension registering the Settings destination in the NavGraphBuilder.
 */
fun NavGraphBuilder.settingsGraph(
    onBackClick: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToVisualizerSelection: () -> Unit,
    onNavigateToThemePicker: () -> Unit,
    onNavigateToSoundEffect: () -> Unit,
    onNavigateToScanLibrary: () -> Unit = {}
) {
    composable<Screen.Settings> {
        SettingsRoute(
            onBackClick = onBackClick,
            onNavigateToPermissions = onNavigateToPermissions,
            onNavigateToVisualizerSelection = onNavigateToVisualizerSelection,
            onNavigateToThemePicker = onNavigateToThemePicker,
            onNavigateToSoundEffect = onNavigateToSoundEffect,
            onNavigateToScanLibrary = onNavigateToScanLibrary
        )
    }
}
