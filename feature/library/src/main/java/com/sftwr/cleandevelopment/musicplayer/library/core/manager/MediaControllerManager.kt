package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.sftwr.cleandevelopment.musicplayer.library.service.MusicPlaybackService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages client-side [MediaController] connections to [MusicPlaybackService] via [SessionToken],
 * following Media3 Clean Architecture standards.
 */
@Singleton
@OptIn(UnstableApi::class)
class MediaControllerManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    companion object {
        private const val TAG = "MediaControllerManager"
    }

    private var controllerFuture: ListenableFuture<MediaController>? = null
    var mediaController: MediaController? = null
        private set

    fun connect(onConnected: ((Player) -> Unit)? = null) {
        if (mediaController != null) {
            onConnected?.invoke(mediaController!!)
            return
        }

        try {
            val sessionToken = SessionToken(
                context,
                ComponentName(context, MusicPlaybackService::class.java)
            )

            val future = MediaController.Builder(context, sessionToken).buildAsync()
            controllerFuture = future

            future.addListener(
                {
                    try {
                        val controller = future.get()
                        mediaController = controller
                        Log.d(TAG, "MediaController successfully connected to MusicPlaybackService.")
                        onConnected?.invoke(controller)
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to connect MediaController: ${e.message}")
                    }
                },
                MoreExecutors.directExecutor()
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing MediaController connection: ${e.message}", e)
        }
    }

    fun release() {
        controllerFuture?.let {
            MediaController.releaseFuture(it)
        }
        controllerFuture = null
        mediaController = null
        Log.d(TAG, "MediaController released.")
    }
}
