package com.sftwr.cleandevelopment.musicplayer.music_player.navigation

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.sftwr.cleandevelopment.musicplayer.domain.model.*
import com.sftwr.cleandevelopment.musicplayer.data.util.LocaleHelper
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.BottomPlayerBar
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalAlbumArtworkEnabled
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalGlassmorphicEnabled
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SettingsDialog
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.SlantedNavigationDrawerContent
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.library.core.util.extractAlbumArt
import com.sftwr.cleandevelopment.musicplayer.library.presentation.about.ui.AboutDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.EqualizerBottomSheet
import com.sftwr.cleandevelopment.musicplayer.library.presentation.rate.ui.RateUsBottomSheet
import com.sftwr.cleandevelopment.musicplayer.library.presentation.sleeptimer.ui.SleepTimerDialog
import com.sftwr.cleandevelopment.musicplayer.model.Screen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Root application content composable hosting the navigation graph,
 * bidirectional layout direction (RTL/LTR), locale reconfiguration,
 * and standard persistent bottom mini-player bar and slanted drawer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRootContent(
    navController: NavHostController,
    mainViewModel: MainViewModel = hiltViewModel(),
) {
    val playerController = mainViewModel.playerController
    val settings by mainViewModel.settingsState.collectAsStateWithLifecycle()

    val currentLanguage = settings.language
    val layoutDirection = when (currentLanguage) {
        AppLanguage.PERSIAN -> LayoutDirection.Rtl
        else -> LayoutDirection.Ltr
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mainViewModel.syncDeviceSongs()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(currentLanguage) {
        LocaleHelper.applyLanguage(context, currentLanguage)
    }

    val shortcutCommand by mainViewModel.shortcutCommand.collectAsStateWithLifecycle()
    LaunchedEffect(shortcutCommand) {
        shortcutCommand?.let { command ->
            when (command) {
                ShortcutCommand.OpenFavorites -> {
                    navController.navigate(Screen.Favorites) {
                        launchSingleTop = true
                    }
                    mainViewModel.clearShortcutCommand()
                }
                ShortcutCommand.OpenSearch -> {
                    navController.navigate(Screen.Search) {
                        launchSingleTop = true
                    }
                    mainViewModel.clearShortcutCommand()
                }
                ShortcutCommand.ResumePlayback, ShortcutCommand.ShuffleAll -> {
                    mainViewModel.clearShortcutCommand()
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalGlassmorphicEnabled provides settings.glassmorphicStyleEnabled,
        LocalAlbumArtworkEnabled provides settings.isAlbumArtworkEnabled,
        LocalColorPalette provides settings.colorPalette
    ) {
        val currentSong by playerController.currentSong.collectAsStateWithLifecycle()
        val isPlaying by playerController.isPlaying.collectAsStateWithLifecycle()
        val isSelectionModeActive by playerController.isSelectionModeActive.collectAsStateWithLifecycle()
        val canSkipPrevious by playerController.canSkipPrevious.collectAsStateWithLifecycle()
        val canSkipNext by playerController.canSkipNext.collectAsStateWithLifecycle()

        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        val showBottomBar = currentRoute != null &&
                !currentRoute.contains("Player") &&
                !currentRoute.contains("DriveMode") &&
                !currentRoute.contains("Settings") &&
                !currentRoute.contains("ThemePicker") &&
                !currentRoute.contains("Visualizer") &&
                !currentRoute.contains("Permissions") &&
                !currentRoute.contains("SoundEffect") &&
                !currentRoute.contains("LyricManagement") &&
                !currentRoute.contains("ScanLibrary") &&
                !currentRoute.contains("Trim")

        val artUri by produceState<Bitmap?>(initialValue = null, key1 = currentSong?.uri) {
            val songUri = currentSong?.uri
            value = if (songUri != null) {
                withContext(Dispatchers.IO) {
                    songUri.toUri().extractAlbumArt(context)
                }
            } else null
        }

        val currentPosition by produceState(initialValue = 0L, isPlaying, currentSong?.id) {
            while (isPlaying) {
                value = runCatching { playerController.getCurrentPosition() }.getOrDefault(0L)
                kotlinx.coroutines.delay(250L)
            }
        }
        val duration = currentSong?.durationInMs?.coerceAtLeast(1L) ?: 1L
        val progress = (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

        var isDrawerOpen by remember { mutableStateOf(false) }
        var selectedDrawerItem by remember { mutableStateOf("Equalizer") }

        BackHandler(enabled = isDrawerOpen) {
            isDrawerOpen = false
        }

        val drawerProgress by animateFloatAsState(
            targetValue = if (isDrawerOpen) 1f else 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            ),
            label = "drawerProgress"
        )

        var showEqualizerDialog by remember { mutableStateOf(false) }
        var showSleepTimerDialog by remember { mutableStateOf(false) }
        var showSettingsDialog by remember { mutableStateOf(false) }
        var showAboutDialog by remember { mutableStateOf(false) }
        var showRateUsBottomSheet by remember { mutableStateOf(false) }

        val density = LocalDensity.current
        val maxTranslationX = with(density) { 240.dp.toPx() }
        val maxTranslationY = with(density) { 24.dp.toPx() }
        val isRtl = layoutDirection == LayoutDirection.Rtl

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(settings.colorPalette.gradientBrush)
        ) {
            // 1. Drawer Content rendered underneath
            SlantedNavigationDrawerContent(
                selectedItem = selectedDrawerItem,
                onItemSelected = { selectedDrawerItem = it },
                onEqualizerClick = {
                    isDrawerOpen = false
                    showEqualizerDialog = true
                },
                onDriveModeClick = {
                    isDrawerOpen = false
                    navController.navigate(Screen.DriveMode)
                },
                onSleepTimerClick = {
                    isDrawerOpen = false
                    showSleepTimerDialog = true
                },
                onScanMediaClick = {
                    isDrawerOpen = false
                    navController.navigate(Screen.ScanLibrary)
                },
                onPermissionsClick = {
                    isDrawerOpen = false
                    navController.navigate(Screen.Permissions)
                },
                onSettingsClick = {
                    isDrawerOpen = false
                    showSettingsDialog = true
                },
                onAboutClick = {
                    isDrawerOpen = false
                    showAboutDialog = true
                },
                onRateUsClick = {
                    isDrawerOpen = false
                    showRateUsBottomSheet = true
                },
                onCloseDrawer = { isDrawerOpen = false }
            )

            // 2. Main Content Card on top
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX =
                            if (isRtl) -drawerProgress * maxTranslationX else drawerProgress * maxTranslationX
                        translationY = drawerProgress * maxTranslationY
                        scaleX = 1f - (drawerProgress * 0.12f)
                        scaleY = 1f - (drawerProgress * 0.20f)
                        rotationZ = if (isRtl) drawerProgress * 5f else drawerProgress * -5f
                        transformOrigin =
                            if (isRtl) TransformOrigin(1f, 0.15f) else TransformOrigin(0f, 0.15f)
                        cameraDistance = 8f * density.density
                        shape = RoundedCornerShape(
                            topStart = 24.dp * drawerProgress.coerceAtLeast(0f),
                            topEnd = 24.dp * drawerProgress.coerceAtLeast(0f)
                        )
                        clip = drawerProgress > 0.001f
                    }
                    .background(settings.colorPalette.primaryBackground),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AppNavGraph(
                        modifier = Modifier.fillMaxSize(),
                        navController = navController,
                        onOpenDrawer = {
                            isDrawerOpen = !isDrawerOpen
                        }
                    )

                    // Standard persistent mini-player bar
                    if (currentSong != null && showBottomBar && !isSelectionModeActive) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 8.dp)
                        ) {
                            BottomPlayerBar(
                                hasNext = playerController.hasNext,
                                hasPrevious = playerController.hasPrevious,
                                canSkipNext = canSkipNext,
                                canSkipPrevious = canSkipPrevious,
                                artUri = artUri,
                                songTitle = currentSong?.title.orEmpty(),
                                artistName = currentSong?.artist.orEmpty(),
                                isPlaying = isPlaying,
                                progress = progress,
                                currentPositionMs = currentPosition,
                                durationMs = duration,
                                accentColor = settings.colorPalette.accent,
                                onPlayPauseClick = { playerController.togglePlayPause() },
                                onNextClick = { playerController.playNext() },
                                onPreviousClick = { playerController.playPrevious() },
                                onPlayerClick = {
                                    navController.navigate(Screen.Player)
                                },
                                onSeekTo = { targetMs ->
                                    playerController.seekTo(targetMs)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = settings.colorPalette.surfaceCard,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                    }

                    // Scrim overlay on top of main content card when drawer is open
                    if (drawerProgress > 0f) {
                        val interactionSource = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = drawerProgress * 0.35f))
                                .clickable(
                                    enabled = isDrawerOpen,
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { isDrawerOpen = false }
                                )
                        )
                    }
                }
            }
        }

        if (showEqualizerDialog) {
            EqualizerBottomSheet(onDismissRequest = { showEqualizerDialog = false })
        }
        if (showSleepTimerDialog) {
            SleepTimerDialog(onDismiss = { showSleepTimerDialog = false })
        }
        if (showSettingsDialog) {
            SettingsDialog(onDismiss = { showSettingsDialog = false })
        }
        if (showAboutDialog) {
            AboutDialog(onDismiss = { showAboutDialog = false })
        }
        if (showRateUsBottomSheet) {
            RateUsBottomSheet(onDismiss = { showRateUsBottomSheet = false })
        }
    }
}