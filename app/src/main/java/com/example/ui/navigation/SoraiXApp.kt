package com.example.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.example.R
import com.example.data.model.MediaTypeFilter
import com.example.di.AppContainer
import com.example.ui.AppIconManager
import com.example.ui.components.CenterExpandableFloatingDock
import com.example.ui.components.FloatingDockAction
import com.example.ui.components.LocalFloatingDockBottomClearance
import com.example.ui.components.liquidGlassBrush
import com.example.ui.components.liquidGlassRim
import com.example.ui.screens.detail.DetailScreen
import com.example.ui.screens.detail.DetailViewModel
import com.example.ui.screens.explore.ExploreScreen
import com.example.ui.screens.explore.ExploreViewModel
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.home.HomeViewModel
import com.example.ui.screens.library.LibraryScreen
import com.example.ui.screens.library.LibraryViewModel
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.profile.ProfileViewModel
import com.example.ui.screens.reader.ReaderScreen
import com.example.ui.screens.reader.ReaderViewModel
import com.example.ui.screens.schedule.ScheduleScreen
import com.example.ui.screens.schedule.ScheduleViewModel
import com.example.ui.screens.watch.WatchScreen
import com.example.ui.screens.watch.WatchViewModel
import com.example.ui.theme.SoraiXTheme
import com.example.ui.theme.SplashBg
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.delay

enum class SoraiXDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    EXPLORE("explore", R.string.nav_explore, Icons.Rounded.Explore, Icons.Outlined.Explore),
    SCHEDULE("schedule", R.string.nav_schedule, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    LIBRARY("library", R.string.nav_library, Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks),
    PROFILE("profile", R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person),
}

private const val ROUTE_DETAIL = "detail/{mediaKey}"
private const val ROUTE_WATCH = "watch/{mediaKey}?ep={ep}"
private const val ROUTE_READ = "read/{mediaKey}?chapterId={chapterId}"

