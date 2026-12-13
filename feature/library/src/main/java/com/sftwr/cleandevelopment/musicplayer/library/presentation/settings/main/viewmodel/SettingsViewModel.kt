package com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.viewmodel

import android.content.Context
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.sftwr.cleandevelopment.musicplayer.data.util.LocaleHelper
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import com.sftwr.cleandevelopment.musicplayer.library.core.visualizer.CircularVisualizerType
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ScanMediaUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.UpdateAppearanceSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.UpdateAudioSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.UpdateControlsSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.UpdateLanguageUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.UpdateLibrarySettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerManager
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.helper.LockScreenPermissionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PremiumRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetEqualizerSettingsUseCase

@OptIn(UnstableApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val getSettingsUseCase: GetSettingsUseCase,
    private val getEqualizerSettingsUseCase: GetEqualizerSettingsUseCase,
    private val updateLanguageUseCase: UpdateLanguageUseCase,
    private val updateAppearanceSettingsUseCase: UpdateAppearanceSettingsUseCase,
    private val updateAudioSettingsUseCase: UpdateAudioSettingsUseCase,
    private val updateLibrarySettingsUseCase: UpdateLibrarySettingsUseCase,
    private val updateControlsSettingsUseCase: UpdateControlsSettingsUseCase,
    private val scanMediaUseCase: ScanMediaUseCase,
    private val playerManager: PlayerManager,
    private val settingsRepository: SettingsRepository,
    private val premiumRepository: PremiumRepository,
    val adManager: AdManager,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    val isAdFree: StateFlow<Boolean> = premiumRepository.isAdFree
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    fun setAdFree(enabled: Boolean) {
        viewModelScope.launch {
            premiumRepository.setAdFree(enabled)
        }
    }

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val appSettingsFlow: StateFlow<com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings> = getSettingsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings()
        )

    val equalizerState: StateFlow<EqualizerState> = getEqualizerSettingsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = EqualizerState()
        )

    val defaultEqualizerPreset: StateFlow<EqualizerPreset> = appSettingsFlow
        .map { it.defaultEqualizerPreset }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = EqualizerPreset.FLAT
        )

    val equalizerBandCount: StateFlow<Int> = appSettingsFlow
        .map { it.equalizerBandCount }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 5
        )

    val isGlassmorphicEnabled: StateFlow<Boolean> = appSettingsFlow
        .map { it.glassmorphicStyleEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val isAlbumArtworkEnabled: StateFlow<Boolean> = appSettingsFlow
        .map { it.isAlbumArtworkEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val crossfadeDuration: StateFlow<Int> = appSettingsFlow
        .map { it.crossfadeDurationSeconds }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val replayGainMode: StateFlow<ReplayGainMode> = appSettingsFlow
        .map { it.replayGainMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ReplayGainMode.OFF
        )

    val isLockscreenControlsEnabled: StateFlow<Boolean> = appSettingsFlow
        .map { it.lockscreenControlsEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val isLockScreenPlayerEnabled: StateFlow<Boolean> = appSettingsFlow
        .map { it.lockScreenPlayerEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    val isLockScreenTurnScreenOnEnabled: StateFlow<Boolean> = appSettingsFlow
        .map { it.lockScreenTurnScreenOnEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    val isScreenOffPlaybackEnabled: StateFlow<Boolean> = appSettingsFlow
        .map { it.screenOffPlaybackEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val isHeadsetControlsEnabled: StateFlow<Boolean> = appSettingsFlow
        .map { it.headsetControlsEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val isAllowExternalDevicePlaybackEnabled: StateFlow<Boolean> = appSettingsFlow
        .map { it.allowExternalDevicePlayback }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val isSwipeArtworkToSkipEnabled: StateFlow<Boolean> = appSettingsFlow
        .map { it.swipeArtworkToSkipEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    init {
        viewModelScope.launch {
            appSettingsFlow.collect { settings ->
                _uiState.update { currentState ->
                    currentState.copy(
                        settings = settings,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun showLanguageDialog(show: Boolean) {
        _uiState.update { it.copy(showLanguageDialog = show) }
    }

    fun showColorPaletteDialog(show: Boolean) {
        _uiState.update { it.copy(showColorPaletteDialog = show) }
    }

    fun onColorPaletteSelected(palette: ColorPalette) {
        viewModelScope.launch {
            settingsRepository.updateColorPalette(palette)
            showColorPaletteDialog(false)
        }
    }

    fun showExcludedFoldersDialog(show: Boolean) {
        _uiState.update { it.copy(showExcludedFoldersDialog = show) }
    }

    fun showMinDurationDialog(show: Boolean) {
        _uiState.update { it.copy(showMinDurationDialog = show) }
    }

    fun showVisualizerDialog(show: Boolean) {
        _uiState.update { it.copy(showVisualizerDialog = show) }
    }

    fun showPlaylistBackupDialog(show: Boolean) {
        _uiState.update { it.copy(showPlaylistBackupDialog = show) }
    }

    fun onCircularVisualizerSelected(type: CircularVisualizerType) {
        viewModelScope.launch {
            updateAudioSettingsUseCase.setCircularVisualizerType(type.name)
            showVisualizerDialog(false)
        }
    }

    fun onLanguageSelected(language: AppLanguage) {
        viewModelScope.launch {
            updateLanguageUseCase(language)
            LocaleHelper.applyLanguage(context, language)
            showLanguageDialog(false)
        }
    }

    fun onGlassmorphicToggle(enabled: Boolean) {
        viewModelScope.launch {
            updateAppearanceSettingsUseCase.setGlassmorphicStyle(enabled)
        }
    }

    fun onAlbumArtToggle(enabled: Boolean) {
        viewModelScope.launch {
            updateAppearanceSettingsUseCase.setAlbumArtworkEnabled(enabled)
        }
    }

    fun onPlaybackSpeedChange(speed: Float) {
        val safeSpeed = if (speed.isNaN() || speed <= 0f) 1.0f else speed.coerceIn(0.25f, 4.0f)
        viewModelScope.launch {
            updateAudioSettingsUseCase.setPlaybackSpeed(safeSpeed)
            val currentPitch = uiState.value.settings.playbackPitch
            playerManager.setSpeedAndPitch(safeSpeed, currentPitch)
        }
    }

    fun onPlaybackPitchChange(pitch: Float) {
        val safePitch = if (pitch.isNaN() || pitch <= 0f) 1.0f else pitch.coerceIn(0.25f, 4.0f)
        viewModelScope.launch {
            updateAudioSettingsUseCase.setPlaybackPitch(safePitch)
            val currentSpeed = uiState.value.settings.playbackSpeed
            playerManager.setSpeedAndPitch(currentSpeed, safePitch)
        }
    }

    fun onCrossfadeDurationChange(seconds: Int) {
        viewModelScope.launch {
            updateAudioSettingsUseCase.setCrossfadeDuration(seconds)
        }
    }

    fun onSkipSilenceToggle(enabled: Boolean) {
        viewModelScope.launch {
            updateAudioSettingsUseCase.setSkipSilence(enabled)
            playerManager.exoPlayer.skipSilenceEnabled = enabled
        }
    }

    fun pausePlaybackIfPlaying(): Boolean {
        val playing = playerManager.isPlaying.value
        if (playing) {
            playerManager.pause()
        }
        return playing
    }

    fun resumePlaybackIfWasPlaying(wasPlaying: Boolean) {
        if (wasPlaying) {
            playerManager.play()
        }
    }

    fun onEqualizerPresetSelected(preset: EqualizerPreset) {
        viewModelScope.launch {
            updateAudioSettingsUseCase.setDefaultEqualizerPreset(preset)
        }
    }

    fun onEqualizerBandCountSelected(bandCount: Int) {
        viewModelScope.launch {
            updateAudioSettingsUseCase.setEqualizerBandCount(bandCount)
        }
    }

    fun unlockAndSetEqualizerBandCount(bandCount: Int) {
        viewModelScope.launch {
            updateAudioSettingsUseCase.unlockBandCount(bandCount)
            updateAudioSettingsUseCase.setEqualizerBandCount(bandCount)
        }
    }

    fun unlockAndSetEqualizerPreset(preset: EqualizerPreset) {
        viewModelScope.launch {
            updateAudioSettingsUseCase.unlockPreset(preset.id)
            updateAudioSettingsUseCase.setDefaultEqualizerPreset(preset)
        }
    }

    fun onEqualizerPresetSelected(preset: String) {
        onEqualizerPresetSelected(EqualizerPreset.fromName(preset))
    }

    fun onReplayGainModeSelected(mode: ReplayGainMode) {
        viewModelScope.launch {
            updateAudioSettingsUseCase.setReplayGainMode(mode)
        }
    }

    fun onAddExcludedFolder(path: String) {
        if (path.isNotBlank()) {
            viewModelScope.launch {
                updateLibrarySettingsUseCase.addExcludedFolder(path)
            }
        }
    }

    fun onRemoveExcludedFolder(path: String) {
        viewModelScope.launch {
            updateLibrarySettingsUseCase.removeExcludedFolder(path)
        }
    }

    fun onMinTrackDurationChange(seconds: Int) {
        viewModelScope.launch {
            updateLibrarySettingsUseCase.setMinTrackDuration(seconds)
        }
    }

    fun showScanMediaDialog(show: Boolean) {
        _uiState.update { it.copy(showScanMediaDialog = show) }
    }

    fun onRescanMedia() {
        showScanMediaDialog(true)
    }

    fun onLockscreenControlsToggle(enabled: Boolean) {
        viewModelScope.launch {
            updateControlsSettingsUseCase.setLockscreenControls(enabled)
        }
    }

    fun showLockScreenSetupDialog(show: Boolean) {
        _uiState.update { it.copy(showLockScreenSetupDialog = show) }
    }

    fun confirmEnableLockScreenPlayer(context: Context? = null) {
        showLockScreenSetupDialog(false)
    }

    fun onLockScreenPlayerToggle(
        enabled: Boolean,
        context: Context,
        onRequestNotificationPermission: () -> Unit = {},
        onOpenOverlaySettings: () -> Unit = {}
    ) {
        if (!enabled) {
            viewModelScope.launch {
                updateControlsSettingsUseCase.setLockScreenPlayerEnabled(false)
            }
            return
        }

        val notificationGranted = LockScreenPermissionHelper.isNotificationPermissionGranted(context)

        if (!notificationGranted) {
            android.widget.Toast.makeText(
                context,
                context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.lockscreen_permission_notification_required),
                android.widget.Toast.LENGTH_SHORT
            ).show()
            onRequestNotificationPermission()
            return
        }

        viewModelScope.launch {
            updateControlsSettingsUseCase.setLockScreenPlayerEnabled(true)
            showLockScreenSetupDialog(true)
            android.widget.Toast.makeText(
                context,
                context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.lockscreen_player_enabled_toast),
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun onLockScreenTurnScreenOnToggle(enabled: Boolean) {
        viewModelScope.launch {
            updateControlsSettingsUseCase.setLockScreenTurnScreenOn(enabled)
        }
    }

    fun onScreenOffPlaybackToggle(enabled: Boolean) {
        viewModelScope.launch {
            updateControlsSettingsUseCase.setScreenOffPlayback(enabled)
        }
    }

    fun onHeadsetControlsToggle(enabled: Boolean) {
        viewModelScope.launch {
            updateControlsSettingsUseCase.setHeadsetControls(enabled)
        }
    }

    fun onAllowExternalDevicePlayback(enabled: Boolean) {
        viewModelScope.launch {
            updateControlsSettingsUseCase.setAllowExternalDevicePlayback(enabled)
        }
    }

    fun onShakeToSkipToggle(enabled: Boolean) {
        viewModelScope.launch {
            updateControlsSettingsUseCase.setShakeToSkip(enabled)
        }
    }

    fun onSwipeArtworkToSkipToggle(enabled: Boolean) {
        viewModelScope.launch {
            updateControlsSettingsUseCase.setSwipeArtworkToSkip(enabled)
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
