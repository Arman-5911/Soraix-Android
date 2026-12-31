package com.example.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DataSource
import com.example.data.model.HomeFeedData
import com.example.data.model.MediaItem
import com.example.data.model.MediaTypeFilter
import com.example.data.model.SORAIX_GENRES
import com.example.data.model.TitleLanguage
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LiquidGlassIconOrb
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.LocalFloatingDockBottomClearance
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.NoirHankoSeal
import com.example.ui.components.NoirKanjiWatermark
import com.example.ui.components.OfflineBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerBox
import com.example.ui.components.SoraiXWordmark
import com.example.ui.components.liquidGlassBrush
import com.example.ui.components.liquidGlassRim
import com.example.ui.theme.LocalThemeMode
import com.example.ui.theme.RatingAmber
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    language: TitleLanguage,
    onMediaClick: (String) -> Unit,
    onResumeWatch: (mediaKey: String, episode: Int) -> Unit,
    onResumeRead: (mediaKey: String, chapterId: String?) -> Unit,
    onOpenExplore: (filter: MediaTypeFilter, genre: String?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSchedule: () -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val comicsShowcase by viewModel.comicsShowcase.collectAsStateWithLifecycle()
    val continueResumeItems by viewModel.continueResumeItems.collectAsStateWithLifecycle()
    val continueBrowsing by viewModel.continueBrowsing.collectAsStateWithLifecycle()
    val quickStats by viewModel.quickStats.collectAsStateWithLifecycle()

    val mappedContinueBrowsing = remember(continueBrowsing) {
        continueBrowsing.map { it.toMediaItem() }
    }

    AnimatedContent(
        targetState = state,
        contentKey = { target ->
            when (target) {
                is HomeUiState.Loading -> "loading"
                is HomeUiState.Error -> "error"
                is HomeUiState.Success -> "success"
            }
        },
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "home_state",
        modifier = modifier.fillMaxSize(),
    ) { currentState ->
        when (currentState) {
            is HomeUiState.Loading -> HomeLoadingSkeleton()
            is HomeUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    HomeTopBar(
                        isRefreshing = false,
                        isLive = false,
                        onSearchClick = onOpenSearch,
                        onRefreshClick = { viewModel.load(true) },
                        onCycleTheme = onCycleTheme,
                    )
                    ErrorStateView(
                        message = currentState.message,
                        onRetry = { viewModel.load(true) },
                    )
                }
            }
            is HomeUiState.Success -> {
                HomeDashboardContent(
                    feed = currentState.feed,
                    selectedTab = selectedTab,
                    comicsShowcase = comicsShowcase,
                    isRefreshing = currentState.isRefreshing,
                    continueResumeItems = continueResumeItems,
                    continueBrowsing = mappedContinueBrowsing,
                    quickStats = quickStats,
                    language = language,
                    onSelectTab = viewModel::selectTab,
                    onMediaClick = onMediaClick,
                    onResumeWatch = onResumeWatch,
                    onResumeRead = onResumeRead,
                    onOpenExplore = onOpenExplore,
                    onOpenSearch = onOpenSearch,
                    onOpenLibrary = onOpenLibrary,
                    onOpenSchedule = onOpenSchedule,
                    onCycleTheme = onCycleTheme,
                    onRefresh = { viewModel.load(true) },
                )
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    isRefreshing: Boolean,
    isLive: Boolean,
    onSearchClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onCycleTheme: () -> Unit,
) {
    val currentTheme = LocalThemeMode.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SoraiXWordmark()
            Text(
                text = if (isLive) "${currentTheme.label}  •  Live Catalogue" else stringResource(R.string.tagline),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            LiquidGlassIconOrb(
                icon = Icons.Rounded.Palette,
                contentDescription = "Switch theme",
                onClick = onCycleTheme,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("home_theme_toggle"),
            )
            if (isRefreshing) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                LiquidGlassIconOrb(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Refresh feed",
                    onClick = onRefreshClick,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("home_refresh_button"),
                )
            }
            LiquidGlassIconOrb(
                icon = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.cd_search),
                onClick = onSearchClick,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("home_search_button"),
            )
        }
    }
}

