package com.sftwr.cleandevelopment.musicplayer.library.presentation.playlist_detail.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.ExpandableTrackFab
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.TrackFabAction
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.surfaceCard
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.util.rememberPlayerAwareBottomPadding
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.ListItemWithAd
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.NativeAdCard
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.insertAdsEvery
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.AddToPlaylistDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.BatchDeleteConfirmationDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.ScrollToTopButton
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.dragToSelect
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.rememberDragSelectSession
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.TrackItem
import com.sftwr.cleandevelopment.musicplayer.model.MultiSelectState
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * PlaylistDetailScreen displaying header banner, track list, multi-selection mode, AlphabetIndexerBar, and FAB to jump to playing song.
 */
@Composable
fun PlaylistDetailScreen(
    modifier: Modifier = Modifier,
    adManager: AdManager? = null,
    playlistTitle: String,
    playlistType: PlaylistType = PlaylistType.CUSTOM,
    songs: List<SongUiModel> = emptyList(),
    playlists: List<Playlist> = emptyList(),
    customPlaylists: List<Playlist> = emptyList(),
    targetSongForPlaylist: SongUiModel? = null,
    isLoading: Boolean = false,
    currentPlayingSongId: String? = null,
    isPlayingGlobal: Boolean = false,
    isCustomPlaylist: Boolean = false,
    sortOption: SongSortOption = SongSortOption(),
    showAlphabetIndex: Boolean = true,
    multiSelectState: MultiSelectState<String> = MultiSelectState(),
    showBatchDeleteDialog: Boolean = false,
    onSortFieldSelected: (SongSortField) -> Unit = {},
    onToggleSortDirection: () -> Unit = {},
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
    onConfirmBatchRemoveFromPlaylist: () -> Unit = {},
    onDismissBatchDeleteDialog: () -> Unit = {},
    onPlayAllClick: () -> Unit,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onDeletePlaylistClick: (() -> Unit)? = null,
    onRemoveFromPlaylistClick: ((Long) -> Unit)? = null,
    onAddToPlaylistClick: (SongUiModel) -> Unit = {},
    onFavoriteClick: (SongUiModel) -> Unit = {},
    onSelectPlaylistForAdd: (songId: Long, Playlist) -> Unit = { _, _ -> },
    onToggleFavoriteForAdd: (songId: Long, isFavorite: Boolean) -> Unit = { _, _ -> },
    onDismissAddToPlaylistDialog: () -> Unit = {},
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit,
    onShareClick: (SongUiModel) -> Unit,
    onDeleteSongClick: (Long) -> Unit,
    onSelectClick: () -> Unit = {},
    onShuffleAllClick: () -> Unit = {}
) {
    val bottomPadding = rememberPlayerAwareBottomPadding()
    var expandedSongId by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showSortBottomSheet by remember { mutableStateOf(false) }
    var isFabExpanded by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val alphabet = remember { ('A'..'Z').map { it.toString() } }
    val coroutineScope = rememberCoroutineScope()
    val accent = LocalColorPalette.current.accent
    val gradientBrush = LocalColorPalette.current.gradientBrush

    val playlistIcon: ImageVector = when (playlistType) {
        PlaylistType.RECENTLY_ADDED -> Icons.Default.LibraryAdd
        PlaylistType.RECENTLY_PLAYED -> Icons.Default.History
        PlaylistType.MOST_PLAYED -> Icons.AutoMirrored.Filled.TrendingUp
        PlaylistType.FAVORITES -> Icons.Default.Favorite
        PlaylistType.CUSTOM -> Icons.AutoMirrored.Filled.QueueMusic
    }

    val isAdFreeState = adManager?.isAdFree?.collectAsStateWithLifecycle()?.value ?: false
    val songsWithAds = remember(songs, isAdFreeState) {
        songs.insertAdsEvery(interval = 10, isAdFree = isAdFreeState)
    }

    BackHandler(enabled = multiSelectState.isSelectionMode) {
        onClearSelection()
        isFabExpanded = false
    }

    val visibleSongIds = remember(songs) { songs.map { it.id } }
    val isAllSelected = remember(multiSelectState.selectedIds, visibleSongIds) {
        visibleSongIds.isNotEmpty() && visibleSongIds.all { multiSelectState.isSelected(it) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            val adjustedBottomPadding = (bottomPadding - 50.dp).coerceAtLeast(8.dp)

            AnimatedVisibility(
                visible = songsWithAds.isNotEmpty() && !multiSelectState.isSelectionMode,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                ExpandableTrackFab(
                    isExpanded = isFabExpanded,
                    onToggleExpand = { isFabExpanded = !isFabExpanded },
                    onAction = { action ->
                        when (action) {
                            TrackFabAction.NOW_PLAYING -> {
                                currentPlayingSongId?.let { playingSongId ->
                                    val targetIndex = songsWithAds.indexOfFirst {
                                        it is ListItemWithAd.Item && it.data.id == playingSongId
                                    }
                                    if (targetIndex != -1) {
                                        coroutineScope.launch {
                                            listState.animateScrollToItem(targetIndex)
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
                    canShuffle = songsWithAds.isNotEmpty(),
                    modifier = Modifier.padding(bottom = adjustedBottomPadding),
                    containerColor = accent
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradientBrush)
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
                if (multiSelectState.isSelectionMode) {
                    SelectionTopBar(
                        selectedCount = multiSelectState.selectedCount,
                        isAllSelected = isAllSelected,
                        onToggleSelectAll = { onToggleSelectAll(visibleSongIds) },
                        onClearSelection = onClearSelection
                    )
                } else {
                    SongListTopBar(
                        title = playlistTitle,
                        onBackClick = onBackClick,
                        onSearchClick = onSearchClick,
                        onSortByClick = { showSortBottomSheet = true },
                        onSelectClick = onSelectClick,
                        onShuffleAllClick = onShuffleAllClick,
                        isTracksEmpty = songs.isEmpty(),
                        isCentered = true
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(LocalColorPalette.current.surfaceCard),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = playlistIcon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlistTitle,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${songs.size} tracks",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onDeletePlaylistClick != null) {
                                IconButton(
                                    onClick = { showDeleteConfirmDialog = true },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Playlist",
                                        tint = Color.Red.copy(alpha = 0.8f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }

                            Button(
                                onClick = onPlayAllClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = LocalColorPalette.current.primaryBackground
                                ),
                                shape = CircleShape,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play All",
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        isLoading && songs.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = accent)
                            }
                        }

                        songs.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = Color.White.copy(alpha = 0.4f)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Playlist is Empty",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        else -> {
                            val dragSelectSession = rememberDragSelectSession(listState)
                            val isUserScrollEnabled = !(multiSelectState.isSelectionMode && dragSelectSession.isDragActive)

                            LazyColumn(
                                state = listState,
                                userScrollEnabled = isUserScrollEnabled,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(end = if (showAlphabetIndex) 28.dp else 0.dp)
                                    .dragToSelect(
                                        listState = listState,
                                        isSelectionMode = multiSelectState.isSelectionMode,
                                        selectedIds = multiSelectState.selectedIds,
                                        getTrackIdAtIndex = { index ->
                                            if (index in songsWithAds.indices) {
                                                when (val item = songsWithAds[index]) {
                                                    is ListItemWithAd.Item -> item.data.id
                                                    is ListItemWithAd.Ad -> null
                                                }
                                            } else null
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
                                contentPadding = PaddingValues(bottom = bottomPadding + if (multiSelectState.isSelectionMode) 70.dp else 0.dp)
                            ) {
                                items(
                                    items = songsWithAds,
                                    key = { item ->
                                        when (item) {
                                            is ListItemWithAd.Item -> "song_${item.data.id}"
                                            is ListItemWithAd.Ad -> item.adKey
                                        }
                                    },
                                    contentType = { item ->
                                        when (item) {
                                            is ListItemWithAd.Item -> "song"
                                            is ListItemWithAd.Ad -> "ad"
                                        }
                                    }
                                ) { item ->
                                    when (item) {
                                        is ListItemWithAd.Item -> {
                                            val song = item.data
                                            val isMenuExpanded = expandedSongId == song.id
                                            val isThisSongPlaying = (currentPlayingSongId == song.id) && isPlayingGlobal
                                            val songIdLong = song.id.toLongOrNull() ?: -1L
                                            val isItemSelected = multiSelectState.isSelected(song.id)

                                            TrackItem(
                                                song = song,
                                                onClick = { onSongClick(song.id) },
                                                isMenuExpanded = isMenuExpanded,
                                                onMenuClick = { expandedSongId = song.id },
                                                onDismissMenu = { expandedSongId = null },
                                                onDeleteClick = {
                                                    if (onRemoveFromPlaylistClick != null) {
                                                        onRemoveFromPlaylistClick(songIdLong)
                                                    } else {
                                                        onDeleteSongClick(songIdLong)
                                                    }
                                                },
                                                onInfoClick = { onInfoClick(songIdLong) },
                                                onTagEditClick = { onTagEditClick(songIdLong) },
                                                onShareClick = { onShareClick(song) },
                                                onAddToPlaylistClick = { onAddToPlaylistClick(song) },
                                                onFavoriteClick = { onFavoriteClick(song) },
                                                onRemoveFromPlaylist = if (isCustomPlaylist && onRemoveFromPlaylistClick != null) {
                                                    { onRemoveFromPlaylistClick(songIdLong) }
                                                } else null,
                                                isPlaying = isThisSongPlaying,
                                                isSelectionMode = multiSelectState.isSelectionMode,
                                                isSelected = isItemSelected,
                                                onLongClick = { onSongLongClick(song.id) }
                                            )
                                        }
                                        is ListItemWithAd.Ad -> {
                                            if (adManager != null) {
                                                NativeAdCard(adManager = adManager)
                                            }
                                        }
                                    }
                                }
                            }

                            if (showAlphabetIndex) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(bottom = bottomPadding)
                                        .padding(end = 2.dp)
                                ) {
                                    val currentSongs by rememberUpdatedState(songs)
                                    val currentSongsWithAds by rememberUpdatedState(songsWithAds)
                                    var scrollJob by remember { mutableStateOf<Job?>(null) }

                                    AlphabetIndexerBar(
                                        letters = alphabet,
                                        onLetterSelected = { targetLetter ->
                                            scrollJob?.cancel()
                                            scrollJob = coroutineScope.launch {
                                                val songIndex = AlphabetIndexMapper.findSongIndexForLetter(currentSongs, targetLetter) { it.title }
                                                val adOffsets = currentSongsWithAds.indices.filter { currentSongsWithAds[it] is ListItemWithAd.Ad }
                                                val listIndex = AlphabetIndexMapper.mapSongIndexToListIndex(
                                                    songIndex = songIndex,
                                                    leadingHeaderCount = 0,
                                                    totalListItems = currentSongsWithAds.size,
                                                    adOffsets = adOffsets
                                                )
                                                if (listIndex != null) {
                                                    listState.scrollToItem(listIndex)
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            ScrollToTopButton(
                                isScrolling = listState.isScrollInProgress,
                                onClick = {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(0)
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

            AnimatedVisibility(
                visible = multiSelectState.isSelectionMode && multiSelectState.selectedIds.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                SelectionBottomActionBar(
                    selectedCount = multiSelectState.selectedCount,
                    onPlay = onBatchPlaySelected,
                    onAdd = onBatchAddSelectedToPlaylist,
                    onShare = onBatchShareSelected,
                    onDelete = onBatchDeleteClick
                )
            }

            if (showDeleteConfirmDialog && onDeletePlaylistClick != null) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirmDialog = false },
                    title = { Text(text = "Delete Playlist", color = Color.White) },
                    text = { Text(text = "Are you sure you want to delete '$playlistTitle'?", color = Color.White.copy(alpha = 0.8f)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDeleteConfirmDialog = false
                                onDeletePlaylistClick()
                            }
                        ) {
                            Text(text = "Delete", color = Color.Red)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirmDialog = false }) {
                            Text(text = "Cancel", color = Color.White)
                        }
                    },
                    containerColor = LocalColorPalette.current.surfaceCard
                )
            }

            if (targetSongForPlaylist != null) {
                val songIdLong = targetSongForPlaylist.id.toLongOrNull() ?: -1L
                AddToPlaylistDialog(
                    songTitle = targetSongForPlaylist.title,
                    playlists = customPlaylists,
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

            if (showBatchDeleteDialog) {
                BatchDeleteConfirmationDialog(
                    selectedCount = multiSelectState.selectedCount,
                    onConfirmDeleteDevice = onConfirmBatchDeleteDevice,
                    onDismiss = onDismissBatchDeleteDialog,
                    isCustomPlaylist = isCustomPlaylist,
                    onConfirmRemoveFromPlaylist = onConfirmBatchRemoveFromPlaylist
                )
            }

            if (showSortBottomSheet) {
                SortByBottomSheet(
                    currentOption = sortOption,
                    onSortFieldSelected = onSortFieldSelected,
                    onToggleSortDirection = onToggleSortDirection,
                    onDismissRequest = { showSortBottomSheet = false }
                )
            }
        }
    }
}
