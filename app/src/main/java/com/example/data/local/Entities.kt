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
    val episodePositionsCsv: String = "",
    val title: String? = null,
    val coverUrl: String? = null,
    val totalEpisodes: Int? = null,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val watchedSet: Set<Int>
        get() = watchedEpisodesCsv.split(',').mapNotNull { it.toIntOrNull() }.toSet()

    val episodePositions: Map<Int, com.example.data.model.EpisodePlaybackPosition>
        get() = parseEpisodePositions(episodePositionsCsv)

    fun positionForEpisode(episode: Int): com.example.data.model.EpisodePlaybackPosition? =
        episodePositions[episode]
            ?: if (lastEpisode == episode && positionMs > 0L) {
                com.example.data.model.EpisodePlaybackPosition(episode, positionMs, 0L)
            } else {
                null
            }

    companion object {
        fun parseEpisodePositions(raw: String): Map<Int, com.example.data.model.EpisodePlaybackPosition> {
            if (raw.isBlank()) return emptyMap()
            val out = LinkedHashMap<Int, com.example.data.model.EpisodePlaybackPosition>()
            raw.split('|').forEach { token ->
                val parts = token.split(':')
                if (parts.size >= 3) {
                    val ep = parts[0].toIntOrNull() ?: return@forEach
                    val pos = parts[1].toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    val dur = parts[2].toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    out[ep] = com.example.data.model.EpisodePlaybackPosition(ep, pos, dur)
                }
            }
            return out
        }

        fun encodeEpisodePositions(
            map: Map<Int, com.example.data.model.EpisodePlaybackPosition>,
        ): String = map.entries
            .sortedBy { it.key }
            .joinToString("|") { (_, v) -> "${v.episode}:${v.positionMs.coerceAtLeast(0L)}:${v.durationMs.coerceAtLeast(0L)}" }
    }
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

@Entity(tableName = "page_bookmarks")
data class PageBookmarkEntity(
    @PrimaryKey val bookmarkKey: String, // "${mediaKey}_${chapterId}_$pageIndex"
    val mediaKey: String,
    val chapterId: String,
    val chapterNumber: String,
    val chapterTitle: String = "",
    val pageIndex: Int,
    val totalPages: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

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
