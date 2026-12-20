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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.AlphabetIndexerBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.GlassCard
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.*
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.library.core.util.rememberPlayerAwareBottomPadding
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.AddToPlaylistDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.ScrollToTopButton
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.ListItemWithAd
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.NativeAdCard
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.insertAdsEvery
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.TrackItem
import kotlinx.coroutines.launch

/**
 * Detailed Playlist view displaying playlist info header and song list using optimized LazyColumn, TrackItem, FAB and AlphabetIndexerBar.
 */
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
                    .padding(16.dp)
            ) {
                // Top App Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    Text(
                        text = playlistTitle,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onSearchClick) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = Color.White
                            )
                        }

                        if (isCustomPlaylist && onDeletePlaylistClick != null) {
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
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(accent.copy(alpha = 0.2f))
                                    .border(
                                        1.dp,
                                        accent.copy(alpha = 0.4f),
                                        RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = playlistIcon,
                                    contentDescription = playlistTitle,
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
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${songs.size} Tracks",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 13.sp
                                )
                            }
                        }

                        if (songs.isNotEmpty()) {
                            Button(
                                onClick = onPlayAllClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = Color(0xFF0F0B21)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play All",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Play All",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Songs List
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
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = Color.White.copy(alpha = 0.3f)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "No songs in this playlist",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Add tracks to fill up this playlist.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.5f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        else -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(end = 32.dp),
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
                                                    (currentPlayingSongId == song.id) && isPlayingGlobal
                                                val songIdLong = song.id.toLongOrNull() ?: -1L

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
                                                    onRemoveFromPlaylist = if (isCustomPlaylist && onRemoveFromPlaylistClick != null) {
                                                        { onRemoveFromPlaylistClick(songIdLong) }
                                                    } else null,
                                                    isPlaying = isThisSongPlaying
                                                )
                                            }
                                        }
                                    }
                                }

                                // Alphabet Fast Scroller Bar positioned on the right edge
                                AlphabetIndexerBar(
                                    letters = alphabet,
                                    onLetterSelected = { targetLetter ->
                                        val targetChar = targetLetter.uppercase().firstOrNull()
                                        if (targetChar != null && songsWithAds.isNotEmpty()) {
                                            var targetIndex = songsWithAds.indexOfFirst { item ->
                                                if (item is ListItemWithAd.Item) {
                                                    val firstChar = item.data.title.trimStart().firstOrNull()?.uppercaseChar()
                                                    firstChar != null && firstChar >= targetChar
                                                } else false
                                            }
                                            if (targetIndex == -1) {
                                                targetIndex = songsWithAds.indexOfLast { it is ListItemWithAd.Item }
                                            }
                                            if (targetIndex != -1) {
                                                coroutineScope.launch {
                                                    listState.scrollToItem(targetIndex)
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(bottom = bottomPadding)
                                        .padding(end = 2.dp)
                                )

                                // Scroll-to-Top button positioned above the mini player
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

            // Add to Playlist Dialog prompt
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

            // Delete Playlist Confirmation Dialog
            if (showDeleteConfirmDialog && onDeletePlaylistClick != null) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirmDialog = false },
                    title = { Text("Delete Playlist", color = Color.White) },
                    text = {
                        Text(
                            "Are you sure you want to delete '$playlistTitle'?",
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    },
                    containerColor = LocalColorPalette.current.surfaceCard,
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDeleteConfirmDialog = false
                                onDeletePlaylistClick()
                            }
                        ) {
                            Text("Delete", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirmDialog = false }) {
                            Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                        }
                    }
                )
            }
        }
    }
}
