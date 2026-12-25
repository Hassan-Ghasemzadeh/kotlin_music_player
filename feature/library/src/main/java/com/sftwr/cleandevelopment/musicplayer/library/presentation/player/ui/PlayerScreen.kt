package com.sftwr.cleandevelopment.musicplayer.library.presentation.player.ui

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.gradientBrush
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.visualizer.AudioVisualizerManager
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.AddToPlaylistDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui.PlayingQueueBottomSheet
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.EqualizerBottomSheet
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lyrics.ui.LyricSourceDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lyrics.ui.ManualLyricEditDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lyrics.ui.OnlineLyricSearchDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lyrics.viewmodel.LyricViewModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.player.ui.components.PlayerActionButtonsRow
import com.sftwr.cleandevelopment.musicplayer.library.presentation.player.ui.components.PlayerArtworkView
import com.sftwr.cleandevelopment.musicplayer.library.presentation.player.ui.components.PlayerProgressSection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.player.ui.components.PlayerTopBar
import com.sftwr.cleandevelopment.musicplayer.library.presentation.player.ui.components.PlayerTrackInfo
import com.sftwr.cleandevelopment.musicplayer.library.presentation.player.ui.components.PlayerTransportControls
import com.sftwr.cleandevelopment.musicplayer.library.presentation.player.viewmodel.PlayerViewModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.sleeptimer.ui.SleepTimerDialog
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel = hiltViewModel(),
    lyricViewModel: LyricViewModel = hiltViewModel(),
    sheetProgress: Float = 1f,
    onBackClick: () -> Unit,
    onNavigateToVisualizerSelection: () -> Unit = {},
    onNavigateToSoundEffect: () -> Unit = {},
    onNavigateToLyricManagement: () -> Unit = {}
) {
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val currentPosition by viewModel.currentPosition.collectAsStateWithLifecycle()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val songState by viewModel.currentSong.collectAsStateWithLifecycle()
    val currentLyric by viewModel.currentLyric.collectAsStateWithLifecycle()
    val onlineSearchState by lyricViewModel.onlineSearchState.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val isAddToPlaylistDialogVisible by viewModel.isAddToPlaylistDialogVisible.collectAsStateWithLifecycle()
    val visualizerStyle by viewModel.visualizerStyle.collectAsStateWithLifecycle()
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val canSkipPrevious by viewModel.canSkipPrevious.collectAsStateWithLifecycle()
    val canSkipNext by viewModel.canSkipNext.collectAsStateWithLifecycle()

    val accent = LocalColorPalette.current.accent
    val gradientBrush = LocalColorPalette.current.gradientBrush

    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    var isLyricOverlayActive by remember { mutableStateOf(false) }
    var showLyricSourceDialog by remember { mutableStateOf(false) }
    var showOnlineSearchDialog by remember { mutableStateOf(false) }
    var showManualEditDialog by remember { mutableStateOf(false) }

    val totalDuration = songState?.duration ?: ""
    val songTitle = songState?.title ?: stringResource(R.string.unknown_title)
    val artistName = songState?.artist ?: stringResource(R.string.unknown_artist)

    val context = LocalContext.current

    val lrcFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val songId = songState?.id?.toLongOrNull() ?: -1L
            if (songId > 0) {
                lyricViewModel.loadAndSaveLrcFromUri(context, songId, songTitle, artistName, uri)
                isLyricOverlayActive = true
            }
        }
    }

    val visualizerManager = remember { AudioVisualizerManager() }

    LaunchedEffect(key1 = true) {
        viewModel.toastEvent.collectLatest { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isResumed = true
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> {
                    isResumed = false
                    visualizerManager.stopListening()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            visualizerManager.stopListening()
        }
    }

    var isExiting by remember { mutableStateOf(false) }

    val performExitNavigation: (() -> Unit) -> Unit = remember(visualizerManager) {
        { action ->
            if (!isExiting) {
                isExiting = true
                visualizerManager.stopListening()
                action()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasAudioPermission = isGranted
        if (isGranted && isPlaying && !isExiting && isResumed) {
            val currentSessionId = viewModel.audioSessionId.value
            if (currentSessionId > 0) {
                visualizerManager.startListening(currentSessionId)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasAudioPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val sessionId by viewModel.audioSessionId.collectAsStateWithLifecycle()

    val handleBack: () -> Unit = remember(onBackClick) {
        {
            performExitNavigation(onBackClick)
        }
    }

    BackHandler(enabled = !isExiting) {
        handleBack()
    }

    DisposableEffect(isPlaying, hasAudioPermission, songState?.id, sessionId, isExiting, isResumed) {
        if (isPlaying && hasAudioPermission && sessionId > 0 && !isExiting && isResumed) {
            Log.d("VisualizerDebug", "Active Session ID: $sessionId")
            visualizerManager.startListening(sessionId)
        } else {
            visualizerManager.stopListening()
        }
        onDispose {
            visualizerManager.stopListening()
        }
    }

    val fftData by visualizerManager.fftData.collectAsStateWithLifecycle()
    val swipeArtworkToSkip by viewModel.swipeArtworkToSkip.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayerTopBar(
                sheetProgress = sheetProgress,
                currentLyric = currentLyric,
                accentColor = accent,
                onBackClick = handleBack,
                onLyricClick = { showLyricSourceDialog = true },
                onQueueClick = { showQueueSheet = true },
                onEqualizerClick = { showEqualizerSheet = true }
            )

            Spacer(modifier = Modifier.height(16.dp))

            PlayerArtworkView(
                sheetProgress = sheetProgress,
                swipeArtworkToSkip = swipeArtworkToSkip,
                isLyricOverlayActive = isLyricOverlayActive,
                currentLyric = currentLyric,
                currentPositionMs = currentPosition,
                visualizerStyle = visualizerStyle,
                fftData = fftData,
                songUri = songState?.uri,
                isPlaying = isPlaying,
                isExiting = isExiting,
                isResumed = isResumed,
                onToggleLyricOverlay = { isLyricOverlayActive = !isLyricOverlayActive },
                onSeekTo = { seekMs -> viewModel.seekTo(seekMs) },
                onEditLyricClick = { showManualEditDialog = true },
                onCloseLyricOverlay = { isLyricOverlayActive = false },
                onOpenLyricSourceDialog = { showLyricSourceDialog = true },
                onSkipNext = { viewModel.skipNext() },
                onSkipPrevious = { viewModel.skipPrevious(forceToPreviousTrack = true) },
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            PlayerActionButtonsRow(
                isFavorite = songState?.isFavorite == true,
                sheetProgress = sheetProgress,
                accentColor = accent,
                onToggleFavorite = { viewModel.toggleFavorite() },
                onOpenAddToPlaylistDialog = { viewModel.openAddToPlaylistDialog() },
                onNavigateToSoundEffect = { performExitNavigation(onNavigateToSoundEffect) },
                onOpenSleepTimerDialog = { showSleepTimerDialog = true },
                onNavigateToVisualizerSelection = { performExitNavigation(onNavigateToVisualizerSelection) },
                onOpenAudioControlsSheet = { showEqualizerSheet = true },
                onShareSong = { viewModel.shareSong(context) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            PlayerTrackInfo(
                songTitle = songTitle,
                artistName = artistName,
                sheetProgress = sheetProgress
            )

            Spacer(modifier = Modifier.height(24.dp))

            PlayerProgressSection(
                currentPositionMs = currentPosition,
                durationMs = songState?.durationInMs?.toFloat() ?: 0f,
                totalDurationText = totalDuration,
                accentColor = accent,
                sheetProgress = sheetProgress,
                onSeekTo = { targetMs -> viewModel.seekTo(targetMs) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            PlayerTransportControls(
                isPlaying = isPlaying,
                isShuffleEnabled = isShuffleEnabled,
                repeatMode = repeatMode,
                accentColor = accent,
                canSkipPrevious = canSkipPrevious,
                canSkipNext = canSkipNext,
                onToggleShuffle = { viewModel.toggleShuffle() },
                onSkipPrevious = { viewModel.skipPrevious() },
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onSkipNext = { viewModel.skipNext() },
                onToggleRepeat = { viewModel.toggleRepeat() }
            )

            Spacer(modifier = Modifier.height(8.dp))
        }

        if (isAddToPlaylistDialogVisible && songState != null) {
            AddToPlaylistDialog(
                songTitle = songState!!.title,
                playlists = playlists,
                isFavorite = songState!!.isFavorite,
                onSelectPlaylist = { playlist -> viewModel.addSongToPlaylist(playlist) },
                onToggleFavorite = { viewModel.toggleFavorite() },
                onDismissRequest = { viewModel.closeAddToPlaylistDialog() }
            )
        }

        if (showEqualizerSheet) {
            EqualizerBottomSheet(onDismissRequest = { showEqualizerSheet = false })
        }

        if (showSleepTimerDialog) {
            SleepTimerDialog(onDismiss = { showSleepTimerDialog = false })
        }

        if (showQueueSheet) {
            PlayingQueueBottomSheet(
                queue = queue,
                currentSongId = songState?.id,
                isPlaying = isPlaying,
                onDismissRequest = { showQueueSheet = false },
                onPlayQueueItem = { index -> viewModel.playQueueItem(index) },
                onRemoveFromQueue = { index -> viewModel.removeFromQueue(index) }
            )
        }

        if (showLyricSourceDialog) {
            LyricSourceDialog(
                onDismissRequest = { showLyricSourceDialog = false },
                onSelectOnlineSearch = {
                    showLyricSourceDialog = false
                    val songId = songState?.id?.toLongOrNull() ?: -1L
                    if (songId > 0) {
                        lyricViewModel.searchOnline(songTitle, artistName)
                        showOnlineSearchDialog = true
                    }
                },
                onSelectLocalFile = {
                    showLyricSourceDialog = false
                    val songId = songState?.id?.toLongOrNull() ?: -1L
                    if (songId > 0) {
                        lrcFilePickerLauncher.launch("*/*")
                    }
                },
                onSelectManualEdit = {
                    showLyricSourceDialog = false
                    val songId = songState?.id?.toLongOrNull() ?: -1L
                    if (songId > 0) {
                        showManualEditDialog = true
                    }
                },
                onSelectManageSaved = {
                    showLyricSourceDialog = false
                    performExitNavigation(onNavigateToLyricManagement)
                }
            )
        }

        if (showOnlineSearchDialog) {
            OnlineLyricSearchDialog(
                initialTitle = songTitle,
                initialArtist = artistName,
                searchState = onlineSearchState,
                onSearch = { title, artist -> lyricViewModel.searchOnline(title, artist) },
                onSave = { rawContent ->
                    val songId = songState?.id?.toLongOrNull() ?: -1L
                    if (songId > 0) {
                        lyricViewModel.saveLyric(songId, songTitle, artistName, rawContent)
                        showOnlineSearchDialog = false
                        isLyricOverlayActive = true
                    }
                },
                onDismissRequest = { showOnlineSearchDialog = false }
            )
        }

        if (showManualEditDialog) {
            val initialContent = currentLyric?.content.orEmpty()
            ManualLyricEditDialog(
                initialContent = initialContent,
                onSave = { updatedContent ->
                    val songId = songState?.id?.toLongOrNull() ?: -1L
                    if (songId > 0) {
                        lyricViewModel.saveLyric(songId, songTitle, artistName, updatedContent)
                        showManualEditDialog = false
                        isLyricOverlayActive = true
                    }
                },
                onDismissRequest = { showManualEditDialog = false }
            )
        }
    }
}
