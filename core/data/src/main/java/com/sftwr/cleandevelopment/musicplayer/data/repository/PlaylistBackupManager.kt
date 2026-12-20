package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistEntity
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistSongCrossRef
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity
import com.sftwr.cleandevelopment.musicplayer.data.source.ContentStreamProvider
import com.sftwr.cleandevelopment.musicplayer.data.source.DefaultContentStreamProvider
import com.sftwr.cleandevelopment.musicplayer.data.source.local.PlaylistDao
import com.sftwr.cleandevelopment.musicplayer.data.source.local.SongDao
import com.sftwr.cleandevelopment.musicplayer.data.util.M3uPlaylistParser
import com.sftwr.cleandevelopment.musicplayer.data.util.M3uTrack
import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedPlaylist
import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedSong
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistBackupContainer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject

/**
 * Helper class isolating M3U and JSON custom playlist backup, export, and import operations.
 */
class PlaylistBackupManager @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val songDao: SongDao,
    @param:ApplicationContext private val context: Context,
    private val contentStreamProvider: ContentStreamProvider = DefaultContentStreamProvider(context)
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
            ExportedPlaylist(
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

    suspend fun importCustomPlaylists(uriInput: Any) = withContext(Dispatchers.IO) {
        val uri = parseUri(uriInput)
        val content = contentStreamProvider.openInputStream(uri)?.use { inputStream ->
            inputStream.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IllegalStateException("Unable to open input stream for URI: $uri")

        val trimmedContent = content.trim()

        if (trimmedContent.startsWith("{") || trimmedContent.contains("\"playlists\":")) {
            val legacyImportResult = runCatching {
                val container = containerJson.decodeFromString<PlaylistBackupContainer>(trimmedContent)
                importJsonPlaylists(container)
            }
            if (legacyImportResult.isSuccess) {
                return@withContext
            }
        }

        val fallbackName = getFileNameFromUri(uri)
        val parsedPlaylists = M3uPlaylistParser.parseM3u(content, fallbackName)

        if (parsedPlaylists.isEmpty()) return@withContext

        val allExistingSongs = songDao.getAllSongsOnce()
        val songsByExactPath = allExistingSongs.associateBy { it.path }
        val songsByNormalizedPath = allExistingSongs.associateBy { normalizePath(it.path) }
        val songsByFileName = allExistingSongs.groupBy { extractFileName(it.path).lowercase() }
        val songsByTitleAndArtist = allExistingSongs.associateBy { "${it.artist.trim().lowercase()}|${it.title.trim().lowercase()}" }
        val songsByTitle = allExistingSongs.groupBy { it.title.trim().lowercase() }
        val songsById = allExistingSongs.associateBy { it.id }

        val now = System.currentTimeMillis()

        for (m3uPlaylist in parsedPlaylists) {
            val newPlaylistEntity = PlaylistEntity(
                name = m3uPlaylist.name,
                createdAt = now
            )
            val newPlaylistId = playlistDao.insertPlaylist(newPlaylistEntity)

            val crossRefs = mutableListOf<PlaylistSongCrossRef>()

            for (m3uTrack in m3uPlaylist.tracks) {
                var matchedSong: SongEntity? = findMatchingSong(
                    m3uTrack = m3uTrack,
                    songsByExactPath = songsByExactPath,
                    songsByNormalizedPath = songsByNormalizedPath,
                    songsByFileName = songsByFileName,
                    songsByTitleAndArtist = songsByTitleAndArtist,
                    songsByTitle = songsByTitle,
                    songsById = songsById
                )

                if (matchedSong == null) {
                    val rawPath = m3uTrack.path.removePrefix("file://")
                    val file = File(rawPath)
                    if (file.exists() && file.isFile) {
                        val songId = kotlin.math.abs(rawPath.hashCode().toLong()).let { if (it == 0L) now else it }
                        val title = m3uTrack.title ?: file.nameWithoutExtension
                        val artist = m3uTrack.artist ?: "Unknown Artist"
                        val durationMs = (m3uTrack.durationSeconds ?: 0L) * 1000L
                        val newSong = SongEntity(
                            id = songId,
                            title = title,
                            artist = artist,
                            album = "Unknown Album",
                            albumId = -1L,
                            duration = durationMs,
                            size = file.length(),
                            path = rawPath,
                            dateAdded = now
                        )
                        songDao.upsertSongs(listOf(newSong))
                        matchedSong = newSong
                    }
                }

                if (matchedSong != null) {
                    crossRefs.add(
                        PlaylistSongCrossRef(
                            playlistId = newPlaylistId,
                            songId = matchedSong.id,
                            addedAt = now
                        )
                    )
                }
            }

            if (crossRefs.isNotEmpty()) {
                playlistDao.insertPlaylistSongCrossRefs(crossRefs)
            }
        }
    }

    private suspend fun importJsonPlaylists(container: PlaylistBackupContainer) {
        for ((name, createdAt, tracks) in container.playlists) {
            val newPlaylistEntity = PlaylistEntity(
                name = name,
                createdAt = createdAt
            )
            val newPlaylistId = playlistDao.insertPlaylist(newPlaylistEntity)

            val crossRefs = mutableListOf<PlaylistSongCrossRef>()
            for ((id, title, artist, album, albumId, duration, size, path, year, genre) in tracks) {
                val songEntity = SongEntity(
                    id = id,
                    title = title,
                    artist = artist,
                    album = album,
                    albumId = albumId,
                    duration = duration,
                    size = size,
                    path = path,
                    year = year,
                    genre = genre,
                    isFavorite = false,
                    playCount = 0,
                    lastPlayedTimestamp = 0L,
                    dateAdded = System.currentTimeMillis()
                )
                songDao.upsertSongs(listOf(songEntity))

                crossRefs.add(
                    PlaylistSongCrossRef(
                        playlistId = newPlaylistId,
                        songId = id,
                        addedAt = System.currentTimeMillis()
                    )
                )
            }

            if (crossRefs.isNotEmpty()) {
                playlistDao.insertPlaylistSongCrossRefs(crossRefs)
            }
        }
    }

    private fun getFileNameFromUri(uri: Uri): String {
        val fileName = contentStreamProvider.getFileName(uri)
        if (fileName.isNullOrBlank()) {
            return "Imported Playlist"
        }
        return fileName.substringBeforeLast(".")
    }

    private fun findMatchingSong(
        m3uTrack: M3uTrack,
        songsByExactPath: Map<String, SongEntity>,
        songsByNormalizedPath: Map<String, SongEntity>,
        songsByFileName: Map<String, List<SongEntity>>,
        songsByTitleAndArtist: Map<String, SongEntity>,
        songsByTitle: Map<String, List<SongEntity>>,
        songsById: Map<Long, SongEntity>
    ): SongEntity? {
        songsByExactPath[m3uTrack.path]?.let { return it }

        val normPath = normalizePath(m3uTrack.path)
        songsByNormalizedPath[normPath]?.let { return it }

        val idFromUri = extractSongIdFromPathOrUri(m3uTrack.path)
        if (idFromUri != null) {
            songsById[idFromUri]?.let { return it }
        }

        val fileName = extractFileName(m3uTrack.path).lowercase()
        if (fileName.isNotBlank()) {
            val candidateSongs = songsByFileName[fileName]
            if (!candidateSongs.isNullOrEmpty()) {
                if (candidateSongs.size == 1) return candidateSongs.first()
                if (!m3uTrack.artist.isNullOrBlank() || !m3uTrack.title.isNullOrBlank()) {
                    val match = candidateSongs.find { song ->
                        (m3uTrack.artist.isNullOrBlank() || song.artist.equals(m3uTrack.artist, ignoreCase = true)) &&
                                (m3uTrack.title.isNullOrBlank() || song.title.equals(m3uTrack.title, ignoreCase = true))
                    }
                    if (match != null) return match
                }
                return candidateSongs.first()
            }
        }

        if (!m3uTrack.artist.isNullOrBlank() && !m3uTrack.title.isNullOrBlank()) {
            val key = "${m3uTrack.artist.trim().lowercase()}|${m3uTrack.title.trim().lowercase()}"
            songsByTitleAndArtist[key]?.let { return it }
        }

        if (!m3uTrack.title.isNullOrBlank()) {
            val candidateSongs = songsByTitle[m3uTrack.title.trim().lowercase()]
            if (!candidateSongs.isNullOrEmpty()) {
                if (!m3uTrack.artist.isNullOrBlank()) {
                    candidateSongs.find { it.artist.equals(m3uTrack.artist, ignoreCase = true) }?.let { return it }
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
