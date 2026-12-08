package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistEntity
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistSongCrossRef
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity
import com.sftwr.cleandevelopment.musicplayer.data.source.local.PlaylistDao
import com.sftwr.cleandevelopment.musicplayer.data.source.local.SongDao
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.CustomPlaylistBackupInfo
import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedPlaylist
import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedSong
import com.sftwr.cleandevelopment.musicplayer.domain.model.Genre
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistBackupContainer
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.data.source.ContentStreamProvider
import com.sftwr.cleandevelopment.musicplayer.data.source.DefaultContentStreamProvider
import com.sftwr.cleandevelopment.musicplayer.data.util.M3uPlaylistParser
import com.sftwr.cleandevelopment.musicplayer.data.util.M3uTrack
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject

class PlaylistRepositoryImpl @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val songDao: SongDao,
    @param:ApplicationContext private val context: Context,
    private val contentStreamProvider: ContentStreamProvider = DefaultContentStreamProvider(context)
) : PlaylistRepository {

    override fun getPlaylists(): Flow<List<Playlist>> {
        val recentlyAddedCount = playlistDao.getRecentlyAddedCountFlow()
        val recentlyPlayedCount = playlistDao.getRecentlyPlayedCountFlow()
        val mostPlayedCount = playlistDao.getMostPlayedCountFlow()
        val favoriteCount = playlistDao.getFavoriteCountFlow()
        val customPlaylists = playlistDao.getCustomPlaylistsWithCountFlow()

        return combine(
            recentlyAddedCount,
            recentlyPlayedCount,
            mostPlayedCount,
            favoriteCount,
            customPlaylists
        ) { recAdded, recPlayed, mostPlayed, favorites, customs ->
            val defaultPlaylists = listOf(
                Playlist.Default(
                    id = -1L,
                    name = "Recently Added",
                    trackCount = recAdded,
                    type = PlaylistType.RECENTLY_ADDED
                ),
                Playlist.Default(
                    id = -2L,
                    name = "Recently Played",
                    trackCount = recPlayed,
                    type = PlaylistType.RECENTLY_PLAYED
                ),
                Playlist.Default(
                    id = -3L,
                    name = "Most Played",
                    trackCount = mostPlayed,
                    type = PlaylistType.MOST_PLAYED
                ),
                Playlist.Default(
                    id = -4L,
                    name = "Favorite Tracks",
                    trackCount = favorites,
                    type = PlaylistType.FAVORITES
                )
            )

            val customDomainPlaylists = customs.map { custom ->
                Playlist.Custom(
                    id = custom.id,
                    name = custom.name,
                    trackCount = custom.trackCount,
                    createdAt = custom.createdAt
                )
            }

            defaultPlaylists + customDomainPlaylists
        }.flowOn(Dispatchers.IO)
    }

    override fun getPlaylistSongs(playlistId: Long, playlistType: PlaylistType): Flow<List<Song>> {
        val entityFlow = when (playlistType) {
            PlaylistType.RECENTLY_ADDED -> playlistDao.getRecentlyAddedSongsFlow()
            PlaylistType.RECENTLY_PLAYED -> playlistDao.getRecentlyPlayedSongsFlow()
            PlaylistType.MOST_PLAYED -> playlistDao.getMostPlayedSongsFlow()
            PlaylistType.FAVORITES -> playlistDao.getFavoriteSongsFlow()
            PlaylistType.CUSTOM -> playlistDao.getPlaylistSongsFlow(playlistId)
        }
        return entityFlow.map { entities ->
            entities.map { it.toDomain() }
        }.flowOn(Dispatchers.IO)
    }

    override fun getFavoriteAlbums(): Flow<List<Album>> {
        return songDao.getAllSongsFlow()
            .map { entities ->
                entities.groupBy { it.albumId }
                    .filter { (_, songEntities) ->
                        songEntities.isNotEmpty() && songEntities.all { it.isFavorite }
                    }
                    .map { (albumId, songEntities) ->
                        val first = songEntities.first()
                        Album(
                            albumId = albumId,
                            title = first.album.ifBlank { "Unknown Album" },
                            artist = first.artist.ifBlank { "Unknown Artist" },
                            trackCount = songEntities.size,
                            albumArtUri = "content://media/external/audio/albumart/$albumId",
                            isFavorite = true
                        )
                    }
                    .sortedBy { it.title }
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getFavoriteArtists(): Flow<List<Artist>> {
        return songDao.getAllSongsFlow()
            .map { entities ->
                entities.groupBy { it.artist.ifBlank { "Unknown Artist" } }
                    .filter { (_, songEntities) ->
                        songEntities.isNotEmpty() && songEntities.all { it.isFavorite }
                    }
                    .map { (artistName, songEntities) ->
                        val first = songEntities.first()
                        val albumCount = songEntities.map { it.albumId }.distinct().size
                        Artist(
                            name = artistName,
                            trackCount = songEntities.size,
                            albumCount = albumCount,
                            artistArtUri = if (first.albumId > 0) "content://media/external/audio/albumart/${first.albumId}" else null,
                            isFavorite = true
                        )
                    }
                    .sortedBy { it.name }
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getFavoriteGenres(): Flow<List<GenreItem>> {
        return songDao.getAllSongsFlow()
            .map { entities ->
                entities.groupBy { it.genre.ifBlank { "Unknown Genre" } }
                    .filter { (_, songEntities) ->
                        songEntities.isNotEmpty() && songEntities.all { it.isFavorite }
                    }
                    .map { (genreName, songEntities) ->
                        Genre(
                            name = genreName,
                            trackCount = songEntities.size
                        )
                    }
                    .sortedBy { it.name }
            }
            .flowOn(Dispatchers.IO)
    }

    override suspend fun createCustomPlaylist(name: String, songIds: List<Long>): Long = withContext(Dispatchers.IO) {
        val entity = PlaylistEntity(name = name)
        val playlistId = playlistDao.insertPlaylist(entity)
        if (songIds.isNotEmpty()) {
            val crossRefs = songIds.map { songId ->
                PlaylistSongCrossRef(playlistId = playlistId, songId = songId)
            }
            playlistDao.insertPlaylistSongCrossRefs(crossRefs)
        }
        playlistId
    }

    override suspend fun deleteCustomPlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylist(playlistId)
    }

    override suspend fun addSongToPlaylist(playlistId: Long, songId: Long) = withContext(Dispatchers.IO) {
        val crossRef = PlaylistSongCrossRef(playlistId = playlistId, songId = songId)
        playlistDao.insertPlaylistSongCrossRef(crossRef)
    }

    override suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylistSongCrossRef(playlistId = playlistId, songId = songId)
    }

    override suspend fun toggleFavorite(songId: Long, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        playlistDao.setFavorite(songId, isFavorite)
    }

    override suspend fun toggleAlbumFavorite(albumId: Long, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        playlistDao.setAlbumFavorite(albumId, isFavorite)
    }

    override suspend fun toggleArtistFavorite(artistName: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        playlistDao.setArtistFavorite(artistName, isFavorite)
    }

    override suspend fun toggleGenreFavorite(genreName: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        playlistDao.setGenreFavorite(genreName, isFavorite)
    }

    override suspend fun recordSongPlayed(songId: Long) = withContext(Dispatchers.IO) {
        playlistDao.recordSongPlayed(songId)
    }

    override fun getCustomPlaylistsForBackup(): Flow<List<CustomPlaylistBackupInfo>> {
        return playlistDao.getCustomPlaylistsWithCountFlow()
            .map { list ->
                list.map {
                    CustomPlaylistBackupInfo(
                        id = it.id,
                        name = it.name,
                        trackCount = it.trackCount,
                        createdAt = it.createdAt
                    )
                }
            }
            .flowOn(Dispatchers.IO)
    }

    override suspend fun exportCustomPlaylists(playlistIds: List<Long>, uri: Uri) = withContext(Dispatchers.IO) {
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

    private val containerJson = Json { ignoreUnknownKeys = true }

    override suspend fun importCustomPlaylists(uri: Uri) = withContext(Dispatchers.IO) {
        val content = contentStreamProvider.openInputStream(uri)?.use { inputStream ->
            inputStream.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IllegalStateException("Unable to open input stream for URI: $uri")

        val trimmedContent = content.trim()

        // Check for legacy JSON backup format for backward compatibility
        if (trimmedContent.startsWith("{") || trimmedContent.contains("\"playlists\":")) {
            val legacyImportResult = runCatching {
                val container = containerJson.decodeFromString<PlaylistBackupContainer>(trimmedContent)
                importJsonPlaylists(container)
            }
            if (legacyImportResult.isSuccess) {
                return@withContext
            }
        }

        // Standard M3U Import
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
                    val file = java.io.File(rawPath)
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
        // 1. Exact path match
        songsByExactPath[m3uTrack.path]?.let { return it }

        // 2. Normalized path match
        val normPath = normalizePath(m3uTrack.path)
        songsByNormalizedPath[normPath]?.let { return it }

        // 3. ID / Content URI match
        val idFromUri = extractSongIdFromPathOrUri(m3uTrack.path)
        if (idFromUri != null) {
            songsById[idFromUri]?.let { return it }
        }

        // 4. Filename match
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

        // 5. Title & Artist match
        if (!m3uTrack.artist.isNullOrBlank() && !m3uTrack.title.isNullOrBlank()) {
            val key = "${m3uTrack.artist.trim().lowercase()}|${m3uTrack.title.trim().lowercase()}"
            songsByTitleAndArtist[key]?.let { return it }
        }

        // 6. Title match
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

private fun SongEntity.toDomain() = Song(
    id = id,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
    albumArtUri = null,
    duration = duration,
    size = size,
    path = path,
    year = year,
    genre = genre,
    isFavorite = isFavorite,
    playCount = playCount,
    lastPlayedTimestamp = lastPlayedTimestamp,
    dateAdded = dateAdded
)