@Composable
fun SoraiXApp(
    appContainer: AppContainer,
    deepLinkMediaKey: String? = null,
    onConsumeDeepLink: () -> Unit = {},
) {
    val profileViewModel: ProfileViewModel = viewModel(
        factory = ProfileViewModel.Factory(
            preferencesStore = appContainer.preferencesStore,
            libraryRepository = appContainer.libraryRepository,
        ),
    )
    val prefs by profileViewModel.preferences.collectAsStateWithLifecycle()
    val activeIconVariant by AppIconManager.activeVariant.collectAsStateWithLifecycle()

    SoraiXTheme(themeMode = prefs.themeMode) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination
        val showChrome = currentDestination?.route in SoraiXDestination.entries.map { it.route }

        var showSplash by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) {
            delay(1100L)
            showSplash = false
        }

        val homeViewModel: HomeViewModel = viewModel(
            factory = HomeViewModel.Factory(
                mediaRepository = appContainer.mediaRepository,
                libraryRepository = appContainer.libraryRepository,
            ),
        )
        val exploreViewModel: ExploreViewModel = viewModel(
            factory = ExploreViewModel.Factory(
                mediaRepository = appContainer.mediaRepository,
                libraryRepository = appContainer.libraryRepository,
                initialFilter = prefs.defaultMediaFilter,
                initialGenre = null,
            ),
        )
        val scheduleViewModel: ScheduleViewModel = viewModel(
            factory = ScheduleViewModel.Factory(
                mediaRepository = appContainer.mediaRepository,
                libraryRepository = appContainer.libraryRepository,
            ),
        )
        val libraryViewModel: LibraryViewModel = viewModel(
            factory = LibraryViewModel.Factory(appContainer.libraryRepository),
        )

        val navigateToDetail: (String) -> Unit = { mediaKey ->
            navController.navigate("detail/${Uri.encode(mediaKey)}")
        }
        val navigateToWatch: (String, Int) -> Unit = { mediaKey, episode ->
            navController.navigate("watch/${Uri.encode(mediaKey)}?ep=$episode")
        }
        val navigateToRead: (String, String?) -> Unit = { mediaKey, chapterId ->
            val encodedKey = Uri.encode(mediaKey)
            val route = if (chapterId.isNullOrBlank()) {
                "read/$encodedKey"
            } else {
                "read/$encodedKey?chapterId=${Uri.encode(chapterId)}"
            }
            navController.navigate(route)
        }

        LaunchedEffect(deepLinkMediaKey) {
            if (!deepLinkMediaKey.isNullOrBlank()) {
                navigateToDetail(deepLinkMediaKey)
                onConsumeDeepLink()
            }
        }

        var isDockExpanded by rememberSaveable { mutableStateOf(false) }
        var isSearchModeActive by rememberSaveable { mutableStateOf(false) }

        val navigateTopLevel: (SoraiXDestination) -> Unit = { dest ->
            if (dest != SoraiXDestination.EXPLORE) {
                isSearchModeActive = false
            }
            navController.navigate(dest.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val navigateToExplorePreset: (MediaTypeFilter, String?) -> Unit = { filter, genre ->
            isSearchModeActive = false
            exploreViewModel.applyPreset(filter, genre)
            navigateTopLevel(SoraiXDestination.EXPLORE)
        }

        val activeDockAction = when (currentDestination?.route) {
            SoraiXDestination.EXPLORE.route -> {
                if (isSearchModeActive) FloatingDockAction.SEARCH else FloatingDockAction.EXPLORE
            }
            SoraiXDestination.LIBRARY.route -> FloatingDockAction.LIBRARY
            SoraiXDestination.PROFILE.route -> FloatingDockAction.PROFILE
            else -> FloatingDockAction.HOME
        }

        val onDockHomeClick: () -> Unit = {
            val currentlyOnHome = currentDestination?.route == SoraiXDestination.HOME.route
            if (!isDockExpanded) {
                isDockExpanded = true
            } else {
                isDockExpanded = false
                if (!currentlyOnHome) {
                    navigateTopLevel(SoraiXDestination.HOME)
                }
            }
        }

        val onDockActionClick: (FloatingDockAction) -> Unit = { action ->
            when (action) {
                FloatingDockAction.SEARCH -> {
                    isSearchModeActive = true
                    exploreViewModel.requestSearchFocus()
                    navigateTopLevel(SoraiXDestination.EXPLORE)
                }
                FloatingDockAction.EXPLORE -> {
                    isSearchModeActive = false
                    navigateTopLevel(SoraiXDestination.EXPLORE)
                }
                FloatingDockAction.HOME -> onDockHomeClick()
                FloatingDockAction.LIBRARY -> navigateTopLevel(SoraiXDestination.LIBRARY)
                FloatingDockAction.PROFILE -> navigateTopLevel(SoraiXDestination.PROFILE)
            }
        }

        val cycleTheme: () -> Unit = {
            val modes = ThemeMode.entries
            val next = modes[(modes.indexOf(prefs.themeMode) + 1) % modes.size]
            profileViewModel.setThemeMode(next)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp
                val dockClearance = if (showChrome && !useNavRail) {
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 72.dp
                } else {
                    0.dp
                }

                CompositionLocalProvider(LocalFloatingDockBottomClearance provides dockClearance) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (showChrome && useNavRail) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .navigationBarsPadding()
                                        .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
                                ) {
                                    NavigationRail(
                                        containerColor = Color.Transparent,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .shadow(14.dp, RoundedCornerShape(26.dp))
                                            .clip(RoundedCornerShape(26.dp))
                                            .background(liquidGlassBrush(highlighted = false))
                                            .liquidGlassRim(
                                                cornerRadius = 26.dp,
                                                rimHighlightColor = MaterialTheme.colorScheme.onBackground,
                                            ),
                                    ) {
                                        Spacer(Modifier.height(16.dp))
                                        SoraiXDestination.entries.forEach { dest ->
                                            val selected = currentDestination?.hierarchy?.any {
                                                it.route == dest.route
                                            } == true
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { navigateTopLevel(dest) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = stringResource(dest.labelRes),
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = stringResource(dest.labelRes),
                                                        maxLines = 1,
                                                    )
                                                },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                                modifier = Modifier.testTag("nav_${dest.route}"),
                                            )
                                        }
                                    }
                                }
                            }

                        NavHost(
                            navController = navController,
                            startDestination = SoraiXDestination.HOME.route,
                            enterTransition = { fadeIn() },
                            exitTransition = { fadeOut() },
                            modifier = Modifier.weight(1f),
                        ) {
                            composable(SoraiXDestination.HOME.route) {
                                HomeScreen(
                                    viewModel = homeViewModel,
                                    language = prefs.titleLanguage,
                                    onMediaClick = navigateToDetail,
                                    onResumeWatch = navigateToWatch,
                                    onResumeRead = navigateToRead,
                                    onOpenExplore = navigateToExplorePreset,
                                    onOpenSearch = {
                                        isSearchModeActive = true
                                        exploreViewModel.requestSearchFocus()
                                        navigateTopLevel(SoraiXDestination.EXPLORE)
                                    },
                                    onOpenLibrary = { navigateTopLevel(SoraiXDestination.LIBRARY) },
                                    onOpenSchedule = { navigateTopLevel(SoraiXDestination.SCHEDULE) },
                                    onCycleTheme = cycleTheme,
                                )
                            }
                            composable(SoraiXDestination.EXPLORE.route) {
                                ExploreScreen(
                                    viewModel = exploreViewModel,
                                    language = prefs.titleLanguage,
                                    onMediaClick = navigateToDetail,
                                )
                            }
                            composable(SoraiXDestination.SCHEDULE.route) {
                                ScheduleScreen(
                                    viewModel = scheduleViewModel,
                                    language = prefs.titleLanguage,
                                    onMediaClick = navigateToDetail,
                                )
                            }
                            composable(SoraiXDestination.LIBRARY.route) {
                                LibraryScreen(
                                    viewModel = libraryViewModel,
                                    language = prefs.titleLanguage,
                                    onMediaClick = navigateToDetail,
                                    onOpenExplore = { navigateTopLevel(SoraiXDestination.EXPLORE) },
                                )
                            }
                            composable(SoraiXDestination.PROFILE.route) {
                                ProfileScreen(viewModel = profileViewModel)
                            }
                            composable(
                                route = ROUTE_DETAIL,
                                arguments = listOf(navArgument("mediaKey") { type = NavType.StringType }),
                                deepLinks = listOf(navDeepLink { uriPattern = "soraix://media/{mediaKey}" }),
                            ) { entry ->
                                val mediaKey = entry.arguments?.getString("mediaKey") ?: return@composable
                                val detailViewModel: DetailViewModel = viewModel(
                                    key = "detail_$mediaKey",
                                    factory = DetailViewModel.Factory(
                                        mediaKey = mediaKey,
                                        mediaRepository = appContainer.mediaRepository,
                                        libraryRepository = appContainer.libraryRepository,
                                    ),
                                )
                                DetailScreen(
                                    viewModel = detailViewModel,
                                    language = prefs.titleLanguage,
                                    onBack = { navController.popBackStack() },
                                    onMediaClick = navigateToDetail,
                                    onWatchClick = navigateToWatch,
                                    onReadClick = navigateToRead,
                                    onGenreClick = { genre ->
                                        navigateToExplorePreset(MediaTypeFilter.ALL, genre)
                                    },
                                )
                            }
                            composable(
                                route = ROUTE_WATCH,
                                arguments = listOf(
                                    navArgument("mediaKey") { type = NavType.StringType },
                                    navArgument("ep") {
                                        type = NavType.IntType
                                        defaultValue = 1
                                    },
                                ),
                            ) { entry ->
                                val mediaKey = entry.arguments?.getString("mediaKey") ?: return@composable
                                val ep = entry.arguments?.getInt("ep") ?: 1
                                val watchViewModel: WatchViewModel = viewModel(
                                    key = "watch_${mediaKey}_$ep",
                                    factory = WatchViewModel.Factory(
                                        mediaKey = mediaKey,
                                        initialEpisode = ep,
                                        mediaRepository = appContainer.mediaRepository,
                                        libraryRepository = appContainer.libraryRepository,
                                        preferencesStore = appContainer.preferencesStore,
                                    ),
                                )
                                WatchScreen(
                                    viewModel = watchViewModel,
                                    language = prefs.titleLanguage,
                                    onBack = { navController.popBackStack() },
                                )
                            }
                            composable(
                                route = ROUTE_READ,
                                arguments = listOf(
                                    navArgument("mediaKey") { type = NavType.StringType },
                                    navArgument("chapterId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                ),
                            ) { entry ->
                                val mediaKey = entry.arguments?.getString("mediaKey") ?: return@composable
                                val chapterId = entry.arguments?.getString("chapterId")
                                val readerViewModel: ReaderViewModel = viewModel(
                                    key = "read_${mediaKey}_${chapterId.orEmpty()}",
                                    factory = ReaderViewModel.Factory(
                                        mediaKey = mediaKey,
                                        initialChapterId = chapterId,
                                        mediaRepository = appContainer.mediaRepository,
                                        libraryRepository = appContainer.libraryRepository,
                                        preferencesStore = appContainer.preferencesStore,
                                    ),
                                )
                                ReaderScreen(
                                    viewModel = readerViewModel,
                                    language = prefs.titleLanguage,
                                    onBack = { navController.popBackStack() },
                                )
                            }
                        }
                        }

                        if (showChrome && !useNavRail) {
                            CenterExpandableFloatingDock(
                                isExpanded = isDockExpanded,
                                activeAction = activeDockAction,
                                onHomeClick = onDockHomeClick,
                                onActionClick = onDockActionClick,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }

            // Seamless SoraiX splash handoff matching native SplashBg (#050507)
            var splashEntered by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                splashEntered = true
            }
            val logoScale by animateFloatAsState(
                targetValue = if (splashEntered) 1f else 0.94f,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                label = "splash_logo_scale",
            )
            val logoAlpha by animateFloatAsState(
                targetValue = if (splashEntered) 1f else 0.85f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                label = "splash_logo_alpha",
            )
            val wordmarkAlpha by animateFloatAsState(
                targetValue = if (splashEntered) 1f else 0f,
                animationSpec = tween(durationMillis = 360, delayMillis = 120, easing = FastOutSlowInEasing),
                label = "splash_wordmark_alpha",
            )
            val wordmarkOffsetDp by animateFloatAsState(
                targetValue = if (splashEntered) 0f else 8f,
                animationSpec = tween(durationMillis = 360, delayMillis = 120, easing = FastOutSlowInEasing),
                label = "splash_wordmark_offset",
            )
            val density = LocalDensity.current

            AnimatedVisibility(
                visible = showSplash,
                enter = EnterTransition.None,
                exit = fadeOut(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SplashBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showSplash = false },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(end = 12.dp, top = 8.dp)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { showSplash = false },
                            )
                            .testTag("splash_skip_button"),
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0x8CA6A4AE),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Image(
                            painter = painterResource(activeIconVariant.previewRes),
                            contentDescription = "SoraiX Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(120.dp)
                                .graphicsLayer {
                                    scaleX = logoScale
                                    scaleY = logoScale
                                    alpha = logoAlpha
                                },
                        )
                        Spacer(Modifier.height(18.dp))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.graphicsLayer {
                                alpha = wordmarkAlpha
                                translationY = with(density) { wordmarkOffsetDp.dp.toPx() }
                            },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Sorai",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-1).sp,
                                    ),
                                    color = Color(0xFFF4F2EE),
                                )
                                Text(
                                    text = "X",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-1).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "ソライX",
                                style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 3.sp),
                                color = Color(0xFFA6A4AE),
                            )
                        }
                    }
                    Text(
                        text = "ANIME  •  MANGA  •  MANHWA  •  DONGHUA",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.6.sp),
                        color = Color(0xFF7A7882),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 28.dp)
                            .graphicsLayer { alpha = wordmarkAlpha },
                    )
                }
            }
        }
    }
}
