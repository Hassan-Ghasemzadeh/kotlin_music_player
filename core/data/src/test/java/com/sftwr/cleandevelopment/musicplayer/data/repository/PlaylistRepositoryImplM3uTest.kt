package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.net.TestUri
import android.net.Uri
import com.sftwr.cleandevelopment.musicplayer.data.model.AlbumQueryResult
import com.sftwr.cleandevelopment.musicplayer.data.model.ArtistQueryResult
import com.sftwr.cleandevelopment.musicplayer.data.model.CustomPlaylistWithCount
import com.sftwr.cleandevelopment.musicplayer.data.model.GenreWithCount
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistEntity
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistSongCrossRef
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity
import com.sftwr.cleandevelopment.musicplayer.data.source.ContentStreamProvider
import com.sftwr.cleandevelopment.musicplayer.data.source.local.PlaylistDao
import com.sftwr.cleandevelopment.musicplayer.data.source.local.SongDao
import com.sftwr.cleandevelopment.musicplayer.domain.model.ConflictMatchType
import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedPlaylist
import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedSong
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistBackupContainer
import com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicLong

class PlaylistRepositoryImplM3uTest {

    private lateinit var fakePlaylistDao: FakePlaylistDao
    private lateinit var fakeSongDao: FakeSongDao
    private lateinit var fakeContentStreamProvider: FakeContentStreamProvider
    private lateinit var repository: PlaylistRepositoryImpl

    @Before
    fun setUp() {
        fakeSongDao = FakeSongDao()
        fakePlaylistDao = FakePlaylistDao(fakeSongDao)
        fakeContentStreamProvider = FakeContentStreamProvider()
        val backupManager = PlaylistBackupManager(
            playlistDao = fakePlaylistDao,
            songDao = fakeSongDao,
            context = android.app.Application(),
            contentStreamProvider = fakeContentStreamProvider
        )
        repository = PlaylistRepositoryImpl(
            playlistDao = fakePlaylistDao,
            songDao = fakeSongDao,
            playlistBackupManager = backupManager,
            context = android.app.Application()
        )
    }

    @Test
    fun exportCustomPlaylists_exportsStandardM3uFormat() = runTest {
        val playlistId = fakePlaylistDao.insertPlaylist(PlaylistEntity(id = 1L, name = "My Rock List", createdAt = 1000L))
        val song1 = SongEntity(
            id = 101L,
            title = "Bohemian Rhapsody",
            artist = "Queen",
            album = "A Night at the Opera",
            albumId = 10L,
            duration = 354000L,
            size = 5000000L,
            path = "/storage/emulated/0/Music/Queen - Bohemian Rhapsody.mp3"
        )
        val song2 = SongEntity(
            id = 102L,
            title = "Back in Black",
            artist = "AC/DC",
            album = "Back in Black",
            albumId = 20L,
            duration = 255000L,
            size = 4000000L,
            path = "/storage/emulated/0/Music/ACDC - Back in Black.mp3"
        )
        fakeSongDao.upsertSongs(listOf(song1, song2))
        fakePlaylistDao.insertPlaylistSongCrossRefs(
            listOf(
                PlaylistSongCrossRef(playlistId = playlistId, songId = song1.id),
                PlaylistSongCrossRef(playlistId = playlistId, songId = song2.id)
            )
        )

        val testUri = TestUri("content://test/playlists_backup.m3u")
        repository.exportCustomPlaylists(listOf(playlistId), testUri)

        val outputBytes = fakeContentStreamProvider.fileDataMap[testUri]?.toByteArray()
        assertNotNull(outputBytes)

        val m3uText = String(outputBytes!!, Charsets.UTF_8)
        assertTrue(m3uText.contains("#EXTM3U"))
        assertTrue(m3uText.contains("#EXTPLAYLIST:My Rock List"))
        assertTrue(m3uText.contains("#EXTINF:354,Queen - Bohemian Rhapsody"))
        assertTrue(m3uText.contains("/storage/emulated/0/Music/Queen - Bohemian Rhapsody.mp3"))
        assertTrue(m3uText.contains("#EXTINF:255,AC/DC - Back in Black"))
        assertTrue(m3uText.contains("/storage/emulated/0/Music/ACDC - Back in Black.mp3"))
    }

