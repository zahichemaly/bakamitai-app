package com.zc.bakamitai.feature.anilist.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/** The file name of [AniListDatabase], under the app's `databases/` directory. Excluded from Auto Backup. */
const val ANILIST_DATABASE_NAME = "anilist.db"

/**
 * The AniList cache (docs/9-anilist.md §4.3): derived data, never backed up. Schema changes bump
 * [Database.version] and add an `AutoMigration`; there is no destructive fallback.
 */
@Database(
    entities = [AniListMatchEntity::class, AniListMediaEntity::class, AniListCastPageEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AniListDatabase : RoomDatabase() {
    abstract fun matchDao(): AniListMatchDao

    abstract fun mediaDao(): AniListMediaDao
}
