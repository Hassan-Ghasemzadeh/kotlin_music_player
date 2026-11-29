package com.sftwr.cleandevelopment.musicplayer.music_player.di

import com.sftwr.cleandevelopment.musicplayer.domain.model.StoreConfig
import com.sftwr.cleandevelopment.musicplayer.music_player.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StoreConfigModule {

    @Provides
    @Singleton
    fun provideStoreConfig(): StoreConfig {
        return StoreConfig(
            storeName = BuildConfig.STORE_NAME,
            isMyket = BuildConfig.IS_MYKET,
            isBazaar = BuildConfig.IS_BAZAAR,
            showOtherStores = BuildConfig.SHOW_OTHER_STORES
        )
    }
}