    @Test
    fun importCustomPlaylists_standardM3u_matchesExistingSongsAndCreatesPlaylist() = runTest {
        val song1 = SongEntity(
            id = 101L,
            title = "Bohemian Rhapsody",
            artist = "Queen",
            album = "Opera",
            albumId = 10L,
            duration = 354000L,
            size = 5000000L,
            path = "/storage/emulated/0/Music/Queen - Bohemian Rhapsody.mp3"
        )
        val song2 = SongEntity(
            id = 102L,
            title = "Hotel California",
            artist = "Eagles",
            album = "Hotel California",
            albumId = 20L,
            duration = 390000L,
            size = 6000000L,
            path = "/storage/emulated/0/Music/Eagles - Hotel California.mp3"
        )
        fakeSongDao.upsertSongs(listOf(song1, song2))

        val m3uContent = """
            #EXTM3U
            #EXTPLAYLIST:Imported Favorites
            #EXTINF:354,Queen - Bohemian Rhapsody
            /storage/emulated/0/Music/Queen - Bohemian Rhapsody.mp3
            #EXTINF:390,Eagles - Hotel California
            /storage/emulated/0/Music/Eagles - Hotel California.mp3
        """.trimIndent()

        val testUri = TestUri("content://test/imported.m3u")
        val baos = ByteArrayOutputStream()
        baos.write(m3uContent.toByteArray(Charsets.UTF_8))
        fakeContentStreamProvider.fileDataMap[testUri] = baos

        repository.importCustomPlaylists(testUri)

        val importedPlaylists = fakePlaylistDao.getAllCustomPlaylistsOnce()
        assertEquals(1, importedPlaylists.size)
        assertEquals("Imported Favorites", importedPlaylists.first().name)

        val playlistSongs = fakePlaylistDao.getPlaylistSongsOnce(importedPlaylists.first().id)
        assertEquals(2, playlistSongs.size)
        assertTrue(playlistSongs.any { it.id == 101L })
        assertTrue(playlistSongs.any { it.id == 102L })
    }

    @Test
    fun importCustomPlaylists_m3uWithMissingTracks_skipsMissingTracksGracefully() = runTest {
        val song1 = SongEntity(
            id = 101L,
            title = "Bohemian Rhapsody",
            artist = "Queen",
            album = "Opera",
            albumId = 10L,
            duration = 354000L,
            size = 5000000L,
            path = "/storage/emulated/0/Music/Queen - Bohemian Rhapsody.mp3"
        )
        fakeSongDao.upsertSongs(listOf(song1))

        val m3uContent = """
            #EXTM3U
            #EXTPLAYLIST:Mixed Playlist
            #EXTINF:354,Queen - Bohemian Rhapsody
            /storage/emulated/0/Music/Queen - Bohemian Rhapsody.mp3
            #EXTINF:200,NonExistent Artist - NonExistent Song
            /storage/emulated/0/Music/missing_song_file_1234.mp3
        """.trimIndent()

        val testUri = TestUri("content://test/mixed.m3u")
        val baos = ByteArrayOutputStream()
        baos.write(m3uContent.toByteArray(Charsets.UTF_8))
        fakeContentStreamProvider.fileDataMap[testUri] = baos

        repository.importCustomPlaylists(testUri)

        val importedPlaylists = fakePlaylistDao.getAllCustomPlaylistsOnce()
        assertEquals(1, importedPlaylists.size)

        val playlistSongs = fakePlaylistDao.getPlaylistSongsOnce(importedPlaylists.first().id)
        assertEquals(1, playlistSongs.size)
        assertEquals(101L, playlistSongs.first().id)
    }

