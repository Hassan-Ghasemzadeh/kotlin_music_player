package com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.ExpandableTrackFab
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.TrackFabAction
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.TrackListMenuAction
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.TrackListOverflowMenu
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.AlphabetIndexMapper
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.AlphabetIndexerBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.GlassCard
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalAlbumArtworkEnabled
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SelectionBottomActionBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SelectionTopBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SortByBottomSheet
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.gradientBrush
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.primaryBackground
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.surfaceCard
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.library.core.util.extractAlbumArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.util.rememberPlayerAwareBottomPadding
import com.sftwr.cleandevelopment.musicplayer.library.presentation.albums.ui.AlbumItemCard
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.AddToPlaylistDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.BatchDeleteConfirmationDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.ScrollToTopButton
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.dragToSelect
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.rememberDragSelectSession
import com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.viewmodel.ArtistDetailUiState
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.TrackItem
import com.sftwr.cleandevelopment.musicplayer.model.MultiSelectState
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun ArtistDetailScreen(
    modifier: Modifier = Modifier,
    artistName: String,
    albums: List<Album> = emptyList(),
    songs: List<SongUiModel> = emptyList(),
    playlists: List<Playlist> = emptyList(),
    targetSongForPlaylist: SongUiModel? = null,
    isLoading: Boolean = false,
    currentPlayingSongId: String? = null,
    isPlayingGlobal: Boolean = false,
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
    onDismissBatchDeleteDialog: () -> Unit = {},
    onPlayAllClick: () -> Unit,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onAlbumClick: (Long, String) -> Unit,
    onAddToPlaylistClick: (SongUiModel) -> Unit = {},
    onFavoriteClick: (SongUiModel) -> Unit = {},
    onSelectPlaylistForAdd: (songId: Long, Playlist) -> Unit = { _, _ -> },
    onToggleFavoriteForAdd: (songId: Long, isFavorite: Boolean) -> Unit = { _, _ -> },
    onDismissAddToPlaylistDialog: () -> Unit = {},
    onInfoClick: (Long) -> Unit,
    onTagEditClick: (Long) -> Unit,
    onShareClick: (SongUiModel) -> Unit,
    onDeleteSongClick: (Long) -> Unit,
    isFavorite: Boolean = false,
    onToggleArtistFavorite: (Boolean) -> Unit = {},
    onSelectClick: () -> Unit = {},
    onShuffleAllClick: () -> Unit = {}
) {
    val bottomPadding = rememberPlayerAwareBottomPadding()
    var expandedSongId by remember { mutableStateOf<String?>(null) }
    var showSortBottomSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var isFabExpanded by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val alphabet = remember { ('A'..'Z').map { it.toString() } }
    val accent = LocalColorPalette.current.accent
    val gradient = LocalColorPalette.current.gradientBrush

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
                visible = songs.isNotEmpty() && !multiSelectState.isSelectionMode,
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
                                    val songIndex = songs.indexOfFirst { it.id == playingId }
                                    if (songIndex != -1) {
                                        val headerOffset = if (albums.isNotEmpty()) 1 else 0
                                        coroutineScope.launch {
                                            listState.animateScrollToItem(songIndex + headerOffset)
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
                    canShuffle = songs.isNotEmpty(),
                    modifier = Modifier.padding(bottom = adjustedBottomPadding),
                    containerColor = accent
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(end = 130.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = artistName,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleArtistFavorite(!isFavorite) }) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favorite Artist",
                                    tint = if (isFavorite) accent else Color.White
                                )
                            }

                            IconButton(onClick = onSearchClick) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color.White
                                )
                            }

                            Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                                IconButton(onClick = { showOverflowMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = stringResource(com.sftwr.cleandevelopment.musicplayer.designsystem.R.string.more_options),
                                        tint = Color.White
                                    )
                                }

                                TrackListOverflowMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false },
                                    isTracksEmpty = songs.isEmpty(),
                                    onActionClick = { action ->
                                        when (action) {
                                            TrackListMenuAction.SORT_BY -> showSortBottomSheet = true
                                            TrackListMenuAction.SELECT -> onSelectClick()
                                            TrackListMenuAction.SHUFFLE_ALL -> onShuffleAllClick()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val ctx = LocalContext.current
                        val sampleUri = songs.firstOrNull()?.uri
                        val artistArtUri = albums.firstOrNull()?.albumArtUri ?: songs.firstOrNull()?.albumArtUri
                        val artistArtBitmap by produceState<Bitmap?>(initialValue = null, key1 = sampleUri) {
                            value = withContext(Dispatchers.IO) {
                                sampleUri?.toUri()?.extractAlbumArt(ctx)
                            }
                        }

                        val isAlbumArtworkEnabled = LocalAlbumArtworkEnabled.current

                        if (isAlbumArtworkEnabled && (artistArtUri != null || artistArtBitmap != null)) {
                            AsyncImage(
                                model = artistArtUri ?: artistArtBitmap,
                                contentDescription = artistName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LocalColorPalette.current.surfaceCard)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LocalColorPalette.current.surfaceCard),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_default_album_art),
                                    contentDescription = artistName,
                                    modifier = Modifier.matchParentSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = artistName,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${albums.size} albums • ${songs.size} tracks",
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = onPlayAllClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = LocalColorPalette.current.primaryBackground
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = stringResource(R.string.play),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.play),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(modifier = Modifier.fillMaxSize()) {
                    val dragSelectSession = rememberDragSelectSession(listState)
                    val isUserScrollEnabled =
                        !(multiSelectState.isSelectionMode && dragSelectSession.isDragActive)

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
                                    val songIndex = if (albums.isNotEmpty()) index - 1 else index
                                    if (songIndex in songs.indices) songs[songIndex].id else null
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
                        if (albums.isNotEmpty()) {
                            item(key = "artist_albums_section") {
                                Column {
                                    Text(
                                        text = "Albums (${albums.size})",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(bottom = 8.dp)
                                    ) {
                                        items(albums, key = { it.albumId }) { album ->
                                            Box(modifier = Modifier.width(140.dp)) {
                                                AlbumItemCard(
                                                    album = album,
                                                    onClick = {
                                                        onAlbumClick(
                                                            album.albumId,
                                                            album.title
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Tracks (${songs.size})",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                            }
                        }

                        items(songs, key = { it.id }) { song ->
                            val isMenuExpanded = expandedSongId == song.id
                            val isThisSongPlaying =
                                (currentPlayingSongId == song.id) && isPlayingGlobal
                            val songIdLong = song.id.toLongOrNull() ?: -1L
                            val isItemSelected = multiSelectState.isSelected(song.id)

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
                                onRemoveFromPlaylist = null,
                                isPlaying = isThisSongPlaying,
                                isSelectionMode = multiSelectState.isSelectionMode,
                                isSelected = isItemSelected,
                                onLongClick = { onSongLongClick(song.id) }
                            )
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
                            var scrollJob by remember { mutableStateOf<Job?>(null) }

                            AlphabetIndexerBar(
                                letters = alphabet,
                                onLetterSelected = { targetLetter ->
                                    scrollJob?.cancel()
                                    scrollJob = coroutineScope.launch {
                                        val songIndex = AlphabetIndexMapper.findSongIndexForLetter(
                                            currentSongs,
                                            targetLetter
                                        ) { it.title }
                                        val leadingHeaderCount = if (albums.isNotEmpty()) 1 else 0
                                        val listIndex = AlphabetIndexMapper.mapSongIndexToListIndex(
                                            songIndex = songIndex,
                                            leadingHeaderCount = leadingHeaderCount,
                                            totalListItems = currentSongs.size + leadingHeaderCount,
                                            adOffsets = emptyList()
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

            if (targetSongForPlaylist != null) {
                val songIdLong = targetSongForPlaylist.id.toLongOrNull() ?: -1L
                AddToPlaylistDialog(
                    songTitle = targetSongForPlaylist.title,
                    playlists = playlists,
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
                    onDismiss = onDismissBatchDeleteDialog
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
