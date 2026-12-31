package com.example.data.repository

import com.example.data.local.BrowseHistoryDao
import com.example.data.local.EpisodeReminderEntity
import com.example.data.local.LibraryDao
import com.example.data.local.LibraryEntryEntity
import com.example.data.local.ProgressDao
import com.example.data.local.ReadProgressEntity
import com.example.data.local.ReminderDao
import com.example.data.local.SearchHistoryDao
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.WatchProgressEntity
import com.example.data.local.toBrowseEntity
import com.example.data.local.toLibraryEntity
import com.example.data.model.BackupLibraryItem
import com.example.data.model.MediaItem
import com.example.data.model.ScheduleEntry
import com.example.data.model.SoraiXBackupPayload
import com.example.data.model.WatchStatus
import com.example.notifications.EpisodeReminderScheduler
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class LibraryRepository(
    private val libraryDao: LibraryDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val browseHistoryDao: BrowseHistoryDao,
    private val progressDao: ProgressDao,
    private val reminderDao: ReminderDao,
    private val reminderScheduler: EpisodeReminderScheduler,
    private val moshi: Moshi,
) {
    private val backupAdapter by lazy { moshi.adapter(SoraiXBackupPayload::class.java).indent("  ") }

    val allEntries: Flow<List<LibraryEntryEntity>> = libraryDao.observeAll()
    val recentSearches: Flow<List<SearchHistoryEntity>> = searchHistoryDao.observeRecent()
    val continueBrowsing = browseHistoryDao.observeRecent()
    val recentWatchProgress: Flow<List<WatchProgressEntity>> = progressDao.observeRecentWatchProgress()
    val recentReadProgress: Flow<List<ReadProgressEntity>> = progressDao.observeRecentReadProgress()
    val episodeReminders: Flow<List<EpisodeReminderEntity>> = reminderDao.observeAll()

    fun observeEntry(mediaId: Int): Flow<LibraryEntryEntity?> = libraryDao.observeById(mediaId)

    fun observeEntryByKey(mediaKey: String): Flow<LibraryEntryEntity?> = libraryDao.observeByKey(mediaKey)

    fun observeWatchProgress(mediaKey: String): Flow<WatchProgressEntity?> =
        progressDao.observeWatchProgress(mediaKey)

    suspend fun getWatchProgress(mediaKey: String): WatchProgressEntity? =
        progressDao.getWatchProgress(mediaKey)

    fun observeReadProgress(mediaKey: String): Flow<ReadProgressEntity?> =
        progressDao.observeReadProgress(mediaKey)

    suspend fun recordWatchProgress(
        mediaKey: String,
        episode: Int,
        positionMs: Long = 0L,
        audio: String = "sub",
        markWatched: Boolean = true,
        title: String? = null,
        coverUrl: String? = null,
        totalEpisodes: Int? = null,
    ) {
        val current = progressDao.getWatchProgress(mediaKey)
        val watched = current?.watchedSet.orEmpty().toMutableSet()
        if (markWatched) watched.add(episode)
        progressDao.upsertWatchProgress(
            WatchProgressEntity(
                mediaKey = mediaKey,
                lastEpisode = episode,
                positionMs = positionMs,
                audio = audio,
                watchedEpisodesCsv = watched.sorted().joinToString(","),
                title = title ?: current?.title,
                coverUrl = coverUrl ?: current?.coverUrl,
                totalEpisodes = totalEpisodes ?: current?.totalEpisodes,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun recordReadProgress(
        mediaKey: String,
        chapterId: String,
        chapterNumber: String,
        pageIndex: Int = 0,
        title: String? = null,
        coverUrl: String? = null,
    ) {
        val current = progressDao.getReadProgress(mediaKey)
        val readIds = current?.readChapterIds.orEmpty().toMutableSet()
        readIds.add(chapterId)
        progressDao.upsertReadProgress(
            ReadProgressEntity(
                mediaKey = mediaKey,
                lastChapterId = chapterId,
                lastChapterNumber = chapterNumber,
                lastPageIndex = pageIndex,
                readChapterIdsCsv = readIds.joinToString("|"),
                title = title ?: current?.title,
                coverUrl = coverUrl ?: current?.coverUrl,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun toggleEpisodeReminder(
        mediaKey: String,
        title: String,
        episode: Int,
        airingAtEpochSeconds: Long,
    ): Boolean {
        val key = "${mediaKey}_$episode"
        val existing = reminderDao.getByKey(key)
        return if (existing != null) {
            reminderDao.deleteByKey(key)
            reminderScheduler.cancelEpisodeAlert(mediaKey, episode)
            false
        } else {
            reminderDao.upsert(
                EpisodeReminderEntity(
                    reminderKey = key,
                    mediaKey = mediaKey,
                    title = title,
                    episode = episode,
                    airingAtEpochSeconds = airingAtEpochSeconds,
                ),
            )
            reminderScheduler.scheduleEpisodeAlert(mediaKey, title, episode, airingAtEpochSeconds)
            true
        }
    }

    suspend fun syncWatchingReminders(entries: List<ScheduleEntry>) {
        val watchingKeys = libraryDao.observeAll().first()
            .filter { it.watchStatus == WatchStatus.WATCHING.name }
            .flatMap { listOfNotNull(it.mediaKey, it.mediaId.toString()) }
            .toSet()
        val nowSec = System.currentTimeMillis() / 1000L
        entries.filter {
            it.airingAtEpochSeconds > nowSec &&
                (it.media.mediaKey in watchingKeys || it.media.id.toString() in watchingKeys)
        }.forEach { entry ->
            val key = "${entry.media.mediaKey}_${entry.episode}"
            if (reminderDao.getByKey(key) == null) {
                val title = entry.media.titleEnglish ?: entry.media.titleRomaji ?: "Anime"
                reminderDao.upsert(
                    EpisodeReminderEntity(
                        reminderKey = key,
                        mediaKey = entry.media.mediaKey,
                        title = title,
                        episode = entry.episode,
                        airingAtEpochSeconds = entry.airingAtEpochSeconds,
                    ),
                )
                reminderScheduler.scheduleEpisodeAlert(
                    mediaKey = entry.media.mediaKey,
                    title = title,
                    episode = entry.episode,
                    airingAtEpochSeconds = entry.airingAtEpochSeconds,
                )
            }
        }
    }

    suspend fun setWatchStatus(item: MediaItem, status: WatchStatus?) {
        val current = libraryDao.getById(item.id) ?: libraryDao.getByKey(item.mediaKey)
        val keepFav = current?.isFavorite ?: false
        if (status == null && !keepFav) {
            libraryDao.deleteById(item.id)
        } else {
            libraryDao.upsert(
                item.toLibraryEntity(
                    watchStatus = status?.name,
                    isFavorite = keepFav,
                ),
            )
        }
    }

    suspend fun toggleFavorite(item: MediaItem) {
        val current = libraryDao.getById(item.id) ?: libraryDao.getByKey(item.mediaKey)
        val nextFav = !(current?.isFavorite ?: false)
        val status = current?.watchStatus
        if (!nextFav && status == null) {
            libraryDao.deleteById(item.id)
        } else {
            libraryDao.upsert(
                item.toLibraryEntity(
                    watchStatus = status,
                    isFavorite = nextFav,
                ),
            )
        }
    }

    suspend fun removeEntry(mediaId: Int) {
        libraryDao.deleteById(mediaId)
    }

    suspend fun restoreEntry(entry: LibraryEntryEntity) {
        libraryDao.upsert(entry)
    }

    suspend fun recordBrowse(item: MediaItem) {
        browseHistoryDao.upsert(item.toBrowseEntity())
    }

    suspend fun addSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            searchHistoryDao.upsert(SearchHistoryEntity(trimmed, System.currentTimeMillis()))
        }
    }

    suspend fun removeSearchQuery(query: String) {
        searchHistoryDao.deleteQuery(query)
    }

    suspend fun clearSearchHistory() {
        searchHistoryDao.clearAll()
    }

    suspend fun clearBrowseHistory() {
        browseHistoryDao.clearAll()
    }

    suspend fun exportBackupJson(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val entries = libraryDao.observeAll().first()
            val payload = SoraiXBackupPayload(
                app = "SoraiX",
                version = 1,
                exportedAt = System.currentTimeMillis(),
                library = entries.map { e ->
                    BackupLibraryItem(
                        mediaId = e.mediaId,
                        mediaKey = e.mediaKey,
                        titleEnglish = e.titleEnglish,
                        titleRomaji = e.titleRomaji,
                        titleNative = e.titleNative,
                        coverUrl = e.coverUrl,
                        bannerUrl = e.bannerUrl,
                        averageScore = e.averageScore,
                        popularity = e.popularity,
                        releaseYear = e.releaseYear,
                        type = e.type,
                        format = e.format,
                        countryOfOrigin = e.countryOfOrigin,
                        mediaStatus = e.mediaStatus,
                        episodes = e.episodes,
                        chapters = e.chapters,
                        genresCsv = e.genresCsv,
                        description = e.description,
                        watchStatus = e.watchStatus,
                        isFavorite = e.isFavorite,
                        updatedAt = e.updatedAt,
                    )
                },
            )
            backupAdapter.toJson(payload)
        }
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(rawJson.length <= 5_000_000) { "Backup file is too large" }
            val parsed = backupAdapter.fromJson(rawJson)
                ?: throw IllegalArgumentException("Invalid backup file")
            require(parsed.app.equals("SoraiX", ignoreCase = true)) {
                "Not a valid SoraiX backup file"
            }
            var count = 0
            parsed.library.forEach { item ->
                if (item.mediaId != 0) {
                    libraryDao.upsert(
                        LibraryEntryEntity(
                            mediaId = item.mediaId,
                            mediaKey = item.mediaKey ?: item.mediaId.toString(),
                            titleEnglish = item.titleEnglish,
                            titleRomaji = item.titleRomaji,
                            titleNative = item.titleNative,
                            coverUrl = item.coverUrl,
                            bannerUrl = item.bannerUrl,
                            averageScore = item.averageScore,
                            popularity = item.popularity,
                            releaseYear = item.releaseYear,
                            type = item.type,
                            format = item.format,
                            countryOfOrigin = item.countryOfOrigin,
                            mediaStatus = item.mediaStatus,
                            episodes = item.episodes,
                            chapters = item.chapters,
                            genresCsv = item.genresCsv,
                            description = item.description,
                            watchStatus = item.watchStatus,
                            isFavorite = item.isFavorite,
                            updatedAt = item.updatedAt,
                        ),
                    )
                    count++
                }
            }
            count
        }
    }
}
