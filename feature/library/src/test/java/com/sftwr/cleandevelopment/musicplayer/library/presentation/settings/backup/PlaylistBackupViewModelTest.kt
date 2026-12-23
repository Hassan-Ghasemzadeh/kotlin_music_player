package com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.backup

import android.net.TestUri
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.ConflictMatchType
import com.sftwr.cleandevelopment.musicplayer.domain.model.CustomPlaylistBackupInfo
import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedPlaylist
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistImportAnalysis
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistImportConflict
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistRestoreResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AnalyzeCustomPlaylistsImportUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ExportCustomPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetCustomPlaylistsForBackupUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ImportCustomPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.backup.viewmodel.PlaylistBackupViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistBackupViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val backupInfoFlow = MutableStateFlow<List<CustomPlaylistBackupInfo>>(emptyList())
    private lateinit var fakeRepository: FakePlaylistRepository
    private lateinit var viewModel: PlaylistBackupViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakePlaylistRepository(backupInfoFlow)

        val getBackupUseCase = GetCustomPlaylistsForBackupUseCase(fakeRepository)
        val exportUseCase = ExportCustomPlaylistsUseCase(fakeRepository)
        val analyzeUseCase = AnalyzeCustomPlaylistsImportUseCase(fakeRepository)
        val importUseCase = ImportCustomPlaylistsUseCase(fakeRepository)

        viewModel = PlaylistBackupViewModel(
            getCustomPlaylistsForBackupUseCase = getBackupUseCase,
            exportCustomPlaylistsUseCase = exportUseCase,
            analyzeCustomPlaylistsImportUseCase = analyzeUseCase,
            importCustomPlaylistsUseCase = importUseCase,
            context = android.app.Application()
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `importPlaylists with conflicts sets conflictAnalysis in state`() = runTest {
        fakeRepository.analysisToReturn = PlaylistImportAnalysis(
            uri = "content://test/backup.m3u",
            totalPlaylistsInBackup = 1,
            conflicts = listOf(
                PlaylistImportConflict(
                    incomingPlaylist = ExportedPlaylist(name = "Rock Hits", createdAt = 1000L, tracks = emptyList()),
                    existingPlaylistId = 10L,
                    existingPlaylistName = "Rock Hits",
                    existingTrackCount = 5,
                    matchType = ConflictMatchType.NAME
                )
            ),
            nonConflictingPlaylists = emptyList()
        )

        val testUri = TestUri()
        viewModel.importPlaylists(testUri)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        val analysis = state.conflictAnalysis
        assertNotNull(analysis)
        assertTrue(analysis!!.hasConflicts)
        assertEquals("Rock Hits", analysis.conflicts.first().existingPlaylistName)
    }

    @Test
    fun `confirmRestore calls importCustomPlaylistsUseCase with chosen policy`() = runTest {
        fakeRepository.analysisToReturn = PlaylistImportAnalysis(
            uri = "content://test/backup.m3u",
            totalPlaylistsInBackup = 1,
            conflicts = listOf(
                PlaylistImportConflict(
                    incomingPlaylist = ExportedPlaylist(name = "Rock Hits", createdAt = 1000L, tracks = emptyList()),
                    existingPlaylistId = 10L,
                    existingPlaylistName = "Rock Hits",
                    existingTrackCount = 5,
                    matchType = ConflictMatchType.NAME
                )
            ),
            nonConflictingPlaylists = emptyList()
        )

        val testUri = TestUri()
        viewModel.importPlaylists(testUri)
        testScheduler.advanceUntilIdle()

        viewModel.setGlobalConflictPolicy(RestoreConflictPolicy.REPLACE)
        viewModel.confirmRestore()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.conflictAnalysis)
        assertEquals(RestoreConflictPolicy.REPLACE, fakeRepository.lastImportDefaultPolicy)
    }

    private class FakePlaylistRepository(
        private val backupInfoFlow: MutableStateFlow<List<CustomPlaylistBackupInfo>>
    ) : PlaylistRepository {
        var analysisToReturn = PlaylistImportAnalysis("", 0, emptyList(), emptyList())
        var lastImportDefaultPolicy: RestoreConflictPolicy? = null

        override fun getCustomPlaylistsForBackup(): Flow<List<CustomPlaylistBackupInfo>> = backupInfoFlow

        override suspend fun analyzeCustomPlaylistsImport(uri: Any): PlaylistImportAnalysis {
            return analysisToReturn
        }

        override suspend fun importCustomPlaylists(
            uri: Any,
            defaultPolicy: RestoreConflictPolicy,
            playlistPolicies: Map<String, RestoreConflictPolicy>
        ): PlaylistRestoreResult {
            lastImportDefaultPolicy = defaultPolicy
            return PlaylistRestoreResult(
                importedCount = 0,
                mergedCount = if (defaultPolicy == RestoreConflictPolicy.MERGE) 1 else 0,
                skippedCount = if (defaultPolicy == RestoreConflictPolicy.SKIP) 1 else 0,
                replacedCount = if (defaultPolicy == RestoreConflictPolicy.REPLACE) 1 else 0,
                totalTracksAdded = 0
            )
        }

        override fun getPlaylists(): Flow<List<Playlist>> = emptyFlow()
        override fun getPlaylistSongs(playlistId: Long, playlistType: PlaylistType): Flow<List<Song>> = emptyFlow()
        override suspend fun createCustomPlaylist(name: String, songIds: List<Long>): Long = 0L
        override suspend fun renameCustomPlaylist(playlistId: Long, name: String) {}
        override suspend fun deleteCustomPlaylist(playlistId: Long) {}
        override suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {}
        override suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {}
        override fun getFavoriteAlbums(): Flow<List<Album>> = emptyFlow()
        override fun getFavoriteArtists(): Flow<List<Artist>> = emptyFlow()
        override fun getFavoriteGenres(): Flow<List<GenreItem>> = emptyFlow()
        override suspend fun toggleFavorite(songId: Long, isFavorite: Boolean) {}
        override suspend fun toggleAlbumFavorite(albumId: Long, isFavorite: Boolean) {}
        override suspend fun toggleArtistFavorite(artistName: String, isFavorite: Boolean) {}
        override suspend fun toggleGenreFavorite(genreName: String, isFavorite: Boolean) {}
        override suspend fun recordSongPlayed(songId: Long) {}
        override suspend fun exportCustomPlaylists(playlistIds: List<Long>, uri: Any) {}
    }
}
