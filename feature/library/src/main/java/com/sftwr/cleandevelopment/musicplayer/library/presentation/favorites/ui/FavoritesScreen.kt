package com.sftwr.cleandevelopment.musicplayer.library.presentation.favorites.ui

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.ExpandableTrackFab
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.TrackFabAction
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.AlphabetIndexMapper
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.AlphabetIndexerBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.GlassCard
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SelectionBottomActionBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SelectionTopBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SongListTopBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SortByBottomSheet
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.gradientBrush
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.primaryBackground
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.library.core.util.rememberPlayerAwareBottomPadding
import com.sftwr.cleandevelopment.musicplayer.library.presentation.albums.ui.AlbumItemCard
import com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.ui.ArtistItemCard
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.AddToPlaylistDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.BatchDeleteConfirmationDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.ScrollToTopButton
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.dragToSelect
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.rememberDragSelectSession
import com.sftwr.cleandevelopment.musicplayer.library.presentation.favorites.viewmodel.FavoritesUiState
import com.sftwr.cleandevelopment.musicplayer.library.presentation.genres.ui.GenreItemCard
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.TrackItem
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun FavoritesScreen(
    modifier: Modifier = Modifier,
    uiState: FavoritesUiState,
    currentPlayingSongId: String? = null,
    isPlayingGlobal: Boolean = false,
    onTabSelected: (Int) -> Unit,
    onSongClick: (String) -> Unit,
    onSongLongClick: (String) -> Unit = {},
    onUpdateSelection: (Set<String>) -> Unit = {},
    onToggleSelect: (String) -> Unit = {},
    onToggleSelectAll: (List<String>) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onBatchPlaySelected: () -> Unit = {},
    onBatchAddSelectedToPlaylist: () -> Unit = {},
    onBatchShareSelected: () -> Unit = {},
    onBatchDeleteClick: () -> Unit = {},
    onConfirmBatchDeleteDevice: () -> Unit = {},
    onDismissBatchDeleteDialog: () -> Unit = {},
    onPlayAllClick: () -> Unit,
    onAlbumClick: (Long, String) -> Unit,
    onArtistClick: (String) -> Unit,
    onGenreClick: (String) -> Unit = {},
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onAddToPlaylistClick: (SongUiModel) -> Unit = {},
    onFavoriteClick: (SongUiModel) -> Unit = {},
    onSelectPlaylistForAdd: (songId: Long, Playlist) -> Unit = { _, _ -> },
    onToggleFavoriteForAdd: (songId: Long, isFavorite: Boolean) -> Unit = { _, _ -> },
    onDismissAddToPlaylistDialog: () -> Unit = {},
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit,
    onShareClick: (SongUiModel) -> Unit,
    onDeleteSongClick: (Long) -> Unit,
    onSortFieldSelected: (SongSortField) -> Unit = {},
    onToggleSortDirection: () -> Unit = {},
    onSelectClick: () -> Unit = {},
    onShuffleAllClick: () -> Unit = {}
) {
    val bottomPadding = rememberPlayerAwareBottomPadding()
    var expandedSongId by remember { mutableStateOf<String?>(null) }
    var showSortBottomSheet by remember { mutableStateOf(false) }
    var isFabExpanded by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { 4 }, initialPage = uiState.selectedTabIndex)
    val coroutineScope = rememberCoroutineScope()

    val listStateTracks = rememberLazyListState()
    val gridStateAlbums = rememberLazyGridState()
    val gridStateArtists = rememberLazyGridState()
    val gridStateGenres = rememberLazyGridState()
    val alphabet = remember { ('A'..'Z').map { it.toString() } }

    val accent = LocalColorPalette.current.accent
    val primary = LocalColorPalette.current.primaryBackground

    BackHandler(enabled = uiState.multiSelectState.isSelectionMode) {
        onClearSelection()
        isFabExpanded = false
    }

    val visibleSongIds = remember(uiState.favoriteSongs) { uiState.favoriteSongs.map { it.id } }
    val isAllSelected = remember(uiState.multiSelectState.selectedIds, visibleSongIds) {
        visibleSongIds.isNotEmpty() && visibleSongIds.all { uiState.multiSelectState.isSelected(it) }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (uiState.selectedTabIndex != pagerState.currentPage) {
            onTabSelected(pagerState.currentPage)
        }
    }

    LaunchedEffect(uiState.selectedTabIndex) {
        if (pagerState.currentPage != uiState.selectedTabIndex) {
            pagerState.animateScrollToPage(uiState.selectedTabIndex)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            val adjustedBottomPadding = (bottomPadding - 50.dp).coerceAtLeast(8.dp)
            AnimatedVisibility(
                visible = uiState.selectedTabIndex == 0 && uiState.favoriteSongs.isNotEmpty() && !uiState.multiSelectState.isSelectionMode,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                ExpandableTrackFab(
                    isExpanded = isFabExpanded,
                    onToggleExpand = { isFabExpanded = !isFabExpanded },
                    onAction = { action ->
                        when (action) {
                            TrackFabAction.NOW_PLAYING -> {
                                currentPlayingSongId?.let { playingId ->
                                    val targetIndex = uiState.favoriteSongs.indexOfFirst { it.id == playingId }
                                    if (targetIndex != -1) {
                                        coroutineScope.launch {
                                            listStateTracks.animateScrollToItem(targetIndex)
                                        }
                                    }
                                }
                            }
                            TrackFabAction.SHUFFLE_ALL -> {
                                onShuffleAllClick()
                            }
                        }
                    },
                    onDismiss = { isFabExpanded = false },
                    hasActiveTrack = currentPlayingSongId != null,
                    canShuffle = uiState.favoriteSongs.isNotEmpty(),
                    modifier = Modifier.padding(bottom = adjustedBottomPadding),
                    containerColor = accent
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LocalColorPalette.current.gradientBrush)
                .padding(innerPadding)
        ) {
            if (isFabExpanded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            isFabExpanded = false
                        }
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                if (uiState.multiSelectState.isSelectionMode) {
                    SelectionTopBar(
                        selectedCount = uiState.multiSelectState.selectedCount,
                        isAllSelected = isAllSelected,
                        onToggleSelectAll = { onToggleSelectAll(visibleSongIds) },
                        onClearSelection = onClearSelection
                    )
                } else {
                    SongListTopBar(
                        title = stringResource(com.sftwr.cleandevelopment.musicplayer.home.R.string.favorites),
                        onBackClick = onBackClick,
                        onSearchClick = onSearchClick,
                        onSortByClick = { showSortBottomSheet = true },
                        onSelectClick = onSelectClick,
                        onShuffleAllClick = onShuffleAllClick,
                        isTracksEmpty = uiState.favoriteSongs.isEmpty()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                ScrollableTabRow(
                    selectedTabIndex = uiState.selectedTabIndex,
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                    edgePadding = 0.dp,
                    indicator = { tabPositions ->
                        if (uiState.selectedTabIndex < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTabIndex]),
                                color = accent
                            )
                        }
                    }
                ) {
                    Tab(
                        selected = uiState.selectedTabIndex == 0,
                        onClick = {
                            onTabSelected(0)
                            coroutineScope.launch { pagerState.animateScrollToPage(0) }
                        },
                        text = { Text("${stringResource(com.sftwr.cleandevelopment.musicplayer.home.R.string.tracks)} (${uiState.favoriteSongs.size})", fontWeight = FontWeight.Bold) },
                        selectedContentColor = accent,
                        unselectedContentColor = Color.White.copy(alpha = 0.6f)
                    )
                    Tab(
                        selected = uiState.selectedTabIndex == 1,
                        onClick = {
                            onTabSelected(1)
                            coroutineScope.launch { pagerState.animateScrollToPage(1) }
                        },
                        text = { Text("${stringResource(com.sftwr.cleandevelopment.musicplayer.home.R.string.albums)} (${uiState.favoriteAlbums.size})", fontWeight = FontWeight.Bold) },
                        selectedContentColor = accent,
                        unselectedContentColor = Color.White.copy(alpha = 0.6f)
                    )
                    Tab(
                        selected = uiState.selectedTabIndex == 2,
                        onClick = {
                            onTabSelected(2)
                            coroutineScope.launch { pagerState.animateScrollToPage(2) }
                        },
                        text = { Text("${stringResource(com.sftwr.cleandevelopment.musicplayer.home.R.string.artists)} (${uiState.favoriteArtists.size})", fontWeight = FontWeight.Bold) },
                        selectedContentColor = accent,
                        unselectedContentColor = Color.White.copy(alpha = 0.6f)
                    )
                    Tab(
                        selected = uiState.selectedTabIndex == 3,
                        onClick = {
                            onTabSelected(3)
                            coroutineScope.launch { pagerState.animateScrollToPage(3) }
                        },
                        text = { Text("${stringResource(com.sftwr.cleandevelopment.musicplayer.home.R.string.genres)} (${uiState.favoriteGenres.size})", fontWeight = FontWeight.Bold) },
                        selectedContentColor = accent,
                        unselectedContentColor = Color.White.copy(alpha = 0.6f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    when (page) {
                        0 -> {
                            if (uiState.favoriteSongs.isEmpty()) {
                                EmptyFavoritesState(
                                    title = "No Favorite Tracks",
                                    subtitle = "Tap the heart icon on any song to add it to your favorites."
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        GlassCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Favorite,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Text(
                                                        text = "${uiState.favoriteSongs.size} Favorite Tracks",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp
                                                    )
                                                }

                                                Button(
                                                    onClick = onPlayAllClick,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = accent,
                                                        contentColor = primary
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = "Play All",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(text = "Play", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Box(modifier = Modifier.fillMaxSize()) {
                                            val dragSelectSession = rememberDragSelectSession(listStateTracks)
                                            val isUserScrollEnabled = !(uiState.multiSelectState.isSelectionMode && dragSelectSession.isDragActive)

                                            LazyColumn(
                                                state = listStateTracks,
                                                userScrollEnabled = isUserScrollEnabled,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(end = if (uiState.showAlphabetIndex) 28.dp else 0.dp)
                                                    .dragToSelect(
                                                        listState = listStateTracks,
                                                        isSelectionMode = uiState.multiSelectState.isSelectionMode,
                                                        selectedIds = uiState.multiSelectState.selectedIds,
                                                        getTrackIdAtIndex = { index ->
                                                            if (index in uiState.favoriteSongs.indices) uiState.favoriteSongs[index].id else null
                                                        },
                                                        onUpdateSelection = { newSelection ->
                                                            onUpdateSelection(newSelection)
                                                        },
                                                        onLongPressStart = { songId ->
                                                            onSongLongClick(songId)
                                                        },
                                                        onToggleSelect = { songId ->
                                                            onToggleSelect(songId)
                                                        },
                                                        session = dragSelectSession
                                                    ),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                                contentPadding = PaddingValues(bottom = bottomPadding + if (uiState.multiSelectState.isSelectionMode) 70.dp else 0.dp)
                                            ) {
                                                items(uiState.favoriteSongs, key = { it.id }) { song ->
                                                    val isMenuExpanded = expandedSongId == song.id
                                                    val isThisSongPlaying =
                                                        (currentPlayingSongId == song.id) && isPlayingGlobal
                                                    val songIdLong = song.id.toLongOrNull() ?: -1L
                                                    val isItemSelected = uiState.multiSelectState.isSelected(song.id)

                                                    TrackItem(
                                                        song = song,
                                                        onClick = { onSongClick(song.id) },
                                                        isMenuExpanded = isMenuExpanded,
                                                        onMenuClick = { expandedSongId = song.id },
                                                        onDismissMenu = { expandedSongId = null },
                                                        onDeleteClick = { onDeleteSongClick(songIdLong) },
                                                        onInfoClick = { onInfoClick(songIdLong) },
                                                        onTagEditClick = { onTagEditClick(songIdLong) },
                                                        onShareClick = { onShareClick(song) },
                                                        onAddToPlaylistClick = { onAddToPlaylistClick(song) },
                                                        onFavoriteClick = { onFavoriteClick(song) },
                                                        isPlaying = isThisSongPlaying,
                                                        isSelectionMode = uiState.multiSelectState.isSelectionMode,
                                                        isSelected = isItemSelected,
                                                        onLongClick = { onSongLongClick(song.id) }
                                                    )
                                                }
                                            }

                                            if (uiState.showAlphabetIndex) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.CenterEnd)
                                                        .padding(bottom = bottomPadding)
                                                        .padding(end = 2.dp)
                                                ) {
                                                    val currentSongs by rememberUpdatedState(uiState.favoriteSongs)
                                                    var scrollJob by remember { mutableStateOf<Job?>(null) }

                                                    AlphabetIndexerBar(
                                                        letters = alphabet,
                                                        onLetterSelected = { targetLetter ->
                                                            scrollJob?.cancel()
                                                            scrollJob = coroutineScope.launch {
                                                                val songIndex = AlphabetIndexMapper.findSongIndexForLetter(currentSongs, targetLetter) { it.title }
                                                                if (songIndex != null) {
                                                                    listStateTracks.scrollToItem(songIndex)
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                            }

                                            ScrollToTopButton(
                                                isScrolling = listStateTracks.isScrollInProgress,
                                                onClick = {
                                                    coroutineScope.launch {
                                                        listStateTracks.animateScrollToItem(0)
                                                    }
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(bottom = bottomPadding + 15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (uiState.favoriteAlbums.isEmpty()) {
                                EmptyFavoritesState(
                                    title = "No Favorite Albums",
                                    subtitle = "Favorite albums will appear here."
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    state = gridStateAlbums,
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(bottom = bottomPadding)
                                ) {
                                    items(uiState.favoriteAlbums, key = { it.albumId }) { album ->
                                        AlbumItemCard(
                                            album = album,
                                            onClick = { onAlbumClick(album.albumId, album.title) }
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            if (uiState.favoriteArtists.isEmpty()) {
                                EmptyFavoritesState(
                                    title = "No Favorite Artists",
                                    subtitle = "Favorite artists will appear here."
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    state = gridStateArtists,
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(bottom = bottomPadding)
                                ) {
                                    items(uiState.favoriteArtists, key = { it.name }) { artist ->
                                        ArtistItemCard(
                                            artist = artist,
                                            onClick = { onArtistClick(artist.name) }
                                        )
                                    }
                                }
                            }
                        }

                        3 -> {
                            if (uiState.favoriteGenres.isEmpty()) {
                                EmptyFavoritesState(
                                    title = "No Favorite Genres",
                                    subtitle = "Favorite genres will appear here."
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    state = gridStateGenres,
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(bottom = bottomPadding)
                                ) {
                                    items(uiState.favoriteGenres, key = { it.name }) { genre ->
                                        GenreItemCard(
                                            genre = genre,
                                            onClick = { onGenreClick(genre.name) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.multiSelectState.isSelectionMode && uiState.multiSelectState.selectedIds.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                SelectionBottomActionBar(
                    selectedCount = uiState.multiSelectState.selectedCount,
                    onPlay = onBatchPlaySelected,
                    onAdd = onBatchAddSelectedToPlaylist,
                    onShare = onBatchShareSelected,
                    onDelete = onBatchDeleteClick
                )
            }

            if (uiState.targetSongForPlaylist != null) {
                val songIdLong = uiState.targetSongForPlaylist.id.toLongOrNull() ?: -1L
                AddToPlaylistDialog(
                    songTitle = uiState.targetSongForPlaylist.title,
                    playlists = uiState.playlists.filterIsInstance<Playlist.Custom>(),
                    isFavorite = false,
                    onSelectPlaylist = { playlist ->
                        if (songIdLong != -1L) {
                            onSelectPlaylistForAdd(songIdLong, playlist)
                        }
                    },
                    onToggleFavorite = {
                        if (songIdLong != -1L) {
                            onToggleFavoriteForAdd(songIdLong, true)
                        }
                    },
                    onDismissRequest = onDismissAddToPlaylistDialog
                )
            }

            if (uiState.showBatchDeleteDialog) {
                BatchDeleteConfirmationDialog(
                    selectedCount = uiState.multiSelectState.selectedCount,
                    onConfirmDeleteDevice = onConfirmBatchDeleteDevice,
                    onDismiss = onDismissBatchDeleteDialog
                )
            }

            if (showSortBottomSheet) {
                SortByBottomSheet(
                    currentOption = uiState.sortOption,
                    onSortFieldSelected = onSortFieldSelected,
                    onToggleSortDirection = onToggleSortDirection,
                    onDismissRequest = { showSortBottomSheet = false }
                )
            }
        }
    }
}

@Composable
private fun EmptyFavoritesState(
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = Color.White.copy(alpha = 0.4f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
    }
}
