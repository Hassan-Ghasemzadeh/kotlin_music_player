package com.sftwr.cleandevelopment.musicplayer.domain.util

import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage

/**
 * Interface abstraction for applying dynamic application language runtime changes.
 */
interface LocaleApplier {
    fun applyLanguage(language: AppLanguage)
}
