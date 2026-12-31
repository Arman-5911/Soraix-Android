package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LibraryEntryEntity::class,
        SearchHistoryEntity::class,
        BrowseHistoryEntity::class,
        WatchProgressEntity::class,
        ReadProgressEntity::class,
        PageBookmarkEntity::class,
        EpisodeReminderEntity::class,
        CachedJsonEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class SoraiXDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun browseHistoryDao(): BrowseHistoryDao
    abstract fun progressDao(): ProgressDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun reminderDao(): ReminderDao
    abstract fun cacheDao(): CacheDao

    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE watch_progress ADD COLUMN episodePositionsCsv TEXT NOT NULL DEFAULT ''",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS page_bookmarks (
                        bookmarkKey TEXT NOT NULL PRIMARY KEY,
                        mediaKey TEXT NOT NULL,
                        chapterId TEXT NOT NULL,
                        chapterNumber TEXT NOT NULL,
                        chapterTitle TEXT NOT NULL DEFAULT '',
                        pageIndex INTEGER NOT NULL,
                        totalPages INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }
    }
}
