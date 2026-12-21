package com.sftwr.cleandevelopment.musicplayer.data.util

import android.content.Context
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.domain.util.LocaleApplier
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocaleApplierImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : LocaleApplier {
    override fun applyLanguage(language: AppLanguage) {
        LocaleHelper.applyLanguage(context, language)
    }
}
