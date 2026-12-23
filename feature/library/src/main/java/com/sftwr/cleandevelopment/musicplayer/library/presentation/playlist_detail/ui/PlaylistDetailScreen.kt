package com.sftwr.cleandevelopment.musicplayer.library.presentation.playlist_detail.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.Job
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.AlphabetIndexMapper
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.AlphabetIndexerBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.GlassCard
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SongListTopBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SortByBottomSheet
import com.sftwr.cleandevelopment.musicplayer.domain.model.*
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.library.core.util.rememberPlayerAwareBottomPadding
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.ScrollToTopButton
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.ListItemWithAd
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.NativeAdCard
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.insertAdsEvery
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.TrackItem
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import kotlinx.coroutines.launch

@Composable
fun PlaylistDetailScreen(
    modifier: Modifier = Modifier,
    adManager: AdManager? = null,
    playlistTitle: String,
    playlistType: PlaylistType,
    songs: List<SongUiModel>,
    playlists: List<Playlist> = emptyList(),
    customPlaylists: List<Playlist> = emptyList(),
    targetSongForPlaylist: SongUiModel? = null,
    isLoading: Boolean = false,
    currentPlayingSongId: String? = null,
    isPlayingGlobal: Boolean = false,
    isCustomPlaylist: Boolean = false,
    sortOption: SongSortOption = SongSortOption(),
    showAlphabetIndex: Boolean = true,
    onSortFieldSelected: (SongSortField) -> Unit = {},
    onToggleSortDirection: () -> Unit = {},
    onSongClick: (String) -> Unit,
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
    onDeleteSongClick: (Long) -> Unit
) {
    val bottomPadding = rememberPlayerAwareBottomPadding()
    var expandedSongId by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showSortBottomSheet by remember { mutableStateOf(false) }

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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            val adjustedBottomPadding = (bottomPadding - 50.dp).coerceAtLeast(8.dp)

            AnimatedVisibility(
                visible = currentPlayingSongId != null,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                currentPlayingSongId?.let { playingSongId ->
                    FloatingActionButton(
                        onClick = {
                            val targetIndex = songsWithAds.indexOfFirst {
                                it is ListItemWithAd.Item && it.data.id == playingSongId
                            }
                            if (targetIndex != -1) {
                                coroutineScope.launch {
                                    listState.animateScrollToItem(targetIndex)
                                }
                            }
                        },
                        containerColor = accent,
                        contentColor = Color.Black,
                        shape = CircleShape,
                        modifier = Modifier
                            .padding(bottom = adjustedBottomPadding)
                            .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = "Go to Playing Song"
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradientBrush)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                // Top App Bar using SongListTopBar (centered title invariant + search + sort overflow)
                SongListTopBar(
                    title = playlistTitle,
                    onBackClick = onBackClick,
                    onSearchClick = onSearchClick,
                    onSortByClick = { showSortBottomSheet = true },
                    isCentered = false
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Playlist Header Card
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
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = playlistIcon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = playlistTitle,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${songs.size} songs",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (songs.isNotEmpty()) {
                                Button(
                                    onClick = onPlayAllClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Play", fontWeight = FontWeight.Bold)
                                }
                            }

                            if (isCustomPlaylist && onDeletePlaylistClick != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(onClick = { showDeleteConfirmDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Playlist",
                                        tint = Color(0xFFFF5252)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = if (showAlphabetIndex) 28.dp else 0.dp),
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
                                        isPlaying = isThisSongPlaying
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

                    // Alphabet Fast Scroller Bar (shown ONLY when sorted by A-Z)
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

                    // Scroll-to-Top button positioned above the mini player and centered horizontally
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

    if (showSortBottomSheet) {
        SortByBottomSheet(
            currentOption = sortOption,
            onSortFieldSelected = { field ->
                onSortFieldSelected(field)
            },
            onToggleSortDirection = {
                onToggleSortDirection()
            },
            onDismissRequest = { showSortBottomSheet = false }
        )
    }
}
