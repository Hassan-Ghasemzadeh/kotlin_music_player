package com.sftwr.cleandevelopment.musicplayer.domain.repository

import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.CustomPlaylistBackupInfo
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistImportAnalysis
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistRestoreResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import kotlinx.coroutines.flow.Flow

/**
 * Focused interface for custom playlist creation, deletion, and track management.
 */
interface PlaylistManagementRepository {
    fun getPlaylists(): Flow<List<Playlist>>
    fun getPlaylistSongs(playlistId: Long, playlistType: PlaylistType): Flow<List<Song>>
    suspend fun createCustomPlaylist(name: String, songIds: List<Long> = emptyList()): Long
    suspend fun renameCustomPlaylist(playlistId: Long, name: String)
    suspend fun deleteCustomPlaylist(playlistId: Long)
    suspend fun addSongToPlaylist(playlistId: Long, songId: Long)
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)
}

/**
 * Focused interface for retrieving and toggling favorites across tracks, albums, artists, and genres.
 */
interface FavoritesRepository {
    fun getFavoriteAlbums(): Flow<List<Album>>
    fun getFavoriteArtists(): Flow<List<Artist>>
    fun getFavoriteGenres(): Flow<List<GenreItem>>
    suspend fun toggleFavorite(songId: Long, isFavorite: Boolean)
    suspend fun toggleAlbumFavorite(albumId: Long, isFavorite: Boolean)
    suspend fun toggleArtistFavorite(artistName: String, isFavorite: Boolean)
    suspend fun toggleGenreFavorite(genreName: String, isFavorite: Boolean)
}

/**
 * Focused interface for play history recording and custom playlist backup/export/import.
 */
interface PlaylistBackupRepository {
    suspend fun recordSongPlayed(songId: Long)
    fun getCustomPlaylistsForBackup(): Flow<List<CustomPlaylistBackupInfo>>
    suspend fun exportCustomPlaylists(playlistIds: List<Long>, uri: Any)
    suspend fun analyzeCustomPlaylistsImport(uri: Any): PlaylistImportAnalysis
    suspend fun importCustomPlaylists(
        uri: Any,
        defaultPolicy: RestoreConflictPolicy = RestoreConflictPolicy.MERGE,
        playlistPolicies: Map<String, RestoreConflictPolicy> = emptyMap(),
        onProgress: ((current: Int, total: Int) -> Unit)? = null
    ): PlaylistRestoreResult
}

/**
 * Combined domain repository interface defining core playlist management operations.
 */
interface PlaylistRepository : PlaylistManagementRepository, FavoritesRepository, PlaylistBackupRepository
