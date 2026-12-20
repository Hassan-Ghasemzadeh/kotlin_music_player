package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.sftwr.cleandevelopment.musicplayer.data.worker.SleepTimerWorker
import com.sftwr.cleandevelopment.musicplayer.domain.player.PlayerControlBridge
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SongPreferencesRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.WidgetMusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.DeleteSongUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetDeviceSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.equalizer.EqualizerAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect.SoundEffectAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.library.service.MusicPlaybackService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
@OptIn(UnstableApi::class)
class PlayerManager @Inject constructor(
    @param:Named("playerA") private val playerA: ExoPlayer,
    @param:Named("playerB") private val playerB: ExoPlayer,
    private val deleteSongUseCase: DeleteSongUseCase,
    private val getDeviceSongsUseCase: GetDeviceSongsUseCase,
    songPreferencesRepository: SongPreferencesRepository,
    private val playlistRepository: PlaylistRepository,
    val musicRepository: MusicRepository,
    equalizerAudioFxManager: EqualizerAudioFxManager,
    soundEffectAudioFxManager: SoundEffectAudioFxManager,
    private val getSettingsUseCase: GetSettingsUseCase,
    widgetMusicRepository: WidgetMusicRepository,
    @param:ApplicationContext private val context: Context,
) : PlayerController, PlayerControlBridge {

    companion object {
        private const val TAG = "PlayerManager"
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val artworkScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val playerScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    private val audioFxController = AudioFxController(equalizerAudioFxManager, soundEffectAudioFxManager)
    private val stateSyncManager = PlaybackStatePersister(songPreferencesRepository, widgetMusicRepository, playerScope)
    private val artworkCacheManager = ArtworkCacheManager(context, artworkScope)
    private val crossfadeCoordinator = PlayerCrossfadeCoordinator(playerA, playerB, playerScope) { action -> runOnMainThread(action) }
    private val audioFocusManager = PlayerAudioFocusManager(context, playerScope, mainHandler) { action -> runOnMainThread(action) }
    private val playbackServiceLauncher = PlaybackServiceLauncher(context)
    private val queueCoordinator = PlaybackQueueCoordinator()

    private var isAlbumArtworkEnabled = true
    private var isRestoredOnStartup = false
    private var restoredPositionMs: Long = 0L
    private var isQueuePreparedForRestoredSong = false
    private var queueJob: Job? = null
    private var isSettingQueue = false
    private var lastRecordedId: String? = null

    private val _currentSong = MutableStateFlow<SongUiModel?>(null)
    override val currentSong: StateFlow<SongUiModel?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _audioSessionId = MutableStateFlow(0)
    val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _queue = MutableStateFlow<List<SongUiModel>>(emptyList())
    override val queue: StateFlow<List<SongUiModel>> = _queue.asStateFlow()

    private val _allSongs = MutableStateFlow<List<SongUiModel>>(emptyList())
    val allSongs: StateFlow<List<SongUiModel>> = _allSongs.asStateFlow()

    private var activeQueue: List<SongUiModel> = emptyList()

    val volume: StateFlow<Float> = crossfadeCoordinator.volume
    val exoPlayer: CrossfadeForwardingPlayer = crossfadeCoordinator.exoPlayer

    fun getArtworkBytesForSong(songId: String): ByteArray? {
        return artworkCacheManager.artworkCache[songId]
    }

    fun setVolume(vol: Float) {
        crossfadeCoordinator.setVolume(vol)
    }

    private fun pauseAllPlayersInternal() {
        crossfadeCoordinator.pauseAllPlayersInternal()
    }

    private fun updateIsPlayingState() {
        runOnMainThread {
            val playing = crossfadeCoordinator.isPlayerActive(crossfadeCoordinator.currentPlayer) ||
                    (crossfadeCoordinator.isCrossfading && crossfadeCoordinator.isPlayerActive(crossfadeCoordinator.nextPlayer))
            if (_isPlaying.value != playing) {
                _isPlaying.value = playing
            }
        }
    }

    private inline fun runOnMainThread(crossinline action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post { action() }
        }
    }

    val hasNext: Boolean
        get() = queueCoordinator.hasNextTrack(
            activeQueue = activeQueue,
            allSongs = _allSongs.value,
            currentSong = _currentSong.value,
            repeatMode = if (Looper.myLooper() == Looper.getMainLooper()) exoPlayer.repeatMode else crossfadeCoordinator.currentPlayer.repeatMode,
            isShuffleEnabled = _isShuffleEnabled.value,
            exoPlayerHasNext = exoPlayer.hasNextMediaItem(),
            isMainThread = Looper.myLooper() == Looper.getMainLooper()
        )

    val hasPrevious: Boolean
        get() = queueCoordinator.hasPreviousTrack(
            activeQueue = activeQueue,
            allSongs = _allSongs.value,
            currentSong = _currentSong.value,
            repeatMode = if (Looper.myLooper() == Looper.getMainLooper()) exoPlayer.repeatMode else crossfadeCoordinator.currentPlayer.repeatMode,
            isShuffleEnabled = _isShuffleEnabled.value,
            exoPlayerHasPrevious = exoPlayer.hasPreviousMediaItem(),
            isMainThread = Looper.myLooper() == Looper.getMainLooper()
        )

    fun saveCurrentPlaybackState() {
        runOnMainThread {
            val song = _currentSong.value ?: return@runOnMainThread
            val positionMs = runCatching { crossfadeCoordinator.currentPlayer.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
            val isPlayingState = _isPlaying.value
            val isShuffleState = _isShuffleEnabled.value || runCatching { exoPlayer.shuffleModeEnabled }.getOrDefault(false)
            val hasNextState = hasNext
            val hasPreviousState = hasPrevious

            stateSyncManager.saveCurrentPlaybackState(
                song = song,
                positionMs = positionMs,
                isPlayingState = isPlayingState,
                isShuffleState = isShuffleState,
                hasNextState = hasNextState,
                hasPreviousState = hasPreviousState
            )
        }
    }

    fun requestAudioFocus(forceRebuild: Boolean = false): Boolean {
        return audioFocusManager.requestAudioFocus(forceRebuild)
    }

    fun abandonAudioFocus() {
        audioFocusManager.abandonAudioFocus()
    }

    override fun getCurrentPosition(): Long {
        return runCatching { crossfadeCoordinator.currentPlayer.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
    }

    init {
        crossfadeCoordinator.exoPlayer.onPlayRequested = {
            playInternal(requestFocus = true, reason = "ForwardingPlayer.onPlayRequested")
            true
        }
        crossfadeCoordinator.exoPlayer.onSeekRequested = {
            crossfadeCoordinator.cancelCrossfade { updateIsPlayingState() }
        }

        audioFocusManager.initialize(
            onPauseAllPlayersInternal = { pauseAllPlayersInternal() },
            onUpdateIsPlayingState = { updateIsPlayingState() },
            onSaveCurrentPlaybackState = { saveCurrentPlaybackState() },
            isPlayingSupplier = { _isPlaying.value },
            isPlayerActiveSupplier = { player -> crossfadeCoordinator.isPlayerActive(player) },
            currentPlayerSupplier = { crossfadeCoordinator.currentPlayer },
            nextPlayerSupplier = { crossfadeCoordinator.nextPlayer },
            isCrossfadingSupplier = { crossfadeCoordinator.isCrossfading },
            onRestoreVolume = {
                crossfadeCoordinator.setPlayerVolume(crossfadeCoordinator.currentPlayer, 1.0f)
                if (crossfadeCoordinator.isCrossfading) {
                    crossfadeCoordinator.setPlayerVolume(crossfadeCoordinator.nextPlayer, 1.0f)
                }
            },
            onAutoResumePlayback = { reason -> playInternal(requestFocus = false, reason = reason) },
            onPauseRequested = { pause() }
        )

        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            getSettingsUseCase().collect { settings ->
                val prev = isAlbumArtworkEnabled
                isAlbumArtworkEnabled = settings.isAlbumArtworkEnabled
                if (prev != isAlbumArtworkEnabled) {
                    runOnMainThread {
                        val count = exoPlayer.mediaItemCount
                        if (count > 0) {
                            val currentItems = (0 until count).map { exoPlayer.getMediaItemAt(it) }
                            val newItems = currentItems.map { item ->
                                val id = item.mediaId
                                val song = activeQueue.find { it.id == id }
                                    ?: _allSongs.value.find { it.id == id }
                                song?.toMediaItem(isAlbumArtworkEnabled = isAlbumArtworkEnabled, artworkBytes = artworkCacheManager.artworkCache[song.id]) ?: item
                            }
                            val idx = exoPlayer.currentMediaItemIndex
                            val pos = exoPlayer.currentPosition
                            exoPlayer.setMediaItems(newItems.toMutableList(), idx, pos)
                            exoPlayer.prepare()
                        }
                    }
                }
            }
        }

        playerScope.launch(Dispatchers.IO) {
            runCatching {
                musicRepository.syncWithDevice()
            }
        }

        playerScope.launch {
            val savedState = stateSyncManager.getLastPlayedSong()
            if (savedState != null && _currentSong.value == null) {
                val restoredSong = SongUiModel(
                    id = savedState.songId,
                    title = savedState.title,
                    artist = savedState.artist,
                    duration = savedState.duration,
                    uri = savedState.uri,
                    year = savedState.year,
                    album = savedState.album,
                    genre = savedState.genre,
                    albumId = savedState.albumId,
                    albumArtUri = savedState.albumArtUri.ifEmpty { null },
                    isFavorite = false,
                    durationInMs = savedState.durationInMs
                )
                withContext(Dispatchers.Main.immediate) {
                    if (_currentSong.value == null) {
                        _currentSong.value = restoredSong
                        restoredPositionMs = savedState.positionMs
                    }
                    isRestoredOnStartup = true
                    attachRestoredQueueAndPreparePlayerIfNeeded()
                }
            } else {
                isRestoredOnStartup = true
            }
        }

        playerScope.launch {
            getDeviceSongsUseCase().collect { domainSongs ->
                val songUiModels = domainSongs.map { it.toUiModel() }
                setSongs(songUiModels)
            }
        }

        playerScope.launch {
            _currentSong.collect { song ->
                if (song != null) {
                    saveCurrentPlaybackState()
                } else {
                    stateSyncManager.clearLastPlayedSongId()
                }
            }
        }

        playerScope.launch {
            getSettingsUseCase().collect { settings ->
                runOnMainThread {
                    val params = PlaybackParameters(settings.playbackSpeed, settings.playbackPitch)
                    playerA.playbackParameters = params
                    playerB.playbackParameters = params
                    playerA.skipSilenceEnabled = settings.skipSilenceEnabled
                    playerB.skipSilenceEnabled = settings.skipSilenceEnabled
                    crossfadeCoordinator.currentReplayGainMode = settings.replayGainMode
                    crossfadeCoordinator.setPlayerVolume(
                        crossfadeCoordinator.currentPlayer,
                        if (isPlaying.value) 1.0f else crossfadeCoordinator.currentPlayer.volume
                    )
                    if (crossfadeCoordinator.isCrossfading) {
                        crossfadeCoordinator.setPlayerVolume(crossfadeCoordinator.nextPlayer, 1.0f)
                    }

                    val changed = crossfadeCoordinator.crossfadeDurationSeconds != settings.crossfadeDurationSeconds
                    crossfadeCoordinator.crossfadeDurationSeconds = settings.crossfadeDurationSeconds
                    if (changed) {
                        if (isPlaying.value && crossfadeCoordinator.crossfadeDurationSeconds > 0) {
                            startCrossfadeVolumeMonitor()
                        } else if (crossfadeCoordinator.crossfadeDurationSeconds == 0) {
                            crossfadeCoordinator.cancelCrossfade { updateIsPlayingState() }
                        }
                    }
                }
            }
        }

        playerScope.launch {
            isPlaying.collect { playing ->
                if (playing && crossfadeCoordinator.crossfadeDurationSeconds > 0) {
                    startCrossfadeVolumeMonitor()
                } else if (!playing) {
                    crossfadeCoordinator.cancelCrossfadeMonitorOnly()
                    if (!crossfadeCoordinator.isCrossfading) {
                        runOnMainThread {
                            crossfadeCoordinator.setPlayerVolume(crossfadeCoordinator.currentPlayer, 1.0f)
                            crossfadeCoordinator.setPlayerVolume(crossfadeCoordinator.nextPlayer, 1.0f)
                        }
                    }
                }
            }
        }

        val sleepTimerFilter = IntentFilter(SleepTimerWorker.ACTION_STOP_SLEEP_TIMER_PLAYBACK)
        val sleepTimerReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == SleepTimerWorker.ACTION_STOP_SLEEP_TIMER_PLAYBACK) {
                    runOnMainThread {
                        if (exoPlayer.isPlaying) {
                            crossfadeCoordinator.currentPlayer.pause()
                            if (crossfadeCoordinator.isCrossfading) crossfadeCoordinator.nextPlayer.pause()
                        }
                    }
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            sleepTimerReceiver,
            sleepTimerFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        exoPlayer.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "ExoPlayer playback error caught cleanly: ${error.message}", error)
                runOnMainThread {
                    _isPlaying.value = false
                    runCatching {
                        crossfadeCoordinator.currentPlayer.prepare()
                    }
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId > 0) {
                    _audioSessionId.value = audioSessionId
                }
                audioFxController.attachAudioFxSession(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlayingState: Boolean) {
                updateIsPlayingState()
                saveCurrentPlaybackState()
                if (isPlayingState) {
                    val sessionId = exoPlayer.audioSessionId
                    if (sessionId > 0) {
                        _audioSessionId.value = sessionId
                    }
                    audioFxController.attachAudioFxSession(sessionId)
                    _currentSong.value?.let { song ->
                        if (lastRecordedId != song.id) {
                            lastRecordedId = song.id
                            song.id.toLongOrNull()?.let { songId ->
                                playerScope.launch(Dispatchers.IO) {
                                    playlistRepository.recordSongPlayed(songId)
                                }
                            }
                        }
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (isSettingQueue || crossfadeCoordinator.isCrossfading) return
                audioFxController.attachAudioFxSession(exoPlayer.audioSessionId)
                val currentIndex = exoPlayer.currentMediaItemIndex
                if (currentIndex in activeQueue.indices) {
                    val song = activeQueue[currentIndex]
                    val isSongChanged = _currentSong.value?.id != song.id
                    _currentSong.value = song
                    if (isSongChanged) {
                        loadArtworkForIndex(currentIndex)
                        saveCurrentPlaybackState()
                    }
                    if (exoPlayer.isPlaying && lastRecordedId != song.id) {
                        lastRecordedId = song.id
                        song.id.toLongOrNull()?.let { songId ->
                            playerScope.launch(Dispatchers.IO) {
                                playlistRepository.recordSongPlayed(songId)
                            }
                        }
                    }
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                updateIsPlayingState()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                updateIsPlayingState()
                if (playbackState == Player.STATE_ENDED && !crossfadeCoordinator.isCrossfading) {
                    checkAndPlayNextOrStop()
                }
            }
        })
    }

    override fun toggleFavorite(songId: Long, isFavorite: Boolean) {
        runOnMainThread {
            updateSongFavoriteState(songId, isFavorite)
            saveCurrentPlaybackState()
            playerScope.launch(Dispatchers.IO) {
                runCatching {
                    playlistRepository.toggleFavorite(songId, isFavorite)
                }
            }
        }
    }

    private fun updateSongFavoriteState(songIdLong: Long, isFavorite: Boolean) {
        val result = queueCoordinator.updateFavoriteState(
            songIdLong = songIdLong,
            isFavorite = isFavorite,
            currentSong = _currentSong.value,
            activeQueue = activeQueue,
            allSongs = _allSongs.value
        )
        _currentSong.value = result.updatedCurrentSong
        activeQueue = result.updatedQueue
        _queue.value = result.updatedQueue
        _allSongs.value = result.updatedAllSongs
    }

    override fun toggleShuffle() {
        runOnMainThread {
            val nextState = !exoPlayer.shuffleModeEnabled
            exoPlayer.shuffleModeEnabled = nextState
            _isShuffleEnabled.value = nextState
            saveCurrentPlaybackState()
        }
    }

    private fun startCrossfadeVolumeMonitor() {
        crossfadeCoordinator.startCrossfadeVolumeMonitor(
            isPlayingSupplier = { isPlaying.value },
            activeQueueSupplier = { activeQueue },
            artworkCacheSupplier = { artworkCacheManager.artworkCache },
            isAlbumArtworkEnabledSupplier = { isAlbumArtworkEnabled },
            requestAudioFocus = { requestAudioFocus() },
            startPlaybackService = { startPlaybackService() },
            onCurrentSongChanged = { nextSong -> _currentSong.value = nextSong },
            onUpdateIsPlayingState = { updateIsPlayingState() },
            loadArtworkForIndex = { index -> loadArtworkForIndex(index) },
            attachCurrentPlayerAudioFxSession = { audioFxController.attachCurrentPlayerAudioFxSession(crossfadeCoordinator.currentPlayer) },
        )
    }

    private fun loadArtworkForIndex(index: Int) {
        artworkCacheManager.loadArtworkForIndex(
            index = index,
            activeQueue = activeQueue,
            isAlbumArtworkEnabled = isAlbumArtworkEnabled,
            currentMediaItemIndexSupplier = { exoPlayer.currentMediaItemIndex },
            onArtworkLoaded = { idx, updatedMediaItem ->
                exoPlayer.replaceMediaItem(idx, updatedMediaItem)
            }
        )
    }

    fun setSongs(songs: List<SongUiModel>) {
        val mergedSongs = queueCoordinator.mergeSongsWithCache(songs)
        if (mergedSongs.isNotEmpty() || _allSongs.value.isEmpty()) {
            _allSongs.value = mergedSongs
        }
        if (activeQueue.isEmpty()) {
            _queue.value = mergedSongs
        }
        _currentSong.value?.let { current ->
            val updatedCurrent = mergedSongs.find { it.id == current.id }
            if (updatedCurrent != null) {
                _currentSong.value = updatedCurrent
            }
        }
        attachRestoredQueueAndPreparePlayerIfNeeded()
    }

    suspend fun getSavedLastPlayedSongId(): String? {
        return stateSyncManager.getLastPlayedSongId()
    }

    private fun attachRestoredQueueAndPreparePlayerIfNeeded() {
        if (isQueuePreparedForRestoredSong) return
        val current = _currentSong.value ?: return
        val all = _allSongs.value
        if (all.isEmpty()) return

        val matchingIndex = all.indexOfFirst { it.id == current.id }
        val targetQueue = if (matchingIndex >= 0) all else listOf(current)
        val startIndex = if (matchingIndex >= 0) matchingIndex else 0

        activeQueue = targetQueue
        _queue.value = targetQueue
        val mediaItems = targetQueue.map { song ->
            val artBytes = artworkCacheManager.artworkCache[song.id]
            song.toMediaItem(isAlbumArtworkEnabled = isAlbumArtworkEnabled, artworkBytes = artBytes)
        }
        val pos = restoredPositionMs
        runOnMainThread {
            if (crossfadeCoordinator.currentPlayer.currentMediaItem == null) {
                crossfadeCoordinator.currentPlayer.setMediaItems(mediaItems, startIndex, pos)
                crossfadeCoordinator.currentPlayer.prepare()
                loadArtworkForIndex(startIndex)
            }
        }
        isQueuePreparedForRestoredSong = true
    }

    private fun checkAndPlayNextOrStop() {
        runOnMainThread {
            if (exoPlayer.hasNextMediaItem()) {
                exoPlayer.seekToNextMediaItem()
                exoPlayer.play()
            } else {
                exoPlayer.seekTo(0)
                exoPlayer.pause()
            }
        }
    }

    suspend fun stopPlayback() {
        queueJob?.cancel()
        artworkCacheManager.cancelArtworkLoading()
        crossfadeCoordinator.cancelCrossfade { updateIsPlayingState() }
        crossfadeCoordinator.stopCoordinator()
        withContext(Dispatchers.Main) {
            audioFocusManager.setResumeOnFocusGain(false, "stopPlayback")
            abandonAudioFocus()
            audioFxController.releaseEffects()
            playerA.stop()
            playerA.clearMediaItems()
            crossfadeCoordinator.setPlayerVolume(playerA, 1.0f)
            playerB.stop()
            playerB.clearMediaItems()
            crossfadeCoordinator.setPlayerVolume(playerB, 1.0f)
            _currentSong.value = null
            _isPlaying.value = false
            activeQueue = emptyList()
        }
    }

    suspend fun deleteSong(songId: Long): DeleteResult {
        val result = deleteSongUseCase(songId)
        if (result is DeleteResult.Success) {
            val targetIdStr = songId.toString()

            artworkCacheManager.removeCache(targetIdStr)
            queueCoordinator.editedSongsCache.remove(targetIdStr)

            val updatedQueue =
                activeQueue.filter { it.id.toLongOrNull() != songId && it.id != targetIdStr }
            activeQueue = updatedQueue
            _queue.value = updatedQueue

            _allSongs.value =
                _allSongs.value.filter { it.id.toLongOrNull() != songId && it.id != targetIdStr }

            runOnMainThread {
                val current = _currentSong.value
                val isCurrentSongDeleted =
                    current?.id?.toLongOrNull() == songId || current?.id == targetIdStr

                val count = exoPlayer.mediaItemCount
                var deletedIndex = -1
                for (i in 0 until count) {
                    val mediaItem = exoPlayer.getMediaItemAt(i)
                    if (mediaItem.mediaId == targetIdStr) {
                        deletedIndex = i
                        break
                    }
                }

                if (isCurrentSongDeleted) {
                    if (updatedQueue.isNotEmpty()) {
                        playNext()
                    } else {
                        playerScope.launch {
                            stopPlayback()
                        }
                    }
                } else if (deletedIndex != -1) {
                    try {
                        exoPlayer.removeMediaItem(deletedIndex)
                    } catch (_: Exception) {
                    }
                }
            }
        }
        return result
    }

    override fun playNext() {
        runOnMainThread {
            if (!hasNext) return@runOnMainThread
            audioFocusManager.setResumeOnFocusGain(false, "playNext")
            crossfadeCoordinator.cancelCrossfade { updateIsPlayingState() }
            if (exoPlayer.hasNextMediaItem()) {
                if (!requestAudioFocus()) return@runOnMainThread
                exoPlayer.seekToNextMediaItem()
                exoPlayer.play()
            } else {
                val songs = if (activeQueue.isNotEmpty()) activeQueue else _allSongs.value
                val current = _currentSong.value
                if (songs.isNotEmpty() && current != null) {
                    val currentIndex = songs.indexOfFirst { it.id == current.id }
                    if (currentIndex != -1 && currentIndex + 1 in songs.indices) {
                        val nextIndex = currentIndex + 1
                        playerScope.launch {
                            setQueue(songs, nextIndex)
                        }
                    } else if (songs.isNotEmpty() && (exoPlayer.repeatMode == Player.REPEAT_MODE_ALL || crossfadeCoordinator.currentPlayer.repeatMode == Player.REPEAT_MODE_ALL)) {
                        playerScope.launch {
                            setQueue(songs, 0)
                        }
                    }
                }
            }
        }
    }

    override fun playPrevious() {
        playPrevious(forceToPreviousTrack = false)
    }

    override fun playPrevious(forceToPreviousTrack: Boolean) {
        runOnMainThread {
            if (!hasPrevious) return@runOnMainThread
            audioFocusManager.setResumeOnFocusGain(false, "playPrevious")
            crossfadeCoordinator.cancelCrossfade { updateIsPlayingState() }
            if (!forceToPreviousTrack && exoPlayer.currentPosition > 3000L) {
                exoPlayer.seekTo(0L)
                return@runOnMainThread
            }
            if (exoPlayer.hasPreviousMediaItem()) {
                if (!requestAudioFocus()) return@runOnMainThread
                exoPlayer.seekToPreviousMediaItem()
                exoPlayer.play()
            } else {
                val songs = if (activeQueue.isNotEmpty()) activeQueue else _allSongs.value
                val current = _currentSong.value
                if (songs.isNotEmpty() && current != null) {
                    val currentIndex = songs.indexOfFirst { it.id == current.id }
                    if (currentIndex != -1 && currentIndex - 1 in songs.indices) {
                        val prevIndex = currentIndex - 1
                        playerScope.launch {
                            setQueue(songs, prevIndex)
                        }
                    } else if (songs.isNotEmpty() && (exoPlayer.repeatMode == Player.REPEAT_MODE_ALL || crossfadeCoordinator.currentPlayer.repeatMode == Player.REPEAT_MODE_ALL)) {
                        playerScope.launch {
                            setQueue(songs, songs.size - 1)
                        }
                    }
                }
            }
        }
    }

    override fun seekTo(positionMs: Long) {
        runOnMainThread {
            crossfadeCoordinator.cancelCrossfade { updateIsPlayingState() }
            crossfadeCoordinator.currentPlayer.seekTo(positionMs)
            saveCurrentPlaybackState()
        }
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        crossfadeCoordinator.setSpeedAndPitch(speed, pitch)
    }

    private fun startPlaybackService() {
        playbackServiceLauncher.startPlaybackService(audioFocusManager.isAppInForeground())
    }

    suspend fun setQueue(songs: List<SongUiModel>, startIndex: Int = 0) {
        queueJob?.cancel()
        crossfadeCoordinator.cancelCrossfade { updateIsPlayingState() }

        val (processedQueue, isSameQueue) = withContext(Dispatchers.Default) {
            val mapped = queueCoordinator.mergeSongsWithCache(songs)
            val same = activeQueue.size == mapped.size &&
                    activeQueue.map { it.id } == mapped.map { it.id }
            Pair(mapped, same)
        }

        if (processedQueue.isEmpty() || startIndex !in processedQueue.indices) {
            return
        }

        activeQueue = processedQueue
        _queue.value = processedQueue
        val clickedSong = processedQueue[startIndex]

        val mediaItems = withContext(Dispatchers.Default) {
            processedQueue.map { song ->
                val artBytes = artworkCacheManager.artworkCache[song.id]
                song.toMediaItem(isAlbumArtworkEnabled = isAlbumArtworkEnabled, artworkBytes = artBytes)
            }
        }

        withContext(Dispatchers.Main) {
            audioFocusManager.setResumeOnFocusGain(false, "setQueue")
            if (!requestAudioFocus()) {
                Log.w(TAG, "Audio focus request denied in setQueue.")
                return@withContext
            }
            if (isSameQueue && crossfadeCoordinator.currentPlayer.mediaItemCount > 0) {
                try {
                    isSettingQueue = true
                    _currentSong.value = clickedSong
                    crossfadeCoordinator.currentPlayer.seekTo(startIndex, 0L)
                    crossfadeCoordinator.currentPlayer.play()
                } finally {
                    isSettingQueue = false
                }
            } else {
                try {
                    isSettingQueue = true
                    crossfadeCoordinator.currentPlayer.setMediaItems(mediaItems, startIndex, 0L)
                    crossfadeCoordinator.currentPlayer.prepare()
                    crossfadeCoordinator.currentPlayer.play()
                    _currentSong.value = clickedSong
                } finally {
                    isSettingQueue = false
                }
            }
            startPlaybackService()
            loadArtworkForIndex(startIndex)
            saveCurrentPlaybackState()
        }
    }

    suspend fun playSongById(songId: String, songsList: List<SongUiModel>? = null) {
        val targetSongs = songsList ?: _allSongs.value
        val index = targetSongs.indexOfFirst { it.id == songId }

        if (index != -1) {
            val currentPlaying = currentSong.value
            if (currentPlaying?.id == songId) {
                withContext(Dispatchers.Main) {
                    togglePlayPause()
                }
                return
            }
            setQueue(targetSongs, startIndex = index)
        }
    }

    fun playSong(song: SongUiModel) {
        crossfadeCoordinator.cancelCrossfade { updateIsPlayingState() }
        startPlaybackService()
        val finalSong = queueCoordinator.editedSongsCache[song.id] ?: song
        _currentSong.value = finalSong
        activeQueue = listOf(finalSong)
        _queue.value = listOf(finalSong)

        val mediaItem = finalSong.toMediaItem(isAlbumArtworkEnabled = isAlbumArtworkEnabled)
        runOnMainThread {
            audioFocusManager.setResumeOnFocusGain(false, "playSong")
            if (!requestAudioFocus()) return@runOnMainThread
            crossfadeCoordinator.currentPlayer.setMediaItem(mediaItem)
            crossfadeCoordinator.currentPlayer.prepare()
            crossfadeCoordinator.currentPlayer.play()
            saveCurrentPlaybackState()
        }
    }

    override fun playQueueItem(index: Int) {
        runOnMainThread {
            val songs = if (activeQueue.isNotEmpty()) activeQueue else _allSongs.value
            if (index in songs.indices) {
                playerScope.launch {
                    setQueue(songs, index)
                }
            }
        }
    }

    override fun removeFromQueue(index: Int) {
        runOnMainThread {
            val currentQueue =
                if (activeQueue.isNotEmpty()) activeQueue.toMutableList() else _allSongs.value.toMutableList()
            if (index in currentQueue.indices) {
                currentQueue.removeAt(index)
                activeQueue = currentQueue
                _queue.value = currentQueue
                try {
                    exoPlayer.removeMediaItem(index)
                } catch (_: Exception) {
                }
            }
        }
    }

    fun updateSongMetadata(
        songId: Long,
        newTitle: String,
        newArtist: String,
        newAlbum: String,
        newYear: String,
        newGenre: String
    ) {
        val result = queueCoordinator.updateSongMetadata(
            songIdLong = songId,
            newTitle = newTitle,
            newArtist = newArtist,
            newAlbum = newAlbum,
            newYear = newYear,
            newGenre = newGenre,
            currentSong = _currentSong.value,
            activeQueue = activeQueue,
            allSongs = _allSongs.value
        )
        _allSongs.value = result.updatedAllSongs
        activeQueue = result.updatedQueue
        _queue.value = result.updatedQueue
        if (result.updatedCurrentSong != null) {
            _currentSong.value = result.updatedCurrentSong
        }

        runOnMainThread {
            val currentIndex = crossfadeCoordinator.currentPlayer.currentMediaItemIndex
            if (currentIndex in activeQueue.indices) {
                val activeSong = activeQueue[currentIndex]
                if (activeSong.id.toLongOrNull() == songId || activeSong.id == songId.toString()) {
                    val isPlayingNow = crossfadeCoordinator.currentPlayer.isPlaying
                    val currentPosition = crossfadeCoordinator.currentPlayer.currentPosition

                    val updatedMediaItem = activeSong.toMediaItem(isAlbumArtworkEnabled = isAlbumArtworkEnabled)
                    crossfadeCoordinator.currentPlayer.replaceMediaItem(currentIndex, updatedMediaItem)
                    crossfadeCoordinator.currentPlayer.seekTo(currentIndex, currentPosition)
                    if (isPlayingNow) {
                        crossfadeCoordinator.currentPlayer.play()
                    }
                }
            }
        }
    }

    override fun togglePlayPause() {
        runOnMainThread {
            val currentlyPlaying = crossfadeCoordinator.isPlayerActive(crossfadeCoordinator.currentPlayer) ||
                    (crossfadeCoordinator.isCrossfading && crossfadeCoordinator.isPlayerActive(crossfadeCoordinator.nextPlayer))
            if (currentlyPlaying) {
                pause()
            } else {
                play()
            }
        }
    }

    override fun play() {
        playInternal(requestFocus = true, reason = "play")
    }

    fun checkResumeOnForeground() {
        audioFocusManager.checkResumeOnForeground()
    }

    fun playInternal(requestFocus: Boolean = true, reason: String = "playInternal") {
        runOnMainThread {
            val audioMode = (context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.mode ?: AudioManager.MODE_NORMAL
            if (audioFocusManager.isCallActive() || audioMode != AudioManager.MODE_NORMAL) {
                Log.w(TAG, "playInternal blocked: Phone call active or audioMode is not MODE_NORMAL (isCallActive=${audioFocusManager.isCallActive()}, audioMode=$audioMode).")
                audioFocusManager.setResumeOnFocusGain(false, "Call active or non-normal audioMode during playInternal")
                return@runOnMainThread
            }

            audioFocusManager.setResumeOnFocusGain(false, reason)
            val currentlyPlaying = crossfadeCoordinator.isPlayerActive(crossfadeCoordinator.currentPlayer) ||
                    (crossfadeCoordinator.isCrossfading && crossfadeCoordinator.isPlayerActive(crossfadeCoordinator.nextPlayer))
            Log.d(TAG, "playInternal ($reason) starting. requestFocus=$requestFocus, currentlyPlaying=$currentlyPlaying, isServiceRunning=${MusicPlaybackService.isRunning}")
            if (!currentlyPlaying) {
                if (requestFocus) {
                    if (!requestAudioFocus()) {
                        Log.w(TAG, "Audio focus request denied. Playback not started ($reason).")
                        return@runOnMainThread
                    }
                } else {
                    Log.d(TAG, "playInternal ($reason): Skipping requestAudioFocus gate for fallback auto-resume.")
                }
                val state = crossfadeCoordinator.currentPlayer.playbackState
                if (state == Player.STATE_ENDED) {
                    val index = crossfadeCoordinator.currentPlayer.currentMediaItemIndex.coerceAtLeast(0)
                    crossfadeCoordinator.currentPlayer.seekTo(index, 0L)
                    crossfadeCoordinator.currentPlayer.prepare()
                    crossfadeCoordinator.currentPlayer.play()
                } else if (crossfadeCoordinator.currentPlayer.currentMediaItem == null && (_currentSong.value != null || _allSongs.value.isNotEmpty())) {
                    val song = _currentSong.value ?: _allSongs.value.first()
                    _currentSong.value = song
                    val targetQueue =
                        if (activeQueue.isNotEmpty()) activeQueue else if (_allSongs.value.isNotEmpty()) _allSongs.value else listOf(
                            song
                        )
                    val index = targetQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                    activeQueue = targetQueue
                    _queue.value = targetQueue
                    val mediaItems =
                        targetQueue.map { item -> artworkCacheManager.artworkCache[item.id].let { art -> item.toMediaItem(isAlbumArtworkEnabled = isAlbumArtworkEnabled, artworkBytes = art) } }
                    val pos = if (restoredPositionMs > 0L) restoredPositionMs else 0L
                    crossfadeCoordinator.currentPlayer.setMediaItems(mediaItems, index, pos)
                    restoredPositionMs = 0L
                    crossfadeCoordinator.currentPlayer.prepare()
                    crossfadeCoordinator.currentPlayer.play()
                } else {
                    if (state == Player.STATE_IDLE) {
                        crossfadeCoordinator.currentPlayer.prepare()
                    }
                    crossfadeCoordinator.currentPlayer.play()
                    if (crossfadeCoordinator.isCrossfading) {
                        crossfadeCoordinator.nextPlayer.play()
                    }
                }
                startPlaybackService()
                updateIsPlayingState()
                saveCurrentPlaybackState()
                audioFxController.attachCurrentPlayerAudioFxSession(crossfadeCoordinator.currentPlayer)
                Log.d(TAG, "playInternal ($reason) completed. playWhenReady=${crossfadeCoordinator.currentPlayer.playWhenReady}, isPlaying=${crossfadeCoordinator.currentPlayer.isPlaying}, _isPlaying=${_isPlaying.value}, isServiceRunning=${MusicPlaybackService.isRunning}, isServiceForeground=${MusicPlaybackService.isForeground}")
            }
        }
    }

    override fun pause() {
        runOnMainThread {
            audioFocusManager.setResumeOnFocusGain(false, "pause")
            abandonAudioFocus()
            val currentlyPlaying = crossfadeCoordinator.isPlayerActive(crossfadeCoordinator.currentPlayer) ||
                    (crossfadeCoordinator.isCrossfading && crossfadeCoordinator.isPlayerActive(crossfadeCoordinator.nextPlayer))
            if (currentlyPlaying) {
                crossfadeCoordinator.currentPlayer.pause()
                if (crossfadeCoordinator.isCrossfading) {
                    crossfadeCoordinator.nextPlayer.pause()
                }
                updateIsPlayingState()
                saveCurrentPlaybackState()
            }
        }
    }

    fun release() {
        audioFocusManager.release()
    }

    fun resumePlayback() {
        runOnMainThread {
            if (!crossfadeCoordinator.isPlayerActive(crossfadeCoordinator.currentPlayer)) {
                togglePlayPause()
            }
        }
    }

    fun shuffleAll() {
        playerScope.launch {
            var songs = _allSongs.value
            if (songs.isEmpty()) {
                val domainSongs = runCatching { getDeviceSongsUseCase().first() }.getOrDefault(emptyList())
                songs = domainSongs.map { it.toUiModel() }
            }
            if (songs.isNotEmpty()) {
                val shuffled = songs.shuffled()
                setQueue(shuffled, startIndex = 0)
            }
        }
    }
}
