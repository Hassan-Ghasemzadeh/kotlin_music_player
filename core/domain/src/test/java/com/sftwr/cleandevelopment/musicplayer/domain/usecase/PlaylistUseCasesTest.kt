package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.CustomPlaylistBackupInfo
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PlaylistUseCasesTest {

    private var renamedId: Long? = null
    private var renamedName: String? = null
    private var deletedId: Long? = null

    private val fakeRepository = object : PlaylistRepository {
        override fun getPlaylists(): Flow<List<Playlist>> = flowOf(emptyList())
        override fun getPlaylistSongs(playlistId: Long, playlistType: PlaylistType): Flow<List<Song>> {
            return if (playlistId == 10L) {
                flowOf(
                    listOf(
                        Song(
                            id = 1L,
                            title = "Track A",
                            artist = "Artist A",
                            album = "Album A",
                            albumId = 100L,
                            contentUri = "content://media/external/audio/media/1",
                            duration = 180000L
                        ),
                        Song(
                            id = 2L,
                            title = "Track B",
                            artist = "Artist B",
                            album = "Album B",
                            albumId = 101L,
                            contentUri = "content://media/external/audio/media/2",
                            duration = 200000L
                        )
                    )
                )
            } else {
                flowOf(emptyList())
            }
        }
        override fun getFavoriteAlbums(): Flow<List<Album>> = flowOf(emptyList())
        override fun getFavoriteArtists(): Flow<List<Artist>> = flowOf(emptyList())
        override fun getFavoriteGenres(): Flow<List<GenreItem>> = flowOf(emptyList())
        override suspend fun createCustomPlaylist(name: String, songIds: List<Long>): Long = 1L
        override suspend fun renameCustomPlaylist(playlistId: Long, name: String) {
            renamedId = playlistId
            renamedName = name
        }
        override suspend fun deleteCustomPlaylist(playlistId: Long) {
            deletedId = playlistId
        }
        override suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {}
        override suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {}
        override suspend fun toggleFavorite(songId: Long, isFavorite: Boolean) {}
        override suspend fun toggleAlbumFavorite(albumId: Long, isFavorite: Boolean) {}
        override suspend fun toggleArtistFavorite(artistName: String, isFavorite: Boolean) {}
        override suspend fun toggleGenreFavorite(genreName: String, isFavorite: Boolean) {}
        override suspend fun recordSongPlayed(songId: Long) {}
        override fun getCustomPlaylistsForBackup(): Flow<List<CustomPlaylistBackupInfo>> = flowOf(emptyList())
        override suspend fun exportCustomPlaylists(playlistIds: List<Long>, uri: Any) {}
        override suspend fun analyzeCustomPlaylistsImport(uri: Any) = error("N/A")
        override suspend fun importCustomPlaylists(
            uri: Any,
            defaultPolicy: com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy,
            playlistPolicies: Map<String, com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy>,
            onProgress: ((current: Int, total: Int) -> Unit)?
        ) = com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistRestoreResult()
    }

    private lateinit var renameUseCase: RenamePlaylistUseCase
    private lateinit var deleteUseCase: DeletePlaylistUseCase
    private lateinit var playUseCase: PlayPlaylistUseCase
    private lateinit var shareUseCase: SharePlaylistUseCase

    @Before
    fun setUp() {
        renamedId = null
        renamedName = null
        deletedId = null
        renameUseCase = RenamePlaylistUseCase(fakeRepository)
        deleteUseCase = DeletePlaylistUseCase(fakeRepository)
        playUseCase = PlayPlaylistUseCase(fakeRepository)
        shareUseCase = SharePlaylistUseCase(fakeRepository)
    }

    @Test
    fun renamePlaylist_rejectsSmartPlaylist() = runTest {
        val smartPlaylist = Playlist.Default(id = -1L, name = "Recently Added", trackCount = 5, type = PlaylistType.RECENTLY_ADDED)
        val result = renameUseCase(smartPlaylist, "New Name")

        assertTrue(result.isFailure)
        assertEquals("Cannot rename system or smart playlists", result.exceptionOrNull()?.message)
    }

    @Test
    fun renamePlaylist_validatesEmptyName() = runTest {
        val customPlaylist = Playlist.Custom(id = 10L, name = "Old Name", trackCount = 1)
        val result = renameUseCase(customPlaylist, "   ")

        assertTrue(result.isFailure)
        assertEquals("Playlist name cannot be empty", result.exceptionOrNull()?.message)
    }

    @Test
    fun renamePlaylist_succeedsForCustomPlaylist() = runTest {
        val customPlaylist = Playlist.Custom(id = 10L, name = "Old Name", trackCount = 1)
        val result = renameUseCase(customPlaylist, "  New Name  ")

        assertTrue(result.isSuccess)
        assertEquals(10L, renamedId)
        assertEquals("New Name", renamedName)
    }

    @Test
    fun deletePlaylist_rejectsSmartPlaylist() = runTest {
        val smartPlaylist = Playlist.Default(id = -1L, name = "Favorites", trackCount = 5, type = PlaylistType.FAVORITES)
        val result = deleteUseCase(smartPlaylist)

        assertTrue(result.isFailure)
        assertEquals("Cannot delete system or smart playlists", result.exceptionOrNull()?.message)
    }

    @Test
    fun deletePlaylist_succeedsForCustomPlaylist() = runTest {
        val customPlaylist = Playlist.Custom(id = 10L, name = "Workout", trackCount = 2)
        val result = deleteUseCase(customPlaylist)

        assertTrue(result.isSuccess)
        assertEquals(10L, deletedId)
    }

    @Test
    fun playPlaylist_rejectsEmptyPlaylist() = runTest {
        val emptyPlaylist = Playlist.Custom(id = 5L, name = "Empty", trackCount = 0)
        val result = playUseCase(emptyPlaylist)

        assertTrue(result.isFailure)
        assertEquals("Playlist is empty", result.exceptionOrNull()?.message)
    }

    @Test
    fun sharePlaylist_rejectsEmptyPlaylist() = runTest {
        val emptyPlaylist = Playlist.Custom(id = 5L, name = "Empty", trackCount = 0)
        val result = shareUseCase(emptyPlaylist)

        assertTrue(result.isFailure)
        assertEquals("Cannot share an empty playlist", result.exceptionOrNull()?.message)
    }

    @Test
    fun sharePlaylist_rejectsDynamicSystemPlaylists() = runTest {
        val recentlyAdded = Playlist.Default(id = -1L, name = "Recently Added", trackCount = 10, type = PlaylistType.RECENTLY_ADDED)
        val result = shareUseCase(recentlyAdded)

        assertTrue(result.isFailure)
        assertEquals("Cannot share dynamic system playlists", result.exceptionOrNull()?.message)
    }

    @Test
    fun sharePlaylist_resolvesAudioUrisForNonEmptyPlaylist() = runTest {
        val customPlaylist = Playlist.Custom(id = 10L, name = "Rock Hits", trackCount = 2)
        val result = shareUseCase(customPlaylist)

        assertTrue(result.isSuccess)
        val payload = result.getOrNull()
        assertEquals("Rock Hits", payload?.title)
        assertEquals(
            listOf(
                "content://media/external/audio/media/1",
                "content://media/external/audio/media/2"
            ),
            payload?.uris
        )
        assertEquals(0, payload?.skippedCount)
        assertEquals(2, payload?.totalCount)
    }
}
