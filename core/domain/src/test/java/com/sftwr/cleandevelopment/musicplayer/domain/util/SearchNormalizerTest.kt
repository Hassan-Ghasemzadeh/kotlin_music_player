package com.sftwr.cleandevelopment.musicplayer.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchNormalizerTest {

    @Test
    fun normalize_basicString_convertsToLowercaseAndTrimmed() {
        assertEquals("hello world", "  Hello World  ".normalizeForSearch())
    }

    @Test
    fun normalize_latinDiacritics_stripsAccents() {
        assertEquals("cafe", "Café".normalizeForSearch())
        assertEquals("senor", "Señor".normalizeForSearch())
        assertEquals("ubermensch", "Übermensch".normalizeForSearch())
    }

    @Test
    fun normalize_persianArabicCharacters_normalizesVariants() {
        assertEquals("کیک", "كيك".normalizeForSearch())
        assertEquals("چای", "چاي".normalizeForSearch())
        assertEquals("علی", "على".normalizeForSearch())
    }

    @Test
    fun normalize_persianArabicDigits_convertsToAsciiDigits() {
        assertEquals("track 123", "track ۱۲۳".normalizeForSearch())
        assertEquals("album 456", "album ٤٥٦".normalizeForSearch())
    }

    @Test
    fun normalize_arabicTashkeel_removesHarakat() {
        assertEquals("محمد", "محمَّد".normalizeForSearch())
        assertEquals("سلام", "سَلَامٌ".normalizeForSearch())
    }

    @Test
    fun normalize_emptyAndBlank_returnsEmptyString() {
        assertEquals("", "".normalizeForSearch())
        assertEquals("", "   ".normalizeForSearch())
    }
}
