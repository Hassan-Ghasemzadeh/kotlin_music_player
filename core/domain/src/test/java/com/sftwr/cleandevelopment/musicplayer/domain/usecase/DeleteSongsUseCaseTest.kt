package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.FolderItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteSongsUseCaseTest {

    private val fakeMusicRepository = object : MusicRepository {
        val deletedIds = mutableListOf<Long>()

        override fun getDeviceSongs(): Flow<List<Song>> = flowOf(emptyList())
        override suspend fun searchSongs(query: String): List<Song> = emptyList()
        override suspend fun syncWithDevice() {}

        override fun getAlbums(): Flow<List<Album>> = flowOf(emptyList())
        override fun getAlbumSongs(albumId: Long): Flow<List<Song>> = flowOf(emptyList())
        override fun getArtists(): Flow<List<Artist>> = flowOf(emptyList())
        override fun getArtistSongs(artistName: String): Flow<List<Song>> = flowOf(emptyList())
        override fun getArtistAlbums(artistName: String): Flow<List<Album>> = flowOf(emptyList())
        override fun getGenres(): Flow<List<GenreItem>> = flowOf(emptyList())
        override fun getGenreSongs(genreName: String): Flow<List<Song>> = flowOf(emptyList())
        override fun getFolders(): Flow<List<FolderItem>> = flowOf(emptyList())
        override fun getFolderSongs(folderPath: String): Flow<List<Song>> = flowOf(emptyList())

        override suspend fun deleteSong(songId: Long): DeleteResult {
            deletedIds.add(songId)
            return DeleteResult.Success
        }

        override suspend fun deleteSongs(songIds: List<Long>): DeleteResult {
            deletedIds.addAll(songIds)
            return DeleteResult.Success
        }

        override suspend fun updateSongTags(
            songId: Long,
            title: String,
            artist: String,
            album: String,
            year: String,
            genre: String
        ): UpdateTagResult = UpdateTagResult.Success
    }

    private val deleteSongsUseCase = DeleteSongsUseCase(fakeMusicRepository)

    @Test
    fun `invoke deletes list of song IDs and returns Success`() = runTest {
        val idsToDelete = listOf(101L, 102L, 103L)
        val result = deleteSongsUseCase(idsToDelete)

        assertEquals(idsToDelete, fakeMusicRepository.deletedIds)
        assertTrue(result is DeleteResult.Success)
    }
}
