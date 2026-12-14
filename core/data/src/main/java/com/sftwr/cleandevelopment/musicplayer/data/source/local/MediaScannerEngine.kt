package com.sftwr.cleandevelopment.musicplayer.data.source.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.provider.MediaStore
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity
import com.sftwr.cleandevelopment.musicplayer.data.util.FolderFilterHelper
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.Locale

/**
 * Result data class holding the outcome of a MediaStore audio scanning operation.
 *
 * @property songs Parsed list of valid [SongEntity] objects.
 * @property totalScanned Total number of audio files evaluated.
 * @property filteredCount Total number of audio files excluded by active filters.
 */
data class MediaScanResult(
    val songs: List<SongEntity>,
    val totalScanned: Int,
    val filteredCount: Int
)

/**
 * Engine responsible for querying MediaStore during a media scan, parsing audio records,
 * applying user-defined filters, and extracting file metadata while reporting scan progress.
 */
class MediaScannerEngine(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
) {

    /**
     * Queries MediaStore for audio files and updates scanning progress dynamically.
     */
    suspend fun queryAndParseAudioFiles(
        targetFolderPath: String? = null,
        isMinDurationFilterEnabled: Boolean = true,
        minDurationSeconds: Int = 60,
        isMinSizeFilterEnabled: Boolean = true,
        minSizeKb: Int = 50,
        excludeRingtones: Boolean = true,
        onProgressUpdate: suspend (parentFolder: String, scannedCount: Int, totalScanned: Int, filteredCount: Int) -> Unit,
    ): MediaScanResult {
        val mediaStoreSongs = mutableListOf<SongEntity>()

        val settings = runCatching { settingsRepository.getSettings().first() }.getOrNull()
        val excludedFolders = settings?.excludedFolders ?: emptySet()
        val minTrackDurationMs = minDurationSeconds * 1000L
        val minSizeBytes = minSizeKb * 1024L

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_NOTIFICATION,
            MediaStore.Audio.Media.IS_ALARM
        )

        var totalScannedCount = 0
        var filteredCount = 0

        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val isRingtoneCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_RINGTONE)
            val isNotificationCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_NOTIFICATION)
            val isAlarmCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_ALARM)

            while (cursor.moveToNext()) {
                val path = cursor.getString(dataCol) ?: ""

                // Targeted Folder Check: If a target folder is selected, filter out files outside the scope FIRST
                if (!targetFolderPath.isNullOrEmpty() && !isPathInTargetFolder(path, targetFolderPath)) {
                    continue
                }

                totalScannedCount++

                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Unknown"
                val artist = cursor.getString(artistCol) ?: "Unknown Artist"
                val album = cursor.getString(albumCol) ?: "Unknown Album"
                val albumId = cursor.getLong(albumIdCol)
                val duration = cursor.getLong(durationCol)
                val size = cursor.getLong(sizeCol)

                val isRingtoneVal = if (isRingtoneCol != -1) cursor.getInt(isRingtoneCol) else 0
                val isNotificationVal = if (isNotificationCol != -1) cursor.getInt(isNotificationCol) else 0
                val isAlarmVal = if (isAlarmCol != -1) cursor.getInt(isAlarmCol) else 0

                val parentFolder = if (path.isNotEmpty()) {
                    File(path).parent ?: path
                } else "Storage"

                val isExcludedFolder = FolderFilterHelper.isPathExcluded(path, excludedFolders, context)
                val isTooShort = isMinDurationFilterEnabled && (duration < minTrackDurationMs)
                val isTooSmall = isMinSizeFilterEnabled && (size < minSizeBytes)
                val isRingtoneMedia = excludeRingtones && (
                    isRingtoneVal != 0 || isNotificationVal != 0 || isAlarmVal != 0 || isRingtonePath(path)
                )

                if (isExcludedFolder || isTooShort || isTooSmall || isRingtoneMedia) {
                    filteredCount++
                    onProgressUpdate(parentFolder, mediaStoreSongs.size, totalScannedCount, filteredCount)
                    continue
                }

                val rawDateAdded = if (dateAddedCol != -1) cursor.getLong(dateAddedCol) else 0L
                val dateAdded = if (rawDateAdded > 0) rawDateAdded * 1000L else System.currentTimeMillis()
                val (year, genre) = extractMetadataFromFile(path)

                mediaStoreSongs.add(
                    SongEntity(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = albumId,
                        duration = duration,
                        size = size,
                        path = path,
                        year = year,
                        genre = genre,
                        dateAdded = dateAdded
                    )
                )

                onProgressUpdate(parentFolder, mediaStoreSongs.size, totalScannedCount, filteredCount)

                if (totalScannedCount % 3 == 0) {
                    delay(20)
                }
            }
        }
        return MediaScanResult(
            songs = mediaStoreSongs,
            totalScanned = totalScannedCount,
            filteredCount = filteredCount
        )
    }

    private fun isRingtonePath(path: String): Boolean {
        if (path.isEmpty()) return false
        val lower = path.lowercase(Locale.ROOT)
        return lower.contains("/ringtones/") || lower.contains("/ringtone/") ||
                lower.contains("/notifications/") || lower.contains("/notification/") ||
                lower.contains("/alarms/") || lower.contains("/alarm/")
    }

    private fun isPathInTargetFolder(path: String, targetFolder: String): Boolean {
        if (path.isEmpty() || targetFolder.isEmpty()) return false
        val normPath = File(path).normalize().path.lowercase(Locale.ROOT)
        val normTarget = File(targetFolder).normalize().path.lowercase(Locale.ROOT)
        return normPath.startsWith(normTarget) || normPath.contains(normTarget)
    }

    private fun extractMetadataFromFile(path: String): Pair<String, String> {
        if (path.isEmpty()) return Pair("", "")
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE) ?: ""
            val year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR) ?: ""
            Pair(year, genre)
        } catch (_: Exception) {
            Pair("", "")
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
    }
}
