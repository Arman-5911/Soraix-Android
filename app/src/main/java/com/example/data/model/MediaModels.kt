package com.example.data.model

import com.squareup.moshi.JsonClass

enum class TitleLanguage(val label: String) {
    ENGLISH("English"),
    ROMAJI("Romaji"),
    NATIVE("Native"),
}

enum class MediaTypeFilter(val label: String) {
    ALL("All"),
    ANIME("Anime"),
    MOVIE("Movies"),
    MANGA("Manga"),
    MANHWA("Manhwa"),
    MANHUA("Manhua"),
    DONGHUA("Donghua"),
}

enum class SortOption(val label: String, val aniListSort: String, val soraixCatalogSort: String, val soraixUniverseSort: String) {
    POPULARITY("Popularity", "POPULARITY_DESC", "Most Popular", "popular"),
    TRENDING("Trending", "TRENDING_DESC", "Trending", "trending"),
    RATING("Rating", "SCORE_DESC", "Top Rated", "rated"),
    RELEASE_DATE("Newest", "START_DATE_DESC", "Release Date", "popular"),
}

enum class WatchStatus(val label: String) {
    WATCHING("Watching"),
    COMPLETED("Completed"),
    PLAN_TO_WATCH("Plan to Watch"),
    ON_HOLD("On Hold"),
    DROPPED("Dropped"),
    ;

    companion object {
        fun fromName(value: String?): WatchStatus? = entries.firstOrNull { it.name == value }
    }
}

enum class LibraryTab(val label: String) {
    ALL("All"),
    WATCHING("Watching"),
    COMPLETED("Completed"),
    PLAN_TO_WATCH("Plan to Watch"),
    ON_HOLD("On Hold"),
    DROPPED("Dropped"),
    FAVORITES("Favorites"),
}

enum class DataSource {
    LIVE,
    CACHED,
}

@JsonClass(generateAdapter = true)
data class MediaItem(
    val id: Int,
    val mediaKey: String = id.toString(),
    val malId: Int? = null,
    val anilistId: Int? = null,
    val slug: String? = null,
    val mode: String? = null, // anime | manga | manhwa | manhua | donghua
    val titleEnglish: String? = null,
    val titleRomaji: String? = null,
    val titleNative: String? = null,
    val coverUrl: String? = null,
    val bannerUrl: String? = null,
    val averageScore: Int? = null, // normalized 0..100
    val popularity: Int? = null,
    val releaseYear: Int? = null,
    val season: String? = null,
    val type: String? = null, // ANIME | MANGA
    val format: String? = null, // TV, MOVIE, OVA, ONA, MANGA, etc.
    val countryOfOrigin: String? = null, // JP, KR, CN, TW
    val status: String? = null,
    val episodes: Int? = null,
    val subEpisodes: Int? = null,
    val dubEpisodes: Int? = null,
    val chapters: Int? = null,
    val volumes: Int? = null,
    val duration: Int? = null,
    val genres: List<String> = emptyList(),
    val description: String? = null,
    val nextAiringEpisode: Int? = null,
    val nextAiringAtEpochSeconds: Long? = null,
) {
    val isReadableComic: Boolean
        get() = type.equals("MANGA", ignoreCase = true) ||
            mode.equals("manga", ignoreCase = true) ||
            mode.equals("manhwa", ignoreCase = true) ||
            mode.equals("manhua", ignoreCase = true) ||
            mediaKey.startsWith("md-")

    val streamTargetId: Int?
        get() = malId ?: mediaKey.toIntOrNull() ?: id.takeIf { it > 0 && !mediaKey.startsWith("md-") }

    fun displayTitle(language: TitleLanguage): String {
        val preferred = when (language) {
            TitleLanguage.ENGLISH -> titleEnglish ?: titleRomaji ?: titleNative
            TitleLanguage.ROMAJI -> titleRomaji ?: titleEnglish ?: titleNative
            TitleLanguage.NATIVE -> titleNative ?: titleRomaji ?: titleEnglish
        }
        return preferred?.takeIf { it.isNotBlank() } ?: "Untitled"
    }

    val contentTypeLabel: String
        get() = when {
            mode.equals("manhwa", ignoreCase = true) -> "Manhwa"
            mode.equals("manhua", ignoreCase = true) -> "Manhua"
            mode.equals("donghua", ignoreCase = true) -> "Donghua"
            mode.equals("manga", ignoreCase = true) -> "Manga"
            type == "MANGA" && countryOfOrigin == "KR" -> "Manhwa"
            type == "MANGA" && countryOfOrigin == "CN" -> "Manhua"
            type == "ANIME" && countryOfOrigin == "CN" -> "Donghua"
            format.equals("MOVIE", ignoreCase = true) -> "Movie"
            format.equals("TV", ignoreCase = true) -> "Anime"
            format.equals("TV_SHORT", ignoreCase = true) -> "Short"
            format.equals("OVA", ignoreCase = true) -> "OVA"
            format.equals("ONA", ignoreCase = true) -> "ONA"
            format.equals("SPECIAL", ignoreCase = true) -> "Special"
            format.equals("NOVEL", ignoreCase = true) -> "Novel"
            format.equals("ONE_SHOT", ignoreCase = true) -> "One-Shot"
            type == "MANGA" -> "Manga"
            else -> format?.replace('_', ' ') ?: type ?: "Anime"
        }

    val formattedScore: String?
        get() = averageScore?.takeIf { it > 0 }?.let { String.format(java.util.Locale.US, "%.1f", it / 10.0) }

    val shortMeta: String
        get() = buildList {
            releaseYear?.let { add(it.toString()) }
            when {
                !isReadableComic && episodes != null && episodes > 0 -> add("$episodes ep")
                isReadableComic && chapters != null && chapters > 0 -> add("$chapters ch")
            }
        }.joinToString(" • ")

    val cleanDescription: String
        get() = description
            ?.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            ?.replace(Regex("<[^>]*>"), "")
            ?.replace("&amp;", "&")
            ?.replace("&lt;", "<")
            ?.replace("&gt;", ">")
            ?.replace("&quot;", "\"")
            ?.replace("&#039;", "'")
            ?.replace("&nbsp;", " ")
            ?.trim()
            .orEmpty()

    val formattedStatus: String
        get() = when (status?.uppercase()) {
            "RELEASING", "CURRENTLY AIRING", "ONGOING" -> if (!isReadableComic) "Airing" else "Publishing"
            "FINISHED", "COMPLETED" -> "Completed"
            "NOT_YET_RELEASED", "UPCOMING" -> "Upcoming"
            "CANCELLED" -> "Cancelled"
            "HIATUS" -> "Hiatus"
            else -> status?.replace('_', ' ')?.replaceFirstChar { it.uppercase() } ?: "Unknown"
        }
}

