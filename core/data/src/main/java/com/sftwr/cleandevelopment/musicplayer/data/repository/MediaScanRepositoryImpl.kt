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

    override suspend fun startScan(
        targetFolderPath: String?,
        isMinDurationFilterEnabled: Boolean,
        minDurationSeconds: Int,
        isMinSizeFilterEnabled: Boolean,
        minSizeKb: Int,
        excludeRingtones: Boolean
    ) = withContext(Dispatchers.IO) {
        scanJob?.cancel()

        _scanProgress.update {
            ScanProgress(
                isScanning = true,
                isSaving = false,
                currentPath = "Initializing media scan...",
                scannedCount = 0,
                totalScanned = 0,
                addedCount = 0,
                filteredCount = 0,
                isCompleted = false
            )
        }

        scanJob = scope.launch {
            try {
                performScan(
                    targetFolderPath = targetFolderPath,
                    isMinDurationFilterEnabled = isMinDurationFilterEnabled,
                    minDurationSeconds = minDurationSeconds,
                    isMinSizeFilterEnabled = isMinSizeFilterEnabled,
                    minSizeKb = minSizeKb,
                    excludeRingtones = excludeRingtones
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                _scanProgress.update {
                    ScanProgress(
                        isScanning = false,
                        isSaving = false,
                        currentPath = "",
                        scannedCount = it.scannedCount,
                        totalScanned = it.totalScanned,
                        addedCount = it.addedCount,
                        filteredCount = it.filteredCount,
                        isCompleted = true
                    )
                }
            }
        }
    }

    override fun cancelScan() {
        scanJob?.cancel()
        _scanProgress.value = ScanProgress()
    }

    override fun resetScanState() {
        scanJob?.cancel()
        _scanProgress.value = ScanProgress()
    }

    private suspend fun performScan(
        targetFolderPath: String?,
        isMinDurationFilterEnabled: Boolean,
        minDurationSeconds: Int,
        isMinSizeFilterEnabled: Boolean,
        minSizeKb: Int,
        excludeRingtones: Boolean
    ) = withContext(Dispatchers.IO) {
        // 1. Scan storage directories and trigger MediaScanner Connection where applicable
        directoryScanner.scanDefaultDirectories { dirPath ->
            _scanProgress.update {
                it.copy(currentPath = dirPath)
            }
        }

        // 2. Query MediaStore for audio files and update scanning progress dynamically
        val scanResult = scannerEngine.queryAndParseAudioFiles(
            targetFolderPath = targetFolderPath,
            isMinDurationFilterEnabled = isMinDurationFilterEnabled,
            minDurationSeconds = minDurationSeconds,
            isMinSizeFilterEnabled = isMinSizeFilterEnabled,
            minSizeKb = minSizeKb,
            excludeRingtones = excludeRingtones
        ) { parentFolder, scannedCount, totalScanned, filteredCount ->
            _scanProgress.update {
                it.copy(
                    currentPath = parentFolder,
                    scannedCount = scannedCount,
                    totalScanned = totalScanned,
                    filteredCount = filteredCount
                )
            }
        }

        // 3. Update state to Saving Data before database sync
        _scanProgress.update {
            it.copy(
                isScanning = false,
                isSaving = true,
                currentPath = "Saving data...",
                scannedCount = scanResult.songs.size,
                totalScanned = scanResult.totalScanned,
                filteredCount = scanResult.filteredCount
            )
        }

        // 4. Merge scanned MediaStore entries with existing Room DB records
        val mergeResult = scanMerger.mergeAndSyncWithDatabase(scanResult.songs)

        delay(300) // Smooth transition for saving data phase

        // 5. Update scan progress state to completed
        _scanProgress.update {
            ScanProgress(
                isScanning = false,
                isSaving = false,
                currentPath = "",
                scannedCount = scanResult.songs.size,
                totalScanned = scanResult.totalScanned,
                addedCount = mergeResult.addedCount,
                filteredCount = scanResult.filteredCount,
                isCompleted = true
            )
        }
    }
}
