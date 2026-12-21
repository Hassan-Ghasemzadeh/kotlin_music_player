package com.sftwr.cleandevelopment.musicplayer.music_player.shortcut

import android.content.Context
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of [ShortcutController] delegating to [AppShortcutManager].
 */
@Singleton
class AppShortcutController @Inject constructor(
    @param:ApplicationContext private val context: Context
) : ShortcutController {

    override fun updateAppShortcuts(context: Context, palette: ColorPalette) {
        AppShortcutManager.updateAppShortcuts(context, palette)
    }

    override fun updateAppShortcuts(palette: ColorPalette) {
        AppShortcutManager.updateAppShortcuts(context, palette)
    }
}
