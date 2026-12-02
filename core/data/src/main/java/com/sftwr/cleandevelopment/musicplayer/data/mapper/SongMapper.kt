package com.sftwr.cleandevelopment.musicplayer.data.mapper

import android.content.ContentUris
import android.provider.MediaStore
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song

/**
 * Data mapping functions for converting between data entities and domain models.
 */
internal fun SongEntity.toDomain(): Song = Song(
    id = id,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
    albumArtUri = null,
    duration = duration,
    size = size,
    path = path,
    year = year,
    genre = genre,
    isFavorite = isFavorite,
    playCount = playCount,
    lastPlayedTimestamp = lastPlayedTimestamp,
    dateAdded = dateAdded,
)

internal fun Song.toEntity(): SongEntity = SongEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    duration = duration,
    size = size,
    path = path,
    year = year,
    genre = genre,
    isFavorite = isFavorite,
    playCount = playCount,
    lastPlayedTimestamp = lastPlayedTimestamp,
    dateAdded = dateAdded,
)
