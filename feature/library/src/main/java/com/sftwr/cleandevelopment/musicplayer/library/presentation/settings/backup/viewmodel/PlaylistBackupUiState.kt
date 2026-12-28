package com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.backup.viewmodel

import android.net.Uri
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistImportAnalysis
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistRestoreResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy

data class PlaylistBackupUiState(
    val isLoading: Boolean = false,
    val playlists: List<PlaylistSelectionItem> = emptyList(),
    val isAllSelected: Boolean = false,
    val userMessage: String? = null,
    val conflictAnalysis: PlaylistImportAnalysis? = null,
    val pendingRestoreUris: List<Uri> = emptyList(),
    val applyToAllConflicting: Boolean = true,
    val globalConflictPolicy: RestoreConflictPolicy = RestoreConflictPolicy.MERGE,
    val perPlaylistConflictPolicies: Map<String, RestoreConflictPolicy> = emptyMap(),
    val restoreProgress: Pair<Int, Int>? = null,
    val lastRestoreResult: PlaylistRestoreResult? = null
) {
    val pendingRestoreUri: Uri? get() = pendingRestoreUris.firstOrNull()
}

data class PlaylistSelectionItem(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val isSelected: Boolean
)
