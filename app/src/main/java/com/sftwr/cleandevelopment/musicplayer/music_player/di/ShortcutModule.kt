package com.sftwr.cleandevelopment.musicplayer.music_player.di

import com.sftwr.cleandevelopment.musicplayer.music_player.shortcut.AppShortcutController
import com.sftwr.cleandevelopment.musicplayer.music_player.shortcut.ShortcutController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ShortcutModule {

    @Binds
    @Singleton
    abstract fun bindShortcutController(
        impl: AppShortcutController
    ): ShortcutController
}
