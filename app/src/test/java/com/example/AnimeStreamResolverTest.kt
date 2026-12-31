package com.example

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows.shadowOf
import com.example.data.local.SoraiXDatabase
import com.example.data.remote.AniListApi
import com.example.data.remote.GraphQlRequest
import com.example.data.remote.GraphQlResponse
import com.example.data.remote.HomeFeedDto
import com.example.data.remote.MediaDetailWrapperDto
import com.example.data.remote.SchedulePageWrapperDto
import com.example.data.remote.SearchPageWrapperDto
import com.example.data.remote.SoraiXAnimeDetailDto
import com.example.data.remote.SoraiXApi
import com.example.data.remote.SoraiXCaptionDto
import com.example.data.remote.SoraiXChaptersResponseDto
import com.example.data.remote.SoraiXHomeDto
import com.example.data.remote.SoraiXItemDto
import com.example.data.remote.SoraiXListResponseDto
import com.example.data.remote.SoraiXPagesResponseDto
import com.example.data.remote.SoraiXScheduleResponseDto
import com.example.data.remote.SoraiXServerDto
import com.example.data.remote.SoraiXStreamMediaDto
import com.example.data.remote.SoraiXStreamResponseDto
import com.example.data.remote.SoraiXStreamSourceDto
import com.example.data.remote.SoraiXSubtitlesResponseDto
import com.example.data.remote.SoraiXUniverseDetailDto
import com.example.data.remote.TitleDto
import com.example.data.repository.AnimeStreamResolver
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaRepository
import com.example.notifications.EpisodeReminderScheduler
import com.example.ui.screens.watch.WatchViewModel
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnimeStreamResolverTest {

    private lateinit var database: SoraiXDatabase
    private lateinit var moshi: Moshi
    private lateinit var fakeApi: FakeSoraiXApi

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SoraiXDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        fakeApi = FakeSoraiXApi()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `resolveStream passes language and falls back from primary id to anilist id`() = runBlocking {
        fakeApi.streamHandler = { id, _, language ->
            if (id == 52299) {
                throw IllegalStateException("Primary MAL id unavailable")
            }
            SoraiXStreamResponseDto(
                episode = 1,
                provider = "SoraiX Test",
                media = SoraiXStreamMediaDto(
                    audio = language,
                    sources = listOf(
                        SoraiXStreamSourceDto(url = "/api/ravok-media?token=abc&audio=$language", type = "hls", quality = "1080p"),
                    ),
                    servers = listOf(
                        SoraiXServerDto(name = "Zokoanime · $language", url = "https://zokoanime.video/1/$language"),
                        SoraiXServerDto(name = "Ani.pm · $language", url = "https://ani.pm/embed/1/$language"),
                        SoraiXServerDto(name = "MegaPlay · $language", url = "https://megaplay.buzz/1/$language"),
                        SoraiXServerDto(name = "Ani.pm · $language", url = "https://ani.pm/embed/1/$language"),
                    ),
                ),
            )
        }
        fakeApi.subtitlesHandler = { _, _ ->
            SoraiXSubtitlesResponseDto(
                captions = listOf(
                    SoraiXCaptionDto(url = "/subs/ep1.vtt", language = "en", label = "English"),
                ),
            )
        }

        val resolver = AnimeStreamResolver(fakeApi)
        val payload = resolver.resolveStream(
            primaryStreamId = 52299,
            episode = 1,
            audio = "dub",
            anilistId = 151807,
            title = "Solo Leveling",
        )

        assertEquals("dub", payload.audio)
        assertEquals(1, payload.sources.size)
        assertTrue(payload.sources.first().url.startsWith("https://soraix.vercel.app/api/ravok-media"))
        assertEquals(1, payload.captions.size)
        assertEquals("https://soraix.vercel.app/subs/ep1.vtt", payload.captions.first().url)
        // Deduplicated from 4 down to 3 and ranked MegaPlay -> Zokoanime -> Ani.pm
        assertEquals(3, payload.servers.size)
        assertEquals("MegaPlay · dub", payload.servers[0].name)
        assertEquals("Zokoanime · dub", payload.servers[1].name)
        assertEquals("Ani.pm · dub", payload.servers[2].name)
    }

    @Test
    fun `sub mode excludes multi-audio and dub servers when pure sub servers exist`() = runBlocking {
        fakeApi.streamHandler = { _, _, _ ->
            SoraiXStreamResponseDto(
                episode = 1,
                provider = "SoraiX SUB",
                media = SoraiXStreamMediaDto(
                    audio = "sub",
                    sources = emptyList(),
                    servers = listOf(
                        SoraiXServerDto(name = "Ani.pm · SUB", url = "https://ani.pm/sub/1"),
                        SoraiXServerDto(name = "Ravok · Multi-Audio (HI/EN/JA)", url = "https://soraix.vercel.app/api/ravok-media?id=1"),
                        SoraiXServerDto(name = "MegaPlay · English DUB", url = "https://megaplay.buzz/dub/1"),
                        SoraiXServerDto(name = "VidNest · SUB", url = "https://vidnest.fun/sub/1"),
                        SoraiXServerDto(name = "MegaPlay · SUB", url = "https://megaplay.buzz/sub/1"),
                    ),
                ),
            )
        }

        val resolver = AnimeStreamResolver(fakeApi)
        val payload = resolver.resolveStream(primaryStreamId = 1, episode = 1, audio = "sub")

        assertEquals("sub", payload.audio)
        assertEquals(listOf("MegaPlay · SUB", "VidNest · SUB", "Ani.pm · SUB"), payload.servers.map { it.name })
    }

    @Test
    fun `dub mode excludes sub-only servers and keeps english dub servers`() = runBlocking {
        fakeApi.streamHandler = { _, _, _ ->
            SoraiXStreamResponseDto(
                episode = 1,
                provider = "SoraiX DUB",
                media = SoraiXStreamMediaDto(
                    audio = "dub",
                    sources = emptyList(),
                    servers = listOf(
                        SoraiXServerDto(name = "MegaPlay · SUB", url = "https://megaplay.buzz/sub/1"),
                        SoraiXServerDto(name = "Ani.pm · English DUB", url = "https://ani.pm/dub/1"),
                        SoraiXServerDto(name = "VidLink · DUB", url = "https://vidlink.pro/dub/1"),
                        SoraiXServerDto(name = "MegaPlay · DUB", url = "https://megaplay.buzz/dub/1"),
                    ),
                ),
            )
        }

        val resolver = AnimeStreamResolver(fakeApi)
        val payload = resolver.resolveStream(primaryStreamId = 1, episode = 1, audio = "dub")

        assertEquals("dub", payload.audio)
        assertEquals(listOf("MegaPlay · DUB", "VidLink · DUB", "Ani.pm · English DUB"), payload.servers.map { it.name })
    }

    @Test
    fun `hindi mode retries transient busy error and prioritizes hindi and ravok servers`() = runBlocking {
        var calls = 0
        fakeApi.streamHandler = { _, _, _ ->
            calls++
            if (calls == 1) {
                SoraiXStreamResponseDto(error = "Hindi servers are temporarily busy. Please try again.")
            } else {
                SoraiXStreamResponseDto(
                    episode = 1,
                    provider = "SoraiX Hindi",
                    media = SoraiXStreamMediaDto(
                        audio = "hi",
                        sources = listOf(
                            SoraiXStreamSourceDto(url = "/api/ravok-media?audio=hi", type = "hls", quality = "1080p"),
                        ),
                        servers = listOf(
                            SoraiXServerDto(name = "MegaPlay · SUB", url = "https://megaplay.buzz/sub/1"),
                            SoraiXServerDto(name = "Ravok · Multi-Audio (HI/EN/JA)", url = "https://soraix.vercel.app/api/ravok-media?id=1"),
                            SoraiXServerDto(name = "ToonStream · Hindi", url = "https://toonstream.one/hi/1"),
                        ),
                    ),
                )
            }
        }

        val resolver = AnimeStreamResolver(fakeApi)
        val payload = resolver.resolveStream(primaryStreamId = 1, episode = 1, audio = "hi")

        assertEquals(2, calls)
        assertEquals("hi", payload.audio)
        assertEquals(1, payload.sources.size)
        assertEquals(
            listOf("Ravok · Multi-Audio (HI/EN/JA)", "ToonStream · Hindi"),
            payload.servers.map { it.name },
        )
    }

    @Test
    fun `watchViewModel switches sub to dub to hindi with caching and runs non-looping backup fallback chain`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var streamCalls = 0
        fakeApi.streamHandler = { _, _, language ->
            streamCalls++
            when (language) {
                "sub" -> SoraiXStreamResponseDto(
                    episode = 1,
                    provider = "AnimeSalt",
                    media = SoraiXStreamMediaDto(
                        audio = "sub",
                        sources = emptyList(),
                        servers = listOf(
                            SoraiXServerDto(name = "Ani.pm · SUB", url = "https://ani.pm/sub/1"),
                            SoraiXServerDto(name = "MegaPlay · SUB", url = "https://megaplay.buzz/sub/1"),
                        ),
                    ),
                )
                "hi" -> SoraiXStreamResponseDto(
                    episode = 1,
                    provider = "SoraiX Native Hindi HLS",
                    media = SoraiXStreamMediaDto(
                        audio = "hi",
                        sources = listOf(
                            SoraiXStreamSourceDto(url = "/api/ravok-media?audio=hi", type = "hls", quality = "Auto"),
                        ),
                        servers = listOf(
                            SoraiXServerDto(name = "Ravok · Multi-Audio (HI)", url = "https://ravok.stream/hi/1"),
                        ),
                    ),
                )
                else -> SoraiXStreamResponseDto(
                    episode = 1,
                    provider = "SoraiX Native English HLS",
                    media = SoraiXStreamMediaDto(
                        audio = "dub",
                        sources = listOf(
                            SoraiXStreamSourceDto(url = "/api/ravok-media?audio=dub", type = "hls", quality = "Auto"),
                        ),
                        servers = listOf(
                            SoraiXServerDto(name = "Ani.pm · DUB", url = "https://ani.pm/dub/1"),
                            SoraiXServerDto(name = "MegaPlay · DUB", url = "https://megaplay.buzz/dub/1"),
                            SoraiXServerDto(name = "VidNest · DUB", url = "https://vidnest.fun/dub/1"),
                        ),
                    ),
                )
            }
        }

        val mediaRepo = MediaRepository(
            soraiXApi = fakeApi,
            aniListApi = FakeAniListApi(),
            cacheDao = database.cacheDao(),
            moshi = moshi,
        )
        val libraryRepo = LibraryRepository(
            libraryDao = database.libraryDao(),
            searchHistoryDao = database.searchHistoryDao(),
            browseHistoryDao = database.browseHistoryDao(),
            progressDao = database.progressDao(),
            reminderDao = database.reminderDao(),
            reminderScheduler = EpisodeReminderScheduler(context),
            moshi = moshi,
        )

        val viewModel = WatchViewModel(
            mediaKey = "151807",
            initialEpisode = 1,
            mediaRepository = mediaRepo,
            libraryRepository = libraryRepo,
        )

        // Wait for initial async load
        repeat(40) {
            shadowOf(Looper.getMainLooper()).idle()
            if (!viewModel.uiState.value.isLoadingDetail &&
                !viewModel.uiState.value.isLoadingStream &&
                viewModel.uiState.value.stream != null
            ) {
                return@repeat
            }
            delay(25)
        }
        assertEquals("sub", viewModel.uiState.value.audio)
        assertFalse(viewModel.uiState.value.useNativeSource)
        assertEquals("MegaPlay · SUB", viewModel.uiState.value.activeServer?.name)

        // Switch to DUB -> uses Native HLS first
        viewModel.switchAudio("dub")
        repeat(40) {
            shadowOf(Looper.getMainLooper()).idle()
            if (!viewModel.uiState.value.isLoadingStream && viewModel.uiState.value.stream?.audio == "dub") {
                return@repeat
            }
            delay(25)
        }
        assertEquals("dub", viewModel.uiState.value.audio)
        assertTrue(viewModel.uiState.value.useNativeSource)
        assertEquals(2, streamCalls)

        // Native HLS fails -> falls back to backup server 0 (MegaPlay · DUB)
        viewModel.fallbackFromNativeError()
        assertFalse(viewModel.uiState.value.useNativeSource)
        assertEquals("MegaPlay · DUB", viewModel.uiState.value.activeServer?.name)

        // Backup server 0 fails -> falls back to server 1 (VidNest · DUB)
        viewModel.fallbackFromServerError("HTTP 403")
        assertEquals("VidNest · DUB", viewModel.uiState.value.activeServer?.name)
        assertTrue(0 in viewModel.uiState.value.failedServerIndices)

        // Switch to HINDI DUB -> resolves Hindi HLS & Ravok server
        viewModel.switchAudio("hi")
        repeat(40) {
            shadowOf(Looper.getMainLooper()).idle()
            if (!viewModel.uiState.value.isLoadingStream && viewModel.uiState.value.stream?.audio == "hi") {
                return@repeat
            }
            delay(25)
        }
        assertEquals("hi", viewModel.uiState.value.audio)
        assertTrue(viewModel.uiState.value.useNativeSource)
        assertEquals(3, streamCalls)

        // Switch back to SUB -> served from session cache without extra network call
        viewModel.switchAudio("sub")
        assertEquals("sub", viewModel.uiState.value.audio)
        assertEquals(3, streamCalls)
    }

    @Test
    fun `watchViewModel shows popup and keeps SUB active when anime has no dub version`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val probeClient = fakeMegaPlayClient { _, _ -> false }
        fakeApi.streamHandler = { _, ep, language ->
            SoraiXStreamResponseDto(
                episode = ep,
                provider = "SoraiX",
                media = SoraiXStreamMediaDto(
                    audio = language,
                    sources = emptyList(),
                    servers = listOf(
                        SoraiXServerDto(name = "MegaPlay · $language", url = "https://megaplay.buzz/stream/mal/47917/$ep/$language"),
                    ),
                ),
            )
        }

        val mediaRepo = MediaRepository(
            soraiXApi = fakeApi,
            aniListApi = FakeAniListApi(),
            cacheDao = database.cacheDao(),
            moshi = moshi,
            okHttpClient = probeClient,
        )
        val libraryRepo = LibraryRepository(
            libraryDao = database.libraryDao(),
            searchHistoryDao = database.searchHistoryDao(),
            browseHistoryDao = database.browseHistoryDao(),
            progressDao = database.progressDao(),
            reminderDao = database.reminderDao(),
            reminderScheduler = EpisodeReminderScheduler(context),
            moshi = moshi,
        )

        val viewModel = WatchViewModel(
            mediaKey = "130003",
            initialEpisode = 1,
            mediaRepository = mediaRepo,
            libraryRepository = libraryRepo,
        )

        repeat(50) {
            shadowOf(Looper.getMainLooper()).idle()
            if (!viewModel.uiState.value.isLoadingDetail &&
                !viewModel.uiState.value.isCheckingDub &&
                viewModel.uiState.value.dubAvailability != null
            ) {
                return@repeat
            }
            delay(25)
        }

        assertEquals(false, viewModel.uiState.value.dubAvailability?.hasEnglishDub)
        assertNull(viewModel.uiState.value.unavailablePopup)

        // Clicking ENG DUB immediately shows unavailable popup while keeping SUB playing
        viewModel.switchAudio("dub")
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("sub", viewModel.uiState.value.audio)
        assertNotNull(viewModel.uiState.value.unavailablePopup)
        assertEquals("English DUB Not Available", viewModel.uiState.value.unavailablePopup?.title)
    }

    @Test
    fun `watchViewModel caps displayed episodes to dubbed count for ongoing dub anime`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val probeClient = fakeMegaPlayClient { _, ep -> ep <= 7 }
        fakeApi.streamHandler = { _, ep, language ->
            SoraiXStreamResponseDto(
                episode = ep,
                provider = "SoraiX",
                media = SoraiXStreamMediaDto(
                    audio = language,
                    sources = emptyList(),
                    servers = listOf(
                        SoraiXServerDto(name = "MegaPlay · $language", url = "https://megaplay.buzz/stream/mal/52299/$ep/$language"),
                    ),
                ),
            )
        }

        val mediaRepo = MediaRepository(
            soraiXApi = fakeApi,
            aniListApi = FakeAniListApi(),
            cacheDao = database.cacheDao(),
            moshi = moshi,
            okHttpClient = probeClient,
        )
        val libraryRepo = LibraryRepository(
            libraryDao = database.libraryDao(),
            searchHistoryDao = database.searchHistoryDao(),
            browseHistoryDao = database.browseHistoryDao(),
            progressDao = database.progressDao(),
            reminderDao = database.reminderDao(),
            reminderScheduler = EpisodeReminderScheduler(context),
            moshi = moshi,
        )

        // Start on Episode 10 in SUB while only 1..7 are dubbed
        val viewModel = WatchViewModel(
            mediaKey = "151807",
            initialEpisode = 10,
            mediaRepository = mediaRepo,
            libraryRepository = libraryRepo,
        )

        repeat(50) {
            shadowOf(Looper.getMainLooper()).idle()
            if (!viewModel.uiState.value.isLoadingDetail &&
                !viewModel.uiState.value.isCheckingDub &&
                viewModel.uiState.value.dubAvailability != null
            ) {
                return@repeat
            }
            delay(25)
        }

        val dubInfo = viewModel.uiState.value.dubAvailability
        assertNotNull(dubInfo)
        assertTrue(dubInfo!!.hasEnglishDub)
        assertTrue(dubInfo.isOngoingDub)
        assertEquals(7, dubInfo.dubEpisodeCount)
        assertEquals(12, viewModel.uiState.value.displayedTotalEpisodes)

        // Switching to DUB while on EP 10 (> 7) prompts to watch latest dubbed EP 7
        viewModel.switchAudio("dub")
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("sub", viewModel.uiState.value.audio)
        assertEquals(7, viewModel.uiState.value.unavailablePopup?.latestAvailableEpisode)

        // Accept Watch EP 7 (DUB) -> episode grid caps cleanly at 7 dubbed episodes
        viewModel.watchLatestDubEpisode()
        repeat(40) {
            shadowOf(Looper.getMainLooper()).idle()
            if (!viewModel.uiState.value.isLoadingStream && viewModel.uiState.value.audio == "dub") {
                return@repeat
            }
            delay(25)
        }
        assertNull(viewModel.uiState.value.unavailablePopup)
        assertEquals("dub", viewModel.uiState.value.audio)
        assertEquals(7, viewModel.uiState.value.currentEpisode)
        assertEquals(7, viewModel.uiState.value.displayedTotalEpisodes)
        assertFalse(viewModel.uiState.value.hasNextEpisode)
    }

    @Test
    fun `watchViewModel reverts to SUB and shows popup when Hindi DUB is unavailable`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        fakeApi.streamHandler = { _, ep, language ->
            if (language == "hi") {
                SoraiXStreamResponseDto(error = "Hindi servers are temporarily busy. Please try again.")
            } else {
                SoraiXStreamResponseDto(
                    episode = ep,
                    provider = "AnimeSalt",
                    media = SoraiXStreamMediaDto(
                        audio = language,
                        servers = listOf(SoraiXServerDto(name = "MegaPlay · SUB", url = "https://megaplay.buzz/sub/$ep")),
                    ),
                )
            }
        }

        val mediaRepo = MediaRepository(
            soraiXApi = fakeApi,
            aniListApi = FakeAniListApi(),
            cacheDao = database.cacheDao(),
            moshi = moshi,
        )
        val libraryRepo = LibraryRepository(
            libraryDao = database.libraryDao(),
            searchHistoryDao = database.searchHistoryDao(),
            browseHistoryDao = database.browseHistoryDao(),
            progressDao = database.progressDao(),
            reminderDao = database.reminderDao(),
            reminderScheduler = EpisodeReminderScheduler(context),
            moshi = moshi,
        )

        val viewModel = WatchViewModel(
            mediaKey = "151807",
            initialEpisode = 1,
            mediaRepository = mediaRepo,
            libraryRepository = libraryRepo,
        )

        repeat(40) {
            shadowOf(Looper.getMainLooper()).idle()
            if (!viewModel.uiState.value.isLoadingDetail &&
                !viewModel.uiState.value.isLoadingStream &&
                viewModel.uiState.value.stream != null
            ) {
                return@repeat
            }
            delay(25)
        }

        viewModel.switchAudio("hi")
        repeat(80) {
            shadowOf(Looper.getMainLooper()).idle()
            if (viewModel.uiState.value.unavailablePopup != null) {
                return@repeat
            }
            delay(25)
        }

        assertEquals("sub", viewModel.uiState.value.audio)
        assertEquals("hi", viewModel.uiState.value.unavailablePopup?.requestedAudio)
        assertEquals("Hindi DUB Not Available", viewModel.uiState.value.unavailablePopup?.title)
    }

    private fun fakeMegaPlayClient(isDubAvailable: (malId: Int, ep: Int) -> Boolean): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val url = chain.request().url.toString()
                    val match = Regex("/stream/mal/(\\d+)/(\\d+)/dub").find(url)
                    val available = if (match != null) {
                        val malId = match.groupValues[1].toInt()
                        val ep = match.groupValues[2].toInt()
                        isDubAvailable(malId, ep)
                    } else {
                        false
                    }
                    val html = if (available) {
                        "<html><title>MegaPlay</title><body>Player Ready</body></html>"
                    } else {
                        "<html><title>Error - MegaPlay</title><body>Error Code: <span>410</span></body></html>"
                    }
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(html.toResponseBody("text/html".toMediaType()))
                        .build()
                },
            )
            .build()

    private class FakeSoraiXApi : SoraiXApi {
        var streamHandler: (Int, Int, String) -> SoraiXStreamResponseDto = { _, ep, lang ->
            SoraiXStreamResponseDto(episode = ep, media = SoraiXStreamMediaDto(audio = lang))
        }
        var subtitlesHandler: (Int, Int) -> SoraiXSubtitlesResponseDto = { _, _ ->
            SoraiXSubtitlesResponseDto()
        }

        override suspend fun getHome(): SoraiXHomeDto = SoraiXHomeDto()

        override suspend fun getCatalog(
            query: String?,
            type: String?,
            status: String?,
            genres: String?,
            sort: String?,
            page: Int,
        ): SoraiXListResponseDto = SoraiXListResponseDto()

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
                    title = TitleDto(english = "Solo Leveling", romaji = "Ore dake Level Up na Ken"),
                    type = "TV",
                    country = "JP",
                    year = 2024,
                    totalEpisodes = 12,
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
        ): SoraiXStreamResponseDto = streamHandler(streamId, episode, language)

        override suspend fun getSubtitles(
            streamId: Int,
            episode: Int,
            external: Int?,
        ): SoraiXSubtitlesResponseDto = subtitlesHandler(streamId, episode)

        override suspend fun getChapters(mediaId: String, language: String, source: String): SoraiXChaptersResponseDto =
            SoraiXChaptersResponseDto()

        override suspend fun getChapterPages(chapterId: String, language: String, source: String): SoraiXPagesResponseDto =
            SoraiXPagesResponseDto()

        override suspend fun getSchedule(fromEpochSeconds: Long, toEpochSeconds: Long): SoraiXScheduleResponseDto =
            SoraiXScheduleResponseDto()
    }

    private class FakeAniListApi : AniListApi {
        override suspend fun queryHome(body: GraphQlRequest): GraphQlResponse<HomeFeedDto> = GraphQlResponse()
        override suspend fun querySearch(body: GraphQlRequest): GraphQlResponse<SearchPageWrapperDto> = GraphQlResponse()
        override suspend fun queryDetail(body: GraphQlRequest): GraphQlResponse<MediaDetailWrapperDto> = GraphQlResponse()
        override suspend fun querySchedule(body: GraphQlRequest): GraphQlResponse<SchedulePageWrapperDto> = GraphQlResponse()
    }
}
