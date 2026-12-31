package com.example

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LibraryDao
import com.example.data.local.LibraryEntryEntity
import com.example.data.local.SoraiXDatabase
import com.example.data.model.MediaTypeFilter
import com.example.data.model.SortOption
import com.example.data.model.WatchStatus
import com.example.data.remote.AniListApi
import com.example.data.remote.CircuitOpenException
import com.example.data.remote.CircuitState
import com.example.data.remote.GraphQlRequest
import com.example.data.remote.GraphQlResponse
import com.example.data.remote.HomeFeedDto
import com.example.data.remote.HostCircuitBreaker
import com.example.data.remote.HostRateLimiter
import com.example.data.remote.MediaDetailWrapperDto
import com.example.data.remote.MediaDto
import com.example.data.remote.MemoryTtlCache
import com.example.data.remote.PageDto
import com.example.data.remote.PageInfoDto
import com.example.data.remote.SchedulePageWrapperDto
import com.example.data.remote.SearchPageWrapperDto
import com.example.data.remote.SoraiXAnimeDetailDto
import com.example.data.remote.SoraiXApi
import com.example.data.remote.SoraiXChaptersResponseDto
import com.example.data.remote.SoraiXHomeDto
import com.example.data.remote.SoraiXItemDto
import com.example.data.remote.SoraiXListResponseDto
import com.example.data.remote.SoraiXPageInfoDto
import com.example.data.remote.SoraiXPagesResponseDto
import com.example.data.remote.SoraiXScheduleResponseDto
import com.example.data.remote.SoraiXStreamResponseDto
import com.example.data.remote.SoraiXSubtitlesResponseDto
import com.example.data.remote.SoraiXUniverseDetailDto
import com.example.data.remote.TitleDto
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaRepository
import com.example.notifications.EpisodeReminderScheduler
import com.example.ui.screens.detail.DetailUiState
import com.example.ui.screens.detail.DetailViewModel
import com.example.ui.screens.explore.ExploreViewModel
import com.example.ui.screens.library.LibraryViewModel
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ResilienceArchitectureTest {

    private lateinit var context: Context
    private lateinit var database: SoraiXDatabase
    private lateinit var moshi: Moshi

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, SoraiXDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `circuit breaker trips to OPEN, fast-fails calls, and recovers via HALF_OPEN`() {
        var nowMs = 1_000L
        val upstreamHits = AtomicInteger(0)
        var return503 = true
        val breaker = HostCircuitBreaker(
            failureThreshold = 3,
            cooldownMs = 10_000L,
            clockMs = { nowMs },
        )
        val client = OkHttpClient.Builder()
            .addInterceptor(breaker)
            .addInterceptor { chain ->
                upstreamHits.incrementAndGet()
                val code = if (return503) 503 else 200
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message(if (return503) "Unavailable" else "OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        repeat(3) {
            client.newCall(Request.Builder().url("https://soraix.vercel.app/api/home").build()).execute().close()
        }
        assertEquals(CircuitState.OPEN, breaker.stateOf("soraix.vercel.app"))
        assertEquals(3, upstreamHits.get())

        try {
            client.newCall(Request.Builder().url("https://soraix.vercel.app/api/home").build()).execute()
            fail("Expected CircuitOpenException while circuit is OPEN")
        } catch (expected: CircuitOpenException) {
            assertEquals("soraix.vercel.app", expected.host)
        }
        // No extra upstream hit happened while OPEN
        assertEquals(3, upstreamHits.get())

        // Advance past cooldown -> HALF_OPEN -> succeeds -> CLOSED
        nowMs += 11_000L
        assertEquals(CircuitState.HALF_OPEN, breaker.stateOf("soraix.vercel.app"))
        return503 = false
        val recovered = client.newCall(Request.Builder().url("https://soraix.vercel.app/api/home").build()).execute()
        assertEquals(200, recovered.code)
        recovered.close()
        assertEquals(CircuitState.CLOSED, breaker.stateOf("soraix.vercel.app"))
    }

    @Test
    fun `rate limiter enforces per-host sliding window quota`() {
        var nowMs = 5_000L
        var sleepCount = 0
        val limiter = HostRateLimiter(
            clockMs = { nowMs },
            sleeper = { wait ->
                sleepCount++
                nowMs += wait + 5_000L // advance past 4s megaplay window
            },
        )
        val client = OkHttpClient.Builder()
            .addInterceptor(limiter)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("ok".toResponseBody("text/plain".toMediaType()))
                    .build()
            }
            .build()

        // MegaPlay quota is 16 per 4000ms
        repeat(16) {
            client.newCall(Request.Builder().url("https://megaplay.buzz/stream/mal/1/1/sub").build()).execute().close()
        }
        assertEquals(0, sleepCount)

        // 17th request inside the window triggers rate-limiter wait
        client.newCall(Request.Builder().url("https://megaplay.buzz/stream/mal/1/1/sub").build()).execute().close()
        assertEquals(1, sleepCount)
    }

    @Test
    fun `memory ttl cache expires stale entries and evicts LRU entries`() {
        var nowMs = 100L
        val cache = MemoryTtlCache<String, String>(
            maxEntries = 2,
            clockMs = { nowMs },
        )
        cache.put("a", "alpha", ttlMs = 5_000L)
        nowMs += 100L
        cache.put("b", "beta", ttlMs = 5_000L)
        nowMs += 50L
        assertEquals("alpha", cache.getIfFresh("a")) // touches 'a', making 'b' LRU

        nowMs += 100L
        cache.put("c", "gamma", ttlMs = 5_000L) // exceeds maxEntries=2 -> evicts 'b'
        assertNull(cache.getIfFresh("b"))
        assertEquals("alpha", cache.getIfFresh("a"))
        assertEquals("gamma", cache.getIfFresh("c"))

        // Advance past TTL -> 'a' expires
        nowMs += 6_000L
        assertNull(cache.getIfFresh("a"))
    }

    @Test
    fun `searchMedia fails over to AniList GraphQL when SoraiX circuit opens`() = runBlocking {
        val fakeSoraiX = FakeSoraiXApi().apply {
            catalogError = CircuitOpenException("soraix.vercel.app", 15_000L)
        }
        val fakeAniList = FakeAniListApi().apply {
            searchItems = listOf(
                MediaDto(
                    id = 151807,
                    title = TitleDto(english = "Solo Leveling", romaji = "Ore dake Level Up"),
                    type = "ANIME",
                    format = "TV",
                ),
            )
        }
        val repo = MediaRepository(
            soraiXApi = fakeSoraiX,
            aniListApi = fakeAniList,
            cacheDao = database.cacheDao(),
            moshi = moshi,
        )

        val result = repo.searchMedia(
            query = "Solo",
            filter = MediaTypeFilter.ANIME,
            genre = null,
            sort = SortOption.POPULARITY,
            page = 1,
        )
        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrThrow().items.size)
        assertEquals("Solo Leveling", result.getOrThrow().items.first().titleEnglish)
    }

    @Test
    fun `explore viewmodel debounces rapid queries and cancels stale slow searches`() = runBlocking {
        val executedQueries = mutableListOf<String?>()
        val fakeSoraiX = FakeSoraiXApi().apply {
            catalogHandler = { query ->
                executedQueries += query
                if (query == "nar") delay(400L)
                SoraiXListResponseDto(
                    items = listOf(
                        SoraiXItemDto(
                            id = 20,
                            title = TitleDto(english = "Result for ${query.orEmpty()}"),
                            type = "TV",
                        ),
                    ),
                    pageInfo = SoraiXPageInfoDto(currentPage = 1, hasNextPage = false),
                )
            }
        }
        val libraryRepo = LibraryRepository(
            libraryDao = database.libraryDao(),
            searchHistoryDao = database.searchHistoryDao(),
            browseHistoryDao = database.browseHistoryDao(),
            progressDao = database.progressDao(),
            reminderDao = database.reminderDao(),
            reminderScheduler = EpisodeReminderScheduler(context),
            moshi = moshi,
        )
        val mediaRepo = MediaRepository(fakeSoraiX, FakeAniListApi(), database.cacheDao(), moshi)
        val vm = ExploreViewModel(mediaRepo, libraryRepo, MediaTypeFilter.ALL, null)

        // Rapid typing should coalesce into only the final debounced query
        vm.onQueryChange("n")
        shadowOf(Looper.getMainLooper()).idleFor(80, java.util.concurrent.TimeUnit.MILLISECONDS)
        vm.onQueryChange("na")
        shadowOf(Looper.getMainLooper()).idleFor(80, java.util.concurrent.TimeUnit.MILLISECONDS)
        vm.onQueryChange("nar")
        shadowOf(Looper.getMainLooper()).idleFor(80, java.util.concurrent.TimeUnit.MILLISECONDS)
        vm.onQueryChange("naruto")
        shadowOf(Looper.getMainLooper()).idleFor(450, java.util.concurrent.TimeUnit.MILLISECONDS)

        var wait = 0
        while (vm.uiState.value.items.firstOrNull()?.titleEnglish != "Result for naruto" && wait < 50) {
            delay(20L)
            shadowOf(Looper.getMainLooper()).idle()
            wait++
        }

        assertFalse(executedQueries.contains("n"))
        assertFalse(executedQueries.contains("na"))
        assertFalse(executedQueries.contains("nar"))
        assertEquals("naruto", vm.uiState.value.query)
        assertEquals("Result for naruto", vm.uiState.value.items.firstOrNull()?.titleEnglish)
    }

    @Test
    fun `detail viewmodel optimistic favorite rolls back automatically on database failure`() = runBlocking {
        val failingDao = FailingLibraryDao()
        val libraryRepo = LibraryRepository(
            libraryDao = failingDao,
            searchHistoryDao = database.searchHistoryDao(),
            browseHistoryDao = database.browseHistoryDao(),
            progressDao = database.progressDao(),
            reminderDao = database.reminderDao(),
            reminderScheduler = EpisodeReminderScheduler(context),
            moshi = moshi,
        )
        val mediaRepo = MediaRepository(FakeSoraiXApi(), FakeAniListApi(), database.cacheDao(), moshi)
        val vm = DetailViewModel("52299", mediaRepo, libraryRepo)

        var wait = 0
        while (vm.uiState.value !is DetailUiState.Success && wait < 50) {
            delay(20L)
            shadowOf(Looper.getMainLooper()).idle()
            wait++
        }
        assertTrue(vm.uiState.value is DetailUiState.Success)

        failingDao.failNextWrite = true
        vm.toggleFavorite()

        // Immediately reflected optimistically before coroutine failure completes
        delay(10L)
        wait = 0
        while (vm.rollbackMessage.value == null && wait < 50) {
            delay(20L)
            shadowOf(Looper.getMainLooper()).idle()
            wait++
        }

        // Rolled back cleanly to non-favorite and emitted user notice
        assertFalse(vm.libraryDisplayState.value.isFavorite)
        assertNotNull(vm.rollbackMessage.value)
    }

    @Test
    fun `library viewmodel optimistic remove rolls back automatically on delete failure`() = runBlocking {
        val failingDao = FailingLibraryDao()
        val initial = LibraryEntryEntity(
            mediaId = 52299,
            mediaKey = "52299",
            titleEnglish = "Solo Leveling",
            titleRomaji = "Ore dake Level Up na Ken",
            titleNative = null,
            coverUrl = null,
            bannerUrl = null,
            averageScore = 88,
            popularity = 10000,
            releaseYear = 2024,
            type = "ANIME",
            format = "TV",
            countryOfOrigin = "JP",
            mediaStatus = "FINISHED",
            episodes = 12,
            chapters = null,
            genresCsv = "Action|Fantasy",
            description = null,
            watchStatus = WatchStatus.WATCHING.name,
            isFavorite = true,
            updatedAt = 1_000L,
        )
        failingDao.seed(initial)

        val libraryRepo = LibraryRepository(
            libraryDao = failingDao,
            searchHistoryDao = database.searchHistoryDao(),
            browseHistoryDao = database.browseHistoryDao(),
            progressDao = database.progressDao(),
            reminderDao = database.reminderDao(),
            reminderScheduler = EpisodeReminderScheduler(context),
            moshi = moshi,
        )
        val vm = LibraryViewModel(libraryRepo)
        shadowOf(Looper.getMainLooper()).idle()

        failingDao.failNextDelete = true
        vm.removeEntry(initial)

        var wait = 0
        while (vm.notice.value == null && wait < 50) {
            delay(20L)
            shadowOf(Looper.getMainLooper()).idle()
            wait++
        }

        assertNotNull(vm.notice.value)
        assertTrue(vm.notice.value!!.message.contains("restored", ignoreCase = true))
        assertEquals(1, failingDao.currentSize())
    }

    private class FailingLibraryDao : LibraryDao {
        private val items = MutableStateFlow<List<LibraryEntryEntity>>(emptyList())
        var failNextWrite = false
        var failNextDelete = false

        fun seed(entry: LibraryEntryEntity) {
            items.value = listOf(entry)
        }

        fun currentSize(): Int = items.value.size

        override fun observeAll(): Flow<List<LibraryEntryEntity>> = items

        override fun observeById(mediaId: Int): Flow<LibraryEntryEntity?> =
            items.map { list -> list.firstOrNull { it.mediaId == mediaId } }

        override fun observeByKey(mediaKey: String): Flow<LibraryEntryEntity?> =
            items.map { list -> list.firstOrNull { it.mediaKey == mediaKey } }

        override suspend fun getById(mediaId: Int): LibraryEntryEntity? =
            items.value.firstOrNull { it.mediaId == mediaId }

        override suspend fun getByKey(mediaKey: String): LibraryEntryEntity? =
            items.value.firstOrNull { it.mediaKey == mediaKey }

        override suspend fun upsert(entry: LibraryEntryEntity) {
            if (failNextWrite) {
                failNextWrite = false
                throw IOException("Simulated disk write failure")
            }
            items.value = items.value.filterNot { it.mediaId == entry.mediaId } + entry
        }

        override suspend fun deleteById(mediaId: Int) {
            if (failNextDelete) {
                failNextDelete = false
                throw IOException("Simulated disk delete failure")
            }
            items.value = items.value.filterNot { it.mediaId == mediaId }
        }
    }

    private class FakeSoraiXApi : SoraiXApi {
        var catalogError: Throwable? = null
        var catalogHandler: suspend (String?) -> SoraiXListResponseDto = {
            SoraiXListResponseDto(pageInfo = SoraiXPageInfoDto(currentPage = 1, hasNextPage = false))
        }

        override suspend fun getHome(): SoraiXHomeDto = SoraiXHomeDto()

        override suspend fun getCatalog(
            query: String?,
            type: String?,
            status: String?,
            genres: String?,
            sort: String?,
            page: Int,
        ): SoraiXListResponseDto {
            catalogError?.let { throw it }
            return catalogHandler(query)
        }

        override suspend fun getUniverse(
            mode: String,
            source: String?,
            query: String?,
            genre: String?,
            sort: String?,
            page: Int,
        ): SoraiXListResponseDto = SoraiXListResponseDto()

        override suspend fun getUniverseDetail(idOrKey: String): SoraiXUniverseDetailDto =
            SoraiXUniverseDetailDto(
                item = SoraiXItemDto(
                    id = 52299,
                    anilistId = 151807,
                    slug = "solo-leveling-52299",
                    title = TitleDto(english = "Solo Leveling"),
                    type = "TV",
                ),
            )

        override suspend fun getAnimeDetail(slug: String): SoraiXAnimeDetailDto = SoraiXAnimeDetailDto()
        override suspend fun getStream(
            streamId: Int,
            episode: Int,
            language: String,
            anilistId: Int?,
            title: String?,
            romaji: String?,
            type: String?,
            country: String?,
            year: Int?,
        ): SoraiXStreamResponseDto = SoraiXStreamResponseDto()

        override suspend fun getSubtitles(streamId: Int, episode: Int, external: Int?): SoraiXSubtitlesResponseDto =
            SoraiXSubtitlesResponseDto()

        override suspend fun getChapters(mediaId: String, language: String, source: String): SoraiXChaptersResponseDto =
            SoraiXChaptersResponseDto()

        override suspend fun getChapterPages(chapterId: String, language: String, source: String): SoraiXPagesResponseDto =
            SoraiXPagesResponseDto()

        override suspend fun getSchedule(fromEpochSeconds: Long, toEpochSeconds: Long): SoraiXScheduleResponseDto =
            SoraiXScheduleResponseDto()
    }

    private class FakeAniListApi : AniListApi {
        var searchItems: List<MediaDto> = emptyList()

        override suspend fun queryHome(body: GraphQlRequest): GraphQlResponse<HomeFeedDto> = GraphQlResponse()
        override suspend fun querySearch(body: GraphQlRequest): GraphQlResponse<SearchPageWrapperDto> =
            GraphQlResponse(
                data = SearchPageWrapperDto(
                    Page = PageDto(
                        pageInfo = PageInfoDto(currentPage = 1, hasNextPage = false),
                        media = searchItems,
                    ),
                ),
            )

        override suspend fun queryDetail(body: GraphQlRequest): GraphQlResponse<MediaDetailWrapperDto> = GraphQlResponse()
        override suspend fun querySchedule(body: GraphQlRequest): GraphQlResponse<SchedulePageWrapperDto> = GraphQlResponse()
    }
}
