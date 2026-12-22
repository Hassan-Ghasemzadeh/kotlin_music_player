package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.Context
import com.sftwr.cleandevelopment.musicplayer.data.repository.widget.WidgetFallbackPlaylistProvider
import com.sftwr.cleandevelopment.musicplayer.data.repository.widget.WidgetLyricsObserver
import com.sftwr.cleandevelopment.musicplayer.data.repository.widget.WidgetPositionTicker
import com.sftwr.cleandevelopment.musicplayer.data.repository.widget.WidgetStatePersister
import com.sftwr.cleandevelopment.musicplayer.domain.di.DefaultDispatcher
import com.sftwr.cleandevelopment.musicplayer.domain.di.IoDispatcher
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.model.WidgetPlaybackState
import com.sftwr.cleandevelopment.musicplayer.domain.player.PlayerControlBridge
import com.sftwr.cleandevelopment.musicplayer.domain.repository.LyricRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.WidgetMusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.widget.WidgetStateNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class WidgetMusicRepositoryImpl @Inject constructor(
    @param:ApplicationContext context: Context,
    lyricRepository: LyricRepository,
    private val playerControlBridgeProvider: Provider<PlayerControlBridge>,
    private val widgetStateNotifierProvider: Provider<WidgetStateNotifier>,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : WidgetMusicRepository {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val fallbackPlaylistProvider = WidgetFallbackPlaylistProvider()
    private val persister = WidgetStatePersister(context) { widgetStateNotifierProvider.get() }
    private val lyricsObserver = WidgetLyricsObserver(scope, ioDispatcher, lyricRepository)
    private val ticker = WidgetPositionTicker(scope, defaultDispatcher)

    @Volatile
    private var basePositionMs: Long = 0L
    @Volatile
    private var lastPositionSystemTime: Long = System.currentTimeMillis()

    private val _stateFlow = MutableStateFlow(
        WidgetPlaybackState(
            currentSong = fallbackPlaylistProvider.initialSong,
            isPlaying = true,
            currentPositionMs = 0L,
            durationMs = 233000L,
            isShuffleEnabled = false,
            isFavorite = true,
            hasNext = true,
            hasPrevious = false,
            lyrics = null
        )
    )

    init {
        scope.launch {
            val restored = persister.restoreState()
            if (restored != null) {
                _stateFlow.value = restored
                updateBasePosition(restored.currentPositionMs)
                restored.currentSong?.id?.let { observeLyricsForCurrentSong(it) }
                startPositionTickerIfNeeded(restored.isPlaying)
            } else {
                val initialSongId = _stateFlow.value.currentSong?.id ?: fallbackPlaylistProvider.initialSong.id
                updateBasePosition(0L)
                observeLyricsForCurrentSong(initialSongId)
                persister.persistStateToDataStore(_stateFlow.value)
                startPositionTickerIfNeeded(_stateFlow.value.isPlaying)
            }
        }
    }

    private fun updateBasePosition(positionMs: Long) {
        basePositionMs = positionMs.coerceAtLeast(0L)
        lastPositionSystemTime = System.currentTimeMillis()
    }

    private fun calculateCurrentPositionMs(state: WidgetPlaybackState): Long {
        if (!state.isPlaying) return state.currentPositionMs
        val elapsed = System.currentTimeMillis() - lastPositionSystemTime
        return (basePositionMs + elapsed).coerceIn(0L, state.durationMs.coerceAtLeast(0L))
    }

    private fun observeLyricsForCurrentSong(songId: Long) {
        lyricsObserver.observeLyricsForCurrentSong(
            songId = songId,
            currentStateSupplier = { _stateFlow.value },
            calculateCurrentPositionMs = { state -> calculateCurrentPositionMs(state) },
            onStateUpdated = { updated -> _stateFlow.value = updated },
            persistStateToDataStore = { state -> persister.persistStateToDataStore(state) }
        )
    }

    private fun startPositionTickerIfNeeded(isPlaying: Boolean) {
        ticker.start(
            isPlaying = isPlaying,
            currentStateSupplier = { _stateFlow.value },
            calculateCurrentPositionMs = { state -> calculateCurrentPositionMs(state) },
            updateBasePosition = { pos -> updateBasePosition(pos) },
            onStateUpdated = { updated -> _stateFlow.value = updated },
            persistStateToDataStore = { state -> persister.persistStateToDataStore(state) },
            widgetStateNotifierProvider = { widgetStateNotifierProvider.get() }
        )
    }

    override fun getWidgetPlaybackState(): Flow<WidgetPlaybackState> = _stateFlow.asStateFlow()

    override suspend fun getWidgetPlaybackStateDirect(): WidgetPlaybackState = _stateFlow.value

    override suspend fun togglePlayPause() {
        val currentState = _stateFlow.value
        val curPos = calculateCurrentPositionMs(currentState)
        val newIsPlaying = !currentState.isPlaying
        val newState = currentState.copy(
            currentPositionMs = curPos,
            isPlaying = newIsPlaying,
            lastUpdatedTimestamp = System.currentTimeMillis()
        )
        _stateFlow.value = newState
        updateBasePosition(curPos)
        persister.persistStateToDataStore(newState)
        startPositionTickerIfNeeded(newIsPlaying)

        runCatching {
            playerControlBridgeProvider.get()?.togglePlayPause()
        }
    }

    override suspend fun skipToNext() {
        val bridge = runCatching { playerControlBridgeProvider.get() }.getOrNull()
        if (bridge != null) {
            runCatching { bridge.playNext() }
            return
        }

        val currentState = _stateFlow.value
        if (!currentState.hasNext) return

        val nextSong = fallbackPlaylistProvider.getNextSong(currentState.isShuffleEnabled)
        val currentPlaying = currentState.isPlaying
        val nextHasNext = fallbackPlaylistProvider.hasNext(currentState.isShuffleEnabled)
        val nextHasPrev = fallbackPlaylistProvider.hasPrevious(currentState.isShuffleEnabled)

        val newState = currentState.copy(
            currentSong = nextSong,
            currentPositionMs = 0L,
            durationMs = nextSong.duration.coerceAtLeast(1L),
            isPlaying = currentPlaying,
            isFavorite = nextSong.isFavorite,
            hasNext = nextHasNext,
            hasPrevious = nextHasPrev,
            lastUpdatedTimestamp = System.currentTimeMillis()
        )
        _stateFlow.value = newState
        updateBasePosition(0L)
        observeLyricsForCurrentSong(nextSong.id)
        persister.persistStateToDataStore(_stateFlow.value)
        startPositionTickerIfNeeded(currentPlaying)
    }

    override suspend fun skipToPrevious() {
        val bridge = runCatching { playerControlBridgeProvider.get() }.getOrNull()
        if (bridge != null) {
            runCatching { bridge.playPrevious() }
            return
        }

        val currentState = _stateFlow.value
        if (!currentState.hasPrevious) return

        val prevSong = fallbackPlaylistProvider.getPreviousSong(currentState.isShuffleEnabled)
        val currentPlaying = currentState.isPlaying
        val prevHasNext = fallbackPlaylistProvider.hasNext(currentState.isShuffleEnabled)
        val prevHasPrev = fallbackPlaylistProvider.hasPrevious(currentState.isShuffleEnabled)

        val newState = currentState.copy(
            currentSong = prevSong,
            currentPositionMs = 0L,
            durationMs = prevSong.duration.coerceAtLeast(1L),
            isPlaying = currentPlaying,
            isFavorite = prevSong.isFavorite,
            hasNext = prevHasNext,
            hasPrevious = prevHasPrev,
            lastUpdatedTimestamp = System.currentTimeMillis()
        )
        _stateFlow.value = newState
        updateBasePosition(0L)
        observeLyricsForCurrentSong(prevSong.id)
        persister.persistStateToDataStore(_stateFlow.value)
        startPositionTickerIfNeeded(currentPlaying)
    }

    override suspend fun toggleShuffle() {
        val currentState = _stateFlow.value
        val curPos = calculateCurrentPositionMs(currentState)
        val newShuffle = !currentState.isShuffleEnabled
        val newHasNext = fallbackPlaylistProvider.hasNext(newShuffle)
        val newHasPrevious = fallbackPlaylistProvider.hasPrevious(newShuffle)
        val newState = currentState.copy(
            currentPositionMs = curPos,
            isShuffleEnabled = newShuffle,
            hasNext = newHasNext,
            hasPrevious = newHasPrevious,
            lastUpdatedTimestamp = System.currentTimeMillis()
        )
        _stateFlow.value = newState
        updateBasePosition(curPos)
        persister.persistStateToDataStore(newState)

        runCatching {
            playerControlBridgeProvider.get()?.toggleShuffle()
        }
    }

    override suspend fun toggleLike() {
        val currentState = _stateFlow.value
        val curPos = calculateCurrentPositionMs(currentState)
        val newFav = !currentState.isFavorite
        val newState = currentState.copy(
            currentPositionMs = curPos,
            isFavorite = newFav,
            currentSong = currentState.currentSong?.copy(isFavorite = newFav),
            lastUpdatedTimestamp = System.currentTimeMillis()
        )
        _stateFlow.value = newState
        updateBasePosition(curPos)
        persister.persistStateToDataStore(newState)

        runCatching {
            currentState.currentSong?.id?.let { songId ->
                playerControlBridgeProvider.get()?.toggleFavorite(songId, newFav)
            }
        }
    }

    override suspend fun seekTo(positionMs: Long) {
        val currentState = _stateFlow.value
        val newPos = positionMs.coerceIn(0L, currentState.durationMs)
        val newState = currentState.copy(
            currentPositionMs = newPos,
            lastUpdatedTimestamp = System.currentTimeMillis()
        )
        _stateFlow.value = newState
        updateBasePosition(newPos)
        persister.persistStateToDataStore(newState)
        startPositionTickerIfNeeded(currentState.isPlaying)

        runCatching {
            playerControlBridgeProvider.get()?.seekTo(newPos)
        }
    }

    override suspend fun updatePlaybackPosition(positionMs: Long) {
        seekTo(positionMs)
    }

    override suspend fun updateWidgetState(state: WidgetPlaybackState) {
        _stateFlow.value = state
        updateBasePosition(state.currentPositionMs)
        state.currentSong?.id?.let { observeLyricsForCurrentSong(it) }
        persister.persistStateToDataStore(state)
        startPositionTickerIfNeeded(state.isPlaying)
    }

    override suspend fun syncPlaybackState(
        songId: Long?,
        title: String?,
        artist: String?,
        album: String?,
        albumArtUri: String?,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        isShuffle: Boolean,
        isFavorite: Boolean,
        hasNext: Boolean,
        hasPrevious: Boolean
    ) {
        val current = _stateFlow.value
        val curSong = current.currentSong
        val resolvedDuration = when {
            durationMs > 1L -> durationMs
            curSong != null && curSong.duration > 1L -> curSong.duration
            current.durationMs > 1L -> current.durationMs
            else -> 1L
        }

        val activeSong = if (songId != null && title != null) {
            Song(
                id = songId,
                title = title,
                artist = artist ?: "Unknown Artist",
                album = album ?: "Unknown Album",
                albumId = -1L,
                contentUri = "",
                albumArtUri = albumArtUri,
                duration = resolvedDuration,
                isFavorite = isFavorite
            )
        } else {
            current.currentSong
        }

        val isSignificantStateChange = current.currentSong?.id != activeSong?.id ||
                current.isPlaying != isPlaying ||
                current.isShuffleEnabled != isShuffle ||
                current.isFavorite != isFavorite ||
                current.hasNext != hasNext ||
                current.hasPrevious != hasPrevious ||
                kotlin.math.abs(current.currentPositionMs - positionMs) > 3000L

        val newState = current.copy(
            currentSong = activeSong,
            isPlaying = isPlaying,
            currentPositionMs = positionMs.coerceAtLeast(0L),
            durationMs = resolvedDuration,
            isShuffleEnabled = isShuffle,
            isFavorite = isFavorite,
            hasNext = hasNext,
            hasPrevious = hasPrevious,
            lastUpdatedTimestamp = if (isSignificantStateChange) System.currentTimeMillis() else current.lastUpdatedTimestamp
        )

        _stateFlow.value = newState
        updateBasePosition(positionMs.coerceAtLeast(0L))
        if (songId != null) {
            observeLyricsForCurrentSong(songId)
        }

        if (isSignificantStateChange) {
            persister.persistStateToDataStore(_stateFlow.value)
        }
        startPositionTickerIfNeeded(isPlaying)
    }

    override suspend fun refreshLyricsForSong(songId: Long) {
        lyricsObserver.refreshLyricsForSong(songId) { _stateFlow.value.currentSong?.id }
        val currentSongId = _stateFlow.value.currentSong?.id
        if (currentSongId == songId) {
            observeLyricsForCurrentSong(songId)
        }
    }
}
