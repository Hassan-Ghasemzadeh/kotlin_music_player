package com.sftwr.cleandevelopment.musicplayer.domain.util

import java.text.Normalizer

/**
 * Normalizer utility providing text cleaning for search operations.
 * Handles diacritics stripping, case folding, and Arabic/Persian character & digit normalization.
 */
object SearchNormalizer {

    fun normalize(input: String): String {
        if (input.isEmpty()) return ""

        var text = input.trim().lowercase()

        // Persian / Arabic character normalization
        text = text.replace('ك', 'ک')
            .replace('ي', 'ی')
            .replace('ى', 'ی')
            .replace("\u200c", " ") // Zero-width non-joiner to space
            .replace("\u200b", " ") // Zero-width space to space

        // Persian & Arabic Digits to English Digits and strip harakat
        val builder = StringBuilder()
        for (char in text) {
            when (char) {
                in '۰'..'۹' -> builder.append('0' + (char - '۰'))
                in '٠'..'٩' -> builder.append('0' + (char - '٠'))
                in '\u064B'..'\u0652' -> { /* Skip Arabic diacritics (fatha, damma, kasra, etc.) */ }
                else -> builder.append(char)
            }
        }
        text = builder.toString()

        // Strip Latin accents / diacritics
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFD)
        return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }
}

/**
 * Extension function to normalize a string for search matching.
 */
fun String.normalizeForSearch(): String = SearchNormalizer.normalize(this)
