package com.sftwr.cleandevelopment.musicplayer.designsystem.component

import java.util.Locale

/**
 * Pure utility class for mapping alphabet indexer selections to sorted list and item indices.
 */
object AlphabetIndexMapper {

    /**
     * Finds the index of the first item in [items] starting with [letter] (or falling back to the first item at/after [letter]).
     * Strips leading brackets, punctuation, non-alphanumeric characters, and whitespace (e.g., `[Asmar]`).
     * Supports `#` / `0-9` buckets and locale-aware / Persian-Arabic / Latin character comparisons cleanly.
     * Returns `null` if no valid matching item exists.
     */
    fun <T> findSongIndexForLetter(
        items: List<T>,
        letter: String,
        titleSelector: (T) -> String
    ): Int? {
        if (items.isEmpty()) return null

        val target = letter.uppercase(Locale.ROOT)
        val targetChar = target.firstOrNull() ?: return null

        val isNumberBucket = target == "#" || target == "0-9" || targetChar in '0'..'9'

        fun getNormalizedFirstChar(title: String): Char? {
            val trimmed = title.trimStart()
            val cleaned = trimmed.replaceFirst(Regex("^[\\[\\]\\p{P}\\p{S}\\s]+"), "")
            return cleaned.firstOrNull()?.uppercaseChar()
        }

        // 1. Number / Symbol bucket (# / 0-9)
        if (isNumberBucket) {
            val index = items.indexOfFirst { item ->
                val firstChar = getNormalizedFirstChar(titleSelector(item))
                firstChar != null && (firstChar in '0'..'9' || !firstChar.isLetter())
            }
            if (index != -1) return index
        }

        // 2. Exact match for targetChar
        val exactMatchIndex = items.indexOfFirst { item ->
            val firstChar = getNormalizedFirstChar(titleSelector(item))
            firstChar == targetChar
        }
        if (exactMatchIndex != -1) return exactMatchIndex

        // 3. Fallback to first item at or after targetChar alphabetically
        val fallbackIndex = items.indexOfFirst { item ->
            val firstChar = getNormalizedFirstChar(titleSelector(item))
            firstChar != null && firstChar >= targetChar
        }
        if (fallbackIndex != -1) return fallbackIndex

        // 4. Return null instead of blindly jumping to lastIndex
        return null
    }

    /**
     * Maps a song index to the corresponding LazyColumn list index, accounting for leading headers
     * and inline ad items via [adOffsets].
     */
    fun mapSongIndexToListIndex(
        songIndex: Int?,
        leadingHeaderCount: Int,
        totalListItems: Int,
        adOffsets: List<Int> = emptyList()
    ): Int? {
        if (songIndex == null || totalListItems <= 0) return null
        if (songIndex < 0) return null

        var targetIndex = leadingHeaderCount + songIndex
        if (adOffsets.isNotEmpty()) {
            var adsBefore = 0
            for (adIndex in adOffsets.sorted()) {
                if (adIndex <= targetIndex + adsBefore) {
                    adsBefore++
                }
            }
            targetIndex += adsBefore
        }

        return targetIndex.coerceIn(0, totalListItems - 1)
    }
}
