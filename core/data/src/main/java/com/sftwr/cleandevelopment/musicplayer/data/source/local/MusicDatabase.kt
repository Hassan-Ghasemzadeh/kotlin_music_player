package com.sftwr.cleandevelopment.musicplayer.data.source.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sftwr.cleandevelopment.musicplayer.data.model.LyricEntity
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistEntity
import com.sftwr.cleandevelopment.musicplayer.data.model.PlaylistSongCrossRef
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity

@Database(
    entities = [
        SongEntity::class,
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        LyricEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class MusicDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun lyricDao(): LyricDao

    companion object {
        const val DATABASE_NAME = "music_player_db"

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_songs_cache_path` ON `songs_cache` (`path`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_songs_cache_albumId` ON `songs_cache` (`albumId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_songs_cache_artist` ON `songs_cache` (`artist`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_songs_cache_genre` ON `songs_cache` (`genre`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_songs_cache_isFavorite` ON `songs_cache` (`isFavorite`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_songs_cache_lastPlayedTimestamp` ON `songs_cache` (`lastPlayedTimestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_songs_cache_playCount` ON `songs_cache` (`playCount`)")

                db.execSQL("CREATE TABLE IF NOT EXISTS `lyrics_new` (`songId` INTEGER NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `content` TEXT NOT NULL, `isSynced` INTEGER NOT NULL, `lastModified` INTEGER NOT NULL, PRIMARY KEY(`songId`), FOREIGN KEY(`songId`) REFERENCES `songs_cache`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
                db.execSQL("INSERT INTO `lyrics_new` SELECT * FROM `lyrics` WHERE `songId` IN (SELECT `id` FROM `songs_cache`)")
                db.execSQL("DROP TABLE `lyrics`")
                db.execSQL("ALTER TABLE `lyrics_new` RENAME TO `lyrics`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_lyrics_songId` ON `lyrics` (`songId`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `playlists` ADD COLUMN `uuid` TEXT DEFAULT NULL")
            }
        }
    }
}
