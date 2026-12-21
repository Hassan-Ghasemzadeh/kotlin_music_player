package com.sftwr.cleandevelopment.musicplayer.data.repository.widget

import com.sftwr.cleandevelopment.musicplayer.data.util.LrcParser
import com.sftwr.cleandevelopment.musicplayer.domain.model.WidgetPlaybackState
import com.sftwr.cleandevelopment.musicplayer.domain.repository.LyricRepository
import com.sftwr.cleandevelopment.musicplayer.model.Lyric
import com.sftwr.cleandevelopment.musicplayer.model.LyricLine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Collaborator managing lyric observation and caching for [WidgetMusicRepositoryImpl].
 */
internal class WidgetLyricsObserver(
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val lyricRepository: LyricRepository
) {
    private var lyricsObserverJob: Job? = null
    private var currentObservedSongId: Long? = null
    val lyricsCache = ConcurrentHashMap<Long, Lyric>()

    fun observeLyricsForCurrentSong(
        songId: Long,
        currentStateSupplier: () -> WidgetPlaybackState,
        calculateCurrentPositionMs: (WidgetPlaybackState) -> Long,
        onStateUpdated: (WidgetPlaybackState) -> Unit,
        persistStateToDataStore: suspend (WidgetPlaybackState) -> Unit
    ) {
        if (currentObservedSongId == songId && lyricsObserverJob?.isActive == true) {
            return
        }
        currentObservedSongId = songId
        lyricsObserverJob?.cancel()
        lyricsObserverJob = scope.launch(ioDispatcher) {
            lyricRepository.getLyricForSong(songId).collect { fetchedLyric ->
                val mappedLyric = if (fetchedLyric != null && fetchedLyric.content.isNotBlank()) {
                    val linesToUse = if (fetchedLyric.lines.isNotEmpty()) {
                        fetchedLyric.lines
                    } else {
                        val parsed = LrcParser.parse(fetchedLyric.content)
                        if (parsed.lines.isNotEmpty()) {
                            parsed.lines
                        } else {
                            fetchedLyric.content
                                .lines()
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .mapIndexed { index, lineText ->
                                    LyricLine(timeMs = index * 4000L, text = lineText)
                                }
                        }
                    }
                    val sortedLines = linesToUse.sortedBy { it.timeMs }
                    fetchedLyric.copy(lines = sortedLines, isSynced = sortedLines.any { it.timeMs > 0L })
                } else null

                if (mappedLyric != null) {
                    lyricsCache[songId] = mappedLyric
                } else {
                    lyricsCache.remove(songId)
                }

                val timestamp = System.currentTimeMillis()
                val curPos = calculateCurrentPositionMs(currentStateSupplier())
                val updatedState = currentStateSupplier().copy(
                    currentPositionMs = curPos,
                    lyrics = mappedLyric,
                    lastUpdatedTimestamp = timestamp
                )
                onStateUpdated(updatedState)
                persistStateToDataStore(updatedState)
            }
        }
    }

    fun refreshLyricsForSong(songId: Long, currentSongIdSupplier: () -> Long?) {
        lyricsCache.remove(songId)
        if (currentSongIdSupplier() == songId) {
            currentObservedSongId = null
        }
    }
}
