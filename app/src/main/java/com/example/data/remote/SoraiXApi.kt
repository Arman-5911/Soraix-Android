package com.example.data.remote

import com.example.data.model.ChapterItem
import com.example.data.model.ChapterPagesResult
import com.example.data.model.ChaptersResult
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaRelation
import com.example.data.model.ScheduleEntry
import com.example.data.model.StreamCaption
import com.example.data.model.StreamPayload
import com.example.data.model.StreamServer
import com.example.data.model.StreamSource
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

const val SORAIX_BASE_URL = "https://soraix.vercel.app"

interface SoraiXApi {
    @GET("/api/home")
    suspend fun getHome(): SoraiXHomeDto

    @GET("/api/catalog")
    suspend fun getCatalog(
        @Query("q") query: String? = null,
        @Query("type") type: String? = null,
        @Query("status") status: String? = null,
        @Query("genres") genres: String? = null,
        @Query("sort") sort: String? = null,
        @Query("page") page: Int = 1,
    ): SoraiXListResponseDto

    @GET("/api/universe")
    suspend fun getUniverse(
        @Query("mode") mode: String,
        @Query("source") source: String? = null,
        @Query("q") query: String? = null,
        @Query("genre") genre: String? = null,
        @Query("sort") sort: String? = null,
        @Query("page") page: Int = 1,
    ): SoraiXListResponseDto

    @GET("/api/universe/{id}")
    suspend fun getUniverseDetail(@Path("id") idOrKey: String): SoraiXUniverseDetailDto

    @GET("/api/anime/{slug}")
    suspend fun getAnimeDetail(@Path("slug") slug: String): SoraiXAnimeDetailDto

    @GET("/api/stream/{id}/{episode}")
    suspend fun getStream(
        @Path("id") streamId: Int,
        @Path("episode") episode: Int,
        @Query("language") language: String = "sub",
        @Query("anilistId") anilistId: Int? = null,
        @Query("title") title: String? = null,
        @Query("romaji") romaji: String? = null,
        @Query("type") type: String? = null,
        @Query("country") country: String? = null,
        @Query("year") year: Int? = null,
    ): SoraiXStreamResponseDto

    @GET("/api/subtitles/{id}/{episode}")
    suspend fun getSubtitles(
        @Path("id") streamId: Int,
        @Path("episode") episode: Int,
        @Query("external") external: Int? = 1,
    ): SoraiXSubtitlesResponseDto

    @GET("/api/chapters/{id}")
    suspend fun getChapters(
        @Path("id") mediaId: String,
        @Query("language") language: String = "en",
        @Query("source") source: String = "auto",
    ): SoraiXChaptersResponseDto

    @GET("/api/pages/{chapterId}")
    suspend fun getChapterPages(
        @Path("chapterId") chapterId: String,
        @Query("language") language: String = "en",
        @Query("source") source: String = "auto",
    ): SoraiXPagesResponseDto

    @GET("/api/schedule")
    suspend fun getSchedule(
        @Query("from") fromEpochSeconds: Long,
        @Query("to") toEpochSeconds: Long,
    ): SoraiXScheduleResponseDto
}

