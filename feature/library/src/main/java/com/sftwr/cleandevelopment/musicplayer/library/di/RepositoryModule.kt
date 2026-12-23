package com.sftwr.cleandevelopment.musicplayer.library.di

import com.sftwr.cleandevelopment.musicplayer.data.repository.AudioTrimmerRepositoryImpl
import com.sftwr.cleandevelopment.musicplayer.data.repository.EqualizerRepositoryImpl
import com.sftwr.cleandevelopment.musicplayer.data.repository.MusicRepositoryImpl
import com.sftwr.cleandevelopment.musicplayer.data.repository.PlaylistRepositoryImpl
import com.sftwr.cleandevelopment.musicplayer.data.repository.SongPreferencesRepositoryImpl
import com.sftwr.cleandevelopment.musicplayer.data.repository.WaveformExtractorImpl
import com.sftwr.cleandevelopment.musicplayer.data.source.ContentStreamProvider
import com.sftwr.cleandevelopment.musicplayer.data.source.DefaultContentStreamProvider
import com.sftwr.cleandevelopment.musicplayer.domain.repository.AudioTrimmerRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.EqualizerRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SongPreferencesRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.WaveformExtractor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    /**
     * Binds the implementation of WaveformExtractor to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindWaveformExtractor(
        waveformExtractorImpl: WaveformExtractorImpl,
    ): WaveformExtractor

    /**
     * Binds the implementation of AudioTrimmerRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindAudioTrimmerRepository(
        audioTrimmerRepositoryImpl: AudioTrimmerRepositoryImpl,
    ): AudioTrimmerRepository

    /**
     * Binds the implementation of MusicRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindMusicRepository(
        musicRepositoryImpl: MusicRepositoryImpl,
    ): MusicRepository

    /**
     * Binds the implementation of SongPreferencesRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindSongPreferencesRepository(
        songPreferencesRepositoryImpl: SongPreferencesRepositoryImpl,
    ): SongPreferencesRepository

    /**
     * Binds the implementation of SongSortPreferencesRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindSongSortPreferencesRepository(
        songSortPreferencesRepositoryImpl: com.sftwr.cleandevelopment.musicplayer.data.repository.SongSortPreferencesRepositoryImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.repository.SongSortPreferencesRepository

    /**
     * Binds the implementation of PlaylistRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindPlaylistRepository(
        playlistRepositoryImpl: PlaylistRepositoryImpl,
    ): PlaylistRepository

    /**
     * Binds the implementation of ContentStreamProvider to its default implementation.
     */
    @Binds
    @Singleton
    abstract fun bindContentStreamProvider(
        defaultContentStreamProvider: DefaultContentStreamProvider,
    ): ContentStreamProvider

    /**
     * Binds the implementation of EqualizerRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindEqualizerRepository(
        equalizerRepositoryImpl: EqualizerRepositoryImpl,
    ): EqualizerRepository

    /**
     * Binds the implementation of SoundEffectRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindSoundEffectRepository(
        soundEffectRepositoryImpl: com.sftwr.cleandevelopment.musicplayer.data.repository.SoundEffectRepositoryImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.repository.SoundEffectRepository

    /**
     * Binds the implementation of VisualizerRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindVisualizerRepository(
        visualizerRepositoryImpl: com.sftwr.cleandevelopment.musicplayer.data.repository.VisualizerRepositoryImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.repository.VisualizerRepository

    /**
     * Binds the implementation of SleepTimerRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindSleepTimerRepository(
        sleepTimerRepositoryImpl: com.sftwr.cleandevelopment.musicplayer.data.repository.SleepTimerRepositoryImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.repository.SleepTimerRepository

    /**
     * Binds the implementation of MediaScanRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindMediaScanRepository(
        mediaScanRepositoryImpl: com.sftwr.cleandevelopment.musicplayer.data.repository.MediaScanRepositoryImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.repository.MediaScanRepository

    /**
     * Binds the implementation of PermissionRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindPermissionRepository(
        permissionRepositoryImpl: com.sftwr.cleandevelopment.musicplayer.data.repository.PermissionRepositoryImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.repository.PermissionRepository

    /**
     * Binds the implementation of AppInfoRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindAppInfoRepository(
        appInfoRepositoryImpl: com.sftwr.cleandevelopment.musicplayer.data.repository.AppInfoRepositoryImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.repository.AppInfoRepository

    /**
     * Binds the implementation of SettingsRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        settingsRepositoryImpl: com.sftwr.cleandevelopment.musicplayer.data.repository.SettingsRepositoryImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository

    /**
     * Binds the implementation of PremiumRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindPremiumRepository(
        premiumRepositoryImpl: com.sftwr.cleandevelopment.musicplayer.data.repository.PremiumRepositoryImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.repository.PremiumRepository

    /**
     * Binds the implementation of AdManager to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindAdManager(
        defaultAdManager: com.sftwr.cleandevelopment.musicplayer.data.ad.DefaultAdManager,
    ): com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager

    /**
     * Binds the implementation of RewardedAdManager to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindRewardedAdManager(
        rewardedAdManagerImpl: com.sftwr.cleandevelopment.musicplayer.data.ad.RewardedAdManagerImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.ad.RewardedAdManager

    /**
     * Binds the implementation of LyricRepository to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindLyricRepository(
        lyricRepositoryImpl: com.sftwr.cleandevelopment.musicplayer.data.repository.LyricRepositoryImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.repository.LyricRepository

    /**
     * Binds the implementation of LocaleApplier to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindLocaleApplier(
        localeApplierImpl: com.sftwr.cleandevelopment.musicplayer.data.util.LocaleApplierImpl,
    ): com.sftwr.cleandevelopment.musicplayer.domain.util.LocaleApplier

    /**
     * Binds the implementation of AdSdkProvider to its interface.
     */
    @Binds
    @Singleton
    abstract fun bindAdSdkProvider(
        tapsellAdSdkProvider: com.sftwr.cleandevelopment.musicplayer.data.ad.provider.TapsellAdSdkProvider,
    ): com.sftwr.cleandevelopment.musicplayer.data.ad.provider.AdSdkProvider
}
