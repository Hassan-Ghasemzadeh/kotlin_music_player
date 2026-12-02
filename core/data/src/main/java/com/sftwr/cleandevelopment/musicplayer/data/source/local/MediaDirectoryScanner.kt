package com.sftwr.cleandevelopment.musicplayer.data.source.local

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import kotlinx.coroutines.delay

/**
 * Discovers default system audio directories and triggers system media scanning.
 */
class MediaDirectoryScanner(
    private val context: Context,
) {

    /**
     * Scans storage directories and triggers system MediaScannerConnection for discovered folders.
     */
    suspend fun scanDefaultDirectories(onDirectoryDiscovered: suspend (String) -> Unit) {
        val discoveredFolders = mutableSetOf<String>()

        val defaultAudioDirs = listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PODCASTS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_RINGTONES),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_NOTIFICATIONS),
        )

        for (dir in defaultAudioDirs) {
            if (dir.exists() && dir.isDirectory) {
                discoveredFolders.add(dir.absolutePath)
                onDirectoryDiscovered(dir.absolutePath)
                delay(30)
            }
        }

        if (discoveredFolders.isNotEmpty()) {
            MediaScannerConnection.scanFile(
                context,
                discoveredFolders.toTypedArray(),
                arrayOf("audio/*"),
                null
            )
        }
    }
}