@Composable
private fun HomeDashboardContent(
    feed: HomeFeedData,
    selectedTab: HomeTab,
    comicsShowcase: ComicsShowcase,
    isRefreshing: Boolean,
    continueResumeItems: List<ContinueResumeItem>,
    continueBrowsing: List<MediaItem>,
    quickStats: HomeQuickStats,
    language: TitleLanguage,
    onSelectTab: (HomeTab) -> Unit,
    onMediaClick: (String) -> Unit,
    onResumeWatch: (String, Int) -> Unit,
    onResumeRead: (String, String?) -> Unit,
    onOpenExplore: (MediaTypeFilter, String?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSchedule: () -> Unit,
    onCycleTheme: () -> Unit,
    onRefresh: () -> Unit,
) {
    val filteredResume = remember(continueResumeItems, selectedTab) {
        when (selectedTab) {
            HomeTab.ALL -> continueResumeItems
            HomeTab.ANIME -> continueResumeItems.filter { !it.isComic }
            HomeTab.COMICS -> continueResumeItems.filter { it.isComic }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 1160.dp)
            .fillMaxSize()
            .testTag("home_feed_list"),
        contentPadding = PaddingValues(bottom = 24.dp + LocalFloatingDockBottomClearance.current),
    ) {
        item(key = "topbar") {
            Box(modifier = Modifier.statusBarsPadding()) {
                HomeTopBar(
                    isRefreshing = isRefreshing,
                    isLive = feed.source == DataSource.LIVE,
                    onSearchClick = onOpenSearch,
                    onRefreshClick = onRefresh,
                    onCycleTheme = onCycleTheme,
                )
            }
        }

        // Anime vs Manga & Comics Segmented Tab Switcher
        item(key = "home_tab_switcher") {
            HomeTabSwitcher(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
            )
            Spacer(Modifier.height(10.dp))
        }

        // Universe Mode Switcher (matches soraix.vercel.app .mode-switcher)
        item(key = "universe_switcher") {
            UniverseModeRow(
                onSelectMode = { filter -> onOpenExplore(filter, null) },
            )
            Spacer(Modifier.height(10.dp))
        }

        if (feed.source == DataSource.CACHED) {
            item(key = "offline_banner") {
                OfflineBanner()
            }
        }

        if (selectedTab != HomeTab.COMICS && feed.featured.isNotEmpty()) {
            item(key = "featured_carousel") {
                FeaturedCarousel(
                    items = feed.featured,
                    language = language,
                    onMediaClick = onMediaClick,
                )
            }
        }

        // Your Space quick-access widgets (matches soraix.vercel.app GlassWidgets)
        item(key = "your_space") {
            Spacer(Modifier.height(18.dp))
            YourSpaceWidgets(
                stats = quickStats,
                onOpenLibrary = onOpenLibrary,
                onOpenSchedule = onOpenSchedule,
            )
        }

        // 1-Tap Continue Watching & Reading cards
        if (filteredResume.isNotEmpty()) {
            item(key = "continue_resume") {
                Spacer(Modifier.height(22.dp))
                SectionHeader(
                    title = when (selectedTab) {
                        HomeTab.ANIME -> "Continue Watching"
                        HomeTab.COMICS -> "Continue Reading"
                        HomeTab.ALL -> "Continue Watching & Reading"
                    },
                    subtitle = "1-tap resume right where you left off",
                )
                Spacer(Modifier.height(12.dp))
                ContinueResumeRow(
                    items = filteredResume,
                    onResumeWatch = onResumeWatch,
                    onResumeRead = onResumeRead,
                    onOpenDetail = onMediaClick,
                )
            }
        } else if (continueBrowsing.isNotEmpty() && selectedTab == HomeTab.ALL) {
            item(key = "continue_browsing") {
                Spacer(Modifier.height(24.dp))
                SectionHeader(
                    title = stringResource(R.string.section_continue_browsing),
                    subtitle = "Pick up where you left off",
                )
                Spacer(Modifier.height(12.dp))
                HorizontalMediaRow(
                    items = continueBrowsing,
                    language = language,
                    onMediaClick = onMediaClick,
                )
            }
        }

        if (selectedTab == HomeTab.COMICS) {
            if (comicsShowcase.isLoading) {
                item(key = "comics_loading") {
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        repeat(3) {
                            ShimmerBox(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.7f),
                                cornerRadius = 14.dp,
                            )
                        }
                    }
                }
            }
            if (comicsShowcase.manga.isNotEmpty()) {
                item(key = "popular_manga") {
                    Spacer(Modifier.height(26.dp))
                    SectionHeader(
                        title = "Popular Manga",
                        subtitle = "Top Japanese manga series",
                        actionLabel = stringResource(R.string.see_all),
                        onActionClick = { onOpenExplore(MediaTypeFilter.MANGA, null) },
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalMediaRow(
                        items = comicsShowcase.manga,
                        language = language,
                        onMediaClick = onMediaClick,
                    )
                }
            }
            if (comicsShowcase.manhwa.isNotEmpty()) {
                item(key = "popular_manhwa") {
                    Spacer(Modifier.height(26.dp))
                    SectionHeader(
                        title = "Trending Manhwa",
                        subtitle = "Full-color Korean webtoons",
                        actionLabel = stringResource(R.string.see_all),
                        onActionClick = { onOpenExplore(MediaTypeFilter.MANHWA, null) },
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalMediaRow(
                        items = comicsShowcase.manhwa,
                        language = language,
                        onMediaClick = onMediaClick,
                    )
                }
            }
            if (comicsShowcase.manhua.isNotEmpty()) {
                item(key = "popular_manhua") {
                    Spacer(Modifier.height(26.dp))
                    SectionHeader(
                        title = "Manhua Spotlight",
                        subtitle = "Cultivation & action comics",
                        actionLabel = stringResource(R.string.see_all),
                        onActionClick = { onOpenExplore(MediaTypeFilter.MANHUA, null) },
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalMediaRow(
                        items = comicsShowcase.manhua,
                        language = language,
                        onMediaClick = onMediaClick,
                    )
                }
            }
            if (feed.mangaManhwa.isNotEmpty()) {
                item(key = "manga_manhwa_tab") {
                    Spacer(Modifier.height(26.dp))
                    SectionHeader(
                        title = stringResource(R.string.section_manga_manhwa),
                        subtitle = "Recently updated manga & manhwa",
                        actionLabel = stringResource(R.string.see_all),
                        onActionClick = { onOpenExplore(MediaTypeFilter.MANGA, null) },
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalMediaRow(
                        items = feed.mangaManhwa,
                        language = language,
                        onMediaClick = onMediaClick,
                    )
                }
            }
            item(key = "comic_genres") {
                Spacer(Modifier.height(26.dp))
                SectionHeader(title = "Browse Comic Genres")
                Spacer(Modifier.height(12.dp))
                GenreChipsRow(
                    genres = SORAIX_GENRES,
                    onGenreClick = { genre -> onOpenExplore(MediaTypeFilter.MANGA, genre) },
                )
            }
        } else {
            item(key = "trending") {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(R.string.section_trending),
                    subtitle = "Rising across the universe",
                    actionLabel = stringResource(R.string.see_all),
                    onActionClick = { onOpenExplore(MediaTypeFilter.ANIME, null) },
                )
                Spacer(Modifier.height(12.dp))
                HorizontalMediaRow(
                    items = feed.trending,
                    language = language,
                    onMediaClick = onMediaClick,
                )
            }

            item(key = "genre_discovery") {
                Spacer(Modifier.height(26.dp))
                SectionHeader(title = stringResource(R.string.section_browse_genres))
                Spacer(Modifier.height(12.dp))
                GenreChipsRow(
                    genres = SORAIX_GENRES,
                    onGenreClick = { genre ->
                        onOpenExplore(
                            if (selectedTab == HomeTab.ANIME) MediaTypeFilter.ANIME else MediaTypeFilter.ALL,
                            genre,
                        )
                    },
                )
            }

            item(key = "airing_now") {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(R.string.section_airing_now),
                    subtitle = "Currently broadcasting this season",
                    actionLabel = stringResource(R.string.see_all),
                    onActionClick = { onOpenExplore(MediaTypeFilter.ANIME, null) },
                )
                Spacer(Modifier.height(12.dp))
                HorizontalMediaRow(
                    items = feed.airingNow,
                    language = language,
                    onMediaClick = onMediaClick,
                )
            }

            item(key = "movies") {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(R.string.section_popular_movies),
                    subtitle = "Cinematic anime features",
                    actionLabel = stringResource(R.string.see_all),
                    onActionClick = { onOpenExplore(MediaTypeFilter.MOVIE, null) },
                )
                Spacer(Modifier.height(12.dp))
                HorizontalMediaRow(
                    items = feed.popularMovies,
                    language = language,
                    onMediaClick = onMediaClick,
                )
            }

            if (feed.completed.isNotEmpty()) {
                item(key = "completed_series") {
                    Spacer(Modifier.height(26.dp))
                    SectionHeader(
                        title = "Completed Series",
                        subtitle = "Binge-ready finished classics",
                        actionLabel = stringResource(R.string.see_all),
                        onActionClick = { onOpenExplore(MediaTypeFilter.ANIME, null) },
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalMediaRow(
                        items = feed.completed,
                        language = language,
                        onMediaClick = onMediaClick,
                    )
                }
            }

            if (selectedTab == HomeTab.ALL) {
                item(key = "manga_manhwa") {
                    Spacer(Modifier.height(26.dp))
                    SectionHeader(
                        title = stringResource(R.string.section_manga_manhwa),
                        subtitle = "Manga, manhwa & manhua",
                        actionLabel = stringResource(R.string.see_all),
                        onActionClick = { onOpenExplore(MediaTypeFilter.MANGA, null) },
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalMediaRow(
                        items = feed.mangaManhwa,
                        language = language,
                        onMediaClick = onMediaClick,
                    )
                }
            }

            item(key = "upcoming") {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(R.string.section_upcoming),
                    subtitle = "Most anticipated releases",
                )
                Spacer(Modifier.height(12.dp))
                HorizontalMediaRow(
                    items = feed.upcoming,
                    language = language,
                    onMediaClick = onMediaClick,
                )
            }

            item(key = "recommended") {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = "Top Rated",
                    subtitle = "Highest rated masterpieces",
                    actionLabel = stringResource(R.string.see_all),
                    onActionClick = { onOpenExplore(MediaTypeFilter.ALL, null) },
                )
                Spacer(Modifier.height(12.dp))
                HorizontalMediaRow(
                    items = feed.recommended,
                    language = language,
                    onMediaClick = onMediaClick,
                )
            }
        }
    }
    }
}