@JsonClass(generateAdapter = true)
data class SoraiXHomeDto(
    val trending: List<SoraiXItemDto>? = null,
    val popular: List<SoraiXItemDto>? = null,
    val airing: List<SoraiXItemDto>? = null,
    val updated: List<SoraiXItemDto>? = null,
    val movies: List<SoraiXItemDto>? = null,
    val rated: List<SoraiXItemDto>? = null,
    val completed: List<SoraiXItemDto>? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXPageInfoDto(
    val currentPage: Int? = null,
    val hasNextPage: Boolean? = null,
    val lastPage: Int? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXListResponseDto(
    val items: List<SoraiXItemDto>? = null,
    val pageInfo: SoraiXPageInfoDto? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXUniverseDetailDto(
    val item: SoraiXItemDto? = null,
    val related: List<SoraiXItemDto>? = null,
    val recommendations: List<SoraiXItemDto>? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXAnimeDetailDto(
    val anime: SoraiXItemDto? = null,
    val related: List<SoraiXItemDto>? = null,
    val recommendations: List<SoraiXItemDto>? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXItemDto(
    val id: Any? = null,
    val anilistId: Any? = null,
    val sourceId: String? = null,
    val mode: String? = null,
    val country: String? = null,
    val slug: String? = null,
    val title: TitleDto? = null,
    val synonyms: List<String>? = null,
    val description: String? = null,
    val poster: String? = null,
    val banner: String? = null,
    val type: String? = null,
    val format: String? = null,
    val status: String? = null,
    val year: Int? = null,
    val season: String? = null,
    val duration: Any? = null,
    val totalEpisodes: Int? = null,
    val episodes: Int? = null,
    val subEpisodes: Int? = null,
    val dubEpisodes: Int? = null,
    val chapters: Int? = null,
    val volumes: Int? = null,
    val genres: List<String>? = null,
    val studios: List<String>? = null,
    val producers: List<String>? = null,
    val score: Double? = null,
    val rating: Double? = null,
    val popularity: Int? = null,
    val nextAiringEpisode: NextAiringDto? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXStreamResponseDto(
    val episode: Int? = null,
    val provider: String? = null,
    val media: SoraiXStreamMediaDto? = null,
    val error: String? = null,
    val message: String? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXStreamMediaDto(
    val provider: String? = null,
    val audio: String? = null,
    val audioTrackLanguage: String? = null,
    val introStart: Double? = null,
    val introEnd: Double? = null,
    val sources: List<SoraiXStreamSourceDto>? = null,
    val captions: List<SoraiXCaptionDto>? = null,
    val servers: List<SoraiXServerDto>? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXSubtitlesResponseDto(
    val captions: List<SoraiXCaptionDto>? = null,
    val status: String? = null,
    val message: String? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXStreamSourceDto(
    val url: String? = null,
    val quality: String? = null,
    val type: String? = null,
    val audio: String? = null,
    val server: String? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXCaptionDto(
    val url: String? = null,
    val vtt: String? = null,
    val language: String? = null,
    val label: String? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXServerDto(
    val name: String? = null,
    val url: String? = null,
    val protocol: String? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXChaptersResponseDto(
    val item: SoraiXItemDto? = null,
    val chapters: List<SoraiXChapterDto>? = null,
    val availableLanguages: List<String>? = null,
    val provider: String? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXChapterDto(
    val id: String? = null,
    val number: String? = null,
    val title: String? = null,
    val source: String? = null,
    val provider: String? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXPagesResponseDto(
    val pages: List<String>? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXScheduleResponseDto(
    val items: List<SoraiXScheduleItemDto>? = null,
)

@JsonClass(generateAdapter = true)
data class SoraiXScheduleItemDto(
    val id: Int,
    val episode: Int,
    val airingAt: Long,
    val anime: SoraiXItemDto? = null,
)

private fun Any?.asIntOrNull(): Int? = when (this) {
    is Number -> this.toInt()
    is String -> this.toIntOrNull()
    else -> null
}

private fun Any?.asIdString(): String? = when (this) {
    is Number -> this.toLong().toString()
    is String -> this.takeIf { it.isNotBlank() }
    else -> null
}

private fun Any?.parseDurationMinutes(): Int? = when (this) {
    is Number -> this.toInt()
    is String -> Regex("(\\d+)").find(this)?.groupValues?.getOrNull(1)?.toIntOrNull()
    else -> null
}

fun resolveSoraiXUrl(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return when {
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
        trimmed.startsWith("/") -> "$SORAIX_BASE_URL$trimmed"
        else -> "$SORAIX_BASE_URL/$trimmed"
    }
}

fun SoraiXItemDto.toDomain(): MediaItem {
    val key = anilistId.asIdString()
        ?: id.asIdString()
        ?: slug
        ?: title?.romaji
        ?: "unknown"
    val numericId = anilistId.asIntOrNull()
        ?: id.asIntOrNull()
        ?: key.hashCode().absoluteValue.coerceAtLeast(1)
    val malNumeric = id.asIntOrNull()
    val rawScore = score ?: rating
    val normalizedScore = rawScore?.let { s ->
        if (s <= 10.0) (s * 10.0).roundToInt() else s.roundToInt()
    }
    val inferredMode = mode ?: when {
        key.startsWith("md-") -> "manga"
        type.equals("MANGA", ignoreCase = true) -> when (country?.uppercase()) {
            "KR" -> "manhwa"
            "CN" -> "manhua"
            else -> "manga"
        }
        country.equals("CN", ignoreCase = true) -> "donghua"
        else -> "anime"
    }
    val isComic = inferredMode in setOf("manga", "manhwa", "manhua") || key.startsWith("md-")
    val normalizedType = if (isComic) "MANGA" else "ANIME"
    val normalizedFormat = format ?: when {
        type.equals("Movie", ignoreCase = true) -> "MOVIE"
        type.equals("TV", ignoreCase = true) -> "TV"
        type.equals("OVA", ignoreCase = true) -> "OVA"
        type.equals("ONA", ignoreCase = true) -> "ONA"
        type.equals("Special", ignoreCase = true) -> "SPECIAL"
        isComic -> "MANGA"
        else -> type?.uppercase()
    }

    val anilistNumeric = anilistId.asIntOrNull() ?: numericId.takeIf { !isComic }

    return MediaItem(
        id = numericId,
        mediaKey = key,
        malId = malNumeric,
        anilistId = anilistNumeric,
        slug = slug,
        mode = inferredMode,
        titleEnglish = title?.english,
        titleRomaji = title?.romaji,
        titleNative = title?.native,
        coverUrl = resolveSoraiXUrl(poster),
        bannerUrl = resolveSoraiXUrl(banner),
        averageScore = normalizedScore,
        popularity = popularity,
        releaseYear = year,
        season = season,
        type = normalizedType,
        format = normalizedFormat,
        countryOfOrigin = country,
        status = status,
        episodes = totalEpisodes ?: episodes,
        subEpisodes = subEpisodes,
        dubEpisodes = dubEpisodes,
        chapters = chapters,
        volumes = volumes,
        duration = duration.parseDurationMinutes(),
        genres = genres.orEmpty(),
        description = description,
        nextAiringEpisode = nextAiringEpisode?.episode,
        nextAiringAtEpochSeconds = nextAiringEpisode?.airingAt,
    )
}

fun SoraiXUniverseDetailDto.toDetailDomain(
    extraRelations: List<SoraiXItemDto> = emptyList(),
    extraRecommendations: List<SoraiXItemDto> = emptyList(),
): MediaDetail? {
    val main = item ?: return null
    val domainItem = main.toDomain()
    val rels = (related.orEmpty() + extraRelations)
        .map { MediaRelation(relationType = "Related", media = it.toDomain()) }
        .distinctBy { it.media.mediaKey }
    val recs = (recommendations.orEmpty() + extraRecommendations)
        .map { it.toDomain() }
        .distinctBy { it.mediaKey }
    return MediaDetail(
        item = domainItem,
        studios = main.studios.orEmpty().filter { it.isNotBlank() }.distinct(),
        creators = main.producers.orEmpty().filter { it.isNotBlank() }.distinct(),
        synonyms = main.synonyms.orEmpty().filter { it.isNotBlank() }.distinct(),
        relations = rels,
        recommendations = recs,
    )
}

fun SoraiXStreamResponseDto.toDomain(requestedAudio: String, fallbackEp: Int): StreamPayload {
    val mediaDto = media
    return StreamPayload(
        episode = episode ?: fallbackEp,
        provider = provider ?: mediaDto?.provider,
        audio = mediaDto?.audio ?: requestedAudio,
        audioTrackLanguage = mediaDto?.audioTrackLanguage,
        introStart = mediaDto?.introStart,
        introEnd = mediaDto?.introEnd,
        sources = mediaDto?.sources.orEmpty().mapNotNull { src ->
            val u = resolveSoraiXUrl(src.url) ?: return@mapNotNull null
            StreamSource(url = u, quality = src.quality, type = src.type, audio = src.audio)
        },
        captions = mediaDto?.captions.orEmpty().map { cap ->
            StreamCaption(
                url = resolveSoraiXUrl(cap.url),
                vtt = cap.vtt,
                language = cap.language,
                label = cap.label,
            )
        },
        servers = mediaDto?.servers.orEmpty().mapNotNull { srv ->
            val u = resolveSoraiXUrl(srv.url) ?: return@mapNotNull null
            StreamServer(
                name = srv.name ?: "Server",
                url = u,
                protocol = srv.protocol ?: "embed",
            )
        },
        errorMessage = error?.takeIf { it.isNotBlank() } ?: message?.takeIf { it.isNotBlank() },
    )
}

fun SoraiXChaptersResponseDto.toDomain(resolvedKey: String): ChaptersResult = ChaptersResult(
    resolvedMediaKey = resolvedKey,
    chapters = chapters.orEmpty().mapNotNull { ch ->
        val cid = ch.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        ChapterItem(
            id = cid,
            number = ch.number ?: "?",
            title = ch.title?.takeIf { it.isNotBlank() } ?: "Chapter ${ch.number ?: ""}",
            source = ch.source ?: "auto",
            provider = ch.provider ?: ch.source ?: "SoraiX",
        )
    },
    availableLanguages = availableLanguages.orEmpty().ifEmpty { listOf("en") },
    provider = provider,
)

fun SoraiXPagesResponseDto.toDomain(chapterId: String): ChapterPagesResult = ChapterPagesResult(
    chapterId = chapterId,
    pages = pages.orEmpty().mapNotNull { resolveSoraiXUrl(it) },
)

fun SoraiXScheduleItemDto.toDomainOrNull(): ScheduleEntry? {
    val item = anime?.toDomain() ?: return null
    return ScheduleEntry(
        scheduleId = id,
        episode = episode,
        airingAtEpochSeconds = airingAt,
        media = item,
    )
}
