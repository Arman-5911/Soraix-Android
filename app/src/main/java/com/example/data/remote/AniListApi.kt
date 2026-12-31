package com.example.data.remote

import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaRelation
import com.example.data.model.ScheduleEntry
import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.POST

interface AniListApi {
    @POST("/")
    suspend fun queryHome(@Body body: GraphQlRequest): GraphQlResponse<HomeFeedDto>

    @POST("/")
    suspend fun querySearch(@Body body: GraphQlRequest): GraphQlResponse<SearchPageWrapperDto>

    @POST("/")
    suspend fun queryDetail(@Body body: GraphQlRequest): GraphQlResponse<MediaDetailWrapperDto>

    @POST("/")
    suspend fun querySchedule(@Body body: GraphQlRequest): GraphQlResponse<SchedulePageWrapperDto>
}

@JsonClass(generateAdapter = true)
data class GraphQlRequest(
    val query: String,
    val variables: Map<String, Any?> = emptyMap(),
)

@JsonClass(generateAdapter = true)
data class GraphQlResponse<T>(
    val data: T? = null,
    val errors: List<GraphQlError>? = null,
)

@JsonClass(generateAdapter = true)
data class GraphQlError(
    val message: String? = null,
)

@JsonClass(generateAdapter = true)
data class HomeFeedDto(
    val trending: PageDto? = null,
    val movies: PageDto? = null,
    val airing: PageDto? = null,
    val upcoming: PageDto? = null,
    val completed: PageDto? = null,
    val manga: PageDto? = null,
    val recommended: PageDto? = null,
)

@JsonClass(generateAdapter = true)
data class SearchPageWrapperDto(
    val Page: PageDto? = null,
)

@JsonClass(generateAdapter = true)
data class SchedulePageWrapperDto(
    val Page: SchedulePageDto? = null,
)

@JsonClass(generateAdapter = true)
data class PageDto(
    val pageInfo: PageInfoDto? = null,
    val media: List<MediaDto>? = null,
)

@JsonClass(generateAdapter = true)
data class SchedulePageDto(
    val pageInfo: PageInfoDto? = null,
    val airingSchedules: List<AiringScheduleDto>? = null,
)

