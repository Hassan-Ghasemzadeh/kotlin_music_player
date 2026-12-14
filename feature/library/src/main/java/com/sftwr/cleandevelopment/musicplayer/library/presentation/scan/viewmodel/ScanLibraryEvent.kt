package com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.viewmodel

/**
 * User intents and events for the Scan Library feature screen.
 */
sealed interface ScanLibraryEvent {
    data object StartScan : ScanLibraryEvent
    data object StopScan : ScanLibraryEvent
    data object ResetToIdle : ScanLibraryEvent
    data class OnFolderSelected(val path: String?) : ScanLibraryEvent
    data object OnClearFolderSelected : ScanLibraryEvent
    data class SetMinDurationFilterEnabled(val enabled: Boolean) : ScanLibraryEvent
    data class SetMinDurationSeconds(val seconds: Int) : ScanLibraryEvent
    data class SetMinSizeFilterEnabled(val enabled: Boolean) : ScanLibraryEvent
    data class SetMinSizeKb(val kb: Int) : ScanLibraryEvent
    data class SetExcludeRingtones(val exclude: Boolean) : ScanLibraryEvent
    data class ToggleDurationPicker(val show: Boolean) : ScanLibraryEvent
    data class ToggleSizePicker(val show: Boolean) : ScanLibraryEvent
    data class ToggleCancelConfirmDialog(val show: Boolean) : ScanLibraryEvent
}
