package com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.viewmodel

/**
 * Represents the distinct states of the full-screen Scan Library workflow.
 */
enum class ScanState {
    IDLE,
    SCANNING,
    SAVING,
    COMPLETED
}

/**
 * UI State data model for the Scan Library feature screen.
 *
 * @property scanState Current state of the scanning workflow ([ScanState.IDLE], [ScanState.SCANNING], [ScanState.SAVING], [ScanState.COMPLETED]).
 * @property songCount Current total number of songs in the music library.
 * @property albumCount Current total number of albums in the music library.
 * @property artistCount Current total number of artists in the music library.
 * @property isMinDurationFilterEnabled Flag indicating whether the minimum track duration filter is active.
 * @property minDurationSeconds Active filter threshold for minimum track duration in seconds.
 * @property isMinSizeFilterEnabled Flag indicating whether the minimum file size filter is active.
 * @property minSizeKb Active filter threshold for minimum track file size in kilobytes.
 * @property excludeRingtones Active filter flag to exclude ringtones, alarms, and notifications.
 * @property selectedFolderPath User-selected target folder path for targeted scanning (null = full library scan).
 * @property currentPathBeingScanned Real-time directory or file path being actively scanned.
 * @property totalScanned Total number of audio files evaluated during scan.
 * @property addedCount Total number of newly discovered songs added to library.
 * @property filteredCount Total number of audio files filtered out by duration/size/ringtone filters.
 * @property showDurationPicker Controls visibility of minimum duration picker dialog.
 * @property showSizePicker Controls visibility of minimum size picker dialog.
 * @property showCancelConfirmDialog Controls visibility of cancel confirmation dialog when leaving during active scan.
 */
data class ScanLibraryUiState(
    val scanState: ScanState = ScanState.IDLE,
    val songCount: Int = 0,
    val albumCount: Int = 0,
    val artistCount: Int = 0,
    val isMinDurationFilterEnabled: Boolean = true,
    val minDurationSeconds: Int = 60,
    val isMinSizeFilterEnabled: Boolean = true,
    val minSizeKb: Int = 50,
    val excludeRingtones: Boolean = true,
    val selectedFolderPath: String? = null,
    val currentPathBeingScanned: String = "",
    val totalScanned: Int = 0,
    val addedCount: Int = 0,
    val filteredCount: Int = 0,
    val showDurationPicker: Boolean = false,
    val showSizePicker: Boolean = false,
    val showCancelConfirmDialog: Boolean = false
) {
    val isScanning: Boolean
        get() = scanState == ScanState.SCANNING

    val isSaving: Boolean
        get() = scanState == ScanState.SAVING

    val isCompleted: Boolean
        get() = scanState == ScanState.COMPLETED

    val isIdle: Boolean
        get() = scanState == ScanState.IDLE
}
