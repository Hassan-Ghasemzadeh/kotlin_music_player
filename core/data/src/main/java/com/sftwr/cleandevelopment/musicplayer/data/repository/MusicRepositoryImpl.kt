package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.sftwr.cleandevelopment.musicplayer.data.mapper.toDomain
import com.sftwr.cleandevelopment.musicplayer.data.source.local.MediaDirectoryScanner
import com.sftwr.cleandevelopment.musicplayer.data.source.local.MediaScanMerger
import com.sftwr.cleandevelopment.musicplayer.data.source.local.MediaStoreDataSource
import com.sftwr.cleandevelopment.musicplayer.data.source.local.SongDao
import com.sftwr.cleandevelopment.musicplayer.data.source.local.SongDeleter
import com.sftwr.cleandevelopment.musicplayer.data.source.local.SongTagManager
import com.sftwr.cleandevelopment.musicplayer.data.util.AudioTagEditor
import com.sftwr.cleandevelopment.musicplayer.data.util.getFolderName
import com.sftwr.cleandevelopment.musicplayer.data.util.getParentFolderPath
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.Folder
import com.sftwr.cleandevelopment.musicplayer.domain.model.FolderItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Genre
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of [MusicRepository] orchestrating data flow between local Room database,
 * device MediaStore data source, tag editor, and folder/tag operations.
 */
@Singleton
class MusicRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val audioTagEditor: AudioTagEditor,
    private val songDao: SongDao,
    private val settingsRepository: SettingsRepository? = null
) : MusicRepository {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val syncMutex = Mutex()
    @Volatile private var isSyncPending = false
    private var observerJob: Job? = null
    private var mediaObserver: ContentObserver? = null

    private val directoryScanner: MediaDirectoryScanner by lazy {
        MediaDirectoryScanner(context)
    }

    private val mediaStoreDataSource: MediaStoreDataSource by lazy {
        MediaStoreDataSource(context, settingsRepository)
    }

    private val scanMerger: MediaScanMerger by lazy {
        MediaScanMerger(songDao)
    }

    private val songTagManager: SongTagManager by lazy {
        SongTagManager(context, audioTagEditor, songDao)
    }

    private val songDeleter: SongDeleter by lazy {
        SongDeleter(context)
    }

    init {
        registerMediaStoreObserver()
    }

    private fun registerMediaStoreObserver() {
        try {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    scheduleDebouncedSync()
                }
            }
            context.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer
            )
            mediaObserver = observer
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun scheduleDebouncedSync() {
        observerJob?.cancel()
        observerJob = scope.launch {
            delay(500L)
            syncWithDevice()
        }
    }

    /**
     * Returns a reactive Flow from the local database cache for instant UI loading.
     */
    override fun getDeviceSongs(): Flow<List<Song>> {
        return songDao.getAllSongsFlow()
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(Dispatchers.IO)
    }

    override fun getAlbums(): Flow<List<Album>> {
        return songDao.getAlbumsFlow()
            .map { results ->
                results.map { result ->
                    Album(
                        albumId = result.albumId,
                        title = result.title.ifBlank { "Unknown Album" },
                        artist = result.artist.ifBlank { "Unknown Artist" },
                        trackCount = result.trackCount,
                        albumArtUri = "content://media/external/audio/albumart/${result.albumId}",
                        isFavorite = result.isFavorite
                    )
                }
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getAlbumSongs(albumId: Long): Flow<List<Song>> {
        return songDao.getAlbumSongsFlow(albumId)
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(Dispatchers.IO)
    }

    override fun getArtists(): Flow<List<Artist>> {
        return songDao.getArtistsFlow()
            .map { results ->
                results.map { result ->
                    Artist(
                        name = result.name.ifBlank { "Unknown Artist" },
                        trackCount = result.trackCount,
                        albumCount = result.albumCount,
                        artistArtUri = if (result.albumId > 0) "content://media/external/audio/albumart/${result.albumId}" else null,
                        isFavorite = result.isFavorite
                    )
                }
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getArtistSongs(artistName: String): Flow<List<Song>> {
        return songDao.getArtistSongsFlow(artistName)
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(Dispatchers.IO)
    }

    override fun getArtistAlbums(artistName: String): Flow<List<Album>> {
        return songDao.getArtistSongsFlow(artistName)
            .map { entities ->
                entities.groupBy { it.albumId }
                    .map { (albumId, songEntities) ->
                        val first = songEntities.first()
                        val isFav = songEntities.isNotEmpty() && songEntities.all { it.isFavorite }
                        Album(
                            albumId = albumId,
                            title = first.album.ifBlank { "Unknown Album" },
                            artist = first.artist.ifBlank { "Unknown Artist" },
                            trackCount = songEntities.size,
                            albumArtUri = "content://media/external/audio/albumart/$albumId",
                            isFavorite = isFav
                        )
                    }
                    .sortedBy { it.title }
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getGenres(): Flow<List<GenreItem>> {
        return songDao.getGenresWithCountFlow()
            .map { results ->
                results.map { result ->
                    Genre(
                        name = result.genre.ifBlank { "Unknown Genre" },
                        trackCount = result.trackCount
                    )
                }
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getGenreSongs(genreName: String): Flow<List<Song>> {
        return songDao.getGenreSongsFlow(genreName)
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(Dispatchers.IO)
    }

    override fun getFolders(): Flow<List<FolderItem>> {
        return songDao.getAllSongsFlow()
            .map { entities ->
                entities.groupBy { getParentFolderPath(it.path) }
                    .filterKeys { it.isNotEmpty() }
                    .map { (folderPath, songEntities) ->
                        Folder(
                            path = folderPath,
                            name = getFolderName(folderPath),
                            trackCount = songEntities.size
                        )
                    }
                    .sortedBy { it.name }
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getFolderSongs(folderPath: String): Flow<List<Song>> {
        val pattern = if (folderPath.endsWith("/")) "${folderPath}%" else "${folderPath}/%"
        return songDao.getSongsByPathPatternFlow(pattern)
            .map { entities ->
                entities.filter { getParentFolderPath(it.path) == folderPath }
                    .map { it.toDomain() }
            }
            .flowOn(Dispatchers.IO)
    }

    /**
     * Performs a background sync between device MediaStore and local Room database.
     */
    override suspend fun syncWithDevice() = withContext(Dispatchers.IO) {
        if (!syncMutex.tryLock()) {
            isSyncPending = true
            return@withContext
        }
        try {
            do {
                isSyncPending = false
                performSyncInternal()
            } while (isSyncPending)
        } finally {
            syncMutex.unlock()
        }
    }

    private suspend fun performSyncInternal() {
        try {
            runCatching {
                directoryScanner.scanDefaultDirectories {}
            }
            val deviceEntities = mediaStoreDataSource.fetchSongsFromMediaStore()
            scanMerger.mergeAndSyncWithDatabase(deviceEntities)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Performs a filtered search on MediaStore based on title or artist query matching.
     */
    override suspend fun searchSongs(query: String): List<Song> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val songEntities = mediaStoreDataSource.searchSongsFromMediaStore(query)
        songEntities.map { it.toDomain() }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    override suspend fun deleteSong(songId: Long): DeleteResult {
        return songDeleter.deleteSong(songId) { syncWithDevice() }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    override suspend fun updateSongTags(
        songId: Long,
        title: String,
        artist: String,
        album: String,
        year: String,
        genre: String
    ): UpdateTagResult {
        return songTagManager.updateSongTags(
            songId = songId,
            title = title,
            artist = artist,
            album = album,
            year = year,
            genre = genre
        )
    }
}
