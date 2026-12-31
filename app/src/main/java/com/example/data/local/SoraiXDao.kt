package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query("SELECT * FROM library_entries ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<LibraryEntryEntity>>

    @Query("SELECT * FROM library_entries WHERE mediaId = :mediaId LIMIT 1")
    fun observeById(mediaId: Int): Flow<LibraryEntryEntity?>

    @Query("SELECT * FROM library_entries WHERE mediaKey = :mediaKey LIMIT 1")
    fun observeByKey(mediaKey: String): Flow<LibraryEntryEntity?>

    @Query("SELECT * FROM library_entries WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getById(mediaId: Int): LibraryEntryEntity?

    @Query("SELECT * FROM library_entries WHERE mediaKey = :mediaKey LIMIT 1")
    suspend fun getByKey(mediaKey: String): LibraryEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: LibraryEntryEntity)

    @Query("DELETE FROM library_entries WHERE mediaId = :mediaId")
    suspend fun deleteById(mediaId: Int)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT 12")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteQuery(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface BrowseHistoryDao {
    @Query("SELECT * FROM browse_history ORDER BY timestamp DESC LIMIT 16")
    fun observeRecent(): Flow<List<BrowseHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: BrowseHistoryEntity)

    @Query("DELETE FROM browse_history")
    suspend fun clearAll()
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM watch_progress ORDER BY updatedAt DESC")
    suspend fun getAllWatchProgress(): List<WatchProgressEntity>

    @Query("SELECT * FROM watch_progress ORDER BY updatedAt DESC LIMIT 12")
    fun observeRecentWatchProgress(): Flow<List<WatchProgressEntity>>

    @Query("SELECT * FROM watch_progress WHERE mediaKey = :mediaKey LIMIT 1")
    fun observeWatchProgress(mediaKey: String): Flow<WatchProgressEntity?>

    @Query("SELECT * FROM watch_progress WHERE mediaKey = :mediaKey LIMIT 1")
    suspend fun getWatchProgress(mediaKey: String): WatchProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchProgress(progress: WatchProgressEntity)

    @Query("SELECT * FROM read_progress ORDER BY updatedAt DESC")
    suspend fun getAllReadProgress(): List<ReadProgressEntity>

    @Query("SELECT * FROM read_progress ORDER BY updatedAt DESC LIMIT 12")
    fun observeRecentReadProgress(): Flow<List<ReadProgressEntity>>

    @Query("SELECT * FROM read_progress WHERE mediaKey = :mediaKey LIMIT 1")
    fun observeReadProgress(mediaKey: String): Flow<ReadProgressEntity?>

    @Query("SELECT * FROM read_progress WHERE mediaKey = :mediaKey LIMIT 1")
    suspend fun getReadProgress(mediaKey: String): ReadProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadProgress(progress: ReadProgressEntity)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM page_bookmarks WHERE mediaKey = :mediaKey ORDER BY createdAt DESC")
    fun observeByMediaKey(mediaKey: String): Flow<List<PageBookmarkEntity>>

    @Query("SELECT * FROM page_bookmarks ORDER BY createdAt DESC")
    suspend fun getAll(): List<PageBookmarkEntity>

    @Query("SELECT * FROM page_bookmarks WHERE bookmarkKey = :key LIMIT 1")
    suspend fun getByKey(key: String): PageBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bookmark: PageBookmarkEntity)

    @Query("DELETE FROM page_bookmarks WHERE bookmarkKey = :key")
    suspend fun deleteByKey(key: String)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM episode_reminders ORDER BY airingAtEpochSeconds ASC")
    fun observeAll(): Flow<List<EpisodeReminderEntity>>

    @Query("SELECT * FROM episode_reminders WHERE reminderKey = :key LIMIT 1")
    suspend fun getByKey(key: String): EpisodeReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: EpisodeReminderEntity)

    @Query("DELETE FROM episode_reminders WHERE reminderKey = :key")
    suspend fun deleteByKey(key: String)
}

@Dao
interface CacheDao {
    @Query("SELECT * FROM cached_json WHERE cacheKey = :key LIMIT 1")
    suspend fun get(key: String): CachedJsonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entry: CachedJsonEntity)
}
