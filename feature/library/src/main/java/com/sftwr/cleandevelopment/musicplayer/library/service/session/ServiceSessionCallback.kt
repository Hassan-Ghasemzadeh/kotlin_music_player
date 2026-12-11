package com.sftwr.cleandevelopment.musicplayer.library.service.session

import android.content.Intent
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Custom [MediaSession.Callback] handling media button events (headset controls),
 * external device connection policies, and media item URI initialization.
 */
@OptIn(UnstableApi::class)
class ServiceSessionCallback(
    private val packageName: String,
    private val getHeadsetControlsEnabled: () -> Boolean,
    private val getAllowExternalDevicePlayback: () -> Boolean,
) : MediaSession.Callback {

    override fun onMediaButtonEvent(
        session: MediaSession,
        controllerInfo: MediaSession.ControllerInfo,
        intent: Intent
    ): Boolean {
        if (!getHeadsetControlsEnabled()) {
            return true
        }
        return super.onMediaButtonEvent(session, controllerInfo, intent)
    }

    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo
    ): MediaSession.ConnectionResult {
        val isLocal = controller.packageName == packageName ||
                controller.uid == android.os.Process.myUid() ||
                session.isMediaNotificationController(controller)
        val allowExternal = getAllowExternalDevicePlayback()
        if (!isLocal && !allowExternal) {
            Log.d("MusicPlaybackService", "External device connection attempt from package [${controller.packageName}] DENIED because allowExternalDevicePlayback is disabled.")
            return MediaSession.ConnectionResult.reject()
        }
        Log.d("MusicPlaybackService", "External device connection attempt from package [${controller.packageName}] GRANTED (allowExternalDevicePlayback = $allowExternal, isLocal = $isLocal).")
        return super.onConnect(session, controller)
    }

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: MutableList<MediaItem>
    ): ListenableFuture<MutableList<MediaItem>> {
        val updated = mediaItems.map { item ->
            val targetUri = item.localConfiguration?.uri
                ?: item.requestMetadata.mediaUri
            if (targetUri != null) {
                item.buildUpon().setUri(targetUri).build()
            } else {
                item
            }
        }.toMutableList()
        return Futures.immediateFuture(updated)
    }
}
