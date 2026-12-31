package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        LibraryEntryEntity::class,
        SearchHistoryEntity::class,
        BrowseHistoryEntity::class,
        WatchProgressEntity::class,
        ReadProgressEntity::class,
        EpisodeReminderEntity::class,
        CachedJsonEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class SoraiXDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun browseHistoryDao(): BrowseHistoryDao
    abstract fun progressDao(): ProgressDao
    abstract fun reminderDao(): ReminderDao
    abstract fun cacheDao(): CacheDao
}
