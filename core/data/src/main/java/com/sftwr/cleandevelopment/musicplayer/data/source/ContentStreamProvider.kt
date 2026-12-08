package com.sftwr.cleandevelopment.musicplayer.data.source

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject

interface ContentStreamProvider {
    fun openInputStream(uri: Uri): InputStream?
    fun openOutputStream(uri: Uri): OutputStream?
    fun getFileName(uri: Uri): String?
}

class DefaultContentStreamProvider @Inject constructor(
    @param:ApplicationContext private val context: Context
) : ContentStreamProvider {
    override fun openInputStream(uri: Uri): InputStream? {
        return context.contentResolver.openInputStream(uri)
    }

    override fun openOutputStream(uri: Uri): OutputStream? {
        return context.contentResolver.openOutputStream(uri)
    }

    override fun getFileName(uri: Uri): String? {
        var fileName: String? = null
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (index != -1) {
                            fileName = cursor.getString(index)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        if (fileName.isNullOrBlank()) {
            fileName = uri.lastPathSegment
        }
        return fileName
    }
}
