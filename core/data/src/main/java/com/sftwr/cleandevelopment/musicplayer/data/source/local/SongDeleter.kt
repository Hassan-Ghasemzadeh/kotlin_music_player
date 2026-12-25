package com.sftwr.cleandevelopment.musicplayer.data.source.local

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Handles song deletion operations from MediaStore.
 */
class SongDeleter @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    suspend fun deleteSong(songId: Long, onSyncRequired: suspend () -> Unit): DeleteResult {
        return deleteSongs(listOf(songId), onSyncRequired)
    }

    suspend fun deleteSongs(songIds: List<Long>, onSyncRequired: suspend () -> Unit): DeleteResult = withContext(Dispatchers.IO) {
        if (songIds.isEmpty()) return@withContext DeleteResult.Success
        var deletedCount = 0
        val failedUris = mutableListOf<android.net.Uri>()
        var securityExceptionCaught: SecurityException? = null

        for (id in songIds) {
            val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
            try {
                val rowsDeleted = context.contentResolver.delete(uri, null, null)
                if (rowsDeleted > 0) {
                    deletedCount++
                } else {
                    failedUris.add(uri)
                }
            } catch (e: SecurityException) {
                securityExceptionCaught = e
                failedUris.add(uri)
            } catch (e: Exception) {
                e.printStackTrace()
                failedUris.add(uri)
            }
        }

        if (deletedCount > 0) {
            onSyncRequired()
        }

        if (failedUris.isNotEmpty() && securityExceptionCaught != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, failedUris)
                    return@withContext DeleteResult.RequiresPermission(pendingIntent.intentSender)
                } catch (_: Exception) {
                    return@withContext if (deletedCount > 0) DeleteResult.Success else DeleteResult.Error
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && securityExceptionCaught is RecoverableSecurityException) {
                return@withContext DeleteResult.RequiresPermission(securityExceptionCaught.userAction.actionIntent.intentSender)
            }
        }

        if (deletedCount > 0) {
            DeleteResult.Success
        } else {
            DeleteResult.Error
        }
    }
}