    @Test
    fun importCustomPlaylists_legacyJsonBackup_importsSuccessfully() = runTest {
        val jsonContainer = PlaylistBackupContainer(
            version = 1,
            exportedAt = 1000L,
            playlists = listOf(
                ExportedPlaylist(
                    name = "Legacy JSON Playlist",
                    createdAt = 1000L,
                    tracks = listOf(
                        ExportedSong(
                            id = 505L,
                            title = "Legacy Track",
                            artist = "Legacy Artist",
                            album = "Legacy Album",
                            albumId = 50L,
                            duration = 180000L,
                            size = 3000000L,
                            path = "/storage/Music/legacy.mp3"
                        )
                    )
                )
            )
        )

        val jsonString = Json.encodeToString(PlaylistBackupContainer.serializer(), jsonContainer)
        val testUri = TestUri("content://test/backup.json")
        val baos = ByteArrayOutputStream()
        baos.write(jsonString.toByteArray(Charsets.UTF_8))
        fakeContentStreamProvider.fileDataMap[testUri] = baos

        repository.importCustomPlaylists(testUri)

        val importedPlaylists = fakePlaylistDao.getAllCustomPlaylistsOnce()
        assertEquals(1, importedPlaylists.size)
        assertEquals("Legacy JSON Playlist", importedPlaylists.first().name)

        val playlistSongs = fakePlaylistDao.getPlaylistSongsOnce(importedPlaylists.first().id)
        assertEquals(1, playlistSongs.size)
        assertEquals(505L, playlistSongs.first().id)
        assertEquals("Legacy Track", playlistSongs.first().title)
    }

    @Test
    fun analyzeCustomPlaylistsImport_detectsConflictsByNormalizedNameAndUuid() = runTest {
        val existingId = fakePlaylistDao.insertPlaylist(
            PlaylistEntity(id = 10L, name = "Chill Vibes", uuid = "uuid-123")
        )
        val song1 = SongEntity(
            id = 1L, title = "Song A", artist = "Artist A", album = "Album A",
            albumId = 1L, duration = 180000L, size = 1000L, path = "/path/a.mp3"
        )
        fakeSongDao.upsertSongs(listOf(song1))
        fakePlaylistDao.insertPlaylistSongCrossRefs(listOf(PlaylistSongCrossRef(playlistId = existingId, songId = 1L)))

        val m3uContent = """
            #EXTM3U
            #EXTPLAYLIST:chill vibes
            #EXTPLAYLIST-UUID:uuid-123
            #EXTINF:180,Artist A - Song A
            /path/a.mp3

            #EXTPLAYLIST:Brand New List
            #EXTINF:180,Artist A - Song A
            /path/a.mp3
        """.trimIndent()

        val testUri = TestUri("content://test/conflict_check.m3u")
        val baos = ByteArrayOutputStream()
        baos.write(m3uContent.toByteArray(Charsets.UTF_8))
        fakeContentStreamProvider.fileDataMap[testUri] = baos

        val analysis = repository.analyzeCustomPlaylistsImport(testUri)

        assertEquals(2, analysis.totalPlaylistsInBackup)
        assertTrue(analysis.hasConflicts)
        assertEquals(1, analysis.conflicts.size)
        assertEquals("Chill Vibes", analysis.conflicts.first().existingPlaylistName)
        assertEquals(ConflictMatchType.UUID, analysis.conflicts.first().matchType)
        assertEquals(1, analysis.nonConflictingPlaylists.size)
        assertEquals("Brand New List", analysis.nonConflictingPlaylists.first().name)
    }

    @Test
    fun importCustomPlaylists_withSkipPolicy_doesNotModifyExistingPlaylist() = runTest {
        val existingId = fakePlaylistDao.insertPlaylist(PlaylistEntity(id = 10L, name = "Workout"))
        val song1 = SongEntity(
            id = 101L, title = "Push It", artist = "Salt-N-Pepa", album = "Album",
            albumId = 1L, duration = 200000L, size = 1000L, path = "/path/pushit.mp3"
        )
        fakeSongDao.upsertSongs(listOf(song1))
        fakePlaylistDao.insertPlaylistSongCrossRefs(listOf(PlaylistSongCrossRef(playlistId = existingId, songId = 101L)))

        val m3uContent = """
            #EXTM3U
            #EXTPLAYLIST:Workout
            #EXTINF:200,Salt-N-Pepa - Push It
            /path/pushit.mp3
        """.trimIndent()

        val testUri = TestUri("content://test/skip.m3u")
        val baos = ByteArrayOutputStream()
        baos.write(m3uContent.toByteArray(Charsets.UTF_8))
        fakeContentStreamProvider.fileDataMap[testUri] = baos

        val result = repository.importCustomPlaylists(
            uri = testUri,
            defaultPolicy = RestoreConflictPolicy.SKIP
        )

        assertEquals(1, result.skippedCount)
        assertEquals(0, result.mergedCount)
        assertEquals(0, result.importedCount)

        val playlists = fakePlaylistDao.getAllCustomPlaylistsOnce()
        assertEquals(1, playlists.size)
        assertEquals(1, fakePlaylistDao.getPlaylistSongsOnce(existingId).size)
    }