@JsonClass(generateAdapter = true)
data class PageInfoDto(
    val currentPage: Int? = null,
    val hasNextPage: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class MediaDetailWrapperDto(
    val Media: MediaDto? = null,
)

@JsonClass(generateAdapter = true)
data class MediaDto(
    val id: Int,
    val idMal: Int? = null,
    val title: TitleDto? = null,
    val coverImage: CoverImageDto? = null,
    val bannerImage: String? = null,
    val averageScore: Int? = null,
    val popularity: Int? = null,
    val seasonYear: Int? = null,
    val startDate: FuzzyDateDto? = null,
    val season: String? = null,
    val type: String? = null,
    val format: String? = null,
    val countryOfOrigin: String? = null,
    val status: String? = null,
    val episodes: Int? = null,
    val chapters: Int? = null,
    val volumes: Int? = null,
    val duration: Int? = null,
    val genres: List<String>? = null,
    val description: String? = null,
    val isAdult: Boolean? = null,
    val synonyms: List<String>? = null,
    val nextAiringEpisode: NextAiringDto? = null,
    val studios: StudioConnectionDto? = null,
    val staff: StaffConnectionDto? = null,
    val relations: RelationConnectionDto? = null,
    val recommendations: RecommendationConnectionDto? = null,
)

@JsonClass(generateAdapter = true)
data class TitleDto(
    val english: String? = null,
    val romaji: String? = null,
    val native: String? = null,
)

@JsonClass(generateAdapter = true)
data class CoverImageDto(
    val extraLarge: String? = null,
    val large: String? = null,
)

@JsonClass(generateAdapter = true)
data class FuzzyDateDto(
    val year: Int? = null,
)

@JsonClass(generateAdapter = true)
data class NextAiringDto(
    val episode: Int? = null,
    val airingAt: Long? = null,
)

@JsonClass(generateAdapter = true)
data class StudioConnectionDto(
    val nodes: List<StudioNodeDto>? = null,
)

@JsonClass(generateAdapter = true)
data class StudioNodeDto(
    val name: String? = null,
)

@JsonClass(generateAdapter = true)
data class StaffConnectionDto(
    val edges: List<StaffEdgeDto>? = null,
)

@JsonClass(generateAdapter = true)
data class StaffEdgeDto(
    val role: String? = null,
    val node: StaffNodeDto? = null,
)

@JsonClass(generateAdapter = true)
data class StaffNodeDto(
    val name: StaffNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class StaffNameDto(
    val full: String? = null,
)

@JsonClass(generateAdapter = true)
data class RelationConnectionDto(
    val edges: List<RelationEdgeDto>? = null,
)

@JsonClass(generateAdapter = true)
data class RelationEdgeDto(
    val relationType: String? = null,
    val node: MediaDto? = null,
)

@JsonClass(generateAdapter = true)
data class RecommendationConnectionDto(
    val nodes: List<RecommendationNodeDto>? = null,
)

@JsonClass(generateAdapter = true)
data class RecommendationNodeDto(
    val mediaRecommendation: MediaDto? = null,
)

@JsonClass(generateAdapter = true)
data class AiringScheduleDto(
    val id: Int,
    val episode: Int,
    val airingAt: Long,
    val media: MediaDto? = null,
)

fun MediaDto.toDomain(): MediaItem = MediaItem(
    id = id,
    malId = idMal,
    anilistId = id,
    titleEnglish = title?.english,
    titleRomaji = title?.romaji,
    titleNative = title?.native,
    coverUrl = coverImage?.extraLarge ?: coverImage?.large,
    bannerUrl = bannerImage,
    averageScore = averageScore,
    popularity = popularity,
    releaseYear = seasonYear ?: startDate?.year,
    season = season,
    type = type,
    format = format,
    countryOfOrigin = countryOfOrigin,
    status = status,
    episodes = episodes,
    chapters = chapters,
    volumes = volumes,
    duration = duration,
    genres = genres.orEmpty(),
    description = description,
    nextAiringEpisode = nextAiringEpisode?.episode,
    nextAiringAtEpochSeconds = nextAiringEpisode?.airingAt,
)

fun MediaDto.toDetailDomain(): MediaDetail = MediaDetail(
    item = toDomain(),
    studios = studios?.nodes.orEmpty().mapNotNull { it.name?.takeIf(String::isNotBlank) }.distinct(),
    creators = staff?.edges.orEmpty()
        .mapNotNull { edge ->
            val name = edge.node?.name?.full?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            val role = edge.role?.takeIf(String::isNotBlank)
            if (role != null) "$name ($role)" else name
        }
        .distinct(),
    synonyms = synonyms.orEmpty().filter { it.isNotBlank() }.distinct(),
    relations = relations?.edges.orEmpty().mapNotNull { edge ->
        val node = edge.node ?: return@mapNotNull null
        if (node.isAdult == true) return@mapNotNull null
        MediaRelation(
            relationType = edge.relationType?.replace('_', ' '),
            media = node.toDomain(),
        )
    },
    recommendations = recommendations?.nodes.orEmpty().mapNotNull { rec ->
        val node = rec.mediaRecommendation ?: return@mapNotNull null
        if (node.isAdult == true) return@mapNotNull null
        node.toDomain()
    },
)

fun AiringScheduleDto.toDomainOrNull(): ScheduleEntry? {
    val m = media ?: return null
    if (m.isAdult == true) return null
    return ScheduleEntry(
        scheduleId = id,
        episode = episode,
        airingAtEpochSeconds = airingAt,
        media = m.toDomain(),
    )
}
