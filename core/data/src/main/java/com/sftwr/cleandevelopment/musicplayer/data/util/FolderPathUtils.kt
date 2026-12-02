package com.sftwr.cleandevelopment.musicplayer.data.util

import java.io.File

/**
 * Utility functions for file path manipulation related to music folders.
 */
internal fun getParentFolderPath(path: String): String {
    if (path.isBlank()) return ""
    val file = File(path)
    return file.parent ?: ""
}

internal fun getFolderName(folderPath: String): String {
    if (folderPath.isBlank()) return "Unknown Folder"
    val file = File(folderPath)
    return file.name.ifBlank { "Unknown Folder" }
}