    @Test
    fun importCustomPlaylists_withMergePolicy_appendsMissingTracksAndIsIdempotent() = runTest {
        val existingId = fakePlaylistDao.insertPlaylist(PlaylistEntity(id = 10L, name = "Favorites"))
        val song1 = SongEntity(
            id = 101L, title = "Song One", artist = "Artist A", album = "Album A",
            albumId = 1L, duration = 180000L, size = 1000L, path = "/path/song1.mp3"
        )
        val song2 = SongEntity(
            id = 102L, title = "Song Two", artist = "Artist B", album = "Album B",
            albumId = 2L, duration = 210000L, size = 1000L, path = "/path/song2.mp3"
        )
        fakeSongDao.upsertSongs(listOf(song1, song2))
        fakePlaylistDao.insertPlaylistSongCrossRefs(listOf(PlaylistSongCrossRef(playlistId = existingId, songId = 101L)))

        val m3uContent = """
            #EXTM3U
            #EXTPLAYLIST:Favorites
            #EXTINF:180,Artist A - Song One
            /path/song1.mp3
            #EXTINF:210,Artist B - Song Two
            /path/song2.mp3
        """.trimIndent()

        val testUri = TestUri("content://test/merge.m3u")
        val baos = ByteArrayOutputStream()
        baos.write(m3uContent.toByteArray(Charsets.UTF_8))
        fakeContentStreamProvider.fileDataMap[testUri] = baos

        // First merge pass
        val result1 = repository.importCustomPlaylists(
            uri = testUri,
            defaultPolicy = RestoreConflictPolicy.MERGE
        )

        assertEquals(1, result1.mergedCount)
        assertEquals(1, result1.totalTracksAdded) // Only song2 added

        val songsAfterFirstMerge = fakePlaylistDao.getPlaylistSongsOnce(existingId)
        assertEquals(2, songsAfterFirstMerge.size)

        // Second merge pass (Idempotency test)
        val result2 = repository.importCustomPlaylists(
            uri = testUri,
            defaultPolicy = RestoreConflictPolicy.MERGE
        )

        assertEquals(1, result2.mergedCount)
        assertEquals(0, result2.totalTracksAdded) // 0 duplicates added!

        val songsAfterSecondMerge = fakePlaylistDao.getPlaylistSongsOnce(existingId)
        assertEquals(2, songsAfterSecondMerge.size)
    }

    @Test
    fun importCustomPlaylists_withReplacePolicy_overwritesExistingTracks() = runTest {
        val existingId = fakePlaylistDao.insertPlaylist(PlaylistEntity(id = 10L, name = "Pop Hits"))
        val oldSong = SongEntity(
            id = 99L, title = "Old Song", artist = "Old Artist", album = "Album",
            albumId = 1L, duration = 120000L, size = 1000L, path = "/path/old.mp3"
        )
        val newSong = SongEntity(
            id = 100L, title = "New Hit", artist = "New Star", album = "Album",
            albumId = 2L, duration = 180000L, size = 1000L, path = "/path/new.mp3"
        )
        fakeSongDao.upsertSongs(listOf(oldSong, newSong))
        fakePlaylistDao.insertPlaylistSongCrossRefs(listOf(PlaylistSongCrossRef(playlistId = existingId, songId = 99L)))

        val m3uContent = """
            #EXTM3U
            #EXTPLAYLIST:Pop Hits
            #EXTINF:180,New Star - New Hit
            /path/new.mp3
        """.trimIndent()

        val testUri = TestUri("content://test/replace.m3u")
        val baos = ByteArrayOutputStream()
        baos.write(m3uContent.toByteArray(Charsets.UTF_8))
        fakeContentStreamProvider.fileDataMap[testUri] = baos

        val result = repository.importCustomPlaylists(
            uri = testUri,
            defaultPolicy = RestoreConflictPolicy.REPLACE
        )

        assertEquals(1, result.replacedCount)

        val updatedSongs = fakePlaylistDao.getPlaylistSongsOnce(existingId)
        assertEquals(1, updatedSongs.size)
        assertEquals(100L, updatedSongs.first().id)
        assertEquals("New Hit", updatedSongs.first().title)
    }

