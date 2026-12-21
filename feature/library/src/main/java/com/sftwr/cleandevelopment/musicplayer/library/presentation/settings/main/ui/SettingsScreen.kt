package com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.gradientBrush
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.visualizer.CircularVisualizerType
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.ui.LockScreenSetupDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.backup.ui.PlaylistBackupRestoreDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.ExcludedFoldersDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.LanguageSelectionDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsCategorySection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsRowItem
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.VisualizerSelectorDialog
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.sections.SettingsAppearanceSection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.sections.SettingsAudioSection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.sections.SettingsControlsSection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.sections.SettingsLibrarySection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.viewmodel.SettingsUiState
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.theme.ui.ColorPaletteDialog

/**
 * Modern glassmorphic Settings Screen providing categorization across Appearance,
 * Audio Effects, Library Management, Playback Controls, and System Permissions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    defaultEqualizerPreset: EqualizerPreset = uiState.settings.defaultEqualizerPreset,
    isGlassmorphicEnabled: Boolean,
    isAlbumArtworkEnabled: Boolean,
    crossfadeDuration: Int,
    replayGainMode: ReplayGainMode = uiState.settings.replayGainMode,
    isLockscreenControlsEnabled: Boolean = uiState.settings.lockscreenControlsEnabled,
    isLockScreenPlayerEnabled: Boolean = uiState.settings.lockScreenPlayerEnabled,
    isLockScreenTurnScreenOnEnabled: Boolean = uiState.settings.lockScreenTurnScreenOnEnabled,
    isScreenOffPlaybackEnabled: Boolean = uiState.settings.screenOffPlaybackEnabled,
    isHeadsetControlsEnabled: Boolean = uiState.settings.headsetControlsEnabled,
    isAllowExternalDevicePlaybackEnabled: Boolean = uiState.settings.allowExternalDevicePlayback,
    isSwipeArtworkToSkipEnabled: Boolean = uiState.settings.swipeArtworkToSkipEnabled,
    isAdFree: Boolean = false,
    equalizerState: EqualizerState = EqualizerState(),
    adManager: AdManager? = null,
    onAdFreeToggle: (Boolean) -> Unit = {},
    onBackClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onLanguageDialogDismiss: () -> Unit,
    onColorPaletteClick: () -> Unit,
    onColorPaletteSelected: (ColorPalette) -> Unit,
    onColorPaletteDialogDismiss: () -> Unit,
    onGlassmorphicToggle: (Boolean) -> Unit,
    onAlbumArtToggle: (Boolean) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onPlaybackPitchChange: (Float) -> Unit,
    onCrossfadeDurationChange: (Int) -> Unit,
    onSkipSilenceToggle: (Boolean) -> Unit,
    onEqualizerPresetSelected: (EqualizerPreset) -> Unit,
    onEqualizerBandCountSelected: (Int) -> Unit = {},
    onUnlockAndSetEqualizerPreset: (EqualizerPreset) -> Unit = {},
    onUnlockAndSetEqualizerBandCount: (Int) -> Unit = {},
    onPausePlaybackIfPlaying: () -> Boolean = { false },
    onResumePlaybackIfWasPlaying: (Boolean) -> Unit = {},
    onReplayGainModeSelected: (ReplayGainMode) -> Unit,
    onVisualizerClick: () -> Unit,
    onVisualizerDialogDismiss: () -> Unit,
    onCircularVisualizerSelected: (CircularVisualizerType) -> Unit,
    onExcludedFoldersClick: () -> Unit,
    onExcludedFoldersDialogDismiss: () -> Unit,
    onBrowseFolderClick: () -> Unit,
    onRemoveExcludedFolder: (String) -> Unit,
    onMinTrackDurationChange: (Int) -> Unit,
    onRescanMediaClick: () -> Unit,
    onLockscreenControlsToggle: (Boolean) -> Unit,
    onLockScreenPlayerToggle: (Boolean, android.content.Context) -> Unit = { _, _ -> },
    onLockScreenTurnScreenOnToggle: (Boolean) -> Unit = {},
    onScreenOffPlaybackToggle: (Boolean) -> Unit,
    onHeadsetControlsToggle: (Boolean) -> Unit,
    onAllowExternalDeviceToggle: (Boolean) -> Unit,
    onShakeToSkipToggle: (Boolean) -> Unit,
    onSwipeArtworkToSkipToggle: (Boolean) -> Unit,
    onPlaylistBackupClick: () -> Unit,
    onPlaylistBackupDialogDismiss: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onSoundEffectClick: () -> Unit,
    onConfirmEnableLockScreenPlayer: (android.content.Context) -> Unit = {},
    onDismissLockScreenSetupDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val gradientBrush = LocalColorPalette.current.gradientBrush

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradientBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                SettingsAppearanceSection(
                    settings = settings,
                    isGlassmorphicEnabled = isGlassmorphicEnabled,
                    isAlbumArtworkEnabled = isAlbumArtworkEnabled,
                    onLanguageClick = onLanguageClick,
                    onColorPaletteClick = onColorPaletteClick,
                    onGlassmorphicToggle = onGlassmorphicToggle,
                    onAlbumArtToggle = onAlbumArtToggle
                )

                SettingsAudioSection(
                    settings = settings,
                    defaultEqualizerPreset = defaultEqualizerPreset,
                    crossfadeDuration = crossfadeDuration,
                    equalizerState = equalizerState,
                    replayGainMode = replayGainMode,
                    isAdFree = isAdFree,
                    adManager = adManager,
                    onPlaybackSpeedChange = onPlaybackSpeedChange,
                    onPlaybackPitchChange = onPlaybackPitchChange,
                    onCrossfadeDurationChange = onCrossfadeDurationChange,
                    onSkipSilenceToggle = onSkipSilenceToggle,
                    onEqualizerPresetSelected = onEqualizerPresetSelected,
                    onEqualizerBandCountSelected = onEqualizerBandCountSelected,
                    onUnlockAndSetEqualizerPreset = onUnlockAndSetEqualizerPreset,
                    onUnlockAndSetEqualizerBandCount = onUnlockAndSetEqualizerBandCount,
                    onPausePlaybackIfPlaying = onPausePlaybackIfPlaying,
                    onResumePlaybackIfWasPlaying = onResumePlaybackIfWasPlaying,
                    onReplayGainModeSelected = onReplayGainModeSelected,
                    onVisualizerClick = onVisualizerClick
                )

                SettingsLibrarySection(
                    settings = settings,
                    onExcludedFoldersClick = onExcludedFoldersClick,
                    onMinTrackDurationChange = onMinTrackDurationChange,
                    onRescanMediaClick = onRescanMediaClick,
                    onPlaylistBackupClick = onPlaylistBackupClick
                )

                SettingsControlsSection(
                    settings = settings,
                    isLockscreenControlsEnabled = isLockscreenControlsEnabled,
                    isLockScreenPlayerEnabled = isLockScreenPlayerEnabled,
                    isLockScreenTurnScreenOnEnabled = isLockScreenTurnScreenOnEnabled,
                    isScreenOffPlaybackEnabled = isScreenOffPlaybackEnabled,
                    isHeadsetControlsEnabled = isHeadsetControlsEnabled,
                    isAllowExternalDevicePlaybackEnabled = isAllowExternalDevicePlaybackEnabled,
                    isSwipeArtworkToSkipEnabled = isSwipeArtworkToSkipEnabled,
                    onLockscreenControlsToggle = onLockscreenControlsToggle,
                    onLockScreenPlayerToggle = onLockScreenPlayerToggle,
                    onLockScreenTurnScreenOnToggle = onLockScreenTurnScreenOnToggle,
                    onScreenOffPlaybackToggle = onScreenOffPlaybackToggle,
                    onHeadsetControlsToggle = onHeadsetControlsToggle,
                    onAllowExternalDeviceToggle = onAllowExternalDeviceToggle,
                    onShakeToSkipToggle = onShakeToSkipToggle,
                    onSwipeArtworkToSkipToggle = onSwipeArtworkToSkipToggle
                )

                SettingsCategorySection(
                    title = stringResource(R.string.system_and_permissions),
                    icon = Icons.Default.Security
                ) {
                    SettingsRowItem(
                        title = stringResource(R.string.notification_permissions_status),
                        subtitle = stringResource(R.string.notification_permissions_status_desc),
                        icon = Icons.Default.Security,
                        onClick = onNavigateToPermissions
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (uiState.showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = settings.language,
            onLanguageSelected = onLanguageSelected,
            onDismissRequest = onLanguageDialogDismiss
        )
    }

    if (uiState.showColorPaletteDialog) {
        ColorPaletteDialog(
            currentPalette = settings.colorPalette,
            currentLanguage = settings.language,
            onPaletteSelected = onColorPaletteSelected,
            onDismissRequest = onColorPaletteDialogDismiss
        )
    }

    if (uiState.showExcludedFoldersDialog) {
        ExcludedFoldersDialog(
            excludedFolders = settings.excludedFolders,
            onBrowseFolderClick = onBrowseFolderClick,
            onRemoveFolder = onRemoveExcludedFolder,
            onDismiss = onExcludedFoldersDialogDismiss
        )
    }

    if (uiState.showLockScreenSetupDialog) {
        val context = LocalContext.current
        LockScreenSetupDialog(
            onConfirmEnable = {
                onConfirmEnableLockScreenPlayer(context)
            },
            onDismiss = onDismissLockScreenSetupDialog
        )
    }

    if (uiState.showVisualizerDialog) {
        VisualizerSelectorDialog(
            onDismiss = onVisualizerDialogDismiss,
            onSelectType = onCircularVisualizerSelected
        )
    }

    if (uiState.showPlaylistBackupDialog) {
        PlaylistBackupRestoreDialog(
            onDismiss = onPlaylistBackupDialogDismiss
        )
    }
}
