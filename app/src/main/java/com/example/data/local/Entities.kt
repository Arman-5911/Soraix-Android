package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.MediaItem

@Entity(tableName = "library_entries")
data class LibraryEntryEntity(
    @PrimaryKey val mediaId: Int,
    val mediaKey: String = mediaId.toString(),
    val malId: Int? = null,
    val slug: String? = null,
    val mode: String? = null,
    val titleEnglish: String?,
    val titleRomaji: String?,
    val titleNative: String?,
    val coverUrl: String?,
    val bannerUrl: String?,
    val averageScore: Int?,
    val popularity: Int?,
    val releaseYear: Int?,
    val type: String?,
    val format: String?,
    val countryOfOrigin: String?,
    val mediaStatus: String?,
    val episodes: Int?,
    val chapters: Int?,
    val genresCsv: String,
    val description: String?,
    val watchStatus: String?, // WatchStatus enum name or null
    val isFavorite: Boolean,
    val updatedAt: Long,
) {
    fun toMediaItem(): MediaItem = MediaItem(
        id = mediaId,
        mediaKey = mediaKey,
        malId = malId,
        slug = slug,
        mode = mode,
        titleEnglish = titleEnglish,
        titleRomaji = titleRomaji,
        titleNative = titleNative,
        coverUrl = coverUrl,
        bannerUrl = bannerUrl,
        averageScore = averageScore,
        popularity = popularity,
        releaseYear = releaseYear,
        type = type,
        format = format,
        countryOfOrigin = countryOfOrigin,
        status = mediaStatus,
        episodes = episodes,
        chapters = chapters,
        genres = genresCsv.split('|').filter { it.isNotBlank() },
        description = description,
    )
}

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestamp: Long,
)

@Entity(tableName = "browse_history")
data class BrowseHistoryEntity(
    @PrimaryKey val mediaId: Int,
    val mediaKey: String = mediaId.toString(),
    val malId: Int? = null,
    val slug: String? = null,
    val mode: String? = null,
    val titleEnglish: String?,
    val titleRomaji: String?,
    val titleNative: String?,
    val coverUrl: String?,
    val type: String?,
    val format: String?,
    val countryOfOrigin: String?,
    val averageScore: Int?,
    val releaseYear: Int?,
    val timestamp: Long,
) {
    fun toMediaItem(): MediaItem = MediaItem(
        id = mediaId,
        mediaKey = mediaKey,
        malId = malId,
        slug = slug,
        mode = mode,
        titleEnglish = titleEnglish,
        titleRomaji = titleRomaji,
        titleNative = titleNative,
        coverUrl = coverUrl,
        type = type,
        format = format,
        countryOfOrigin = countryOfOrigin,
        averageScore = averageScore,
        releaseYear = releaseYear,
    )
}

@Entity(tableName = "watch_progress")
data class WatchProgressEntity(
    @PrimaryKey val mediaKey: String,
    val lastEpisode: Int,
    val positionMs: Long = 0L,
    val audio: String = "sub",
    val watchedEpisodesCsv: String = "",
    val title: String? = null,
    val coverUrl: String? = null,
    val totalEpisodes: Int? = null,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val watchedSet: Set<Int>
        get() = watchedEpisodesCsv.split(',').mapNotNull { it.toIntOrNull() }.toSet()
}

@Entity(tableName = "read_progress")
data class ReadProgressEntity(
    @PrimaryKey val mediaKey: String,
    val lastChapterId: String,
    val lastChapterNumber: String,
    val lastPageIndex: Int = 0,
    val readChapterIdsCsv: String = "",
    val title: String? = null,
    val coverUrl: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val readChapterIds: Set<String>
        get() = readChapterIdsCsv.split('|').filter { it.isNotBlank() }.toSet()
}

@Entity(tableName = "episode_reminders")
data class EpisodeReminderEntity(
    @PrimaryKey val reminderKey: String, // "${mediaKey}_$episode"
    val mediaKey: String,
    val title: String,
    val episode: Int,
    val airingAtEpochSeconds: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_json")
data class CachedJsonEntity(
    @PrimaryKey val cacheKey: String,
    val payload: String,
    val updatedAt: Long,
)

fun MediaItem.toLibraryEntity(
    watchStatus: String?,
    isFavorite: Boolean,
    updatedAt: Long = System.currentTimeMillis(),
): LibraryEntryEntity = LibraryEntryEntity(
    mediaId = id,
    mediaKey = mediaKey,
    malId = malId,
    slug = slug,
    mode = mode,
    titleEnglish = titleEnglish,
    titleRomaji = titleRomaji,
    titleNative = titleNative,
    coverUrl = coverUrl,
    bannerUrl = bannerUrl,
    averageScore = averageScore,
    popularity = popularity,
    releaseYear = releaseYear,
    type = type,
    format = format,
    countryOfOrigin = countryOfOrigin,
    mediaStatus = status,
    episodes = episodes,
    chapters = chapters,
    genresCsv = genres.joinToString("|"),
    description = description,
    watchStatus = watchStatus,
    isFavorite = isFavorite,
    updatedAt = updatedAt,
)

fun MediaItem.toBrowseEntity(timestamp: Long = System.currentTimeMillis()): BrowseHistoryEntity =
    BrowseHistoryEntity(
        mediaId = id,
        mediaKey = mediaKey,
        malId = malId,
        slug = slug,
        mode = mode,
        titleEnglish = titleEnglish,
        titleRomaji = titleRomaji,
        titleNative = titleNative,
        coverUrl = coverUrl,
        type = type,
        format = format,
        countryOfOrigin = countryOfOrigin,
        averageScore = averageScore,
        releaseYear = releaseYear,
        timestamp = timestamp,
    )