    @Test
    fun importCustomPlaylists_withKeepBothPolicy_createsRenamedPlaylist() = runTest {
        fakePlaylistDao.insertPlaylist(PlaylistEntity(id = 10L, name = "Party Mix"))

        val song1 = SongEntity(
            id = 101L, title = "Dance Track", artist = "DJ", album = "Album",
            albumId = 1L, duration = 200000L, size = 1000L, path = "/path/dance.mp3"
        )
        fakeSongDao.upsertSongs(listOf(song1))

        val m3uContent = """
            #EXTM3U
            #EXTPLAYLIST:Party Mix
            #EXTINF:200,DJ - Dance Track
            /path/dance.mp3
        """.trimIndent()

        val testUri = TestUri("content://test/keep_both.m3u")
        val baos = ByteArrayOutputStream()
        baos.write(m3uContent.toByteArray(Charsets.UTF_8))
        fakeContentStreamProvider.fileDataMap[testUri] = baos

        val result = repository.importCustomPlaylists(
            uri = testUri,
            defaultPolicy = RestoreConflictPolicy.KEEP_BOTH
        )

        assertEquals(1, result.importedCount)

        val allPlaylists = fakePlaylistDao.getAllCustomPlaylistsOnce()
        assertEquals(2, allPlaylists.size)
        assertTrue(allPlaylists.any { it.name == "Party Mix" })
        assertTrue(allPlaylists.any { it.name == "Party Mix (Restored)" })
    }

    private class FakeContentStreamProvider : ContentStreamProvider {
        val fileDataMap = mutableMapOf<Uri, ByteArrayOutputStream>()
        val fileNamesMap = mutableMapOf<Uri, String>()

        override fun openInputStream(uri: Uri): InputStream? {
            val os = fileDataMap[uri] ?: return null
            return ByteArrayInputStream(os.toByteArray())
        }

        override fun openOutputStream(uri: Uri): OutputStream? {
            val os = ByteArrayOutputStream()
            fileDataMap[uri] = os
            return os
        }

        override fun getFileName(uri: Uri): String? {
            return fileNamesMap[uri] ?: uri.lastPathSegment
        }
    }

    private class FakePlaylistDao(private val songDao: FakeSongDao) : PlaylistDao {
        private val idGenerator = AtomicLong(1L)
        private val playlists = mutableListOf<PlaylistEntity>()
        private val crossRefs = mutableListOf<PlaylistSongCrossRef>()

        override fun getCustomPlaylistsWithCountFlow(): Flow<List<CustomPlaylistWithCount>> = emptyFlow()

        override suspend fun getPlaylistsByIds(playlistIds: List<Long>): List<PlaylistEntity> {
            return playlists.filter { it.id in playlistIds }
        }

        override suspend fun getPlaylistSongsOnce(playlistId: Long): List<SongEntity> {
            val songIds = crossRefs.filter { it.playlistId == playlistId }.map { it.songId }
            return songDao.getAllSongsOnce().filter { it.id in songIds }
        }

        override suspend fun getAllCustomPlaylistsOnce(): List<PlaylistEntity> {
            return playlists.toList()
        }

        override suspend fun insertPlaylist(playlist: PlaylistEntity): Long {
            val id = if (playlist.id > 0) playlist.id else idGenerator.getAndIncrement()
            val entity = playlist.copy(id = id)
            playlists.removeAll { it.id == id }
            playlists.add(entity)
            return id
        }

