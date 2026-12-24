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
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.SearchCategory
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.util.rememberPlayerAwareBottomPadding
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.AddToPlaylistDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.components.NeonSearchBar
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.components.SearchAlbumItem
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.components.SearchArtistItem
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.components.SearchCategoryFilterChips
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.components.SearchEmptyState
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.components.SearchGenreItem
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.components.SearchPlaylistItem
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.components.SearchSectionHeader
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel.SearchActions
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel.SearchUiState
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.TrackItem

/**
 * SearchScreen stateless composable responsible for rendering the search bar input,
 * action button, category filter chips, handling loading states, and displaying matching
 * media entities (Songs, Albums, Artists, Genres, Playlists).
 */
@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    uiState: SearchUiState,
    actions: SearchActions,
    onAddToPlaylistClick: (SongUiModel) -> Unit = {},
    onAddSongToPlaylist: (Long, Playlist) -> Unit = { _, _ -> },
    onDismissAddToPlaylistDialog: () -> Unit = {},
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
                onActionButtonClick = actions.onActionButtonClick
            )

            SearchCategoryFilterChips(
                selectedCategory = uiState.selectedCategory,
                onCategorySelect = actions.onCategorySelect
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

                    !uiState.hasResults -> {
                        Text(
                            text = stringResource(R.string.no_results_found),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    else -> {
                        val bottomPadding = rememberPlayerAwareBottomPadding()
                        val selectedCategory = uiState.selectedCategory

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 1. Songs Section
                            if ((selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.SONGS) && uiState.matchingSongs.isNotEmpty()) {
                                if (selectedCategory == SearchCategory.ALL) {
                                    item(key = "header_songs") {
                                        SearchSectionHeader(
                                            title = stringResource(R.string.search_category_songs),
                                            count = uiState.matchingSongs.size
                                        )
                                    }
                                }
                                items(
                                    items = uiState.matchingSongs,
                                    key = { "song_${it.id}" }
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

                            // 2. Albums Section
                            if ((selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.ALBUMS) && uiState.matchingAlbums.isNotEmpty()) {
                                if (selectedCategory == SearchCategory.ALL) {
                                    item(key = "header_albums") {
                                        SearchSectionHeader(
                                            title = stringResource(R.string.search_category_albums),
                                            count = uiState.matchingAlbums.size
                                        )
                                    }
                                }
                                items(
                                    items = uiState.matchingAlbums,
                                    key = { "album_${it.albumId}" }
                                ) { album ->
                                    SearchAlbumItem(
                                        album = album,
                                        onClick = { actions.onAlbumClick(album.albumId, album.title) }
                                    )
                                }
                            }

                            // 3. Artists Section
                            if ((selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.ARTISTS) && uiState.matchingArtists.isNotEmpty()) {
                                if (selectedCategory == SearchCategory.ALL) {
                                    item(key = "header_artists") {
                                        SearchSectionHeader(
                                            title = stringResource(R.string.search_category_artists),
                                            count = uiState.matchingArtists.size
                                        )
                                    }
                                }
                                items(
                                    items = uiState.matchingArtists,
                                    key = { "artist_${it.name}" }
                                ) { artist ->
                                    SearchArtistItem(
                                        artist = artist,
                                        onClick = { actions.onArtistClick(artist.name) }
                                    )
                                }
                            }

                            // 4. Genres Section
                            if ((selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.GENRES) && uiState.matchingGenres.isNotEmpty()) {
                                if (selectedCategory == SearchCategory.ALL) {
                                    item(key = "header_genres") {
                                        SearchSectionHeader(
                                            title = stringResource(R.string.search_category_genres),
                                            count = uiState.matchingGenres.size
                                        )
                                    }
                                }
                                items(
                                    items = uiState.matchingGenres,
                                    key = { "genre_${it.name}" }
                                ) { genre ->
                                    SearchGenreItem(
                                        genre = genre,
                                        onClick = { actions.onGenreClick(genre.name) }
                                    )
                                }
                            }

                            // 5. Playlists Section
                            if ((selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.PLAYLISTS) && uiState.matchingPlaylists.isNotEmpty()) {
                                if (selectedCategory == SearchCategory.ALL) {
                                    item(key = "header_playlists") {
                                        SearchSectionHeader(
                                            title = stringResource(R.string.search_category_playlists),
                                            count = uiState.matchingPlaylists.size
                                        )
                                    }
                                }
                                items(
                                    items = uiState.matchingPlaylists,
                                    key = { "playlist_${it.id}" }
                                ) { playlist ->
                                    SearchPlaylistItem(
                                        playlist = playlist,
                                        onClick = {
                                            actions.onPlaylistClick(
                                                playlist.id,
                                                playlist.name,
                                                playlist.type.name
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.targetSongForPlaylist != null) {
        val targetSong = uiState.targetSongForPlaylist
        val targetSongId = targetSong.id.toLongOrNull()
        AddToPlaylistDialog(
            songTitle = targetSong.title,
            playlists = uiState.playlists,
            isFavorite = targetSong.isFavorite,
            onSelectPlaylist = { playlist ->
                targetSongId?.let { id ->
                    onAddSongToPlaylist(id, playlist)
                }
            },
            onToggleFavorite = {
                onFavoriteClick(targetSong)
            },
            onDismissRequest = onDismissAddToPlaylistDialog
        )
    }
}
