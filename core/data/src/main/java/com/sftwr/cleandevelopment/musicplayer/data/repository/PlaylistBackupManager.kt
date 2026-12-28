package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.room.withTransaction
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistEntity
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistSongCrossRef
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity
import com.sftwr.cleandevelopment.musicplayer.data.source.ContentStreamProvider
import com.sftwr.cleandevelopment.musicplayer.data.source.DefaultContentStreamProvider
import com.sftwr.cleandevelopment.musicplayer.data.source.local.MusicDatabase
import com.sftwr.cleandevelopment.musicplayer.data.source.local.PlaylistDao
import com.sftwr.cleandevelopment.musicplayer.data.source.local.SongDao
import com.sftwr.cleandevelopment.musicplayer.data.util.M3uPlaylistParser
import com.sftwr.cleandevelopment.musicplayer.domain.model.ConflictMatchType
import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedPlaylist
import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedSong
import com.sftwr.cleandevelopment.musicplayer.domain.model.FailedBackupFile
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistBackupContainer
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistImportAnalysis
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistImportConflict
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistRestoreResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import javax.inject.Inject

/**
 * Helper class isolating M3U and JSON custom playlist backup, export, import, and conflict resolution.
 */
class PlaylistBackupManager @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val songDao: SongDao,
    @param:ApplicationContext private val context: Context,
    private val contentStreamProvider: ContentStreamProvider = DefaultContentStreamProvider(context),
    private val database: MusicDatabase? = null
) {
    private val containerJson = Json { ignoreUnknownKeys = true }

    private fun parseUri(uriInput: Any): Uri {
        return when (uriInput) {
            is Uri -> uriInput
            is String -> {
                if (uriInput.startsWith("content://") || uriInput.startsWith("file://")) {
                    runCatching { uriInput.toUri() }.getOrDefault(Uri.EMPTY)
                } else {
                    Uri.EMPTY
                }
            }
            else -> Uri.EMPTY
        }
    }

    suspend fun exportCustomPlaylists(playlistIds: List<Long>, uriInput: Any) = withContext(Dispatchers.IO) {
        val uri = parseUri(uriInput)
        val playlistsToExport = if (playlistIds.isEmpty()) {
            playlistDao.getAllCustomPlaylistsOnce()
        } else {
            playlistDao.getPlaylistsByIds(playlistIds)
        }

        val exportedPlaylists = playlistsToExport.map { playlistEntity ->
            val songs = playlistDao.getPlaylistSongsOnce(playlistEntity.id)
            val stableUuid = playlistEntity.uuid ?: UUID.randomUUID().toString()
            if (playlistEntity.uuid == null) {
                playlistDao.updatePlaylist(playlistEntity.copy(uuid = stableUuid))
            }

            ExportedPlaylist(
                uuid = stableUuid,
                name = playlistEntity.name,
                createdAt = playlistEntity.createdAt,
                tracks = songs.map { song ->
                    ExportedSong(
                        id = song.id,
                        title = song.title,
                        artist = song.artist,
                        album = song.album,
                        albumId = song.albumId,
                        duration = song.duration,
                        size = song.size,
                        path = song.path,
                        year = song.year,
                        genre = song.genre
                    )
                }
            )
        }

        val m3uContent = M3uPlaylistParser.exportToM3u(exportedPlaylists)

        contentStreamProvider.openOutputStream(uri)?.use { outputStream ->
            outputStream.write(m3uContent.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Unable to open output stream for URI: $uri")
    }

    private suspend fun readBackupContent(uriInput: Any): Pair<String, Uri> = withContext(Dispatchers.IO) {
        val uri = parseUri(uriInput)
        val content = contentStreamProvider.openInputStream(uri)?.use { inputStream ->
            inputStream.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IllegalStateException("Unable to open input stream for URI: $uri")
        Pair(content, uri)
    }

    private fun parsePlaylistsFromContent(content: String, uri: Uri): List<ExportedPlaylist> {
        val trimmedContent = content.trim()
        if (trimmedContent.startsWith("{") || trimmedContent.contains("\"playlists\":")) {
            val jsonResult = runCatching {
                val container = containerJson.decodeFromString<PlaylistBackupContainer>(trimmedContent)
                container.playlists
            }
            if (jsonResult.isSuccess) {
                return jsonResult.getOrThrow()
            }
        }

        val fallbackName = getFileNameFromUri(uri)
        val m3uPlaylists = M3uPlaylistParser.parseM3u(content, fallbackName)
        return m3uPlaylists.map { m3u ->
            ExportedPlaylist(
                uuid = m3u.uuid,
                name = m3u.name,
                createdAt = System.currentTimeMillis(),
                tracks = m3u.tracks.map { track ->
                    ExportedSong(
                        id = extractSongIdFromPathOrUri(track.path) ?: 0L,
                        title = track.title ?: "",
                        artist = track.artist ?: "",
                        album = "",
                        albumId = -1L,
                        duration = (track.durationSeconds ?: 0L) * 1000L,
                        size = 0L,
                        path = track.path
                    )
                }
            )
        }
    }

    private fun extractUriInputs(uriInput: Any): List<Any> {
        return when (uriInput) {
            is List<*> -> uriInput.filterNotNull()
            is Array<*> -> uriInput.filterNotNull()
            is Collection<*> -> uriInput.filterNotNull()
            else -> listOf(uriInput)
        }
    }

    suspend fun analyzeCustomPlaylistsImport(uriInput: Any): PlaylistImportAnalysis = withContext(Dispatchers.IO) {
        val inputs = extractUriInputs(uriInput)
        if (inputs.isEmpty()) {
            return@withContext PlaylistImportAnalysis(
                uri = "",
                totalFiles = 0,
                failedFiles = emptyList(),
                totalPlaylistsInBackup = 0,
                conflicts = emptyList(),
                nonConflictingPlaylists = emptyList()
            )
        }

        val failedFiles = mutableListOf<FailedBackupFile>()
        val allIncomingPlaylists = mutableListOf<ExportedPlaylist>()
        var firstUriString = ""

        for (singleInput in inputs) {
            try {
                val (content, uri) = readBackupContent(singleInput)
                if (firstUriString.isBlank()) {
                    firstUriString = uri.toString()
                }
                val playlists = parsePlaylistsFromContent(content, uri)
                allIncomingPlaylists.addAll(playlists)
            } catch (e: Exception) {
                val uri = parseUri(singleInput)
                val fileName = getFileNameFromUri(uri)
                failedFiles.add(
                    FailedBackupFile(
                        uri = uri.toString().ifBlank { singleInput.toString() },
                        fileName = fileName,
                        errorMessage = e.localizedMessage ?: "Failed to parse backup file"
                    )
                )
            }
        }

        val existingPlaylists = playlistDao.getAllCustomPlaylistsOnce()
        val conflicts = mutableListOf<PlaylistImportConflict>()
        val nonConflicting = mutableListOf<ExportedPlaylist>()

        for (incoming in allIncomingPlaylists) {
            var matchedExisting: PlaylistEntity? = null
            var matchType: ConflictMatchType? = null

            if (!incoming.uuid.isNullOrBlank()) {
                matchedExisting = existingPlaylists.find { it.uuid == incoming.uuid }
                if (matchedExisting != null) {
                    matchType = ConflictMatchType.UUID
                }
            }

            if (matchedExisting == null) {
                val normIncomingName = incoming.name.trim().lowercase()
                matchedExisting = existingPlaylists.find { it.name.trim().lowercase() == normIncomingName }
                if (matchedExisting != null) {
                    matchType = ConflictMatchType.NAME
                }
            }

            if (matchedExisting != null && matchType != null) {
                val existingSongs = playlistDao.getPlaylistSongsOnce(matchedExisting.id)
                conflicts.add(
                    PlaylistImportConflict(
                        incomingPlaylist = incoming,
                        existingPlaylistId = matchedExisting.id,
                        existingPlaylistName = matchedExisting.name,
                        existingTrackCount = existingSongs.size,
                        matchType = matchType
                    )
                )
            } else {
                nonConflicting.add(incoming)
            }
        }

        PlaylistImportAnalysis(
            uri = firstUriString,
            totalFiles = inputs.size,
            failedFiles = failedFiles,
            totalPlaylistsInBackup = allIncomingPlaylists.size,
            conflicts = conflicts,
            nonConflictingPlaylists = nonConflicting
        )
    }

    suspend fun importCustomPlaylists(
        uriInput: Any,
        defaultPolicy: RestoreConflictPolicy = RestoreConflictPolicy.MERGE,
        playlistPolicies: Map<String, RestoreConflictPolicy> = emptyMap(),
        onProgress: ((current: Int, total: Int) -> Unit)? = null
    ): PlaylistRestoreResult = withContext(Dispatchers.IO) {
        val inputs = extractUriInputs(uriInput)
        if (inputs.isEmpty()) {
            return@withContext PlaylistRestoreResult(
                totalFiles = 0,
                successfulFilesCount = 0,
                failedFiles = emptyList(),
                importedCount = 0,
                mergedCount = 0,
                skippedCount = 0,
                replacedCount = 0,
                totalTracksAdded = 0
            )
        }

        val totalFiles = inputs.size
        val failedFiles = mutableListOf<FailedBackupFile>()

        var successfulFilesCount = 0
        var importedCount = 0
        var mergedCount = 0
        var skippedCount = 0
        var replacedCount = 0
        var totalTracksAdded = 0

        val executeBatchImport: suspend () -> Unit = {
            val existingPlaylists = playlistDao.getAllCustomPlaylistsOnce().toMutableList()

            for ((index, singleInput) in inputs.withIndex()) {
                onProgress?.invoke(index + 1, totalFiles)

                val (content, uri) = try {
                    readBackupContent(singleInput)
                } catch (e: Exception) {
                    val parsedUri = parseUri(singleInput)
                    val fileName = getFileNameFromUri(parsedUri)
                    failedFiles.add(
                        FailedBackupFile(
                            uri = parsedUri.toString().ifBlank { singleInput.toString() },
                            fileName = fileName,
                            errorMessage = e.localizedMessage ?: "Failed to read backup file"
                        )
                    )
                    continue
                }

                val incomingPlaylists = try {
                    parsePlaylistsFromContent(content, uri)
                } catch (e: Exception) {
                    val fileName = getFileNameFromUri(uri)
                    failedFiles.add(
                        FailedBackupFile(
                            uri = uri.toString(),
                            fileName = fileName,
                            errorMessage = e.localizedMessage ?: "Failed to parse backup content"
                        )
                    )
                    continue
                }

                successfulFilesCount++
                val now = System.currentTimeMillis()

                for (incoming in incomingPlaylists) {
                    val allSongsInDb = songDao.getAllSongsOnce()
                    val songsByExactPath = allSongsInDb.associateBy { it.path }
                    val songsByNormalizedPath = allSongsInDb.associateBy { normalizePath(it.path) }
                    val songsByFileName = allSongsInDb.groupBy { extractFileName(it.path).lowercase() }
                    val songsByTitleAndArtist = allSongsInDb.associateBy { "${it.artist.trim().lowercase()}|${it.title.trim().lowercase()}" }
                    val songsByTitle = allSongsInDb.groupBy { it.title.trim().lowercase() }
                    val songsById = allSongsInDb.associateBy { it.id }

                    var matchedExisting: PlaylistEntity? = null
                    if (!incoming.uuid.isNullOrBlank()) {
                        matchedExisting = existingPlaylists.find { it.uuid == incoming.uuid }
                    }
                    if (matchedExisting == null) {
                        val normName = incoming.name.trim().lowercase()
                        matchedExisting = existingPlaylists.find { it.name.trim().lowercase() == normName }
                    }

                    val chosenPolicy = if (matchedExisting != null) {
                        playlistPolicies[incoming.uuid ?: ""]
                            ?: playlistPolicies[incoming.name]
                            ?: playlistPolicies[incoming.name.trim().lowercase()]
                            ?: defaultPolicy
                    } else {
                        null
                    }

                    if (matchedExisting != null && chosenPolicy == RestoreConflictPolicy.SKIP) {
                        skippedCount++
                        continue
                    }

                    // Match incoming tracks to local songs or recreate from metadata
                    val matchedSongEntities = mutableListOf<SongEntity>()
                    for (exportedSong in incoming.tracks) {
                        var matched = findMatchingSong(
                            exportedSong = exportedSong,
                            songsByExactPath = songsByExactPath,
                            songsByNormalizedPath = songsByNormalizedPath,
                            songsByFileName = songsByFileName,
                            songsByTitleAndArtist = songsByTitleAndArtist,
                            songsByTitle = songsByTitle,
                            songsById = songsById
                        )

                        if (matched == null) {
                            val rawPath = exportedSong.path.removePrefix("file://")
                            val file = File(rawPath)
                            val isLocalFileOnDisk = file.exists() && file.isFile
                            val isFullMetadataBackup = exportedSong.id > 0 || exportedSong.album.isNotBlank()

                            if (isLocalFileOnDisk || isFullMetadataBackup) {
                                val songId = if (exportedSong.id > 0) {
                                    exportedSong.id
                                } else {
                                    kotlin.math.abs((rawPath.ifBlank { exportedSong.title }).hashCode().toLong()).let { if (it == 0L) now else it }
                                }
                                val title = exportedSong.title.ifBlank { if (isLocalFileOnDisk) file.nameWithoutExtension else "Unknown Track" }
                                val artist = exportedSong.artist.ifBlank { "Unknown Artist" }
                                val newSong = SongEntity(
                                    id = songId,
                                    title = title,
                                    artist = artist,
                                    album = exportedSong.album.ifBlank { "Unknown Album" },
                                    albumId = exportedSong.albumId,
                                    duration = exportedSong.duration,
                                    size = if (exportedSong.size > 0) exportedSong.size else if (isLocalFileOnDisk) file.length() else 0L,
                                    path = rawPath.ifBlank { "content://media/external/audio/media/$songId" },
                                    year = exportedSong.year,
                                    genre = exportedSong.genre,
                                    dateAdded = now
                                )
                                songDao.upsertSongs(listOf(newSong))
                                matched = newSong
                            }
                        }

                        if (matched != null) {
                            matchedSongEntities.add(matched)
                        }
                    }

                    if (matchedExisting != null) {
                        when (chosenPolicy) {
                            RestoreConflictPolicy.MERGE -> {
                                val existingSongs = playlistDao.getPlaylistSongsOnce(matchedExisting.id)
                                val existingIds = existingSongs.map { it.id }.toMutableSet()
                                val existingPaths = existingSongs.map { normalizePath(it.path) }.toMutableSet()
                                val existingCompositeKeys = existingSongs.map { createCompositeKey(it.title, it.artist, it.duration) }.toMutableSet()

                                val crossRefsToInsert = mutableListOf<PlaylistSongCrossRef>()
                                for (matchedSong in matchedSongEntities) {
                                    val normPath = normalizePath(matchedSong.path)
                                    val compositeKey = createCompositeKey(matchedSong.title, matchedSong.artist, matchedSong.duration)

                                    val isDuplicate = matchedSong.id in existingIds ||
                                            normPath in existingPaths ||
                                            compositeKey in existingCompositeKeys

                                    if (!isDuplicate) {
                                        existingIds.add(matchedSong.id)
                                        existingPaths.add(normPath)
                                        existingCompositeKeys.add(compositeKey)

                                        crossRefsToInsert.add(
                                            PlaylistSongCrossRef(
                                                playlistId = matchedExisting.id,
                                                songId = matchedSong.id,
                                                addedAt = now
                                            )
                                        )
                                    }
                                }

                                if (crossRefsToInsert.isNotEmpty()) {
                                    playlistDao.insertPlaylistSongCrossRefs(crossRefsToInsert)
                                    totalTracksAdded += crossRefsToInsert.size
                                }
                                mergedCount++
                            }

                            RestoreConflictPolicy.REPLACE -> {
                                playlistDao.deletePlaylistSongCrossRefsForPlaylist(matchedExisting.id)

                                val addedIds = mutableSetOf<Long>()
                                val addedPaths = mutableSetOf<String>()
                                val addedCompositeKeys = mutableSetOf<String>()

                                val crossRefsToInsert = mutableListOf<PlaylistSongCrossRef>()
                                for (matchedSong in matchedSongEntities) {
                                    val normPath = normalizePath(matchedSong.path)
                                    val compositeKey = createCompositeKey(matchedSong.title, matchedSong.artist, matchedSong.duration)

                                    if (matchedSong.id !in addedIds && normPath !in addedPaths && compositeKey !in addedCompositeKeys) {
                                        addedIds.add(matchedSong.id)
                                        addedPaths.add(normPath)
                                        addedCompositeKeys.add(compositeKey)

                                        crossRefsToInsert.add(
                                            PlaylistSongCrossRef(
                                                playlistId = matchedExisting.id,
                                                songId = matchedSong.id,
                                                addedAt = now
                                            )
                                        )
                                    }
                                }

                                if (crossRefsToInsert.isNotEmpty()) {
                                    playlistDao.insertPlaylistSongCrossRefs(crossRefsToInsert)
                                    totalTracksAdded += crossRefsToInsert.size
                                }
                                replacedCount++
                            }

                            RestoreConflictPolicy.KEEP_BOTH -> {
                                val uniqueName = generateUniquePlaylistName(matchedExisting.name, existingPlaylists)
                                val newPlaylistEntity = PlaylistEntity(
                                    name = uniqueName,
                                    createdAt = now,
                                    uuid = UUID.randomUUID().toString()
                                )
                                val newPlaylistId = playlistDao.insertPlaylist(newPlaylistEntity)
                                existingPlaylists.add(newPlaylistEntity.copy(id = newPlaylistId))

                                val addedIds = mutableSetOf<Long>()
                                val addedPaths = mutableSetOf<String>()
                                val addedCompositeKeys = mutableSetOf<String>()

                                val crossRefsToInsert = mutableListOf<PlaylistSongCrossRef>()
                                for (matchedSong in matchedSongEntities) {
                                    val normPath = normalizePath(matchedSong.path)
                                    val compositeKey = createCompositeKey(matchedSong.title, matchedSong.artist, matchedSong.duration)

                                    if (matchedSong.id !in addedIds && normPath !in addedPaths && compositeKey !in addedCompositeKeys) {
                                        addedIds.add(matchedSong.id)
                                        addedPaths.add(normPath)
                                        addedCompositeKeys.add(compositeKey)

                                        crossRefsToInsert.add(
                                            PlaylistSongCrossRef(
                                                playlistId = newPlaylistId,
                                                songId = matchedSong.id,
                                                addedAt = now
                                            )
                                        )
                                    }
                                }

                                if (crossRefsToInsert.isNotEmpty()) {
                                    playlistDao.insertPlaylistSongCrossRefs(crossRefsToInsert)
                                    totalTracksAdded += crossRefsToInsert.size
                                }
                                importedCount++
                            }

                            RestoreConflictPolicy.SKIP, null -> {
                                skippedCount++
                            }
                        }
                    } else {
                        // Non-conflicting new playlist
                        val newPlaylistEntity = PlaylistEntity(
                            name = incoming.name,
                            createdAt = now,
                            uuid = incoming.uuid ?: UUID.randomUUID().toString()
                        )
                        val newPlaylistId = playlistDao.insertPlaylist(newPlaylistEntity)
                        existingPlaylists.add(newPlaylistEntity.copy(id = newPlaylistId))

                        val addedIds = mutableSetOf<Long>()
                        val addedPaths = mutableSetOf<String>()
                        val addedCompositeKeys = mutableSetOf<String>()

                        val crossRefsToInsert = mutableListOf<PlaylistSongCrossRef>()
                        for (matchedSong in matchedSongEntities) {
                            val normPath = normalizePath(matchedSong.path)
                            val compositeKey = createCompositeKey(matchedSong.title, matchedSong.artist, matchedSong.duration)

                            if (matchedSong.id !in addedIds && normPath !in addedPaths && compositeKey !in addedCompositeKeys) {
                                addedIds.add(matchedSong.id)
                                addedPaths.add(normPath)
                                addedCompositeKeys.add(compositeKey)

                                crossRefsToInsert.add(
                                    PlaylistSongCrossRef(
                                        playlistId = newPlaylistId,
                                        songId = matchedSong.id,
                                        addedAt = now
                                    )
                                )
                            }
                        }

                        if (crossRefsToInsert.isNotEmpty()) {
                            playlistDao.insertPlaylistSongCrossRefs(crossRefsToInsert)
                            totalTracksAdded += crossRefsToInsert.size
                        }
                        importedCount++
                    }
                }
            }
        }

        if (database != null) {
            database.withTransaction { executeBatchImport() }
        } else {
            executeBatchImport()
        }

        PlaylistRestoreResult(
            totalFiles = totalFiles,
            successfulFilesCount = successfulFilesCount,
            failedFiles = failedFiles,
            importedCount = importedCount,
            mergedCount = mergedCount,
            skippedCount = skippedCount,
            replacedCount = replacedCount,
            totalTracksAdded = totalTracksAdded
        )
    }

    private fun generateUniquePlaylistName(baseName: String, existingPlaylists: List<PlaylistEntity>): String {
        val restoredName = "$baseName (Restored)"
        val existingNames = existingPlaylists.map { it.name.trim().lowercase() }.toSet()
        if (restoredName.lowercase() !in existingNames) {
            return restoredName
        }

        var counter = 1
        while (true) {
            val candidate = "$baseName ($counter)"
            if (candidate.lowercase() !in existingNames) {
                return candidate
            }
            counter++
        }
    }

    private fun createCompositeKey(title: String, artist: String, durationMs: Long): String {
        val durationSec = durationMs / 1000
        return "${title.trim().lowercase()}|${artist.trim().lowercase()}|$durationSec"
    }

    private fun getFileNameFromUri(uri: Uri): String {
        val fileName = contentStreamProvider.getFileName(uri)
        if (fileName.isNullOrBlank()) {
            return "Imported Playlist"
        }
        return fileName.substringBeforeLast(".")
    }

    private fun findMatchingSong(
        exportedSong: ExportedSong,
        songsByExactPath: Map<String, SongEntity>,
        songsByNormalizedPath: Map<String, SongEntity>,
        songsByFileName: Map<String, List<SongEntity>>,
        songsByTitleAndArtist: Map<String, SongEntity>,
        songsByTitle: Map<String, List<SongEntity>>,
        songsById: Map<Long, SongEntity>
    ): SongEntity? {
        if (exportedSong.path.isNotBlank()) {
            songsByExactPath[exportedSong.path]?.let { return it }

            val normPath = normalizePath(exportedSong.path)
            songsByNormalizedPath[normPath]?.let { return it }
        }

        if (exportedSong.id > 0) {
            songsById[exportedSong.id]?.let { return it }
        }

        val idFromPath = extractSongIdFromPathOrUri(exportedSong.path)
        if (idFromPath != null) {
            songsById[idFromPath]?.let { return it }
        }

        if (exportedSong.path.isNotBlank()) {
            val fileName = extractFileName(exportedSong.path).lowercase()
            if (fileName.isNotBlank()) {
                val candidateSongs = songsByFileName[fileName]
                if (!candidateSongs.isNullOrEmpty()) {
                    if (candidateSongs.size == 1) return candidateSongs.first()
                    if (exportedSong.artist.isNotBlank() || exportedSong.title.isNotBlank()) {
                        val match = candidateSongs.find { song ->
                            (exportedSong.artist.isBlank() || song.artist.equals(exportedSong.artist, ignoreCase = true)) &&
                                    (exportedSong.title.isBlank() || song.title.equals(exportedSong.title, ignoreCase = true))
                        }
                        if (match != null) return match
                    }
                    return candidateSongs.first()
                }
            }
        }

        if (exportedSong.artist.isNotBlank() && exportedSong.title.isNotBlank()) {
            val key = "${exportedSong.artist.trim().lowercase()}|${exportedSong.title.trim().lowercase()}"
            songsByTitleAndArtist[key]?.let { return it }
        }

        if (exportedSong.title.isNotBlank()) {
            val candidateSongs = songsByTitle[exportedSong.title.trim().lowercase()]
            if (!candidateSongs.isNullOrEmpty()) {
                if (exportedSong.artist.isNotBlank()) {
                    candidateSongs.find { it.artist.equals(exportedSong.artist, ignoreCase = true) }?.let { return it }
                }
                return candidateSongs.first()
            }
        }

        return null
    }

    private fun normalizePath(path: String): String {
        return runCatching {
            java.net.URLDecoder.decode(path, "UTF-8")
        }.getOrDefault(path)
            .removePrefix("file://")
            .replace('\\', '/')
            .trim()
            .lowercase()
    }

    private fun extractFileName(path: String): String {
        val norm = normalizePath(path)
        return norm.substringAfterLast('/')
    }

    private fun extractSongIdFromPathOrUri(path: String): Long? {
        if (path.startsWith("content://", ignoreCase = true)) {
            val idSegment = path.substringAfterLast('/')
            return idSegment.toLongOrNull()
        }
        return path.toLongOrNull()
    }
}
