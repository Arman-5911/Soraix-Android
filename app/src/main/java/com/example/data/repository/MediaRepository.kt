package com.example.data.repository

import com.example.data.local.CacheDao
import com.example.data.local.CachedJsonEntity
import com.example.data.model.ChapterPagesResult
import com.example.data.model.ChaptersResult
import com.example.data.model.DataSource
import com.example.data.model.DubAvailabilityInfo
import com.example.data.model.HomeFeedData
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaTypeFilter
import com.example.data.model.PagedMediaResult
import com.example.data.model.ScheduleEntry
import com.example.data.model.SortOption
import com.example.data.model.StreamPayload
import com.example.data.remote.AniListApi
import com.example.data.remote.AniListQueries
import com.example.data.remote.BackgroundWorkQueue
import com.example.data.remote.GraphQlRequest
import com.example.data.remote.MediaDto
import com.example.data.remote.MemoryTtlCache
import com.example.data.remote.SORAIX_BASE_URL
import com.example.data.remote.SoraiXApi
import com.example.data.remote.SoraiXHomeDto
import com.example.data.remote.SoraiXUniverseDetailDto
import com.example.data.remote.toDetailDomain
import com.example.data.remote.toDomain
import com.example.data.remote.toDomainOrNull
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class MediaRepository(
    private val soraiXApi: SoraiXApi,
    private val aniListApi: AniListApi,
    private val cacheDao: CacheDao,
    private val moshi: Moshi,
    private val okHttpClient: OkHttpClient? = null,
    private val workQueue: BackgroundWorkQueue? = null,
) {
    private val homeMemoryCache = MemoryTtlCache<String, HomeFeedData>(maxEntries = 4)
    private val searchMemoryCache = MemoryTtlCache<String, PagedMediaResult>(maxEntries = 48)
    private val detailMemoryCache = MemoryTtlCache<String, Pair<MediaDetail, DataSource>>(maxEntries = 40)
    private val scheduleMemoryCache = MemoryTtlCache<String, Pair<List<ScheduleEntry>, DataSource>>(maxEntries = 14)
    private val chaptersMemoryCache = MemoryTtlCache<String, ChaptersResult>(maxEntries = 32)
    private val pagesMemoryCache = MemoryTtlCache<String, ChapterPagesResult>(maxEntries = 24)

    private val probeClient: OkHttpClient? by lazy {
        okHttpClient?.newBuilder()
            ?.callTimeout(6, TimeUnit.SECONDS)
            ?.readTimeout(6, TimeUnit.SECONDS)
            ?.build()
    }

    private val streamResolver by lazy {
        AnimeStreamResolver(
            soraiXApi = soraiXApi,
            dubEpisodeProbe = probeClient?.let { client ->
                { malId, ep -> probeMegaPlayDub(client, malId, ep) }
            },
        )
    }
    private val soraixHomeAdapter by lazy { moshi.adapter(SoraiXHomeDto::class.java) }
    private val soraixDetailAdapter by lazy { moshi.adapter(SoraiXUniverseDetailDto::class.java) }
    private val detailAdapter by lazy { moshi.adapter(MediaDto::class.java) }
    private val scheduleListType by lazy {
        Types.newParameterizedType(List::class.java, ScheduleEntry::class.java)
    }
    private val scheduleAdapter by lazy { moshi.adapter<List<ScheduleEntry>>(scheduleListType) }

    suspend fun loadHomeFeed(forceRefresh: Boolean = false): Result<HomeFeedData> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                homeMemoryCache.getIfFresh(KEY_HOME_FEED)?.let { cached ->
                    return@withContext Result.success(cached)
                }
            } else {
                homeMemoryCache.invalidate(KEY_HOME_FEED)
            }
            try {
                val (homeDto, mangaItems) = coroutineScope {
                    val homeDef = async { soraiXApi.getHome() }
                    val mangaDef = async {
                        runCatching {
                            soraiXApi.getUniverse(
                                mode = "manga",
                                source = "chapters",
                                sort = "popular",
                                page = 1,
                            ).items.orEmpty().map { it.toDomain() }
                        }.getOrDefault(emptyList())
                    }
                    homeDef.await() to mangaDef.await()
                }
                val now = System.currentTimeMillis()
                val feed = homeDto.toHomeFeed(mangaItems, DataSource.LIVE, now)
                homeMemoryCache.put(KEY_HOME_FEED, feed, TTL_HOME_MS)
                val encoded = soraixHomeAdapter.toJson(homeDto)
                if (workQueue != null) {
                    workQueue.enqueue {
                        cacheDao.put(
                            CachedJsonEntity(
                                cacheKey = KEY_HOME_FEED,
                                payload = encoded,
                                updatedAt = now,
                            ),
                        )
                    }
                } else {
                    cacheDao.put(
                        CachedJsonEntity(
                            cacheKey = KEY_HOME_FEED,
                            payload = encoded,
                            updatedAt = now,
                        ),
                    )
                }
                Result.success(feed)
            } catch (e: Exception) {
                val cached = cacheDao.get(KEY_HOME_FEED)
                if (cached != null) {
                    val dto = runCatching { soraixHomeAdapter.fromJson(cached.payload) }.getOrNull()
                    if (dto != null) {
                        return@withContext Result.success(
                            dto.toHomeFeed(emptyList(), DataSource.CACHED, cached.updatedAt),
                        )
                    }
                }
                Result.failure(e)
            }
        }

    suspend fun searchMedia(
        query: String,
        filter: MediaTypeFilter,
        genre: String?,
        sort: SortOption,
        page: Int,
    ): Result<PagedMediaResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim().ifEmpty { null }
        val genreParam = genre?.takeIf { it.isNotBlank() }
        val cacheKey = "${trimmed.orEmpty().lowercase()}|${filter.name}|${genreParam.orEmpty()}|${sort.name}|$page"

        searchMemoryCache.getIfFresh(cacheKey)?.let { cached ->
            return@withContext Result.success(cached)
        }

        try {
            val response = when (filter) {
                MediaTypeFilter.ALL, MediaTypeFilter.ANIME -> soraiXApi.getCatalog(
                    query = trimmed,
                    type = if (filter == MediaTypeFilter.ANIME) "TV" else null,
                    genres = genreParam,
                    sort = sort.soraixCatalogSort,
                    page = page,
                )
                MediaTypeFilter.MOVIE -> soraiXApi.getCatalog(
                    query = trimmed,
                    type = "Movie",
                    genres = genreParam,
                    sort = sort.soraixCatalogSort,
                    page = page,
                )
                MediaTypeFilter.MANGA -> soraiXApi.getUniverse(
                    mode = "manga",
                    source = "chapters",
                    query = trimmed,
                    genre = genreParam,
                    sort = sort.soraixUniverseSort,
                    page = page,
                )
                MediaTypeFilter.MANHWA -> soraiXApi.getUniverse(
                    mode = "manhwa",
                    source = "chapters",
                    query = trimmed,
                    genre = genreParam,
                    sort = sort.soraixUniverseSort,
                    page = page,
                )
                MediaTypeFilter.MANHUA -> soraiXApi.getUniverse(
                    mode = "manhua",
                    source = "chapters",
                    query = trimmed,
                    genre = genreParam,
                    sort = sort.soraixUniverseSort,
                    page = page,
                )
                MediaTypeFilter.DONGHUA -> soraiXApi.getUniverse(
                    mode = "donghua",
                    query = trimmed,
                    genre = genreParam,
                    sort = sort.soraixUniverseSort,
                    page = page,
                )
            }

            val result = PagedMediaResult(
                items = response.items.orEmpty().map { it.toDomain() },
                hasNextPage = response.pageInfo?.hasNextPage ?: false,
                currentPage = response.pageInfo?.currentPage ?: page,
            )
            searchMemoryCache.put(cacheKey, result, TTL_SEARCH_MS)
            Result.success(result)
        } catch (e: Exception) {
            // Upstream failover to AniList GraphQL if SoraiX catalog fails or circuit opens
            val fallback = runCatching {
                searchViaAniListFallback(
                    query = trimmed,
                    filter = filter,
                    genre = genreParam,
                    sort = sort,
                    page = page,
                )
            }.getOrNull()
            if (fallback != null) {
                searchMemoryCache.put(cacheKey, fallback, TTL_SEARCH_MS)
                Result.success(fallback)
            } else {
                Result.failure(e)
            }
        }
    }

    private suspend fun searchViaAniListFallback(
        query: String?,
        filter: MediaTypeFilter,
        genre: String?,
        sort: SortOption,
        page: Int,
    ): PagedMediaResult? {
        val variables = mutableMapOf<String, Any?>(
            "page" to page,
            "perPage" to 20,
            "sort" to listOf(sort.aniListSort),
        )
        if (!query.isNullOrBlank()) variables["search"] = query
        if (!genre.isNullOrBlank()) variables["genre"] = genre
        when (filter) {
            MediaTypeFilter.ALL -> Unit
            MediaTypeFilter.ANIME -> variables["type"] = "ANIME"
            MediaTypeFilter.MOVIE -> {
                variables["type"] = "ANIME"
                variables["format"] = "MOVIE"
            }
            MediaTypeFilter.MANGA -> {
                variables["type"] = "MANGA"
                variables["country"] = "JP"
            }
            MediaTypeFilter.MANHWA -> {
                variables["type"] = "MANGA"
                variables["country"] = "KR"
            }
            MediaTypeFilter.MANHUA -> {
                variables["type"] = "MANGA"
                variables["country"] = "CN"
            }
            MediaTypeFilter.DONGHUA -> {
                variables["type"] = "ANIME"
                variables["country"] = "CN"
            }
        }
        val pageDto = aniListApi.querySearch(
            GraphQlRequest(
                query = AniListQueries.SEARCH_MEDIA_QUERY,
                variables = variables,
            ),
        ).data?.Page ?: return null
        return PagedMediaResult(
            items = pageDto.media.orEmpty().map { it.toDomain() },
            hasNextPage = pageDto.pageInfo?.hasNextPage ?: false,
            currentPage = pageDto.pageInfo?.currentPage ?: page,
        )
    }

    suspend fun loadMediaDetail(mediaKey: String): Result<Pair<MediaDetail, DataSource>> =
        withContext(Dispatchers.IO) {
            detailMemoryCache.getIfFresh(mediaKey)?.let { cached ->
                return@withContext Result.success(cached)
            }
            val cacheKey = "soraix_detail_$mediaKey"
            try {
                val universeDetail = soraiXApi.getUniverseDetail(mediaKey)
                val slug = universeDetail.item?.slug
                val animeDetail = if (!slug.isNullOrBlank() && !mediaKey.startsWith("md-")) {
                    runCatching { soraiXApi.getAnimeDetail(slug) }.getOrNull()
                } else {
                    null
                }
                val detail = universeDetail.toDetailDomain(
                    extraRelations = animeDetail?.related.orEmpty(),
                    extraRecommendations = animeDetail?.recommendations.orEmpty(),
                ) ?: throw IllegalStateException("Title not found on SoraiX")

                val encoded = soraixDetailAdapter.toJson(universeDetail)
                val now = System.currentTimeMillis()
                val livePair = detail to DataSource.LIVE
                detailMemoryCache.put(mediaKey, livePair, TTL_DETAIL_MS)
                if (workQueue != null) {
                    workQueue.enqueue {
                        cacheDao.put(
                            CachedJsonEntity(
                                cacheKey = cacheKey,
                                payload = encoded,
                                updatedAt = now,
                            ),
                        )
                    }
                } else {
                    cacheDao.put(
                        CachedJsonEntity(
                            cacheKey = cacheKey,
                            payload = encoded,
                            updatedAt = now,
                        ),
                    )
                }
                Result.success(livePair)
            } catch (e: Exception) {
                val cached = cacheDao.get(cacheKey)
                if (cached != null) {
                    val dto = runCatching { soraixDetailAdapter.fromJson(cached.payload) }.getOrNull()
                    val parsed = dto?.toDetailDomain()
                    if (parsed != null) {
                        return@withContext Result.success(parsed to DataSource.CACHED)
                    }
                }
                // Secondary fallback to AniList GraphQL if numeric ID
                val numericId = mediaKey.toIntOrNull()
                if (numericId != null) {
                    try {
                        val response = aniListApi.queryDetail(
                            GraphQlRequest(
                                query = AniListQueries.MEDIA_DETAIL_QUERY,
                                variables = mapOf("id" to numericId),
                            ),
                        )
                        val dto = response.data?.Media
                        if (dto != null) {
                            val pair = dto.toDetailDomain() to DataSource.LIVE
                            detailMemoryCache.put(mediaKey, pair, TTL_DETAIL_MS)
                            return@withContext Result.success(pair)
                        }
                    } catch (_: Exception) {
                    }
                }
                Result.failure(e)
            }
        }

    suspend fun checkDubAvailability(
        streamId: Int,
        anilistId: Int? = null,
        totalSubEpisodes: Int,
        metadataDubEpisodes: Int? = null,
        title: String? = null,
        romaji: String? = null,
        type: String? = null,
        country: String? = null,
        year: Int? = null,
    ): DubAvailabilityInfo = withContext(Dispatchers.IO) {
        streamResolver.checkDubAvailability(
            primaryStreamId = streamId,
            anilistId = anilistId,
            totalSubEpisodes = totalSubEpisodes,
            metadataDubEpisodes = metadataDubEpisodes,
            title = title,
            romaji = romaji,
            type = type,
            country = country,
            year = year,
        )
    }

    private fun probeMegaPlayDub(client: OkHttpClient, malId: Int, episode: Int): Boolean? =
        runCatching {
            val request = Request.Builder()
                .url("https://megaplay.buzz/stream/mal/$malId/$episode/dub")
                .header("Referer", "$SORAIX_BASE_URL/")
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
                )
                .header("Accept", "text/html")
                .build()
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 404 || response.code == 410 -> false
                    !response.isSuccessful -> null
                    else -> {
                        val body = response.body?.string().orEmpty()
                        val hasErrorPage = body.contains("Error Code:", ignoreCase = true) ||
                            body.contains("Error - MegaPlay", ignoreCase = true)
                        !hasErrorPage
                    }
                }
            }
        }.getOrNull()

    suspend fun loadStream(
        streamId: Int,
        episode: Int,
        audio: String,
        anilistId: Int? = null,
        title: String? = null,
        romaji: String? = null,
        type: String? = null,
        country: String? = null,
        year: Int? = null,
    ): Result<StreamPayload> = withContext(Dispatchers.IO) {
        runCatching {
            streamResolver.resolveStream(
                primaryStreamId = streamId,
                episode = episode,
                audio = audio,
                anilistId = anilistId,
                title = title,
                romaji = romaji,
                type = type,
                country = country,
                year = year,
            )
        }
    }

    suspend fun loadChapters(
        mediaKey: String,
        titleHint: String? = null,
        modeHint: String? = null,
        language: String = "en",
        source: String = "auto",
    ): Result<ChaptersResult> = withContext(Dispatchers.IO) {
        val cacheKey = "$mediaKey|$language|$source"
        chaptersMemoryCache.getIfFresh(cacheKey)?.let { return@withContext Result.success(it) }
        runCatching {
            val primary = soraiXApi.getChapters(
                mediaId = mediaKey,
                language = language,
                source = source,
            )
            val resolvedResult = if (!primary.chapters.isNullOrEmpty() || titleHint.isNullOrBlank()) {
                primary.toDomain(mediaKey)
            } else {
                // If numeric AniList ID had no chapters, resolve readable md-... entry via SoraiX /api/universe
                val searchMode = when (modeHint?.lowercase()) {
                    "manhwa", "manhua", "manga" -> modeHint.lowercase()
                    else -> "manga"
                }
                val candidates = soraiXApi.getUniverse(
                    mode = searchMode,
                    source = "chapters",
                    query = titleHint,
                    page = 1,
                ).items.orEmpty()
                val matchedKey = candidates.firstOrNull()?.toDomain()?.mediaKey
                if (matchedKey != null) {
                    soraiXApi.getChapters(
                        mediaId = matchedKey,
                        language = language,
                        source = source,
                    ).toDomain(matchedKey)
                } else {
                    primary.toDomain(mediaKey)
                }
            }
            chaptersMemoryCache.put(cacheKey, resolvedResult, TTL_CHAPTERS_MS)
            resolvedResult
        }
    }

    suspend fun loadChapterPages(
        chapterId: String,
        language: String = "en",
        source: String = "auto",
    ): Result<ChapterPagesResult> = withContext(Dispatchers.IO) {
        val cacheKey = "$chapterId|$language|$source"
        pagesMemoryCache.getIfFresh(cacheKey)?.let { return@withContext Result.success(it) }
        runCatching {
            val pages = soraiXApi.getChapterPages(
                chapterId = chapterId,
                language = language,
                source = source,
            ).toDomain(chapterId)
            pagesMemoryCache.put(cacheKey, pages, TTL_PAGES_MS)
            pages
        }
    }

    fun prefetchChapterPages(
        chapterId: String,
        language: String = "en",
        source: String = "auto",
    ) {
        val cacheKey = "$chapterId|$language|$source"
        if (pagesMemoryCache.getIfFresh(cacheKey) != null) return
        workQueue?.enqueue {
            runCatching {
                val pages = soraiXApi.getChapterPages(
                    chapterId = chapterId,
                    language = language,
                    source = source,
                ).toDomain(chapterId)
                pagesMemoryCache.put(cacheKey, pages, TTL_PAGES_MS)
            }
        }
    }

    suspend fun getOrFetchChapterPages(
        chapterId: String,
        language: String = "en",
        source: String = "auto",
    ): Result<ChapterPagesResult> {
        val cacheKey = "$chapterId|$language|$source"
        pagesMemoryCache.getIfFresh(cacheKey)?.let { return Result.success(it) }
        return loadChapterPages(chapterId = chapterId, language = language, source = source)
    }

    suspend fun loadDaySchedule(
        dayKey: String,
        startEpochSeconds: Long,
        endEpochSeconds: Long,
    ): Result<Pair<List<ScheduleEntry>, DataSource>> = withContext(Dispatchers.IO) {
        scheduleMemoryCache.getIfFresh(dayKey)?.let { cached ->
            return@withContext Result.success(cached)
        }
        val cacheKey = "soraix_schedule_$dayKey"
        try {
            val resp = soraiXApi.getSchedule(
                fromEpochSeconds = startEpochSeconds,
                toEpochSeconds = endEpochSeconds,
            )
            val sorted = resp.items.orEmpty()
                .mapNotNull { it.toDomainOrNull() }
                .distinctBy { it.scheduleId }
                .sortedBy { it.airingAtEpochSeconds }

            val livePair = sorted to DataSource.LIVE
            scheduleMemoryCache.put(dayKey, livePair, TTL_SCHEDULE_MS)
            val encoded = scheduleAdapter.toJson(sorted)
            val now = System.currentTimeMillis()
            if (workQueue != null) {
                workQueue.enqueue {
                    cacheDao.put(
                        CachedJsonEntity(
                            cacheKey = cacheKey,
                            payload = encoded,
                            updatedAt = now,
                        ),
                    )
                }
            } else {
                cacheDao.put(
                    CachedJsonEntity(
                        cacheKey = cacheKey,
                        payload = encoded,
                        updatedAt = now,
                    ),
                )
            }
            Result.success(livePair)
        } catch (e: Exception) {
            val cached = cacheDao.get(cacheKey)
            if (cached != null) {
                val parsed = runCatching { scheduleAdapter.fromJson(cached.payload) }.getOrNull()
                if (parsed != null) {
                    return@withContext Result.success(parsed to DataSource.CACHED)
                }
            }
            val aniListFallback = runCatching {
                aniListApi.querySchedule(
                    GraphQlRequest(
                        query = AniListQueries.AIRING_SCHEDULE_QUERY,
                        variables = mapOf(
                            "page" to 1,
                            "start" to startEpochSeconds.toInt(),
                            "end" to endEpochSeconds.toInt(),
                        ),
                    ),
                ).data?.Page?.airingSchedules.orEmpty()
                    .mapNotNull { it.toDomainOrNull() }
                    .distinctBy { it.scheduleId }
                    .sortedBy { it.airingAtEpochSeconds }
            }.getOrNull()
            if (!aniListFallback.isNullOrEmpty()) {
                val fallbackPair = aniListFallback to DataSource.LIVE
                scheduleMemoryCache.put(dayKey, fallbackPair, TTL_SCHEDULE_MS)
                return@withContext Result.success(fallbackPair)
            }
            Result.failure(e)
        }
    }

    private fun SoraiXHomeDto.toHomeFeed(
        mangaItems: List<MediaItem>,
        source: DataSource,
        updatedAt: Long,
    ): HomeFeedData {
        val trendingItems = trending.orEmpty().map { it.toDomain() }
        val airingItems = airing.orEmpty().map { it.toDomain() }
        val featuredPool = (trendingItems.filter { it.bannerUrl != null } +
            airingItems.filter { it.bannerUrl != null })
            .distinctBy(MediaItem::mediaKey)
            .take(5)
            .ifEmpty { trendingItems.take(5) }
        return HomeFeedData(
            featured = featuredPool,
            trending = trendingItems,
            popularMovies = movies.orEmpty().map { it.toDomain() },
            airingNow = airingItems,
            upcoming = updated.orEmpty().map { it.toDomain() },
            completed = completed.orEmpty().map { it.toDomain() },
            mangaManhwa = mangaItems,
            recommended = rated.orEmpty().map { it.toDomain() },
            source = source,
            updatedAtMillis = updatedAt,
        )
    }

    companion object {
        private const val KEY_HOME_FEED = "soraix_home_v1"
        private const val TTL_HOME_MS = 3L * 60_000L
        private const val TTL_SEARCH_MS = 2L * 60_000L
        private const val TTL_DETAIL_MS = 10L * 60_000L
        private const val TTL_SCHEDULE_MS = 5L * 60_000L
        private const val TTL_CHAPTERS_MS = 10L * 60_000L
        private const val TTL_PAGES_MS = 15L * 60_000L
    }
}
