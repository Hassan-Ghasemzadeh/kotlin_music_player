package com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.ExpandableTrackFab
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.TrackFabAction
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.AlphabetIndexMapper
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.AlphabetIndexerBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SelectionBottomActionBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SelectionTopBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SongListTopBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SortByBottomSheet
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.ListItemWithAd
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.NativeAdCard
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.insertAdsEvery
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.showRewardedAdToUnlockFeature
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.*
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalGlassmorphicEnabled
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalAlbumArtworkEnabled
import com.sftwr.cleandevelopment.musicplayer.library.core.util.extractAlbumArt
import com.sftwr.cleandevelopment.musicplayer.library.core.util.rememberPlayerAwareBottomPadding
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.AddToPlaylistDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.BatchDeleteConfirmationDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.dragToSelect
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.rememberDragSelectSession
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.ScrollToTopButton
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.SongDropdownMenu
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.viewmodel.TracksViewModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.visualizer.components.AnimatedVisualizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * UI Model representing a song item in the tracks list with all necessary metadata properties.
 */
data class SongUiModel(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val year: String,
    val genre: String,
    val duration: String,
    val uri: String,
    val albumId: Long = -1L,
    val albumArtUri: String? = null,
    val isFavorite: Boolean = false,
    val durationInMs: Long = 0L,
)

/**
 * TracksScreen displays the list of all available audio tracks with a glassmorphic design,
 * floating action button for quick jump to active track, multi-selection mode, and A-Z fast scroller integration.
 */
