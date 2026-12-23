package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import com.sftwr.cleandevelopment.musicplayer.model.SortDirection
import javax.inject.Inject

/**
 * Interface defining a strategy for sorting songs based on a specific criteria field.
 */
interface SongSortStrategy {
    val field: SongSortField
    fun sort(songs: List<Song>, direction: SortDirection): List<Song>
}

class AlphabeticalSortStrategy : SongSortStrategy {
    override val field = SongSortField.ALPHABETICAL
    override fun sort(songs: List<Song>, direction: SortDirection): List<Song> {
        val comparator = Comparator<Song> { s1, s2 ->
            val titleComp = s1.title.compareTo(s2.title, ignoreCase = true)
            if (titleComp != 0) titleComp else s1.id.compareTo(s2.id)
        }
        return if (direction == SortDirection.ASCENDING) songs.sortedWith(comparator)
        else songs.sortedWith(comparator.reversed())
    }
}

class YearSortStrategy : SongSortStrategy {
    override val field = SongSortField.YEAR
    override fun sort(songs: List<Song>, direction: SortDirection): List<Song> {
        val comparator = Comparator<Song> { s1, s2 ->
            val y1 = s1.year.toIntOrNull() ?: Int.MIN_VALUE
            val y2 = s2.year.toIntOrNull() ?: Int.MIN_VALUE
            val yearComp = y1.compareTo(y2)
            if (yearComp != 0) yearComp else s1.title.compareTo(s2.title, ignoreCase = true)
        }
        return if (direction == SortDirection.ASCENDING) songs.sortedWith(comparator)
        else songs.sortedWith(comparator.reversed())
    }
}

class ArtistSortStrategy : SongSortStrategy {
    override val field = SongSortField.ARTIST
    override fun sort(songs: List<Song>, direction: SortDirection): List<Song> {
        val comparator = Comparator<Song> { s1, s2 ->
            val artistComp = s1.artist.compareTo(s2.artist, ignoreCase = true)
            if (artistComp != 0) artistComp else s1.title.compareTo(s2.title, ignoreCase = true)
        }
        return if (direction == SortDirection.ASCENDING) songs.sortedWith(comparator)
        else songs.sortedWith(comparator.reversed())
    }
}

class AlbumSortStrategy : SongSortStrategy {
    override val field = SongSortField.ALBUM
    override fun sort(songs: List<Song>, direction: SortDirection): List<Song> {
        val comparator = Comparator<Song> { s1, s2 ->
            val albumComp = s1.album.compareTo(s2.album, ignoreCase = true)
            if (albumComp != 0) albumComp else s1.title.compareTo(s2.title, ignoreCase = true)
        }
        return if (direction == SortDirection.ASCENDING) songs.sortedWith(comparator)
        else songs.sortedWith(comparator.reversed())
    }
}

class FolderSortStrategy : SongSortStrategy {
    override val field = SongSortField.FOLDER
    override fun sort(songs: List<Song>, direction: SortDirection): List<Song> {
        val comparator = Comparator<Song> { s1, s2 ->
            val pathComp = s1.path.compareTo(s2.path, ignoreCase = true)
            if (pathComp != 0) pathComp else s1.title.compareTo(s2.title, ignoreCase = true)
        }
        return if (direction == SortDirection.ASCENDING) songs.sortedWith(comparator)
        else songs.sortedWith(comparator.reversed())
    }
}

class DateAddedSortStrategy : SongSortStrategy {
    override val field = SongSortField.DATE_ADDED
    override fun sort(songs: List<Song>, direction: SortDirection): List<Song> {
        val comparator = Comparator<Song> { s1, s2 ->
            val dateComp = s1.dateAdded.compareTo(s2.dateAdded)
            if (dateComp != 0) dateComp else s1.title.compareTo(s2.title, ignoreCase = true)
        }
        return if (direction == SortDirection.ASCENDING) songs.sortedWith(comparator)
        else songs.sortedWith(comparator.reversed())
    }
}

class SizeSortStrategy : SongSortStrategy {
    override val field = SongSortField.SIZE
    override fun sort(songs: List<Song>, direction: SortDirection): List<Song> {
        val comparator = Comparator<Song> { s1, s2 ->
            val sizeComp = s1.size.compareTo(s2.size)
            if (sizeComp != 0) sizeComp else s1.title.compareTo(s2.title, ignoreCase = true)
        }
        return if (direction == SortDirection.ASCENDING) songs.sortedWith(comparator)
        else songs.sortedWith(comparator.reversed())
    }
}

class DurationSortStrategy : SongSortStrategy {
    override val field = SongSortField.DURATION
    override fun sort(songs: List<Song>, direction: SortDirection): List<Song> {
        val comparator = Comparator<Song> { s1, s2 ->
            val durComp = s1.duration.compareTo(s2.duration)
            if (durComp != 0) durComp else s1.title.compareTo(s2.title, ignoreCase = true)
        }
        return if (direction == SortDirection.ASCENDING) songs.sortedWith(comparator)
        else songs.sortedWith(comparator.reversed())
    }
}

class RandomSortStrategy : SongSortStrategy {
    override val field = SongSortField.RANDOM
    override fun sort(songs: List<Song>, direction: SortDirection): List<Song> {
        val shuffled = songs.shuffled()
        return if (direction == SortDirection.ASCENDING) shuffled else shuffled.reversed()
    }
}

class PlayCountSortStrategy : SongSortStrategy {
    override val field = SongSortField.PLAY_COUNT
    override fun sort(songs: List<Song>, direction: SortDirection): List<Song> {
        val comparator = Comparator<Song> { s1, s2 ->
            val playComp = s1.playCount.compareTo(s2.playCount)
            if (playComp != 0) playComp else s1.title.compareTo(s2.title, ignoreCase = true)
        }
        return if (direction == SortDirection.ASCENDING) songs.sortedWith(comparator)
        else songs.sortedWith(comparator.reversed())
    }
}

/**
 * OCP-compliant use case responsible for sorting domain [Song] items using strategy map.
 */
class SortSongsUseCase @Inject constructor() {
    private val strategyMap: Map<SongSortField, SongSortStrategy> = listOf(
        AlphabeticalSortStrategy(),
        YearSortStrategy(),
        ArtistSortStrategy(),
        AlbumSortStrategy(),
        FolderSortStrategy(),
        DateAddedSortStrategy(),
        SizeSortStrategy(),
        DurationSortStrategy(),
        RandomSortStrategy(),
        PlayCountSortStrategy()
    ).associateBy { it.field }

    operator fun invoke(songs: List<Song>, option: SongSortOption): List<Song> {
        if (songs.isEmpty()) return songs
        val strategy = strategyMap[option.field] ?: AlphabeticalSortStrategy()
        return strategy.sort(songs, option.direction)
    }
}
