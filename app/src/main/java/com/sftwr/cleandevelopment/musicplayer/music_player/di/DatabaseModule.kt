package com.sftwr.cleandevelopment.musicplayer.music_player.di

import android.content.Context
import androidx.room.Room
import com.sftwr.cleandevelopment.musicplayer.data.source.local.LyricDao
import com.sftwr.cleandevelopment.musicplayer.data.source.local.MusicDatabase
import com.sftwr.cleandevelopment.musicplayer.data.source.local.PlaylistDao
import com.sftwr.cleandevelopment.musicplayer.data.source.local.SongDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideMusicDatabase(
        @ApplicationContext context: Context
    ): MusicDatabase {
        return Room.databaseBuilder(
                context,
                MusicDatabase::class.java,
                MusicDatabase.DATABASE_NAME
            ).addMigrations(MusicDatabase.MIGRATION_5_6, MusicDatabase.MIGRATION_6_7)
            .fallbackToDestructiveMigration(true)
            .build()
    }

    @Provides
    @Singleton
    fun provideSongDao(database: MusicDatabase): SongDao {
        return database.songDao()
    }

    @Provides
    @Singleton
    fun providePlaylistDao(database: MusicDatabase): PlaylistDao {
        return database.playlistDao()
    }

    @Provides
    @Singleton
    fun provideLyricDao(database: MusicDatabase): LyricDao {
        return database.lyricDao()
    }
}