private val HOME_TAB_OPTIONS = HomeTab.entries.map { it to it.label }

private val JAPANESE_UNIVERSE_MODES = listOf(
    MediaTypeFilter.ANIME to "アニメ Anime",
    MediaTypeFilter.MOVIE to "映画 Movies",
    MediaTypeFilter.MANGA to "漫画 Manga",
    MediaTypeFilter.MANHWA to "韓国漫画 Manhwa",
    MediaTypeFilter.MANHUA to "中国漫画 Manhua",
    MediaTypeFilter.DONGHUA to "動画 Donghua",
)

private val STANDARD_UNIVERSE_MODES = listOf(
    MediaTypeFilter.ANIME to "Anime",
    MediaTypeFilter.MOVIE to "Movies",
    MediaTypeFilter.MANGA to "Manga",
    MediaTypeFilter.MANHWA to "Manhwa",
    MediaTypeFilter.MANHUA to "Manhua",
    MediaTypeFilter.DONGHUA to "Donghua",
)

@Composable
private fun HomeTabSwitcher(
    selectedTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
) {
    LiquidGlassSegmentedControl(
        options = HOME_TAB_OPTIONS,
        selected = selectedTab,
        onSelect = onSelectTab,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .testTag("home_tab_switcher"),
    )
}

@Composable
private fun ContinueResumeRow(
    items: List<ContinueResumeItem>,
    onResumeWatch: (String, Int) -> Unit,
    onResumeRead: (String, String?) -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("continue_resume_row"),
    ) {
        items(
            items = items,
            key = { "${it.isComic}_${it.mediaKey}" },
            contentType = { "continue_resume_card" },
        ) { item ->
            val coverRequest = com.example.ui.components.rememberSizedImageRequest(
                data = item.coverUrl,
                width = 56.dp,
                height = 78.dp,
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                onClick = {
                    if (item.isComic) {
                        onResumeRead(item.mediaKey, item.chapterId)
                    } else {
                        onResumeWatch(item.mediaKey, item.episode)
                    }
                },
                modifier = Modifier.width(236.dp),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = item.title,
                        error = painterResource(R.drawable.img_soraix_hero),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(56.dp)
                            .aspectRatio(0.72f)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (item.isComic) Icons.Rounded.MenuBook else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = item.badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                        if (item.progressFraction != null) {
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { item.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.actionText,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable { onOpenDetail(item.mediaKey) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UniverseModeRow(
    onSelectMode: (MediaTypeFilter) -> Unit,
) {
    val isJapaneseDark = LocalThemeMode.current == ThemeMode.JAPANESE_DARK
    val universes = if (isJapaneseDark) JAPANESE_UNIVERSE_MODES else STANDARD_UNIVERSE_MODES
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("universe_mode_row"),
    ) {
        items(
            items = universes,
            key = { it.first.name },
            contentType = { "universe_pill" },
        ) { (filter, label) ->
            LiquidGlassPill(
                label = label,
                selected = false,
                onClick = { onSelectMode(filter) },
                cornerRadius = if (isJapaneseDark) 9.dp else 999.dp,
            )
        }
    }
}

@Composable
private fun YourSpaceWidgets(
    stats: HomeQuickStats,
    onOpenLibrary: () -> Unit,
    onOpenSchedule: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SpaceWidgetCard(
            icon = Icons.Rounded.Bookmarks,
            label = "Library",
            value = "${stats.saved} saved",
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
        SpaceWidgetCard(
            icon = Icons.Rounded.Favorite,
            label = "Favorites",
            value = "${stats.favorites} loved",
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
        SpaceWidgetCard(
            icon = Icons.Rounded.CalendarMonth,
            label = "Schedule",
            value = "This week",
            onClick = onOpenSchedule,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SpaceWidgetCard(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val themeMode = LocalThemeMode.current
    val isGlass = themeMode == ThemeMode.GLASS || themeMode == ThemeMode.PEARL
    val isJapaneseDark = themeMode == ThemeMode.JAPANESE_DARK
    val accent = MaterialTheme.colorScheme.primary
    val corner = when {
        isJapaneseDark -> 12.dp
        isGlass -> 20.dp
        else -> 16.dp
    }
    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(corner), ambientColor = Color.Black.copy(alpha = 0.5f))
            .clip(RoundedCornerShape(corner))
            .background(liquidGlassBrush(highlighted = false))
            .liquidGlassRim(
                cornerRadius = corner,
                rimHighlightColor = MaterialTheme.colorScheme.onBackground,
                strokeWidth = 0.85.dp,
            )
            .clickable(onClick = onClick),
    ) {
        if (isJapaneseDark) {
            NoirHankoSeal(
                alpha = 0.09f,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(34.dp),
            )
        }
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .liquidGlassRim(
                        cornerRadius = 15.dp,
                        rimHighlightColor = Color.White,
                        highlighted = true,
                        accent = accent,
                        strokeWidth = 0.65.dp,
                    ),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FeaturedCarousel(
    items: List<MediaItem>,
    language: TitleLanguage,
    onMediaClick: (String) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val themeMode = LocalThemeMode.current
    val isGlass = themeMode == ThemeMode.GLASS || themeMode == ThemeMode.PEARL
    val isJapaneseDark = themeMode == ThemeMode.JAPANESE_DARK
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_soraix_hero)
    } else {
        null
    }

    LaunchedEffect(pagerState.pageCount) {
        while (true) {
            delay(5500L)
            if (!pagerState.isScrollInProgress && pagerState.pageCount > 1) {
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % pagerState.pageCount)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("featured_carousel"),
        ) { page ->
            val item = items[page]
            val radius = when {
                isJapaneseDark -> 16.dp
                isGlass -> 28.dp
                else -> 22.dp
            }
            val heroImageRequest = com.example.ui.components.rememberSizedImageRequest(
                data = item.bannerUrl ?: item.coverUrl,
                width = 360.dp,
                height = 225.dp,
            )
            val heroGradient = remember {
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.40f to Color(0x5507070A),
                    1.0f to Color(0xF207070A),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .shadow(16.dp, RoundedCornerShape(radius), spotColor = accent.copy(alpha = 0.25f))
                    .clip(RoundedCornerShape(radius))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { onMediaClick(item.mediaKey) },
            ) {
                AsyncImage(
                    model = heroImageRequest,
                    contentDescription = item.displayTitle(language),
                    placeholder = previewPainter,
                    error = painterResource(R.drawable.img_soraix_hero),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(heroGradient),
                )
                // Specular Liquid Glass hero frame edge
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .liquidGlassRim(
                            cornerRadius = radius,
                            rimHighlightColor = Color.White,
                            strokeWidth = 0.95.dp,
                        ),
                )
                if (isJapaneseDark) {
                    NoirKanjiWatermark(
                        alpha = 0.16f,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 14.dp)
                            .width(50.dp)
                            .height(176.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(accent.copy(alpha = 0.34f), Color(0xB80A0B12)),
                            ),
                        )
                        .liquidGlassRim(
                            cornerRadius = 999.dp,
                            rimHighlightColor = Color.White,
                            highlighted = true,
                            accent = accent,
                            strokeWidth = 0.75.dp,
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = stringResource(R.string.featured_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            ),
                            color = Color.White,
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    Text(
                        text = item.displayTitle(language),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 21.sp),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item.formattedScore?.let { score ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = RatingAmber,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = score,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RatingAmber,
                                )
                            }
                        }
                        Text(
                            text = listOfNotNull(
                                item.contentTypeLabel,
                                item.releaseYear?.toString(),
                                item.genres.firstOrNull(),
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6DAE8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onMediaClick(item.mediaKey) },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = onAccent,
                        ),
                        modifier = Modifier.liquidGlassRim(
                            cornerRadius = 999.dp,
                            rimHighlightColor = Color.White,
                            highlighted = true,
                            accent = accent,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Explore Details",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        CarouselDotIndicator(
            count = items.size,
            currentPage = { pagerState.currentPage },
            accent = accent,
        )
    }
}

@Composable
private fun CarouselDotIndicator(
    count: Int,
    currentPage: () -> Int,
    accent: Color,
) {
    val activePage = currentPage()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val active = activePage == index
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .height(5.dp)
                    .width(if (active) 20.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (active) accent else MaterialTheme.colorScheme.outline),
            )
        }
    }
}

@Composable
private fun HorizontalMediaRow(
    items: List<MediaItem>,
    language: TitleLanguage,
    onMediaClick: (String) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(
            items = items,
            key = { it.mediaKey },
            contentType = { "poster_card" },
        ) { item ->
            MediaPosterCard(
                item = item,
                language = language,
                onClick = { onMediaClick(item.mediaKey) },
            )
        }
    }
}

@Composable
private fun GenreChipsRow(
    genres: List<String>,
    onGenreClick: (String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val dotBrush = remember(accent, secondary) { Brush.linearGradient(listOf(accent, secondary)) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = genres,
            key = { it },
            contentType = { "genre_chip" },
        ) { genre ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                onClick = { onGenreClick(genre) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotBrush),
                    )
                    Text(
                        text = genre,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeLoadingSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SoraiXWordmark()
            ShimmerBox(modifier = Modifier.size(36.dp), cornerRadius = 18.dp)
        }
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f),
            cornerRadius = 20.dp,
        )
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(3) {
                ShimmerBox(
                    modifier = Modifier.weight(1f).height(70.dp),
                    cornerRadius = 14.dp,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        ShimmerBox(modifier = Modifier.width(150.dp).height(20.dp), cornerRadius = 6.dp)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) {
                Column {
                    ShimmerBox(
                        modifier = Modifier.width(136.dp).aspectRatio(0.7f),
                        cornerRadius = 14.dp,
                    )
                    Spacer(Modifier.height(8.dp))
                    ShimmerBox(modifier = Modifier.width(110.dp).height(13.dp), cornerRadius = 4.dp)
                }
            }
        }
    }
}
