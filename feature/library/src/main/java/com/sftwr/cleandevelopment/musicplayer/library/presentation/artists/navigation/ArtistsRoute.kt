package com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.navigation

import com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.ui.ArtistsScreen
import com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.viewmodel.ArtistsViewModel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ArtistsRoute(
    viewModel: ArtistsViewModel = hiltViewModel(),
    onArtistClick: (String) -> Unit,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ArtistsScreen(
        artists = uiState.artists,
        isLoading = uiState.isLoading,
        onArtistClick = onArtistClick,
        onBackClick = onBackClick,
        onSearchClick = onSearchClick
    )
}