        override suspend fun updatePlaylist(playlist: PlaylistEntity) {
            playlists.removeAll { it.id == playlist.id }
            playlists.add(playlist)
        }

        override suspend fun renamePlaylist(playlistId: Long, name: String) {
            val index = playlists.indexOfFirst { it.id == playlistId }
            if (index != -1) {
                playlists[index] = playlists[index].copy(name = name)
            }
        }

        override suspend fun deletePlaylist(playlistId: Long) {
            playlists.removeAll { it.id == playlistId }
            crossRefs.removeAll { it.playlistId == playlistId }
        }

        override suspend fun insertPlaylistSongCrossRef(crossRef: PlaylistSongCrossRef) {
            crossRefs.add(crossRef)
        }

        override suspend fun insertPlaylistSongCrossRefs(crossRefs: List<PlaylistSongCrossRef>) {
            this.crossRefs.addAll(crossRefs)
        }

        override suspend fun deletePlaylistSongCrossRefsForPlaylist(playlistId: Long) {
            crossRefs.removeAll { it.playlistId == playlistId }
        }

        override suspend fun deletePlaylistSongCrossRef(playlistId: Long, songId: Long) {
            crossRefs.removeAll { it.playlistId == playlistId && it.songId == songId }
        }

        override fun getPlaylistSongCountFlow(playlistId: Long): Flow<Int> = emptyFlow()
        override fun getPlaylistSongsFlow(playlistId: Long): Flow<List<SongEntity>> = emptyFlow()
        override fun getRecentlyAddedSongsFlow(): Flow<List<SongEntity>> = emptyFlow()
        override fun getRecentlyAddedCountFlow(): Flow<Int> = emptyFlow()
        override fun getRecentlyPlayedSongsFlow(): Flow<List<SongEntity>> = emptyFlow()
        override fun getRecentlyPlayedCountFlow(): Flow<Int> = emptyFlow()
        override fun getMostPlayedSongsFlow(): Flow<List<SongEntity>> = emptyFlow()
        override fun getMostPlayedCountFlow(): Flow<Int> = emptyFlow()
        override fun getFavoriteSongsFlow(): Flow<List<SongEntity>> = emptyFlow()
        override fun getFavoriteCountFlow(): Flow<Int> = emptyFlow()
        override suspend fun setFavorite(songId: Long, isFavorite: Boolean) {}
        override suspend fun setAlbumFavorite(albumId: Long, isFavorite: Boolean) {}
        override suspend fun setArtistFavorite(artistName: String, isFavorite: Boolean) {}
        override suspend fun setGenreFavorite(genreName: String, isFavorite: Boolean) {}
        override suspend fun recordSongPlayed(songId: Long, timestamp: Long) {}
    }

    private class FakeSongDao : SongDao {
        private val songsMap = mutableMapOf<Long, SongEntity>()

        override fun getAllSongsFlow(): Flow<List<SongEntity>> = emptyFlow()

        override suspend fun getAllSongsOnce(): List<SongEntity> {
            return songsMap.values.toList()
        }

        override fun getAlbumsFlow(): Flow<List<AlbumQueryResult>> = emptyFlow()
        override fun getArtistsFlow(): Flow<List<ArtistQueryResult>> = emptyFlow()
        override fun getGenresWithCountFlow(): Flow<List<GenreWithCount>> = emptyFlow()
        override fun getAlbumSongsFlow(albumId: Long): Flow<List<SongEntity>> = emptyFlow()
        override fun getArtistSongsFlow(artistName: String): Flow<List<SongEntity>> = emptyFlow()
        override fun getGenreSongsFlow(genreName: String): Flow<List<SongEntity>> = emptyFlow()
        override fun getSongsByPathPatternFlow(pathPattern: String): Flow<List<SongEntity>> = emptyFlow()

        override suspend fun upsertSongs(songs: List<SongEntity>) {
            for (song in songs) {
                songsMap[song.id] = song
            }
        }

        override suspend fun deleteStaleSongs(activePaths: List<String>) {}
        override suspend fun deleteSongsByIds(songIds: List<Long>) {}
    }
}
