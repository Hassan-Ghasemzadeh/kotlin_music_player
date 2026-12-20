package com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.*
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.util.rememberPlayerAwareBottomPadding
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.components.NeonSearchBar
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.components.SearchEmptyState
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel.SearchActions
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel.SearchUiState
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.TrackItem

/**
 * SearchScreen stateless composable responsible for rendering the search bar input,
 * handling loading states, and displaying matching audio tracks using glassmorphic list items.
 */
@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    uiState: SearchUiState,
    actions: SearchActions,
    onAddToPlaylistClick: (SongUiModel) -> Unit = {},
    onFavoriteClick: (SongUiModel) -> Unit = {},
) {
    var expandedSongId: String? by remember { mutableStateOf(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            NeonSearchBar(
                query = uiState.query,
                onQueryChange = actions.onQueryChange,
                onClearQuery = actions.onClearQueryClick,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    uiState.isLoading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = LocalColorPalette.current.accent
                        )
                    }

                    uiState.query.isEmpty() -> {
                        SearchEmptyState(
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }

                    uiState.searchResults.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.no_results_found),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    else -> {
                        val bottomPadding = rememberPlayerAwareBottomPadding()
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = uiState.searchResults,
                                key = { it.id }
                            ) { song ->
                                val isThisSongPlaying =
                                    (uiState.currentPlayingSongId == song.id) && uiState.isPlayingGlobal
                                TrackItem(
                                    song = song,
                                    onClick = { actions.onSongClick(song.id) },
                                    isMenuExpanded = expandedSongId == song.id,
                                    onMenuClick = {
                                        expandedSongId =
                                            if (expandedSongId == song.id) null else song.id
                                    },
                                    onDismissMenu = { expandedSongId = null },
                                    onDeleteClick = {
                                        song.id.toLongOrNull()
                                            ?.let { id -> actions.onDeleteClick(id) }
                                    },
                                    onInfoClick = {
                                        song.id.toLongOrNull()
                                            ?.let { id -> actions.onInfoClick(id) }
                                    },
                                    onTagEditClick = {
                                        song.id.toLongOrNull()
                                            ?.let { id -> actions.onTagEditClick(id) }
                                    },
                                    onShareClick = { actions.onShareClick(song) },
                                    onAddToPlaylistClick = { onAddToPlaylistClick(song) },
                                    onFavoriteClick = { onFavoriteClick(song) },
                                    isPlaying = isThisSongPlaying
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}