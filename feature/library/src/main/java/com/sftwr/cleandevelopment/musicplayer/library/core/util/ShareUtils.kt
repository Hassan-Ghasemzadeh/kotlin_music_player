package com.sftwr.cleandevelopment.musicplayer.library.core.util

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel

object ShareUtils {
    fun shareSong(context: Context, song: SongUiModel) {
        try {
            val uri = song.uri.toUri()
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooserIntent = Intent.createChooser(shareIntent, "اشتراک‌گذاری آهنگ").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooserIntent)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_share_file_failed), Toast.LENGTH_SHORT)
                .show()
        }
    }

    fun shareSongs(context: Context, songs: List<SongUiModel>) {
        if (songs.isEmpty()) return
        if (songs.size == 1) {
            shareSong(context, songs.first())
            return
        }
        try {
            val uris = ArrayList(songs.map { it.uri.toUri() })
            val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooserIntent = Intent.createChooser(shareIntent, "اشتراک‌گذاری آهنگ‌ها").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooserIntent)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_share_file_failed), Toast.LENGTH_SHORT)
                .show()
        }
    }
}
