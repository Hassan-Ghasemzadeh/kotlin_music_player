package com.sftwr.cleandevelopment.musicplayer.library.presentation.playlists.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.sftwr.cleandevelopment.musicplayer.model.Screen
import kotlinx.serialization.InternalSerializationApi

@OptIn(InternalSerializationApi::class)
fun NavGraphBuilder.playlistsGraph(
    onBackClick: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onOpenPlaylistDetail: (id: Long, title: String, typeName: String) -> Unit,
) {
    composable<Screen.Playlists> {
        PlaylistsRoute(
            onBackClick = onBackClick,
            onNavigateToSearch = onNavigateToSearch,
            onOpenPlaylistDetail = onOpenPlaylistDetail
        )
    }
}
