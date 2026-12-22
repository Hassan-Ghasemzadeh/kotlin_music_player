package com.sftwr.cleandevelopment.musicplayer.library.di

import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.player.AudioPreviewPlayer
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.player.AudioTrimPreviewPlayerImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
abstract class TrimModule {

    @Binds
    @ViewModelScoped
    abstract fun bindAudioPreviewPlayer(
        impl: AudioTrimPreviewPlayerImpl
    ): AudioPreviewPlayer
}