@JsonClass(generateAdapter = true)
data class MediaRelation(
    val relationType: String?,
    val media: MediaItem,
)

@JsonClass(generateAdapter = true)
data class MediaDetail(
    val item: MediaItem,
    val studios: List<String> = emptyList(),
    val creators: List<String> = emptyList(),
    val synonyms: List<String> = emptyList(),
    val relations: List<MediaRelation> = emptyList(),
    val recommendations: List<MediaItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ScheduleEntry(
    val scheduleId: Int,
    val episode: Int,
    val airingAtEpochSeconds: Long,
    val media: MediaItem,
)

// ─── Streaming / Watch Models ─────────────────────────────────────────────────
data class StreamSource(
    val url: String,
    val quality: String? = null,
    val type: String? = null, // hls | mp4
    val audio: String? = null,
)

data class StreamCaption(
    val url: String? = null,
    val vtt: String? = null,
    val language: String? = null,
    val label: String? = null,
)

data class StreamServer(
    val name: String,
    val url: String,
    val protocol: String = "embed",
)

data class StreamPayload(
    val episode: Int,
    val provider: String? = null,
    val audio: String = "sub",
    val audioTrackLanguage: String? = null,
    val introStart: Double? = null,
    val introEnd: Double? = null,
    val sources: List<StreamSource> = emptyList(),
    val captions: List<StreamCaption> = emptyList(),
    val servers: List<StreamServer> = emptyList(),
    val errorMessage: String? = null,
)

data class DubAvailabilityInfo(
    val hasEnglishDub: Boolean,
    val dubEpisodeCount: Int,
    val isOngoingDub: Boolean = false,
    val checkedFromSource: Boolean = true,
)

// ─── Manga / Manhwa / Manhua Chapter Models ───────────────────────────────────
data class ChapterItem(
    val id: String,
    val number: String,
    val title: String,
    val source: String,
    val provider: String,
)

data class ChaptersResult(
    val resolvedMediaKey: String,
    val chapters: List<ChapterItem>,
    val availableLanguages: List<String> = listOf("en"),
    val provider: String? = null,
)

data class ChapterPagesResult(
    val chapterId: String,
    val pages: List<String>,
)

data class HomeFeedData(
    val featured: List<MediaItem>,
    val trending: List<MediaItem>,
    val popularMovies: List<MediaItem>,
    val airingNow: List<MediaItem>,
    val upcoming: List<MediaItem>,
    val completed: List<MediaItem>,
    val mangaManhwa: List<MediaItem>,
    val recommended: List<MediaItem>,
    val source: DataSource,
    val updatedAtMillis: Long,
)

enum class SubtitleStyle(val label: String) {
    CLASSIC("Classic"),
    BOXED("Boxed"),
    AMBER("Warm Amber"),
    HIGH_CONTRAST("High Contrast"),
}

enum class ReaderTint(val label: String) {
    NONE("Original"),
    SEPIA("Sepia"),
    AMBER("Warm"),
    DARK_INK("Cool Dim"),
}

data class EpisodePlaybackPosition(
    val episode: Int,
    val positionMs: Long,
    val durationMs: Long,
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

@JsonClass(generateAdapter = true)
data class SoraiXBackupPayload(
    val app: String = "SoraiX",
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val library: List<BackupLibraryItem> = emptyList(),
    val watchProgress: List<BackupWatchProgressItem> = emptyList(),
    val readProgress: List<BackupReadProgressItem> = emptyList(),
    val bookmarks: List<BackupBookmarkItem> = emptyList(),
    val preferences: BackupPreferences? = null,
)

@JsonClass(generateAdapter = true)
data class BackupWatchProgressItem(
    val mediaKey: String,
    val lastEpisode: Int,
    val positionMs: Long = 0L,
    val audio: String = "sub",
    val watchedEpisodesCsv: String = "",
    val episodePositionsCsv: String = "",
    val title: String? = null,
    val coverUrl: String? = null,
    val totalEpisodes: Int? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class BackupReadProgressItem(
    val mediaKey: String,
    val lastChapterId: String,
    val lastChapterNumber: String,
    val lastPageIndex: Int = 0,
    val readChapterIdsCsv: String = "",
    val title: String? = null,
    val coverUrl: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class BackupBookmarkItem(
    val bookmarkKey: String,
    val mediaKey: String,
    val chapterId: String,
    val chapterNumber: String,
    val chapterTitle: String = "",
    val pageIndex: Int = 0,
    val totalPages: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class BackupPreferences(
    val themeMode: String? = null,
    val titleLanguage: String? = null,
    val notificationsEnabled: Boolean? = null,
    val defaultMediaFilter: String? = null,
    val autoSkipIntroOutro: Boolean? = null,
    val subtitleSizeScale: Float? = null,
    val subtitleStyle: String? = null,
    val subtitleBottomOffset: Boolean? = null,
    val readerTint: String? = null,
    val readerDimmer: Float? = null,
    val autoScrollSpeed: Float? = null,
    val volumeKeyPaging: Boolean? = null,
)

data class BackupImportSummary(
    val libraryCount: Int = 0,
    val watchProgressCount: Int = 0,
    val readProgressCount: Int = 0,
    val bookmarkCount: Int = 0,
    val restoredPreferences: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class BackupLibraryItem(
    val mediaId: Int,
    val mediaKey: String? = null,
    val titleEnglish: String? = null,
    val titleRomaji: String? = null,
    val titleNative: String? = null,
    val coverUrl: String? = null,
    val bannerUrl: String? = null,
    val averageScore: Int? = null,
    val popularity: Int? = null,
    val releaseYear: Int? = null,
    val type: String? = null,
    val format: String? = null,
    val countryOfOrigin: String? = null,
    val mediaStatus: String? = null,
    val episodes: Int? = null,
    val chapters: Int? = null,
    val genresCsv: String = "",
    val description: String? = null,
    val watchStatus: String? = null,
    val isFavorite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

data class UserPreferences(
    val themeMode: com.example.ui.theme.ThemeMode = com.example.ui.theme.ThemeMode.JAPANESE_DARK,
    val titleLanguage: TitleLanguage = TitleLanguage.ENGLISH,
    val notificationsEnabled: Boolean = false,
    val defaultMediaFilter: MediaTypeFilter = MediaTypeFilter.ALL,
    val autoSkipIntroOutro: Boolean = true,
    val subtitleSizeScale: Float = 1.0f,
    val subtitleStyle: SubtitleStyle = SubtitleStyle.CLASSIC,
    val subtitleBottomOffset: Boolean = false,
    val readerTint: ReaderTint = ReaderTint.NONE,
    val readerDimmer: Float = 0f,
    val autoScrollSpeed: Float = 1.0f,
    val volumeKeyPaging: Boolean = true,
)

data class PagedMediaResult(
    val items: List<MediaItem>,
    val hasNextPage: Boolean,
    val currentPage: Int,
)

val SORAIX_GENRES = listOf(
    "Action",
    "Adventure",
    "Comedy",
    "Drama",
    "Fantasy",
    "Horror",
    "Mahou Shoujo",
    "Mecha",
    "Music",
    "Mystery",
    "Psychological",
    "Romance",
    "Sci-Fi",
    "Slice of Life",
    "Sports",
    "Supernatural",
    "Thriller",
)
