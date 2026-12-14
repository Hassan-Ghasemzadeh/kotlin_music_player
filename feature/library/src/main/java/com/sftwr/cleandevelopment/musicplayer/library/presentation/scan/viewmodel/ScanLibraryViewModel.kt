package com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MediaScanRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetScanningProgressUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ScanMediaUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing UI state and business logic for the full-screen Scan Library feature.
 */
@HiltViewModel
class ScanLibraryViewModel @Inject constructor(
    private val scanMediaUseCase: ScanMediaUseCase,
    private val getScanningProgressUseCase: GetScanningProgressUseCase,
    private val musicRepository: MusicRepository,
    private val mediaScanRepository: MediaScanRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanLibraryUiState())
    val uiState: StateFlow<ScanLibraryUiState> = _uiState.asStateFlow()

    init {
        observeLibraryStats()
        observeSettings()
        observeScanProgress()
    }

    private fun observeLibraryStats() {
        viewModelScope.launch {
            musicRepository.getDeviceSongs().collect { songs ->
                _uiState.update { it.copy(songCount = songs.size) }
            }
        }
        viewModelScope.launch {
            musicRepository.getAlbums().collect { albums ->
                _uiState.update { it.copy(albumCount = albums.size) }
            }
        }
        viewModelScope.launch {
            musicRepository.getArtists().collect { artists ->
                _uiState.update { it.copy(artistCount = artists.size) }
            }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.getSettings().collect { settings ->
                _uiState.update { current ->
                    current.copy(
                        isMinDurationFilterEnabled = settings.isScanMinDurationFilterEnabled,
                        minDurationSeconds = settings.scanMinDurationSeconds,
                        isMinSizeFilterEnabled = settings.isScanMinSizeFilterEnabled,
                        minSizeKb = settings.scanMinSizeKb,
                        excludeRingtones = settings.scanExcludeRingtones,
                        selectedFolderPath = current.selectedFolderPath ?: settings.scanTargetFolderPath
                    )
                }
            }
        }
    }

    private fun observeScanProgress() {
        viewModelScope.launch {
            getScanningProgressUseCase().collect { progress ->
                val state = when {
                    progress.isScanning -> ScanState.SCANNING
                    progress.isSaving -> ScanState.SAVING
                    progress.isCompleted -> ScanState.COMPLETED
                    else -> ScanState.IDLE
                }
                _uiState.update { current ->
                    current.copy(
                        scanState = state,
                        currentPathBeingScanned = progress.currentPath,
                        totalScanned = progress.totalScanned,
                        addedCount = progress.addedCount,
                        filteredCount = progress.filteredCount
                    )
                }
            }
        }
    }

    fun onEvent(event: ScanLibraryEvent) {
        when (event) {
            ScanLibraryEvent.StartScan -> startScan()
            ScanLibraryEvent.StopScan -> stopScan()
            ScanLibraryEvent.ResetToIdle -> resetToIdle()
            is ScanLibraryEvent.OnFolderSelected -> updateSelectedFolder(event.path)
            ScanLibraryEvent.OnClearFolderSelected -> clearSelectedFolder()
            is ScanLibraryEvent.SetMinDurationFilterEnabled -> setMinDurationFilterEnabled(event.enabled)
            is ScanLibraryEvent.SetMinDurationSeconds -> setMinDuration(event.seconds)
            is ScanLibraryEvent.SetMinSizeFilterEnabled -> setMinSizeFilterEnabled(event.enabled)
            is ScanLibraryEvent.SetMinSizeKb -> setMinSize(event.kb)
            is ScanLibraryEvent.SetExcludeRingtones -> setExcludeRingtones(event.exclude)
            is ScanLibraryEvent.ToggleDurationPicker -> _uiState.update { it.copy(showDurationPicker = event.show) }
            is ScanLibraryEvent.ToggleSizePicker -> _uiState.update { it.copy(showSizePicker = event.show) }
            is ScanLibraryEvent.ToggleCancelConfirmDialog -> _uiState.update { it.copy(showCancelConfirmDialog = event.show) }
        }
    }

    private fun startScan() {
        val currentState = _uiState.value
        viewModelScope.launch {
            scanMediaUseCase(
                targetFolderPath = currentState.selectedFolderPath,
                isMinDurationFilterEnabled = currentState.isMinDurationFilterEnabled,
                minDurationSeconds = currentState.minDurationSeconds,
                isMinSizeFilterEnabled = currentState.isMinSizeFilterEnabled,
                minSizeKb = currentState.minSizeKb,
                excludeRingtones = currentState.excludeRingtones
            )
        }
    }

    private fun stopScan() {
        mediaScanRepository.cancelScan()
        _uiState.update { it.copy(scanState = ScanState.IDLE) }
    }

    private fun resetToIdle() {
        mediaScanRepository.resetScanState()
        _uiState.update { it.copy(scanState = ScanState.IDLE) }
    }

    private fun updateSelectedFolder(path: String?) {
        _uiState.update { it.copy(selectedFolderPath = path) }
        viewModelScope.launch {
            settingsRepository.updateScanTargetFolderPath(path)
        }
    }

    private fun clearSelectedFolder() {
        _uiState.update { it.copy(selectedFolderPath = null) }
        viewModelScope.launch {
            settingsRepository.updateScanTargetFolderPath(null)
        }
    }

    private fun setMinDurationFilterEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isMinDurationFilterEnabled = enabled) }
        viewModelScope.launch {
            settingsRepository.updateScanMinDurationFilterEnabled(enabled)
        }
    }

    private fun setMinDuration(seconds: Int) {
        _uiState.update { it.copy(minDurationSeconds = seconds, showDurationPicker = false) }
        viewModelScope.launch {
            settingsRepository.updateScanMinDurationSeconds(seconds)
        }
    }

    private fun setMinSizeFilterEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isMinSizeFilterEnabled = enabled) }
        viewModelScope.launch {
            settingsRepository.updateScanMinSizeFilterEnabled(enabled)
        }
    }

    private fun setMinSize(kb: Int) {
        _uiState.update { it.copy(minSizeKb = kb, showSizePicker = false) }
        viewModelScope.launch {
            settingsRepository.updateScanMinSizeKb(kb)
        }
    }

    private fun setExcludeRingtones(exclude: Boolean) {
        _uiState.update { it.copy(excludeRingtones = exclude) }
        viewModelScope.launch {
            settingsRepository.updateScanExcludeRingtones(exclude)
        }
    }
}
