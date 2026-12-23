package com.sftwr.cleandevelopment.musicplayer.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlphabetIndexMapperTest {

    @Test
    fun testFindSongIndexForLetter_exactAndFallback() {
        val items = listOf("Apple", "Banana", "Cherry", "Date")

        // Exact match
        assertEquals(0, AlphabetIndexMapper.findSongIndexForLetter(items, "A") { it })
        assertEquals(1, AlphabetIndexMapper.findSongIndexForLetter(items, "B") { it })

        // Fallback to next available letter when exact match is missing
        assertEquals(2, AlphabetIndexMapper.findSongIndexForLetter(items, "C") { it })

        // Missing letter beyond max item returns null instead of last index
        assertNull(AlphabetIndexMapper.findSongIndexForLetter(items, "Z") { it })

        // Empty list returns null
        assertNull(AlphabetIndexMapper.findSongIndexForLetter(emptyList<String>(), "A") { it })
    }

    @Test
    fun testFindSongIndexForLetter_stripsBracketsAndPunctuation() {
        val items = listOf("[Asmar]", "(Beatles)", "{Cherry}", "Date")

        assertEquals(0, AlphabetIndexMapper.findSongIndexForLetter(items, "A") { it })
        assertEquals(1, AlphabetIndexMapper.findSongIndexForLetter(items, "B") { it })
        assertEquals(2, AlphabetIndexMapper.findSongIndexForLetter(items, "C") { it })
    }

    @Test
    fun testFindSongIndexForLetter_numbersAndPersianArabic() {
        val items = listOf("123 Song", "باران", "آسمان", "کتاب")

        // Number bucket / digits
        assertEquals(0, AlphabetIndexMapper.findSongIndexForLetter(items, "#") { it })
        assertEquals(0, AlphabetIndexMapper.findSongIndexForLetter(items, "0-9") { it })

        // Persian / Arabic letters
        assertEquals(1, AlphabetIndexMapper.findSongIndexForLetter(items, "ب") { it })
    }

    @Test
    fun testMapSongIndexToListIndex_basicAndHeaders() {
        assertEquals(5, AlphabetIndexMapper.mapSongIndexToListIndex(5, 0, 20))
        assertEquals(6, AlphabetIndexMapper.mapSongIndexToListIndex(5, 1, 20))

        assertNull(AlphabetIndexMapper.mapSongIndexToListIndex(null, 0, 20))
        assertNull(AlphabetIndexMapper.mapSongIndexToListIndex(5, 0, 0))
        assertNull(AlphabetIndexMapper.mapSongIndexToListIndex(-1, 0, 20))
    }

    @Test
    fun testMapSongIndexToListIndex_withInlineAds() {
        val adOffsets = listOf(10, 21)
        val totalItems = 35

        assertEquals(5, AlphabetIndexMapper.mapSongIndexToListIndex(5, 0, totalItems, adOffsets))
        assertEquals(9, AlphabetIndexMapper.mapSongIndexToListIndex(9, 0, totalItems, adOffsets))
        assertEquals(11, AlphabetIndexMapper.mapSongIndexToListIndex(10, 0, totalItems, adOffsets))
        assertEquals(totalItems - 1, AlphabetIndexMapper.mapSongIndexToListIndex(100, 0, totalItems, adOffsets))
    }
}
