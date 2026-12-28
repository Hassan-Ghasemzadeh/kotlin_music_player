package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistEntity
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistSongCrossRef
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity
import com.sftwr.cleandevelopment.musicplayer.data.source.local.PlaylistDao
import com.sftwr.cleandevelopment.musicplayer.data.source.local.SongDao
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.CustomPlaylistBackupInfo
import com.sftwr.cleandevelopment.musicplayer.domain.model.Genre
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistImportAnalysis
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistRestoreResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class PlaylistRepositoryImpl @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val songDao: SongDao,
    private val playlistBackupManager: PlaylistBackupManager,
    @param:ApplicationContext private val context: Context,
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
        return songDao.getAlbumsFlow()
            .map { albumEntities ->
                albumEntities.filter { it.isFavorite }.map { entity ->
                    Album(
                        albumId = entity.albumId,
                        title = entity.title,
                        artist = entity.artist,
                        trackCount = entity.trackCount,
                        albumArtUri = null,
                        isFavorite = true
                    )
                }
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getFavoriteArtists(): Flow<List<Artist>> {
        return songDao.getArtistsFlow()
            .map { artistEntities ->
                artistEntities.filter { it.isFavorite }.map { entity ->
                    Artist(
                        name = entity.name,
                        trackCount = entity.trackCount,
                        albumCount = entity.albumCount,
                        artistArtUri = null,
                        isFavorite = true
                    )
                }
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getFavoriteGenres(): Flow<List<GenreItem>> {
        return playlistDao.getFavoriteSongsFlow()
            .map { songs ->
                songs.groupBy { it.genre.ifBlank { "Unknown Genre" } }
                    .map { (genreName, genreSongs) ->
                        Genre(
                            name = genreName,
                            trackCount = genreSongs.size
                        )
                    }
            }
            .flowOn(Dispatchers.IO)
    }

    override suspend fun createCustomPlaylist(name: String, songIds: List<Long>): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val playlistEntity = PlaylistEntity(name = name, createdAt = now)
        val playlistId = playlistDao.insertPlaylist(playlistEntity)

        if (songIds.isNotEmpty()) {
            val crossRefs = songIds.distinct().map { songId ->
                PlaylistSongCrossRef(playlistId = playlistId, songId = songId, addedAt = now)
            }
            playlistDao.insertPlaylistSongCrossRefs(crossRefs)
        }

        playlistId
    }

    override suspend fun renameCustomPlaylist(playlistId: Long, name: String) = withContext(Dispatchers.IO) {
        playlistDao.renamePlaylist(playlistId, name)
    }

    override suspend fun deleteCustomPlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylist(playlistId)
    }

    override suspend fun addSongToPlaylist(playlistId: Long, songId: Long) = withContext(Dispatchers.IO) {
        val crossRef = PlaylistSongCrossRef(
            playlistId = playlistId,
            songId = songId,
            addedAt = System.currentTimeMillis()
        )
        playlistDao.insertPlaylistSongCrossRefs(listOf(crossRef))
    }

    override suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylistSongCrossRef(playlistId, songId)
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
        val now = System.currentTimeMillis()
        playlistDao.recordSongPlayed(songId, now)
    }

    override fun getCustomPlaylistsForBackup(): Flow<List<CustomPlaylistBackupInfo>> {
        return playlistDao.getCustomPlaylistsWithCountFlow()
            .map { customs ->
                customs.map { custom ->
                    CustomPlaylistBackupInfo(
                        id = custom.id,
                        name = custom.name,
                        trackCount = custom.trackCount,
                        createdAt = custom.createdAt
                    )
                }
            }
            .flowOn(Dispatchers.IO)
    }

    override suspend fun exportCustomPlaylists(playlistIds: List<Long>, uri: Any) {
        playlistBackupManager.exportCustomPlaylists(playlistIds, uri)
    }

    override suspend fun analyzeCustomPlaylistsImport(uri: Any): PlaylistImportAnalysis {
        return playlistBackupManager.analyzeCustomPlaylistsImport(uri)
    }

    override suspend fun importCustomPlaylists(
        uri: Any,
        defaultPolicy: RestoreConflictPolicy,
        playlistPolicies: Map<String, RestoreConflictPolicy>,
        onProgress: ((current: Int, total: Int) -> Unit)?
    ): PlaylistRestoreResult {
        return playlistBackupManager.importCustomPlaylists(uri, defaultPolicy, playlistPolicies, onProgress)
    }
}

private fun SongEntity.toDomain() = Song(
    id = id,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString(),
    albumArtUri = null,
    duration = duration,
    size = size,
    path = path,
    year = year,
    genre = genre,
    isFavorite = isFavorite,
    dateAdded = dateAdded
)
