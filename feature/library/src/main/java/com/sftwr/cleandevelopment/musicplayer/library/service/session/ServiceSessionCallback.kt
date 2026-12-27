package com.sftwr.cleandevelopment.musicplayer.library.service.session

import android.content.Intent
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerManager

/**
 * Custom [MediaSession.Callback] handling media button events (headset controls),
 * external device connection policies, and media item URI initialization.
 */
@OptIn(UnstableApi::class)
class ServiceSessionCallback(
    private val packageName: String,
    private val getHeadsetControlsEnabled: () -> Boolean,
    private val getAllowExternalDevicePlayback: () -> Boolean,
    private val playerManagerProvider: () -> PlayerManager? = { null },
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
        val connectionResult = super.onConnect(session, controller)
        val playerCommands = connectionResult.availablePlayerCommands
            .buildUpon()
            .add(Player.COMMAND_PLAY_PAUSE)
            .add(Player.COMMAND_SEEK_TO_DEFAULT_POSITION)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            .add(Player.COMMAND_SEEK_TO_NEXT)
            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            .add(Player.COMMAND_SEEK_BACK)
            .add(Player.COMMAND_SEEK_FORWARD)
            .add(Player.COMMAND_SET_REPEAT_MODE)
            .add(Player.COMMAND_SET_SHUFFLE_MODE)
            .add(Player.COMMAND_GET_TIMELINE)
            .add(Player.COMMAND_GET_METADATA)
            .add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
            .build()
        return MediaSession.ConnectionResult.accept(
            connectionResult.availableSessionCommands,
            playerCommands
        )
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onPlayerCommandRequest(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        playerCommand: Int
    ): Int {
        Log.d("ServiceSessionCallback", "onPlayerCommandRequest: command=$playerCommand, controller=${controller.packageName}")
        if (playerCommand == Player.COMMAND_SEEK_TO_NEXT || playerCommand == Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM) {
            val pm = playerManagerProvider()
            if (pm != null) {
                pm.playNext()
                return SessionResult.RESULT_SUCCESS
            }
        }
        if (playerCommand == Player.COMMAND_SEEK_TO_PREVIOUS || playerCommand == Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM) {
            val pm = playerManagerProvider()
            if (pm != null) {
                pm.playPrevious()
                return SessionResult.RESULT_SUCCESS
            }
        }
        if (playerCommand == Player.COMMAND_PLAY_PAUSE) {
            return SessionResult.RESULT_SUCCESS
        }
        return super.onPlayerCommandRequest(session, controller, playerCommand)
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
