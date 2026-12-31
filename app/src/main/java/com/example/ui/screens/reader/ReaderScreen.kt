package com.example.ui.screens.reader

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import coil.size.Dimension
import coil.size.Size as CoilSize
import com.example.R
import com.example.data.model.TitleLanguage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LiquidGlassIconOrb
import com.example.ui.components.LiquidGlassPanel
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.liquidGlassRim
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    language: TitleLanguage,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val readProgress by viewModel.readProgress.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    var showChrome by remember { mutableStateOf(true) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showDisplayPanel by remember { mutableStateOf(false) }
    var keepScreenOn by remember { mutableStateOf(true) }
    var customBrightness by remember { mutableStateOf<Float?>(null) }
    var isCurrentViewZoomed by remember(state.currentChapter?.id, state.readerMode) {
        mutableStateOf(false)
    }

    // Keep screen on & brightness control while reading
    DisposableEffect(keepScreenOn, customBrightness) {
        val window = activity?.window
        if (window != null) {
            if (keepScreenOn) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            val attrs = window.attributes
            attrs.screenBrightness = customBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = attrs
        }
        onDispose {
            activity?.window?.let { w ->
                w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val attrs = w.attributes
                attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = attrs
            }
        }
    }

    val listState = rememberLazyListState()
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { state.pages.size.coerceAtLeast(1) },
    )

    LaunchedEffect(state.currentChapter?.id) {
        listState.scrollToItem(0)
        if (pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
        isCurrentViewZoomed = false
    }

    val webtoonPageIndex by remember {
        derivedStateOf {
            (listState.firstVisibleItemIndex + 1).coerceIn(1, state.pages.size.coerceAtLeast(1))
        }
    }
    val activePageIndex = if (state.readerMode == ReaderMode.WEBTOON) {
        webtoonPageIndex
    } else {
        (pagerState.currentPage + 1).coerceIn(1, state.pages.size.coerceAtLeast(1))
    }

    val title = state.detail?.item?.displayTitle(language) ?: "Reader"
    val chapterLabel = state.currentChapter?.let { "Ch. ${it.number}" } ?: ""

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF060609)),
    ) {
        when {
            state.isLoadingChapters || state.isLoadingPages -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (state.isLoadingChapters) "Loading chapters…" else "Loading pages…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                        )
                    }
                }
            }
            state.errorMessage != null && state.pages.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ErrorStateView(
                        message = state.errorMessage.orEmpty(),
                        onRetry = viewModel::retryPages,
                    )
                }
            }
            state.pages.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        title = "No Pages Available",
                        subtitle = "This chapter has no readable pages on the current source yet.",
                        actionLabel = "Retry",
                        onAction = viewModel::retryPages,
                    )
                }
            }
            state.readerMode == ReaderMode.WEBTOON -> {
                LazyColumn(
                    state = listState,
                    userScrollEnabled = !isCurrentViewZoomed,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("reader_webtoon_list"),
                    contentPadding = PaddingValues(top = 72.dp, bottom = 120.dp),
                ) {
                    itemsIndexed(
                        items = state.pages,
                        key = { idx, url -> "${idx}_$url" },
                        contentType = { _, _ -> "reader_page" },
                    ) { idx, url ->
                        ZoomableReaderPage(
                            url = url,
                            pageNumber = idx + 1,
                            contentScale = ContentScale.FillWidth,
                            onTap = { showChrome = !showChrome },
                            onZoomStateChanged = { zoomed -> isCurrentViewZoomed = zoomed },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item(key = "next_chapter_banner") {
                        NextChapterBanner(
                            currentLabel = chapterLabel,
                            nextChapter = state.nextChapterItem,
                            onNextChapter = viewModel::nextChapter,
                            onBack = onBack,
                        )
                    }
                }
            }
            else -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
                        reverseLayout = state.readingDirection == ReadingDirection.RTL,
                        userScrollEnabled = !isCurrentViewZoomed,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("reader_pager"),
                    ) { page ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            ZoomableReaderPage(
                                url = state.pages[page],
                                pageNumber = page + 1,
                                contentScale = ContentScale.Fit,
                                onTap = { showChrome = !showChrome },
                                onZoomStateChanged = { zoomed -> isCurrentViewZoomed = zoomed },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    // Seamless next-chapter Liquid Glass prompt on the final page of Paged mode
                    if (pagerState.currentPage >= state.pages.lastIndex && state.hasNextChapter) {
                        val nextCh = state.nextChapterItem
                        if (nextCh != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 132.dp, start = 16.dp, end = 16.dp)
                                    .shadow(16.dp, RoundedCornerShape(999.dp))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xDC1C1E2A), Color(0xF00B0C12)),
                                        ),
                                    )
                                    .liquidGlassRim(
                                        cornerRadius = 999.dp,
                                        rimHighlightColor = Color.White,
                                        highlighted = true,
                                        accent = MaterialTheme.colorScheme.primary,
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = "Finished $chapterLabel",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                    )
                                    Button(
                                        onClick = viewModel::nextChapter,
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    ) {
                                        Text("Next Ch. ${nextCh.number}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating iOS Liquid Glass Top Bar
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xD2181A24), Color(0xE60A0B11)),
                            ),
                        )
                        .liquidGlassRim(
                            cornerRadius = 24.dp,
                            rimHighlightColor = Color.White,
                            strokeWidth = 0.9.dp,
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        LiquidGlassIconOrb(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onBack,
                            darkOverlayBackdrop = true,
                            tint = Color.White,
                            modifier = Modifier.testTag("reader_back_button"),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append(chapterLabel)
                                    if (state.pages.isNotEmpty()) {
                                        append("  •  $activePageIndex / ${state.pages.size}")
                                    }
                                    if (state.readerMode == ReaderMode.PAGED) {
                                        append("  •  ${state.readingDirection.label}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        LiquidGlassIconOrb(
                            icon = Icons.Rounded.Brightness6,
                            contentDescription = "Brightness and reader settings",
                            onClick = { showDisplayPanel = !showDisplayPanel },
                            active = showDisplayPanel,
                            darkOverlayBackdrop = true,
                            tint = Color.White,
                        )
                        LiquidGlassIconOrb(
                            icon = if (state.readerMode == ReaderMode.WEBTOON) {
                                Icons.Rounded.AutoStories
                            } else {
                                Icons.Rounded.ViewDay
                            },
                            contentDescription = "Switch reading mode",
                            onClick = {
                                val nextMode = if (state.readerMode == ReaderMode.WEBTOON) {
                                    ReaderMode.PAGED
                                } else {
                                    ReaderMode.WEBTOON
                                }
                                viewModel.setReaderMode(nextMode)
                            },
                            darkOverlayBackdrop = true,
                            tint = Color.White,
                        )
                        LiquidGlassIconOrb(
                            icon = Icons.Rounded.FormatListNumbered,
                            contentDescription = "Chapters list",
                            onClick = { showChaptersSheet = true },
                            darkOverlayBackdrop = true,
                            tint = Color.White,
                        )
                    }
                }

                // Expandable iOS Liquid Glass Display Controls
                AnimatedVisibility(visible = showDisplayPanel) {
                    LiquidGlassPanel(
                        cornerRadius = 22.dp,
                        highlighted = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Display Brightness",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                                LiquidGlassPill(
                                    label = if (customBrightness == null) "System Auto" else "Reset Auto",
                                    selected = customBrightness != null,
                                    onClick = { customBrightness = null },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                            Slider(
                                value = customBrightness ?: 0.5f,
                                onValueChange = { customBrightness = it.coerceIn(0.05f, 1.0f) },
                                valueRange = 0.05f..1.0f,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Keep Screen On",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                )
                                Switch(
                                    checked = keepScreenOn,
                                    onCheckedChange = { keepScreenOn = it },
                                )
                            }
                            if (state.readerMode == ReaderMode.PAGED) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Page Direction",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                                Spacer(Modifier.height(8.dp))
                                LiquidGlassSegmentedControl(
                                    options = listOf(
                                        ReadingDirection.LTR to "LTR (Manhwa)",
                                        ReadingDirection.RTL to "RTL (Manga)",
                                    ),
                                    selected = state.readingDirection,
                                    onSelect = { dir ->
                                        if (dir != state.readingDirection) {
                                            viewModel.toggleReadingDirection()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating iOS Liquid Glass Bottom Scrubber & Chapter Navigation Capsule
        AnimatedVisibility(
            visible = showChrome && (state.chapters.isNotEmpty() || state.pages.size > 1),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .shadow(18.dp, RoundedCornerShape(26.dp))
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xD8181A24), Color(0xEC090A10)),
                        ),
                    )
                    .liquidGlassRim(
                        cornerRadius = 26.dp,
                        rimHighlightColor = Color.White,
                        strokeWidth = 0.9.dp,
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    if (state.pages.size > 1) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "$activePageIndex",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                            Slider(
                                value = (activePageIndex - 1).toFloat(),
                                onValueChange = { raw ->
                                    val target = raw.roundToInt().coerceIn(0, state.pages.lastIndex)
                                    scope.launch {
                                        if (state.readerMode == ReaderMode.WEBTOON) {
                                            listState.scrollToItem(target)
                                        } else {
                                            pagerState.scrollToPage(target)
                                        }
                                    }
                                },
                                valueRange = 0f..(state.pages.lastIndex.coerceAtLeast(1)).toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${state.pages.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB6BDD0),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LiquidGlassPill(
                            label = "Prev",
                            selected = false,
                            leadingIcon = Icons.AutoMirrored.Rounded.NavigateBefore,
                            onClick = { if (state.hasPrevChapter) viewModel.prevChapter() },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                        )
                        LiquidGlassPill(
                            label = chapterLabel.ifEmpty { "Chapters" },
                            selected = false,
                            onClick = { showChaptersSheet = true },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                        )
                        Button(
                            onClick = viewModel::nextChapter,
                            enabled = state.hasNextChapter,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.liquidGlassRim(
                                cornerRadius = 999.dp,
                                rimHighlightColor = Color.White,
                                highlighted = state.hasNextChapter,
                                accent = MaterialTheme.colorScheme.primary,
                            ),
                        ) {
                            Text("Next")
                            Icon(
                                Icons.AutoMirrored.Rounded.NavigateNext,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showChaptersSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val readIds = readProgress?.readChapterIds.orEmpty()
        ModalBottomSheet(
            onDismissRequest = { showChaptersSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "Chapters (${state.chapters.size})",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(state.chapters, key = { _, ch -> ch.id }) { idx, ch ->
                        val selected = idx == state.currentChapterIndex
                        val wasRead = ch.id in readIds
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            onClick = {
                                showChaptersSheet = false
                                viewModel.selectChapter(idx)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onBackground
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = ch.provider,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (wasRead) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Read",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NextChapterBanner(
    currentLabel: String,
    nextChapter: com.example.data.model.ChapterItem?,
    onNextChapter: () -> Unit,
    onBack: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF13131B),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 22.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (nextChapter != null) {
                    "Finished $currentLabel"
                } else {
                    "You're caught up!"
                },
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = nextChapter?.title ?: "No newer chapters available right now.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFA2ACC4),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            if (nextChapter != null) {
                Button(
                    onClick = onNextChapter,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Continue to Chapter ${nextChapter.number}")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null)
                }
            } else {
                Button(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Back to Details")
                }
            }
        }
    }
}

@Composable
private fun ZoomableReaderPage(
    url: String,
    pageNumber: Int,
    contentScale: ContentScale,
    onTap: () -> Unit,
    onZoomStateChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnZoomChanged by rememberUpdatedState(onZoomStateChanged)
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var wasZoomed by remember(url) { mutableStateOf(false) }
    var imageState by remember(url) {
        mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Loading(null))
    }

    val pageRequest = remember(context, url) {
        val targetWidthPx = context.resources.displayMetrics.widthPixels.coerceIn(720, 1440)
        ImageRequest.Builder(context)
            .data(url)
            .size(CoilSize(Dimension(targetWidthPx), Dimension.Undefined))
            .crossfade(120)
            .build()
    }

    fun updateZoomFlag(nextScale: Float) {
        val zoomed = nextScale > 1.05f
        if (zoomed != wasZoomed) {
            wasZoomed = zoomed
            currentOnZoomChanged(zoomed)
        }
    }

    DisposableEffect(url) {
        onDispose {
            if (wasZoomed) {
                currentOnZoomChanged(false)
            }
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { containerSize = it }
            .pointerInput(url) {
                detectTapGestures(
                    onTap = { currentOnTap() },
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                            updateZoomFlag(1f)
                        } else {
                            scale = 2.2f
                            updateZoomFlag(2.2f)
                        }
                    },
                )
            }
            .pointerInput(url) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        // Only intercept multi-touch pinch or 1-finger pan while already zoomed in
                        if (pointerCount > 1 || scale > 1.05f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val nextScale = (scale * zoomChange).coerceIn(1f, 3.2f)
                            val maxX = (containerSize.width * (nextScale - 1f)) / 2f
                            val maxY = (containerSize.height * (nextScale - 1f)) / 2f
                            scale = nextScale
                            updateZoomFlag(nextScale)
                            offset = if (nextScale <= 1.05f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + panChange.y).coerceIn(-maxY, maxY),
                                )
                            }
                            event.changes.forEach { change ->
                                if (change.positionChanged()) change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = pageRequest,
            contentDescription = "Page $pageNumber",
            contentScale = contentScale,
            onState = { imageState = it },
            modifier = Modifier
                .let {
                    if (contentScale == ContentScale.Fit) it.fillMaxSize() else it.fillMaxWidth()
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        )
        when (imageState) {
            is AsyncImagePainter.State.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            is AsyncImagePainter.State.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(Color(0xFF14141C)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Page $pageNumber failed to load",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9AA9BD),
                    )
                }
            }
            else -> Unit
        }
    }
}
