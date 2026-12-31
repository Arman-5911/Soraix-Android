package com.example.ui.screens.detail

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.local.ReadProgressEntity
import com.example.data.local.WatchProgressEntity
import com.example.data.model.DataSource
import com.example.data.model.MediaDetail
import com.example.data.model.TitleLanguage
import com.example.data.model.WatchStatus
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LiquidGlassIconOrb
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.OfflineBanner
import com.example.ui.components.RatingPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerBox
import com.example.ui.components.liquidGlassRim
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.StatusRose
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    language: TitleLanguage,
    onBack: () -> Unit,
    onMediaClick: (String) -> Unit,
    onWatchClick: (mediaKey: String, episode: Int) -> Unit,
    onReadClick: (mediaKey: String, chapterId: String?) -> Unit,
    onGenreClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val libraryDisplay by viewModel.libraryDisplayState.collectAsStateWithLifecycle()
    val rollbackMessage by viewModel.rollbackMessage.collectAsStateWithLifecycle()
    val chaptersState by viewModel.chaptersState.collectAsStateWithLifecycle()
    val watchProgress by viewModel.watchProgress.collectAsStateWithLifecycle()
    val readProgress by viewModel.readProgress.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showStatusSheet by remember { mutableStateOf(false) }

    LaunchedEffect(rollbackMessage) {
        val msg = rollbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearRollbackMessage()
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (val current = state) {
            is DetailUiState.Loading -> DetailLoadingSkeleton(onBack = onBack)
            is DetailUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.padding(8.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                    ErrorStateView(message = current.message, onRetry = viewModel::load)
                }
            }
            is DetailUiState.Success -> {
                val detail = current.detail
                val item = detail.item
                val title = item.displayTitle(language)
                val currentStatus = libraryDisplay.watchStatus
                val isFavorite = libraryDisplay.isFavorite

                val onShare: () -> Unit = {
                    val shareText = buildString {
                        append(title)
                        item.releaseYear?.let { append(" ($it)") }
                        append(" — ")
                        append(item.contentTypeLabel)
                        item.formattedScore?.let { append(" • Rated $it/10") }
                        append("\nDiscover on SoraiX: https://soraix.vercel.app/")
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, title)
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share $title"))
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    DetailContent(
                        detail = detail,
                        source = current.source,
                        language = language,
                        currentStatus = currentStatus,
                        isFavorite = isFavorite,
                        chaptersState = chaptersState,
                        watchProgress = watchProgress,
                        readProgress = readProgress,
                        onBack = onBack,
                        onWatchEpisode = { ep -> onWatchClick(item.mediaKey, ep) },
                        onReadChapter = { chId ->
                            onReadClick(chaptersState.resolvedMediaKey.ifBlank { item.mediaKey }, chId)
                        },
                        onSwitchChapterLanguage = viewModel::switchChapterLanguage,
                        onOpenStatusPicker = { showStatusSheet = true },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onShare = onShare,
                        onMediaClick = onMediaClick,
                        onGenreClick = onGenreClick,
                        modifier = Modifier.widthIn(max = 960.dp),
                    )
                }

                if (showStatusSheet) {
                    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ModalBottomSheet(
                        onDismissRequest = { showStatusSheet = false },
                        sheetState = sheetState,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        StatusPickerSheetContent(
                            title = title,
                            currentStatus = currentStatus,
                            onSelect = { status ->
                                viewModel.setWatchStatus(status)
                                showStatusSheet = false
                            },
                        )
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailContent(
    detail: MediaDetail,
    source: DataSource,
    language: TitleLanguage,
    currentStatus: WatchStatus?,
    isFavorite: Boolean,
    chaptersState: ChaptersSectionState,
    watchProgress: WatchProgressEntity?,
    readProgress: ReadProgressEntity?,
    onBack: () -> Unit,
    onWatchEpisode: (Int) -> Unit,
    onReadChapter: (String?) -> Unit,
    onSwitchChapterLanguage: (String) -> Unit,
    onOpenStatusPicker: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onMediaClick: (String) -> Unit,
    onGenreClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = detail.item
    val primaryTitle = item.displayTitle(language)
    val altTitles = buildList {
        item.titleEnglish?.let { if (it != primaryTitle) add(it) }
        item.titleRomaji?.let { if (it != primaryTitle) add(it) }
        item.titleNative?.let { if (it != primaryTitle) add(it) }
        addAll(detail.synonyms.take(2))
    }.distinct()

    var synopsisExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        // Banner + floating top bar + overlapping poster
        item(key = "hero") {
            Box(modifier = Modifier.fillMaxWidth()) {
                val heroRequest = com.example.ui.components.rememberSizedImageRequest(
                    data = item.bannerUrl ?: item.coverUrl,
                    width = 420.dp,
                    height = 250.dp,
                )
                val bg = MaterialTheme.colorScheme.background
                val heroGradient = remember(bg) {
                    Brush.verticalGradient(
                        0.0f to Color(0x9907090F),
                        0.45f to Color(0x4007090F),
                        1.0f to bg,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                ) {
                    AsyncImage(
                        model = heroRequest,
                        contentDescription = stringResource(R.string.cd_banner),
                        error = painterResource(R.drawable.img_soraix_hero),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(heroGradient),
                    )
                }

                // Floating iOS Liquid Glass navigation orbs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiquidGlassIconOrb(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                        darkOverlayBackdrop = true,
                        tint = Color.White,
                        orbSize = 42.dp,
                        cornerRadius = 21.dp,
                        modifier = Modifier.testTag("detail_back_button"),
                    )
                    LiquidGlassIconOrb(
                        icon = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.action_share),
                        onClick = onShare,
                        darkOverlayBackdrop = true,
                        tint = Color.White,
                        orbSize = 42.dp,
                        cornerRadius = 21.dp,
                        modifier = Modifier.testTag("detail_share_button"),
                    )
                }

                // Poster + Primary Title overlap
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 158.dp, start = 16.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AsyncImage(
                        model = item.coverUrl,
                        contentDescription = stringResource(R.string.cd_poster),
                        error = painterResource(R.drawable.img_soraix_hero),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(114.dp)
                            .aspectRatio(0.70f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = 1.2.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 4.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = "${item.contentTypeLabel.uppercase()} • ${item.formattedStatus.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = primaryTitle,
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 21.sp),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (altTitles.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = altTitles.first(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (source == DataSource.CACHED) {
            item(key = "offline_banner") {
                Spacer(Modifier.height(8.dp))
                OfflineBanner()
            }
        }

        // Primary Watch / Read CTA + Watchlist + Favorite
        item(key = "actions") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!item.isReadableComic && item.streamTargetId != null) {
                    val nextEp = watchProgress?.lastEpisode ?: 1
                    Button(
                        onClick = { onWatchEpisode(nextEp) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .liquidGlassRim(
                                cornerRadius = 999.dp,
                                rimHighlightColor = Color.White,
                                highlighted = true,
                                accent = MaterialTheme.colorScheme.primary,
                            )
                            .testTag("detail_watch_now_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (watchProgress != null) {
                                "Continue Watching • Ep ${watchProgress.lastEpisode}"
                            } else {
                                "Watch Now • Episode 1"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                } else if (item.isReadableComic) {
                    val firstChapter = chaptersState.chapters.firstOrNull()
                    val resumeId = readProgress?.lastChapterId ?: firstChapter?.id
                    val resumeLabel = readProgress?.let { "Continue Reading • Ch. ${it.lastChapterNumber}" }
                        ?: firstChapter?.let { "Read Now • Ch. ${it.number}" }
                        ?: "Read Chapters"
                    Button(
                        onClick = { onReadChapter(resumeId) },
                        enabled = !chaptersState.isLoading,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .liquidGlassRim(
                                cornerRadius = 999.dp,
                                rimHighlightColor = Color.White,
                                highlighted = true,
                                accent = MaterialTheme.colorScheme.primary,
                            )
                            .testTag("detail_read_now_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = resumeLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onOpenStatusPicker,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (currentStatus != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (currentStatus != null) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                Color.Transparent
                            },
                            contentColor = MaterialTheme.colorScheme.onBackground,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_watchlist_button"),
                    ) {
                        Icon(
                            imageVector = if (currentStatus != null) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = currentStatus?.label ?: stringResource(R.string.action_add_library),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleFavorite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isFavorite) StatusRose.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isFavorite) StatusRose.copy(alpha = 0.14f) else Color.Transparent,
                            contentColor = if (isFavorite) StatusRose else MaterialTheme.colorScheme.onBackground,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("detail_favorite_button"),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.action_favorite),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Episodes Quick Strip for Anime / Movies / Donghua
        if (!item.isReadableComic && item.streamTargetId != null) {
            val epCount = maxOf(
                item.episodes ?: 0,
                item.subEpisodes ?: 0,
                item.dubEpisodes ?: 0,
                item.nextAiringEpisode?.minus(1) ?: 0,
                1,
            ).coerceAtMost(24)
            val watchedSet = watchProgress?.watchedSet.orEmpty()
            item(key = "episodes_strip") {
                SectionHeader(
                    title = "Episodes",
                    subtitle = "Tap an episode to stream",
                    actionLabel = "All",
                    onActionClick = { onWatchEpisode(watchProgress?.lastEpisode ?: 1) },
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items((1..epCount).toList()) { ep ->
                        val watched = ep in watchedSet
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (watched) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            onClick = { onWatchEpisode(ep) },
                            modifier = Modifier.width(64.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "EP $ep",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (watched) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }

        // Chapters List for Manga / Manhwa / Manhua
        if (item.isReadableComic) {
            item(key = "chapters_section") {
                SectionHeader(
                    title = "Chapters",
                    subtitle = chaptersState.provider?.let { "Source: $it" } ?: "Read chapters natively",
                )
                if (chaptersState.availableLanguages.size > 1) {
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(chaptersState.availableLanguages.take(10)) { lang ->
                            FilterChip(
                                selected = lang == chaptersState.selectedLanguage,
                                onClick = { onSwitchChapterLanguage(lang) },
                                label = { Text(lang.uppercase()) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                when {
                    chaptersState.isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                    chaptersState.chapters.isEmpty() -> {
                        Text(
                            text = "No chapters found for this language yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    else -> {
                        val readIds = readProgress?.readChapterIds.orEmpty()
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            chaptersState.chapters.take(12).forEach { ch ->
                                val wasRead = ch.id in readIds
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
                                    onClick = { onReadChapter(ch.id) },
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
                                                color = if (wasRead) MaterialTheme.colorScheme.onSurfaceVariant
                                                else MaterialTheme.colorScheme.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = ch.provider,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Icon(
                                            imageVector = if (wasRead) Icons.Rounded.Check else Icons.Rounded.AutoStories,
                                            contentDescription = "Read chapter",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            if (chaptersState.chapters.size > 12) {
                                TextButton(
                                    onClick = { onReadChapter(chaptersState.chapters.first().id) },
                                    modifier = Modifier.align(Alignment.End),
                                ) {
                                    Text("View all ${chaptersState.chapters.size} chapters in Reader →")
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }

        // Next Airing Callout
        if (item.nextAiringEpisode != null && item.nextAiringAtEpochSeconds != null) {
            item(key = "next_airing") {
                val formatted = remember(item.nextAiringAtEpochSeconds) {
                    val sdf = SimpleDateFormat("EEE, MMM d • HH:mm z", Locale.getDefault())
                    sdf.timeZone = TimeZone.getDefault()
                    sdf.format(Date(item.nextAiringAtEpochSeconds * 1000L))
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LuminousViolet.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, LuminousViolet.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = LuminousViolet,
                        )
                        Column {
                            Text(
                                text = "Episode ${item.nextAiringEpisode} Airing Next",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = formatted,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Metadata Metrics Row
        item(key = "stats_row") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item.formattedScore?.let { score ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            RatingPill(score = score)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Score",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    StatBlock(
                        label = "Year",
                        value = item.releaseYear?.toString() ?: "TBA",
                    )
                    if (!item.isReadableComic) {
                        StatBlock(
                            label = "Episodes",
                            value = item.episodes?.toString() ?: "Ongoing",
                        )
                    } else {
                        StatBlock(
                            label = "Chapters",
                            value = (chaptersState.chapters.size.takeIf { it > 0 } ?: item.chapters)?.toString() ?: "Ongoing",
                        )
                    }
                    item.popularity?.let { pop ->
                        StatBlock(
                            label = "Members",
                            value = formatCompactNumber(pop),
                        )
                    }
                }
            }
        }

        // Genres
        if (item.genres.isNotEmpty()) {
            item(key = "genres") {
                Spacer(Modifier.height(18.dp))
                FlowRow(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item.genres.forEach { genre ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                            onClick = { onGenreClick(genre) },
                        ) {
                            Text(
                                text = genre,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        // Synopsis + Listen Mode (on-device TTS narration)
        if (item.cleanDescription.isNotBlank()) {
            item(key = "synopsis") {
                Spacer(Modifier.height(22.dp))
                SectionHeader(title = "Synopsis")
                Spacer(Modifier.height(10.dp))
                ListenNarrationCard(
                    title = primaryTitle,
                    text = item.cleanDescription,
                )
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .animateContentSize(),
                ) {
                    Text(
                        text = item.cleanDescription,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (synopsisExpanded) Int.MAX_VALUE else 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.cleanDescription.length > 220) {
                        TextButton(
                            onClick = { synopsisExpanded = !synopsisExpanded },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(
                                text = if (synopsisExpanded) "Show less" else "Read more",
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        // Studios / Creators / Alt Titles Info
        if (detail.studios.isNotEmpty() || detail.creators.isNotEmpty() || altTitles.size > 1) {
            item(key = "production") {
                Spacer(Modifier.height(18.dp))
                SectionHeader(title = "Details & Credits")
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (detail.studios.isNotEmpty()) {
                            InfoLine("Studios", detail.studios.joinToString(", "))
                        }
                        if (detail.creators.isNotEmpty()) {
                            InfoLine("Producers / Staff", detail.creators.take(4).joinToString(" • "))
                        }
                        item.duration?.takeIf { it > 0 }?.let { mins ->
                            InfoLine("Duration", "$mins min / episode")
                        }
                        item.volumes?.takeIf { it > 0 }?.let { vols ->
                            InfoLine("Volumes", vols.toString())
                        }
                        if (altTitles.isNotEmpty()) {
                            InfoLine("Also Known As", altTitles.take(3).joinToString(" / "))
                        }
                    }
                }
            }
        }

        // Related Titles
        if (detail.relations.isNotEmpty()) {
            item(key = "relations") {
                Spacer(Modifier.height(26.dp))
                SectionHeader(title = "Related Titles")
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(detail.relations, key = { "${it.relationType}_${it.media.mediaKey}" }) { rel ->
                        Column(horizontalAlignment = Alignment.Start) {
                            MediaPosterCard(
                                item = rel.media,
                                language = language,
                                onClick = { onMediaClick(rel.media.mediaKey) },
                                cardWidth = 126.dp,
                            )
                            rel.relationType?.let { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 2.dp, top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recommendations
        if (detail.recommendations.isNotEmpty()) {
            item(key = "recommendations") {
                Spacer(Modifier.height(26.dp))
                SectionHeader(title = "Recommended Next")
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(detail.recommendations, key = { it.mediaKey }) { rec ->
                        MediaPosterCard(
                            item = rec,
                            language = language,
                            onClick = { onMediaClick(rec.mediaKey) },
                            cardWidth = 126.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPickerSheetContent(
    title: String,
    currentStatus: WatchStatus?,
    onSelect: (WatchStatus?) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
    ) {
        Text(
            text = "Update Library Status",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(14.dp))
        WatchStatus.entries.forEach { status ->
            val selected = status == currentStatus
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(status) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        if (currentStatus != null) {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(null) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = "Remove Watch Status",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

private fun formatCompactNumber(value: Int): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
    value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
    else -> value.toString()
}

@Composable
private fun DetailLoadingSkeleton(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        Box {
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(250.dp), cornerRadius = 0.dp)
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(12.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White,
                )
            }
        }
        Column(modifier = Modifier.padding(16.dp)) {
            ShimmerBox(modifier = Modifier.width(220.dp).height(26.dp), cornerRadius = 8.dp)
            Spacer(Modifier.height(12.dp))
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(50.dp), cornerRadius = 14.dp)
            Spacer(Modifier.height(16.dp))
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(72.dp), cornerRadius = 14.dp)
            Spacer(Modifier.height(18.dp))
            repeat(4) {
                ShimmerBox(modifier = Modifier.fillMaxWidth().height(14.dp), cornerRadius = 4.dp)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
