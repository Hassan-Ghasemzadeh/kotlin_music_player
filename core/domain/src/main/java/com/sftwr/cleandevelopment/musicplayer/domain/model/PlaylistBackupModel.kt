package com.sftwr.cleandevelopment.musicplayer.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class PlaylistBackupContainer(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val playlists: List<ExportedPlaylist>
)

@Serializable
data class ExportedPlaylist(
    val uuid: String? = null,
    val name: String,
    val createdAt: Long,
    val tracks: List<ExportedSong>
)

@Serializable
data class ExportedSong(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val duration: Long,
    val size: Long,
    val path: String,
    val year: String = "",
    val genre: String = ""
)

data class CustomPlaylistBackupInfo(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val createdAt: Long
)

enum class RestoreConflictPolicy {
    SKIP,
    MERGE,
    REPLACE,
    KEEP_BOTH
}

enum class ConflictMatchType {
    UUID,
    NAME
}

data class PlaylistImportConflict(
    val incomingPlaylist: ExportedPlaylist,
    val existingPlaylistId: Long,
    val existingPlaylistName: String,
    val existingTrackCount: Int,
    val matchType: ConflictMatchType
)

data class FailedBackupFile(
    val uri: String,
    val fileName: String,
    val errorMessage: String
)

data class PlaylistImportAnalysis(
    val uri: String,
    val totalFiles: Int = 1,
    val failedFiles: List<FailedBackupFile> = emptyList(),
    val totalPlaylistsInBackup: Int = 0,
    val conflicts: List<PlaylistImportConflict> = emptyList(),
    val nonConflictingPlaylists: List<ExportedPlaylist> = emptyList()
) {
    val hasConflicts: Boolean get() = conflicts.isNotEmpty()
}

data class PlaylistRestoreResult(
    val totalFiles: Int = 1,
    val successfulFilesCount: Int = 1,
    val failedFiles: List<FailedBackupFile> = emptyList(),
    val importedCount: Int = 0,
    val mergedCount: Int = 0,
    val skippedCount: Int = 0,
    val replacedCount: Int = 0,
    val totalTracksAdded: Int = 0
)
