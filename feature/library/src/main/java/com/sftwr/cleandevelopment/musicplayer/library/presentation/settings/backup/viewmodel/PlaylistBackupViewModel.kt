package com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.backup.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistRestoreResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AnalyzeCustomPlaylistsImportUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ExportCustomPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetCustomPlaylistsForBackupUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ImportCustomPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.home.R
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistBackupViewModel @Inject constructor(
    private val getCustomPlaylistsForBackupUseCase: GetCustomPlaylistsForBackupUseCase,
    private val exportCustomPlaylistsUseCase: ExportCustomPlaylistsUseCase,
    private val analyzeCustomPlaylistsImportUseCase: AnalyzeCustomPlaylistsImportUseCase,
    private val importCustomPlaylistsUseCase: ImportCustomPlaylistsUseCase,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlaylistBackupUiState(isLoading = true))
    val uiState: StateFlow<PlaylistBackupUiState> = _uiState.asStateFlow()

    private val _eventFlow = MutableSharedFlow<UiEvent>()
    val eventFlow: SharedFlow<UiEvent> = _eventFlow.asSharedFlow()

    init {
        loadCustomPlaylists()
    }

    private fun loadCustomPlaylists() {
        viewModelScope.launch {
            getCustomPlaylistsForBackupUseCase().collect { list ->
                _uiState.update { state ->
                    val selectionItems = list.map { info ->
                        val existing = state.playlists.find { it.id == info.id }
                        PlaylistSelectionItem(
                            id = info.id,
                            name = info.name,
                            trackCount = info.trackCount,
                            isSelected = existing?.isSelected ?: true
                        )
                    }
                    val allSelected = selectionItems.isNotEmpty() && selectionItems.all { it.isSelected }
                    state.copy(
                        isLoading = false,
                        playlists = selectionItems,
                        isAllSelected = allSelected
                    )
                }
            }
        }
    }

    fun toggleSelection(playlistId: Long) {
        _uiState.update { state ->
            val updated = state.playlists.map {
                if (it.id == playlistId) it.copy(isSelected = !it.isSelected) else it
            }
            val allSelected = updated.isNotEmpty() && updated.all { it.isSelected }
            state.copy(playlists = updated, isAllSelected = allSelected)
        }
    }

    fun toggleSelectAll(selected: Boolean) {
        _uiState.update { state ->
            val updated = state.playlists.map { it.copy(isSelected = selected) }
            state.copy(playlists = updated, isAllSelected = selected)
        }
    }

    fun exportPlaylists(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val selectedIds = _uiState.value.playlists.filter { it.isSelected }.map { it.id }
                exportCustomPlaylistsUseCase(selectedIds, uri)
                val msg = runCatching {
                    context.getString(R.string.toast_playlists_backup_success)
                }.getOrDefault("Playlists backed up successfully!")
                _eventFlow.emit(UiEvent.ShowToast(msg))
            } catch (e: Exception) {
                val msg = runCatching {
                    context.getString(R.string.toast_playlists_backup_failed, e.localizedMessage ?: "")
                }.getOrDefault("Failed to backup playlists: ${e.localizedMessage ?: ""}")
                _eventFlow.emit(UiEvent.ShowToast(msg))
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun importPlaylists(uri: Uri) {
        importPlaylists(listOf(uri))
    }

    fun importPlaylists(uris: List<Uri>) {
        if (uris.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, restoreProgress = 1 to uris.size, lastRestoreResult = null) }
            try {
                val analysis = analyzeCustomPlaylistsImportUseCase(uris)
                if (analysis.hasConflicts) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            conflictAnalysis = analysis,
                            pendingRestoreUris = uris,
                            applyToAllConflicting = true,
                            globalConflictPolicy = RestoreConflictPolicy.MERGE,
                            perPlaylistConflictPolicies = emptyMap(),
                            restoreProgress = null
                        )
                    }
                } else {
                    executeRestore(
                        uris = uris,
                        defaultPolicy = RestoreConflictPolicy.MERGE,
                        playlistPolicies = emptyMap()
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, restoreProgress = null) }
                val msg = runCatching {
                    context.getString(R.string.toast_playlists_restore_failed, e.localizedMessage ?: "")
                }.getOrDefault("Failed to restore playlists: ${e.localizedMessage ?: ""}")
                _eventFlow.emit(UiEvent.ShowToast(msg))
            }
        }
    }

    fun setGlobalConflictPolicy(policy: RestoreConflictPolicy) {
        _uiState.update { it.copy(globalConflictPolicy = policy) }
    }

    fun setApplyToAllConflicting(applyToAll: Boolean) {
        _uiState.update { it.copy(applyToAllConflicting = applyToAll) }
    }

    fun setPerPlaylistConflictPolicy(playlistKey: String, policy: RestoreConflictPolicy) {
        _uiState.update { state ->
            val updatedMap = state.perPlaylistConflictPolicies + (playlistKey to policy)
            state.copy(perPlaylistConflictPolicies = updatedMap)
        }
    }

    fun dismissConflictDialog() {
        _uiState.update {
            it.copy(
                conflictAnalysis = null,
                pendingRestoreUris = emptyList(),
                isLoading = false,
                restoreProgress = null
            )
        }
    }

    fun confirmRestore() {
        val uris = uiState.value.pendingRestoreUris
        if (uris.isEmpty()) return

        val applyToAll = uiState.value.applyToAllConflicting
        val globalPolicy = uiState.value.globalConflictPolicy
        val perPlaylist = uiState.value.perPlaylistConflictPolicies

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, conflictAnalysis = null) }
            try {
                val defaultPolicy = if (applyToAll) globalPolicy else RestoreConflictPolicy.MERGE
                val policiesMap = if (applyToAll) emptyMap() else perPlaylist
                executeRestore(uris, defaultPolicy, policiesMap)
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, pendingRestoreUris = emptyList(), restoreProgress = null) }
                val msg = runCatching {
                    context.getString(R.string.toast_playlists_restore_failed, e.localizedMessage ?: "")
                }.getOrDefault("Failed to restore playlists: ${e.localizedMessage ?: ""}")
                _eventFlow.emit(UiEvent.ShowToast(msg))
            }
        }
    }

    private suspend fun executeRestore(
        uris: List<Uri>,
        defaultPolicy: RestoreConflictPolicy,
        playlistPolicies: Map<String, RestoreConflictPolicy>
    ) {
        _uiState.update { it.copy(isLoading = true, restoreProgress = 1 to uris.size) }
        val result = importCustomPlaylistsUseCase(
            uri = uris,
            defaultPolicy = defaultPolicy,
            playlistPolicies = playlistPolicies,
            onProgress = { current, total ->
                _uiState.update { it.copy(restoreProgress = current to total) }
            }
        )
        _uiState.update {
            it.copy(
                isLoading = false,
                pendingRestoreUris = emptyList(),
                conflictAnalysis = null,
                restoreProgress = null,
                lastRestoreResult = result
            )
        }
        val summaryMessage = buildRestoreSummaryMessage(result)
        _eventFlow.emit(UiEvent.ShowToast(summaryMessage))
    }

    private fun buildRestoreSummaryMessage(result: PlaylistRestoreResult): String {
        val successText = runCatching {
            context.getString(
                R.string.toast_playlists_restore_summary,
                result.importedCount,
                result.mergedCount,
                result.skippedCount,
                result.replacedCount
            )
        }.getOrDefault("Restored: ${result.importedCount} created, ${result.mergedCount} merged, ${result.skippedCount} skipped, ${result.replacedCount} replaced")

        return if (result.failedFiles.isEmpty()) {
            if (result.totalFiles > 1) {
                "Batch Restore Complete (${result.successfulFilesCount}/${result.totalFiles} files succeeded):\n$successText"
            } else {
                successText
            }
        } else {
            val failedNames = result.failedFiles.joinToString(", ") { it.fileName }
            "Batch Restore (${result.successfulFilesCount}/${result.totalFiles} files succeeded):\n$successText\nFailed files: $failedNames"
        }
    }

    sealed interface UiEvent {
        data class ShowToast(val message: String) : UiEvent
    }
}
