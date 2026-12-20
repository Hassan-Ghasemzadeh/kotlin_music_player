package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.FlagSet
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import java.util.concurrent.CopyOnWriteArraySet

/**
 * A [ForwardingPlayer] wrapper that supports dynamically switching its underlying
 * delegate [ExoPlayer] instance (e.g. during dual-player crossfade transitions).
 *
 * All listeners registered on this wrapper are automatically transferred and notified
 * when the delegate switches to a new [ExoPlayer] instance.
 */
@OptIn(UnstableApi::class)
class CrossfadeForwardingPlayer(
    initialPlayer: ExoPlayer
) : ForwardingPlayer(initialPlayer) {

    @Volatile
    private var activePlayer: ExoPlayer = initialPlayer
    private val listeners = CopyOnWriteArraySet<Player.Listener>()

    var onPlayRequested: (() -> Boolean)? = null
    var onSeekRequested: (() -> Unit)? = null

    private val delegateListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val currentItem = runCatching { currentMediaItem }.getOrNull()
            val isPlayingState = isPlaying
            val playbackState = getPlaybackState()
            val playWhenReady = getPlayWhenReady()
            val timeline = currentTimeline
            val mediaMetadata = getMediaMetadata()
            val playlistMetadata = getPlaylistMetadata()
            val availableCommands = getAvailableCommands()

            listeners.forEach { listener ->
                if (events.contains(Player.EVENT_TIMELINE_CHANGED)) {
                    runCatching { listener.onTimelineChanged(timeline, Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) }
                }
                if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                    runCatching { listener.onMediaItemTransition(currentItem, Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) }
                }
                if (events.contains(Player.EVENT_MEDIA_METADATA_CHANGED)) {
                    runCatching { listener.onMediaMetadataChanged(mediaMetadata) }
                }
                if (events.contains(Player.EVENT_PLAYLIST_METADATA_CHANGED)) {
                    runCatching { listener.onPlaylistMetadataChanged(playlistMetadata) }
                }
                if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED)) {
                    runCatching { listener.onPlaybackStateChanged(playbackState) }
                }
                if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) {
                    runCatching { listener.onIsPlayingChanged(isPlayingState) }
                }
                if (events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED)) {
                    runCatching { listener.onPlayWhenReadyChanged(playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) }
                }
                if (events.contains(Player.EVENT_AVAILABLE_COMMANDS_CHANGED)) {
                    runCatching { listener.onAvailableCommandsChanged(availableCommands) }
                }
                runCatching { listener.onEvents(this@CrossfadeForwardingPlayer, events) }
            }
        }
    }

    init {
        runCatching { activePlayer.addListener(delegateListener) }
    }

    fun setDelegate(newPlayer: ExoPlayer) {
        if (activePlayer == newPlayer) return
        val oldPlayer = activePlayer
        activePlayer = newPlayer

        runCatching { oldPlayer.removeListener(delegateListener) }
        runCatching { newPlayer.addListener(delegateListener) }

        val currentItem = runCatching { newPlayer.currentMediaItem }.getOrNull()
        val isPlayingState = runCatching { newPlayer.isPlaying }.getOrDefault(false)
        val playbackState = runCatching { newPlayer.playbackState }.getOrDefault(Player.STATE_IDLE)
        val playWhenReady = runCatching { newPlayer.playWhenReady }.getOrDefault(false)
        val timeline = runCatching { newPlayer.currentTimeline }.getOrNull() ?: Timeline.EMPTY
        
        val mediaMetadata = runCatching {
            val itemMeta = currentItem?.mediaMetadata
            val playerMeta = newPlayer.mediaMetadata
            if (itemMeta != null && !itemMeta.title.isNullOrBlank()) {
                itemMeta
            } else if (!playerMeta.title.isNullOrBlank()) {
                playerMeta
            } else {
                itemMeta ?: playerMeta
            }
        }.getOrNull() ?: MediaMetadata.EMPTY

        val playlistMetadata = runCatching { newPlayer.playlistMetadata }.getOrNull() ?: MediaMetadata.EMPTY
        val availableCommands = runCatching { getAvailableCommands() }.getOrDefault(Player.Commands.EMPTY)

        runCatching {
            android.util.Log.d(
                "CrossfadePlayer",
                "setDelegate: item=${currentItem?.mediaId}, title=${mediaMetadata.title}, index=${newPlayer.currentMediaItemIndex}, count=${newPlayer.mediaItemCount}, canPrev=${availableCommands.contains(Player.COMMAND_SEEK_TO_PREVIOUS)}, canNext=${availableCommands.contains(Player.COMMAND_SEEK_TO_NEXT)}"
            )
        }

        val events = runCatching {
            val eventFlags = FlagSet.Builder()
                .add(Player.EVENT_TIMELINE_CHANGED)
                .add(Player.EVENT_MEDIA_ITEM_TRANSITION)
                .add(Player.EVENT_MEDIA_METADATA_CHANGED)
                .add(Player.EVENT_PLAYLIST_METADATA_CHANGED)
                .add(Player.EVENT_PLAYBACK_STATE_CHANGED)
                .add(Player.EVENT_IS_PLAYING_CHANGED)
                .add(Player.EVENT_PLAY_WHEN_READY_CHANGED)
                .add(Player.EVENT_AVAILABLE_COMMANDS_CHANGED)
                .add(Player.EVENT_POSITION_DISCONTINUITY)
                .build()
            Player.Events(eventFlags)
        }.getOrNull()

        listeners.forEach { listener ->
            runCatching { listener.onTimelineChanged(timeline, Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) }
            runCatching { listener.onMediaItemTransition(currentItem, Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) }
            runCatching { listener.onMediaMetadataChanged(mediaMetadata) }
            runCatching { listener.onPlaylistMetadataChanged(playlistMetadata) }
            runCatching { listener.onPlaybackStateChanged(playbackState) }
            runCatching { listener.onIsPlayingChanged(isPlayingState) }
            runCatching { listener.onPlayWhenReadyChanged(playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) }
            runCatching { listener.onAvailableCommandsChanged(availableCommands) }
            if (events != null) {
                runCatching { listener.onEvents(this, events) }
            }
        }
    }

    val currentActivePlayer: ExoPlayer
        get() = activePlayer

    override fun getMediaMetadata(): MediaMetadata {
        val currentItemMeta = runCatching { activePlayer.currentMediaItem?.mediaMetadata }.getOrNull()
        val playerMeta = runCatching { activePlayer.mediaMetadata }.getOrNull()
        return if (currentItemMeta != null && !currentItemMeta.title.isNullOrBlank()) {
            currentItemMeta
        } else {
            playerMeta ?: MediaMetadata.EMPTY
        }
    }

    override fun getCurrentTimeline(): Timeline = runCatching { activePlayer.currentTimeline }.getOrNull() ?: Timeline.EMPTY

    override fun getAvailableCommands(): Player.Commands {
        val baseCommands = runCatching { activePlayer.availableCommands }.getOrNull() ?: Player.Commands.EMPTY
        val builder = Player.Commands.Builder().addAll(baseCommands)
        val count = runCatching { activePlayer.mediaItemCount }.getOrDefault(0)
        if (count > 0 || hasNextMediaItem() || hasPreviousMediaItem()) {
            builder.add(Player.COMMAND_PLAY_PAUSE)
            builder.add(Player.COMMAND_SEEK_TO_DEFAULT_POSITION)
            builder.add(Player.COMMAND_SEEK_TO_NEXT)
            builder.add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            builder.add(Player.COMMAND_SEEK_TO_PREVIOUS)
            builder.add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            builder.add(Player.COMMAND_SEEK_BACK)
            builder.add(Player.COMMAND_SEEK_FORWARD)
            builder.add(Player.COMMAND_SET_REPEAT_MODE)
            builder.add(Player.COMMAND_SET_SHUFFLE_MODE)
            builder.add(Player.COMMAND_GET_TIMELINE)
            builder.add(Player.COMMAND_GET_METADATA)
            builder.add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
        }
        return builder.build()
    }

    override fun isCommandAvailable(command: Int): Boolean {
        val count = runCatching { activePlayer.mediaItemCount }.getOrDefault(0)
        if (count > 0 || hasNextMediaItem() || hasPreviousMediaItem()) {
            when (command) {
                Player.COMMAND_PLAY_PAUSE,
                Player.COMMAND_SEEK_TO_DEFAULT_POSITION,
                Player.COMMAND_SEEK_TO_NEXT,
                Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS,
                Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                Player.COMMAND_SEEK_BACK,
                Player.COMMAND_SEEK_FORWARD,
                Player.COMMAND_SET_REPEAT_MODE,
                Player.COMMAND_SET_SHUFFLE_MODE,
                Player.COMMAND_GET_TIMELINE,
                Player.COMMAND_GET_METADATA,
                Player.COMMAND_GET_CURRENT_MEDIA_ITEM -> return true
            }
        }
        return runCatching { activePlayer.isCommandAvailable(command) }.getOrDefault(false)
    }

    override fun getCurrentTracks(): androidx.media3.common.Tracks = runCatching { activePlayer.currentTracks }.getOrNull() ?: androidx.media3.common.Tracks.EMPTY
    override fun getPlaylistMetadata(): MediaMetadata = runCatching { activePlayer.playlistMetadata }.getOrNull() ?: MediaMetadata.EMPTY
    override fun setPlaylistMetadata(mediaMetadata: MediaMetadata) { runCatching { activePlayer.playlistMetadata = mediaMetadata } }

    val audioSessionId: Int
        get() = try { activePlayer.audioSessionId } catch (_: Exception) { 0 }

    var skipSilenceEnabled: Boolean
        get() = try { activePlayer.skipSilenceEnabled } catch (_: Exception) { false }
        set(value) {
            try { activePlayer.skipSilenceEnabled = value } catch (_: Exception) {}
        }

    override fun addListener(listener: Player.Listener) {
        listeners.add(listener)
    }

    override fun removeListener(listener: Player.Listener) {
        listeners.remove(listener)
    }

    override fun getWrappedPlayer(): Player = activePlayer

    override fun getApplicationLooper(): Looper = activePlayer.applicationLooper

    override fun play() {
        val allowed = onPlayRequested?.invoke() ?: true
        if (allowed) {
            activePlayer.play()
        }
    }

    override fun pause() = activePlayer.pause()
    override fun prepare() = activePlayer.prepare()
    override fun stop() = activePlayer.stop()

    /**
     * Releases this forwarding wrapper's listeners and callbacks without releasing the
     * underlying active [ExoPlayer] instance. This preserves application-scoped singleton
     * player instances from accidental disposal by external lifecycle events (e.g., MediaSession detachment).
     */
    override fun release() {
        runCatching { activePlayer.removeListener(delegateListener) }
        listeners.clear()
        onPlayRequested = null
        onSeekRequested = null
    }

    override fun isPlaying(): Boolean = activePlayer.isPlaying
    override fun getPlayWhenReady(): Boolean = activePlayer.playWhenReady
    override fun setPlayWhenReady(playWhenReady: Boolean) { activePlayer.playWhenReady = playWhenReady }
    override fun getPlaybackState(): Int = activePlayer.playbackState
    override fun getPlaybackSuppressionReason(): Int = activePlayer.playbackSuppressionReason
    override fun getDuration(): Long = activePlayer.duration
    override fun getCurrentPosition(): Long = activePlayer.currentPosition
    override fun getBufferedPosition(): Long = activePlayer.bufferedPosition
    override fun getBufferedPercentage(): Int = activePlayer.bufferedPercentage
    override fun getTotalBufferedDuration(): Long = activePlayer.totalBufferedDuration

    override fun getCurrentMediaItemIndex(): Int = activePlayer.currentMediaItemIndex
    override fun getCurrentMediaItem(): MediaItem? = activePlayer.currentMediaItem
    override fun getMediaItemCount(): Int = activePlayer.mediaItemCount
    override fun getMediaItemAt(index: Int): MediaItem = activePlayer.getMediaItemAt(index)

    override fun seekTo(mediaItemIndex: Int, positionMs: Long) {
        onSeekRequested?.invoke()
        activePlayer.seekTo(mediaItemIndex, positionMs)
    }

    override fun seekTo(positionMs: Long) {
        onSeekRequested?.invoke()
        activePlayer.seekTo(positionMs)
    }

    override fun hasNextMediaItem(): Boolean {
        val activeHasNext = runCatching { activePlayer.hasNextMediaItem() }.getOrDefault(false)
        if (activeHasNext) return true
        val count = runCatching { activePlayer.mediaItemCount }.getOrDefault(0)
        val repeat = runCatching { activePlayer.repeatMode }.getOrDefault(Player.REPEAT_MODE_OFF)
        val shuffle = runCatching { activePlayer.shuffleModeEnabled }.getOrDefault(false)
        return count > 1 || repeat != Player.REPEAT_MODE_OFF || shuffle
    }

    override fun hasPreviousMediaItem(): Boolean {
        val activeHasPrev = runCatching { activePlayer.hasPreviousMediaItem() }.getOrDefault(false)
        if (activeHasPrev) return true
        val count = runCatching { activePlayer.mediaItemCount }.getOrDefault(0)
        val repeat = runCatching { activePlayer.repeatMode }.getOrDefault(Player.REPEAT_MODE_OFF)
        val shuffle = runCatching { activePlayer.shuffleModeEnabled }.getOrDefault(false)
        return count > 1 || repeat != Player.REPEAT_MODE_OFF || shuffle
    }

    override fun seekToNextMediaItem() {
        runCatching {
            android.util.Log.d("CrossfadePlayer", "seekToNextMediaItem called: activePlayer=${activePlayer.javaClass.simpleName}, index=${activePlayer.currentMediaItemIndex}, count=${activePlayer.mediaItemCount}")
        }
        onSeekRequested?.invoke()
        activePlayer.seekToNextMediaItem()
    }

    override fun seekToPreviousMediaItem() {
        runCatching {
            android.util.Log.d("CrossfadePlayer", "seekToPreviousMediaItem called: activePlayer=${activePlayer.javaClass.simpleName}, index=${activePlayer.currentMediaItemIndex}, count=${activePlayer.mediaItemCount}")
        }
        onSeekRequested?.invoke()
        activePlayer.seekToPreviousMediaItem()
    }

    override fun setShuffleModeEnabled(shuffleModeEnabled: Boolean) { activePlayer.shuffleModeEnabled = shuffleModeEnabled }
    override fun getShuffleModeEnabled(): Boolean = activePlayer.shuffleModeEnabled
    override fun setRepeatMode(repeatMode: Int) { activePlayer.repeatMode = repeatMode }
    override fun getRepeatMode(): Int = activePlayer.repeatMode

    override fun setPlaybackParameters(playbackParameters: PlaybackParameters) { activePlayer.playbackParameters = playbackParameters }
    override fun getPlaybackParameters(): PlaybackParameters = activePlayer.playbackParameters

    override fun setMediaItems(mediaItems: MutableList<MediaItem>) = activePlayer.setMediaItems(mediaItems)
    override fun setMediaItems(mediaItems: MutableList<MediaItem>, resetPosition: Boolean) = activePlayer.setMediaItems(mediaItems, resetPosition)
    override fun setMediaItems(mediaItems: MutableList<MediaItem>, startIndex: Int, startPositionMs: Long) = activePlayer.setMediaItems(mediaItems, startIndex, startPositionMs)
    override fun setMediaItem(mediaItem: MediaItem) = activePlayer.setMediaItem(mediaItem)
    override fun replaceMediaItem(index: Int, mediaItem: MediaItem) = activePlayer.replaceMediaItem(index, mediaItem)
    override fun clearMediaItems() = activePlayer.clearMediaItems()
}
