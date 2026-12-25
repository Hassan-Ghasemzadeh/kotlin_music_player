package com.sftwr.cleandevelopment.musicplayer.domain.repository

import android.content.IntentSender
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.FolderItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import kotlinx.coroutines.flow.Flow

/**
 * Focused repository interface for querying device song lists and syncing media.
 */
interface SongQueryRepository {
    fun getDeviceSongs(): Flow<List<Song>>
    suspend fun searchSongs(query: String): List<Song>
    suspend fun syncWithDevice()
}

/**
 * Focused repository interface for browsing media categories (albums, artists, genres, folders).
 */
interface MediaCategoryRepository {
    fun getAlbums(): Flow<List<Album>>
    fun getAlbumSongs(albumId: Long): Flow<List<Song>>
    fun getArtists(): Flow<List<Artist>>
    fun getArtistSongs(artistName: String): Flow<List<Song>>
    fun getArtistAlbums(artistName: String): Flow<List<Album>>
    fun getGenres(): Flow<List<GenreItem>>
    fun getGenreSongs(genreName: String): Flow<List<Song>>
    fun getFolders(): Flow<List<FolderItem>>
    fun getFolderSongs(folderPath: String): Flow<List<Song>>
}

/**
 * Focused repository interface for mutating song file tags and deleting songs.
 */
interface SongMutationRepository {
    suspend fun deleteSong(songId: Long): DeleteResult
    suspend fun deleteSongs(songIds: List<Long>): DeleteResult = DeleteResult.Error
    suspend fun updateSongTags(
        songId: Long,
        title: String,
        artist: String,
        album: String,
        year: String,
        genre: String
    ): UpdateTagResult
}

/**
 * Combined domain repository interface defining core music data operations.
 */
interface MusicRepository : SongQueryRepository, MediaCategoryRepository, SongMutationRepository

/**
 * Represents the outcome of a song deletion operation.
 */
sealed interface DeleteResult {
    data object Success : DeleteResult
    data class RequiresPermission(val intentSender: IntentSender) : DeleteResult
    data object Error : DeleteResult
}

/**
 * Represents the outcome of an audio tag metadata update operation.
 */
sealed interface UpdateTagResult {
    data object Success : UpdateTagResult
    data class RequiresPermission(val intentSender: IntentSender) : UpdateTagResult
    data class Error(val message: String) : UpdateTagResult
}
