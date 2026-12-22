package com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

// Define type-safe route keys for home feature
@Serializable
data object TracksRouteKey

/**
 * Extension function to register the tracks screen and its navigation graph
 * without exposing internal ViewModels or UI components to the :app module.
 */
fun NavGraphBuilder.tracksGraph(
    onNavigateToSearch: () -> Unit,
    onBackClick: () -> Unit,
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit,
    onTrimClick: (Long) -> Unit = {}
) {
    composable<TracksRouteKey> {

        TracksRoute(
            onBackClick = onBackClick,
            onNavigateToSearch = onNavigateToSearch,
            onInfoClick = onInfoClick,
            onTagEditClick = onTagEditClick,
            onTrimClick = onTrimClick
        )
    }
}