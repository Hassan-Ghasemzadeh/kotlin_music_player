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

    suspend fun deleteSong(songId: Long, onSyncRequired: suspend () -> Unit): DeleteResult = withContext(Dispatchers.IO) {
        try {
            val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, songId)
            val rowsDeleted = context.contentResolver.delete(uri, null, null)
            if (rowsDeleted > 0) {
                onSyncRequired()
                DeleteResult.Success
            } else DeleteResult.Error
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                return@withContext DeleteResult.RequiresPermission(e.userAction.actionIntent.intentSender)
            }
            val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, songId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
                    return@withContext DeleteResult.RequiresPermission(pendingIntent.intentSender)
                } catch (_: Exception) {
                    return@withContext DeleteResult.Error
                }
            }
            DeleteResult.Error
        } catch (e: Exception) {
            e.printStackTrace()
            DeleteResult.Error
        }
    }
}
