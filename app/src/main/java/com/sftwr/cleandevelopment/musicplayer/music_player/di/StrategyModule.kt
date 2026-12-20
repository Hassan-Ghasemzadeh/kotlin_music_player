package com.sftwr.cleandevelopment.musicplayer.music_player.di

import com.sftwr.cleandevelopment.musicplayer.domain.strategy.DefaultStorePolicyStrategy
import com.sftwr.cleandevelopment.musicplayer.domain.strategy.StorePolicyStrategy
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class StrategyModule {

    @Binds
    @Singleton
    abstract fun bindStorePolicyStrategy(
        impl: DefaultStorePolicyStrategy
    ): StorePolicyStrategy
}
