package com.sftwr.cleandevelopment.musicplayer.music_player.shortcut

import android.content.Context
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of [ShortcutController] delegating to [AppShortcutManager].
 */
@Singleton
class AppShortcutController @Inject constructor(
    private val appShortcutManager: AppShortcutManager
) : ShortcutController {

    override fun updateAppShortcuts(palette: ColorPalette) {
        appShortcutManager.updateAppShortcuts(palette)
    }

    override fun updateAppShortcuts(context: Context, palette: ColorPalette) {
        appShortcutManager.updateAppShortcuts(palette)
    }
}
