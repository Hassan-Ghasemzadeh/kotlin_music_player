package com.sftwr.cleandevelopment.musicplayer.library.di

import com.sftwr.cleandevelopment.musicplayer.domain.controller.AmplifierController
import com.sftwr.cleandevelopment.musicplayer.domain.controller.SoundBalanceController
import com.sftwr.cleandevelopment.musicplayer.library.core.amplifier.AmplifierControllerImpl
import com.sftwr.cleandevelopment.musicplayer.library.core.soundbalance.SoundBalanceControllerImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AudioEffectModule {

    @Binds
    @Singleton
    abstract fun bindAmplifierController(
        impl: AmplifierControllerImpl
    ): AmplifierController

    @Binds
    @Singleton
    abstract fun bindSoundBalanceController(
        impl: SoundBalanceControllerImpl
    ): SoundBalanceController
}