@Composable
fun TracksScreen(
    modifier: Modifier = Modifier,
    adManager: AdManager? = null,
    songs: List<SongUiModel>,
    playlists: List<Playlist> = emptyList(),
    customPlaylists: List<Playlist> = emptyList(),
    targetSongForPlaylist: SongUiModel? = null,
    isLoading: Boolean = false,
    sortOption: SongSortOption = SongSortOption(),
    showAlphabetIndex: Boolean = true,
    onSortFieldSelected: (SongSortField) -> Unit = {},
    onToggleSortDirection: () -> Unit = {},
    onSongClick: (String) -> Unit,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit,
    onTrimClick: (Long) -> Unit = {},
    onShareClick: (song: SongUiModel) -> Unit,
    onAddToPlaylistClick: (SongUiModel) -> Unit = {},
    onFavoriteClick: (SongUiModel) -> Unit = {},
    onSelectPlaylistForAdd: (songId: Long, Playlist) -> Unit = { _, _ -> },
    onToggleFavoriteForAdd: (songId: Long, isFavorite: Boolean) -> Unit = { _, _ -> },
    onDismissAddToPlaylistDialog: () -> Unit = {},
    viewModel: TracksViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentSong by viewModel.currentPlayingSong.collectAsStateWithLifecycle()
    val isPlayingGlobal by viewModel.isPlayerPlaying.collectAsStateWithLifecycle()

    val isAdFreeState = adManager?.isAdFree?.collectAsStateWithLifecycle()?.value ?: false
    val songsWithAds = remember(songs, isAdFreeState) {
        songs.insertAdsEvery(interval = 10, isAdFree = isAdFreeState)
    }

    // Restore and save list scroll state across configuration changes
    val listState = rememberSaveable(saver = LazyListState.Saver) {
        LazyListState(
            firstVisibleItemIndex = viewModel.scrollIndex,
            firstVisibleItemScrollOffset = viewModel.scrollOffset
        )
    }

    // Persist scroll position updates back into the ViewModel
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                viewModel.scrollIndex = index
                viewModel.scrollOffset = offset
            }
    }

    val coroutineScope = rememberCoroutineScope()
    var expandedSongId by remember { mutableStateOf<String?>(null) }
    var showSortBottomSheet by remember { mutableStateOf(false) }
    var isFabExpanded by remember { mutableStateOf(false) }

    val alphabet = remember { ('A'..'Z').map { it.toString() } }
    val accent = LocalColorPalette.current.accent
    val gradientBrush = LocalColorPalette.current.gradientBrush

    // Clean BackHandler for multi-selection mode exit
    BackHandler(enabled = uiState.multiSelectState.isSelectionMode) {
        viewModel.onClearSelection()
        isFabExpanded = false
    }

    val visibleSongIds = remember(songs) { songs.map { it.id } }
    val isAllSelected = remember(uiState.multiSelectState.selectedIds, visibleSongIds) {
        visibleSongIds.isNotEmpty() && visibleSongIds.all { uiState.multiSelectState.isSelected(it) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            val bottomPadding = rememberPlayerAwareBottomPadding(isSelectionMode = uiState.multiSelectState.isSelectionMode)
            val adjustedBottomPadding = (bottomPadding - 50.dp).coerceAtLeast(8.dp)

            AnimatedVisibility(
                visible = songsWithAds.isNotEmpty() && !uiState.multiSelectState.isSelectionMode,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                ExpandableTrackFab(
                    isExpanded = isFabExpanded,
                    onToggleExpand = { isFabExpanded = !isFabExpanded },
                    onAction = { action ->
                        when (action) {
                            TrackFabAction.NOW_PLAYING -> {
                                currentSong?.let { playingSong ->
                                    val targetIndex = songsWithAds.indexOfFirst {
                                        it is ListItemWithAd.Item && it.data.id == playingSong.id
                                    }
                                    if (targetIndex != -1) {
                                        coroutineScope.launch {
                                            listState.animateScrollToItem(targetIndex)
                                        }
                                    }
                                }
                            }
                            TrackFabAction.SHUFFLE_ALL -> {
                                viewModel.onShuffleAll()
                            }
                        }
                    },
                    onDismiss = { isFabExpanded = false },
                    hasActiveTrack = currentSong != null,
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
                // Toggle between Top Selection Bar and standard Top Bar
                if (uiState.multiSelectState.isSelectionMode) {
                    SelectionTopBar(
                        selectedCount = uiState.multiSelectState.selectedCount,
                        isAllSelected = isAllSelected,
                        onToggleSelectAll = { viewModel.onToggleSelectAll(visibleSongIds) },
                        onClearSelection = { viewModel.onClearSelection() }
                    )
                } else {
                    SongListTopBar(
                        title = "${stringResource(com.sftwr.cleandevelopment.musicplayer.home.R.string.tracks)} (${songs.size})",
                        onBackClick = onBackClick,
                        onSearchClick = onSearchClick,
                        onSortByClick = { showSortBottomSheet = true },
                        onSelectClick = { viewModel.onEnterSelectionMode() },
                        onShuffleAllClick = { viewModel.onShuffleAll() },
                        isTracksEmpty = songs.isEmpty()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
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
                                    text = "No songs found on the device!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Please add new audio files to your device storage.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.6f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        else -> {
                            val bottomPadding = rememberPlayerAwareBottomPadding(isSelectionMode = uiState.multiSelectState.isSelectionMode)
                            val dragSelectSession = rememberDragSelectSession(listState)
                            val isUserScrollEnabled = !(uiState.multiSelectState.isSelectionMode && dragSelectSession.isDragActive)

                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyColumn(
                                    state = listState,
                                    userScrollEnabled = isUserScrollEnabled,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(end = if (showAlphabetIndex) 28.dp else 0.dp)
                                        .dragToSelect(
                                            listState = listState,
                                            isSelectionMode = uiState.multiSelectState.isSelectionMode,
                                            selectedIds = uiState.multiSelectState.selectedIds,
                                            getTrackIdAtIndex = { index ->
                                                if (index in songsWithAds.indices) {
                                                    when (val item = songsWithAds[index]) {
                                                        is ListItemWithAd.Item -> item.data.id
                                                        is ListItemWithAd.Ad -> null
                                                    }
                                                } else null
                                            },
                                            onUpdateSelection = { newSelection ->
                                                viewModel.onUpdateSelection(newSelection)
                                            },
                                            onLongPressStart = { songId ->
                                                viewModel.onSongLongClick(songId)
                                            },
                                            onToggleSelect = { songId ->
                                                viewModel.onSongSelectToggle(songId)
                                            },
                                            session = dragSelectSession
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = bottomPadding)
                                ) {
                                    items(
                                        items = songsWithAds,
                                        key = { item ->
                                            when (item) {
                                                is ListItemWithAd.Item -> "song_${item.data.id}"
                                                is ListItemWithAd.Ad -> item.adKey
                                            }
                                        }
                                    ) { item ->
                                        when (item) {
                                            is ListItemWithAd.Ad -> {
                                                if (adManager != null) {
                                                    NativeAdCard(adManager = adManager)
                                                }
                                            }

                                            is ListItemWithAd.Item -> {
                                                val song = item.data
                                                val isMenuExpanded = expandedSongId == song.id
                                                val isThisSongPlaying =
                                                    (currentSong?.id == song.id) && isPlayingGlobal
                                                val isItemSelected = uiState.multiSelectState.isSelected(song.id)

                                                TrackItem(
                                                    song = song,
                                                    onClick = {
                                                        viewModel.onSongClicked(song.id)
                                                    },
                                                    isMenuExpanded = isMenuExpanded,
                                                    onMenuClick = {
                                                        expandedSongId = song.id
                                                    },
                                                    onDismissMenu = {
                                                        expandedSongId = null
                                                    },
                                                    onDeleteClick = {
                                                        viewModel.deleteCurrentOrSelectedSong(song.id.toLong())
                                                    },
                                                    onInfoClick = {
                                                        song.id.toLongOrNull()
                                                            ?.let { id -> onInfoClick(id) }
                                                    },
                                                    onTagEditClick = {
                                                        song.id.toLongOrNull()
                                                            ?.let { id -> onTagEditClick(id) }
                                                    },
                                                    onTrimClick = {
                                                        song.id.toLongOrNull()
                                                            ?.let { id -> onTrimClick(id) }
                                                    },
                                                    onAddToPlaylistClick = {
                                                        onAddToPlaylistClick(song)
                                                    },
                                                    onFavoriteClick = {
                                                        onFavoriteClick(song)
                                                    },
                                                    isPlaying = isThisSongPlaying,
                                                    onShareClick = { onShareClick(song) },
                                                    isSelectionMode = uiState.multiSelectState.isSelectionMode,
                                                    isSelected = isItemSelected,
                                                    onLongClick = { viewModel.onSongLongClick(song.id) }
                                                )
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
            }

            // Bottom Action Bar when multi-selection mode is active and items are selected
            AnimatedVisibility(
                visible = uiState.multiSelectState.isSelectionMode && uiState.multiSelectState.selectedIds.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val context = LocalContext.current
                SelectionBottomActionBar(
                    selectedCount = uiState.multiSelectState.selectedCount,
                    onPlay = { viewModel.onBatchPlaySelected() },
                    onAdd = { viewModel.onBatchAddSelectedToPlaylist() },
                    onShare = { viewModel.onBatchShareSelected(context) },
                    onDelete = { viewModel.onBatchDeleteClick() }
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

            if (uiState.showBatchDeleteDialog) {
                BatchDeleteConfirmationDialog(
                    selectedCount = uiState.multiSelectState.selectedCount,
                    onConfirmDeleteDevice = { viewModel.onConfirmBatchDeleteDevice() },
                    onDismiss = { viewModel.onDismissBatchDeleteDialog() }
                )
            }

            if (showSortBottomSheet) {
                SortByBottomSheet(
                    currentOption = sortOption,
                    onSortFieldSelected = { field ->
                        onSortFieldSelected(field)
                    },
                    onToggleSortDirection = onToggleSortDirection,
                    onDismissRequest = { showSortBottomSheet = false }
                )
            }
        }
    }
}

/**
 * Individual glass-morphic list item representing a single audio track with album art,
 * selection indicator, animated visualizer indicator, and action options menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackItem(
    song: SongUiModel,
    onClick: () -> Unit,
    isMenuExpanded: Boolean,
    onMenuClick: () -> Unit,
    onDismissMenu: () -> Unit,
    onDeleteClick: () -> Unit,
    onInfoClick: () -> Unit,
    onTagEditClick: () -> Unit,
    onTrimClick: () -> Unit = {},
    onShareClick: () -> Unit,
    onAddToPlaylistClick: (SongUiModel) -> Unit = {},
    onFavoriteClick: (SongUiModel) -> Unit = {},
    onRemoveFromPlaylist: (() -> Unit)? = null,
    isPlaying: Boolean = false,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isGlassmorphic = LocalGlassmorphicEnabled.current
    val palette = LocalColorPalette.current
    val accent = palette.accent
    val borderColor = when {
        isSelected -> accent
        isPlaying -> accent
        isGlassmorphic -> Color.White.copy(alpha = 0.12f)
        else -> palette.accent.copy(alpha = 0.15f)
    }
    val backgroundColor = when {
        isSelected -> accent.copy(alpha = 0.22f)
        isPlaying -> accent.copy(alpha = 0.15f)
        isGlassmorphic -> Color.White.copy(alpha = 0.07f)
        else -> palette.secondaryBackground
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (!isSelectionMode && onLongClick != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    } else if (isSelectionMode) {
                        onClick()
                    }
                }
            ),
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        border = BorderStroke(if (isPlaying || isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) accent else Color.Transparent)
                            .then(
                                if (!isSelected) {
                                    Modifier.border(
                                        width = 1.5.dp,
                                        color = Color.White.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    )
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }

                // Extract album art bitmap asynchronously on IO thread pool
                val albumArtBitmap by produceState<Bitmap?>(initialValue = null, key1 = song.uri) {
                    value = withContext(Dispatchers.IO) {
                        song.uri.toUri().extractAlbumArt(ctx)
                    }
                }

                val isAlbumArtworkEnabled = LocalAlbumArtworkEnabled.current

                if (isAlbumArtworkEnabled && albumArtBitmap != null) {
                    AsyncImage(
                        model = albumArtBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isGlassmorphic) Color.White.copy(alpha = 0.15f) else palette.surfaceCard)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isGlassmorphic) Color.White.copy(alpha = 0.15f) else palette.surfaceCard),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = com.sftwr.cleandevelopment.musicplayer.home.R.drawable.ic_default_album_art),
                            contentDescription = null,
                            modifier = Modifier.matchParentSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        color = if (isPlaying || isSelected) accent else Color.White,
                        fontSize = 15.sp,
                        fontWeight = if (isPlaying || isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = song.artist,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isPlaying) {
                    AnimatedVisualizer(
                        modifier = Modifier.size(24.dp, 14.dp),
                        barCount = 3,
                        barColor = accent
                    )
                } else if (!isSelectionMode) {
                    Text(
                        text = song.duration,
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 12.sp
                    )
                }

                if (!isSelectionMode) {
                    Spacer(modifier = Modifier.width(8.dp))

                    Box {
                        IconButton(
                            onClick = onMenuClick,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Options",
                                tint = Color.White.copy(alpha = 0.7f)
                            )
                        }

                        SongDropdownMenu(
                            expanded = isMenuExpanded,
                            onDismissRequest = onDismissMenu,
                            onAddToPlaylist = { onAddToPlaylistClick(song) },
                            onFavoriteClick = { onFavoriteClick(song) },
                            onInfoClick = onInfoClick,
                            onTagEditClick = onTagEditClick,
                            onTrimClick = onTrimClick,
                            onShareClick = onShareClick,
                            onDeleteClick = onDeleteClick,
                            onRemoveFromPlaylist = onRemoveFromPlaylist,
                            isFavorite = song.isFavorite
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TracksScreenPreview() {
    TracksScreen(
        songs = listOf(
            SongUiModel(
                id = "1",
                title = "Golaye Kaghazi",
                artist = "Masoud Bakhtiari",
                duration = "05:51",
                uri = "",
                album = "",
                year = "",
                genre = ""
            )
        ),
        isLoading = false,
        onSongClick = {},
        onBackClick = {},
        onSearchClick = {},
        onTagEditClick = { },
        onInfoClick = { _ -> },
        onShareClick = {},
    )
}
