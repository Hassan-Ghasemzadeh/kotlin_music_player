package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.Context
import com.sftwr.cleandevelopment.musicplayer.data.source.local.MediaDirectoryScanner
import com.sftwr.cleandevelopment.musicplayer.data.source.local.MediaScanMerger
import com.sftwr.cleandevelopment.musicplayer.data.source.local.MediaScannerEngine
import com.sftwr.cleandevelopment.musicplayer.data.source.local.SongDao
import com.sftwr.cleandevelopment.musicplayer.domain.model.ScanProgress
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MediaScanRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of [MediaScanRepository] orchestrating media scanning lifecycle,
 * directory discovery, MediaStore indexing, progress tracking, and database synchronization.
 */
@Singleton
class MediaScanRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val songDao: SongDao,
    private val settingsRepository: SettingsRepository
) : MediaScanRepository {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val _scanProgress = MutableStateFlow(ScanProgress())
    private var scanJob: Job? = null

    private val directoryScanner: MediaDirectoryScanner by lazy {
        MediaDirectoryScanner(context)
    }

    private val scannerEngine: MediaScannerEngine by lazy {
        MediaScannerEngine(context, settingsRepository)
    }

    private val scanMerger: MediaScanMerger by lazy {
        MediaScanMerger(songDao)
    }

    override fun getScanningProgress(): Flow<ScanProgress> = _scanProgress.asStateFlow()

    override suspend fun startScan() = withContext(Dispatchers.IO) {
        scanJob?.cancel()

        _scanProgress.update {
            ScanProgress(
                isScanning = true,
                currentPath = "Initializing media scan...",
                scannedCount = 0,
                isCompleted = false
            )
        }

        scanJob = scope.launch {
            try {
                performScan()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                _scanProgress.update {
                    ScanProgress(
                        isScanning = false,
                        currentPath = "",
                        scannedCount = it.scannedCount,
                        isCompleted = true
                    )
                }
            }
        }
    }

    override fun resetScanState() {
        scanJob?.cancel()
        _scanProgress.value = ScanProgress()
    }

    private suspend fun performScan() = withContext(Dispatchers.IO) {
        // 1. Scan storage directories and trigger MediaScanner Connection where applicable
        directoryScanner.scanDefaultDirectories { dirPath ->
            _scanProgress.update {
                it.copy(currentPath = dirPath)
            }
        }

        // 2. Query MediaStore for audio files and update scanning progress dynamically
        val mediaStoreSongs = scannerEngine.queryAndParseAudioFiles { parentFolder, scannedCount ->
            _scanProgress.update {
                it.copy(
                    currentPath = parentFolder,
                    scannedCount = scannedCount
                )
            }
        }

        // 3. Merge scanned MediaStore entries with existing Room DB records
        scanMerger.mergeAndSyncWithDatabase(mediaStoreSongs)

        delay(100) // Brief pause to complete final progress state cleanly

        // 4. Update scan progress state to completed
        _scanProgress.update {
            ScanProgress(
                isScanning = false,
                currentPath = "",
                scannedCount = mediaStoreSongs.size,
                isCompleted = true
            )
        }
    }
}
