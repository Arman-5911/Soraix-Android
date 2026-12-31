package com.example.ui.screens.watch

import android.annotation.SuppressLint
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Message
import android.util.Rational
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.TitleLanguage
import com.example.ui.components.LiquidGlassIconOrb
import com.example.ui.components.LiquidGlassPanel
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.liquidGlassBrush
import com.example.ui.components.liquidGlassRim
import com.example.ui.theme.LocalIsInPipMode
import java.io.ByteArrayInputStream
import java.io.File
import kotlinx.coroutines.delay

@Composable
fun WatchScreen(
    viewModel: WatchViewModel,
    language: TitleLanguage,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val progress by viewModel.watchProgress.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val isInPip = LocalIsInPipMode.current
    var isFullscreen by remember { mutableStateOf(false) }
    var isOrientationLocked by remember { mutableStateOf(false) }

    val enterPipMode: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                activity.enterPictureInPictureMode(params)
            }
        }
    }

    BackHandler(enabled = isFullscreen && !isInPip) {
        isFullscreen = false
    }

    DisposableEffect(isFullscreen, isOrientationLocked) {
        if (isFullscreen) {
            activity?.requestedOrientation = if (isOrientationLocked) {
                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val title = state.detail?.item?.displayTitle(language) ?: "Watching"
    val watchedSet = progress?.watchedSet.orEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .let { if (!isFullscreen && !isInPip) it.statusBarsPadding().navigationBarsPadding() else it },
    ) {
        if (!isFullscreen && !isInPip) {
            // Floating iOS Liquid Glass Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LiquidGlassIconOrb(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    modifier = Modifier.testTag("watch_back_button"),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val audioDisplay = when (state.audio) {
                        "dub" -> "ENG DUB"
                        "hi" -> "HINDI DUB"
                        else -> "SUB"
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .liquidGlassRim(
                                cornerRadius = 999.dp,
                                rimHighlightColor = Color.White,
                                highlighted = true,
                                accent = MaterialTheme.colorScheme.primary,
                                strokeWidth = 0.65.dp,
                            ),
                    ) {
                        Text(
                            text = "EP ${state.currentEpisode}  •  $audioDisplay",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    LiquidGlassIconOrb(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        contentDescription = "Picture-in-Picture",
                        onClick = enterPipMode,
                        modifier = Modifier.testTag("watch_pip_button"),
                    )
                }
                LiquidGlassIconOrb(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Reload stream",
                    onClick = { viewModel.retryStream() },
                )
            }
        }

        // Video Player Surface (ExoPlayer when native sources exist; isolated stream embed when server embed)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (isFullscreen || isInPip) it.weight(1f) else it.aspectRatio(16f / 9f) }
                .background(Color.Black),
        ) {
            val stream = state.stream
            val nativeSource = stream?.sources?.getOrNull(state.selectedSourceIndex)
            val activeServer = state.activeServer

            when {
                state.isLoadingDetail || state.isLoadingStream -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Loading ${state.audio.uppercase()} stream…",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                        )
                    }
                }
                state.useNativeSource && nativeSource != null -> {
                    val preferredLang = stream.audioTrackLanguage ?: when (state.audio) {
                        "dub" -> "eng"
                        "hi" -> "hin"
                        else -> "jpn"
                    }
                    val resolvedSubtitleUrl = remember(stream.captions) {
                        val preferredCaption = stream.captions.firstOrNull { cap ->
                            val lang = cap.language?.lowercase().orEmpty()
                            val label = cap.label?.lowercase().orEmpty()
                            (!cap.url.isNullOrBlank() || !cap.vtt.isNullOrBlank()) &&
                                (lang.startsWith("en") || label.contains("english"))
                        } ?: stream.captions.firstOrNull {
                            !it.url.isNullOrBlank() || !it.vtt.isNullOrBlank()
                        }
                        val direct = preferredCaption?.url?.takeIf { it.isNotBlank() }
                        if (!direct.isNullOrBlank()) {
                            direct
                        } else {
                            val inlineVtt = preferredCaption?.vtt?.takeIf { it.isNotBlank() }
                            if (!inlineVtt.isNullOrBlank()) {
                                runCatching {
                                    val file = File(context.cacheDir, "soraix_caption_${inlineVtt.hashCode()}.vtt")
                                    file.writeText(inlineVtt)
                                    Uri.fromFile(file).toString()
                                }.getOrNull()
                            } else {
                                null
                            }
                        }
                    }
                    ExoStreamPlayer(
                        url = nativeSource.url,
                        isHls = nativeSource.type == "hls" || nativeSource.url.contains(".m3u8", ignoreCase = true),
                        subtitleUrl = resolvedSubtitleUrl,
                        preferredAudioLanguage = preferredLang,
                        resumePositionMs = state.resumePositionMs,
                        playbackSpeed = state.playbackSpeed,
                        introStartSec = stream.introStart?.toInt(),
                        introEndSec = stream.introEnd?.toInt(),
                        hasNextEpisode = state.hasNextEpisode,
                        nextEpisodeNumber = state.currentEpisode + 1,
                        autoNextEnabled = state.autoNextEnabled,
                        isInPip = isInPip,
                        onPlayNextEpisode = { viewModel.selectEpisode(state.currentEpisode + 1) },
                        onPositionChanged = viewModel::savePosition,
                        onPlaybackFailure = viewModel::fallbackFromNativeError,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                activeServer != null -> {
                    IsolatedEmbedPlayer(
                        embedUrl = activeServer.url,
                        hasMultipleServers = (stream?.servers?.size ?: 0) > 1,
                        onNextServer = viewModel::nextServer,
                        onServerFailure = viewModel::fallbackFromServerError,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                state.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.retryStream(forceRefresh = true) }) {
                                Text("Retry")
                            }
                            if (state.audio != "sub") {
                                OutlinedButton(onClick = { viewModel.switchAudio("sub") }) {
                                    Text("Switch to SUB", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            if (!isInPip) {
                // Cohesive iOS Liquid Glass player HUD capsule
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .shadow(10.dp, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xB8181A24), Color(0xCC090B12)),
                            ),
                        )
                        .liquidGlassRim(
                            cornerRadius = 999.dp,
                            rimHighlightColor = Color.White,
                            strokeWidth = 0.8.dp,
                        )
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isFullscreen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        IconButton(onClick = enterPipMode) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Picture-in-Picture",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    if (isFullscreen) {
                        IconButton(onClick = { isOrientationLocked = !isOrientationLocked }) {
                            Icon(
                                imageVector = if (isOrientationLocked) {
                                    Icons.Rounded.ScreenLockLandscape
                                } else {
                                    Icons.Rounded.ScreenRotation
                                },
                                contentDescription = if (isOrientationLocked) {
                                    "Unlock orientation"
                                } else {
                                    "Lock landscape orientation"
                                },
                                tint = if (isOrientationLocked) MaterialTheme.colorScheme.primary else Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    IconButton(onClick = { isFullscreen = !isFullscreen }) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = "Toggle fullscreen",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        if (!isFullscreen && !isInPip) {
            val chunkedEpisodeRows = remember(state.displayedTotalEpisodes, state.episodeSearch) {
                val filter = state.episodeSearch.trim()
                val visible = if (filter.isEmpty()) {
                    (1..state.displayedTotalEpisodes).toList()
                } else {
                    (1..state.displayedTotalEpisodes).filter { it.toString().contains(filter) }
                }
                visible.chunked(5)
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                // Controls toolbar: Prev/Next Episode + Sub/Dub/Hindi + Speed + Auto-Next
                item(key = "controls") {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LiquidGlassPill(
                                label = "Prev",
                                selected = false,
                                leadingIcon = Icons.AutoMirrored.Rounded.NavigateBefore,
                                onClick = {
                                    if (state.currentEpisode > 1) {
                                        viewModel.selectEpisode(state.currentEpisode - 1)
                                    }
                                },
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            )
                            Button(
                                onClick = { viewModel.selectEpisode(state.currentEpisode + 1) },
                                enabled = state.hasNextEpisode,
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .liquidGlassRim(
                                        cornerRadius = 16.dp,
                                        rimHighlightColor = Color.White,
                                        highlighted = state.hasNextEpisode,
                                        accent = MaterialTheme.colorScheme.primary,
                                    ),
                            ) {
                                Text(
                                    text = "Next Ep ${state.currentEpisode + 1}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                                    contentDescription = "Next episode",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        // iOS Liquid Glass Audio & Playback Pill Dock (SUB / ENG DUB / HINDI DUB + speed + auto-next)
                        val dubInfo = state.dubAvailability
                        val dubChipLabel = when {
                            state.isCheckingDub -> "ENG DUB…"
                            dubInfo?.hasEnglishDub == false -> "ENG DUB (N/A)"
                            dubInfo?.hasEnglishDub == true &&
                                (dubInfo.isOngoingDub || dubInfo.dubEpisodeCount < state.totalEpisodes) ->
                                "ENG DUB (${dubInfo.dubEpisodeCount} ep)"
                            else -> "ENG DUB"
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            item(key = "audio_sub") {
                                LiquidGlassPill(
                                    label = "SUB",
                                    selected = state.audio == "sub",
                                    onClick = { viewModel.switchAudio("sub") },
                                    modifier = Modifier.testTag("watch_audio_sub"),
                                )
                            }
                            item(key = "audio_dub") {
                                LiquidGlassPill(
                                    label = dubChipLabel,
                                    selected = state.audio == "dub",
                                    onClick = { viewModel.switchAudio("dub") },
                                    modifier = Modifier.testTag("watch_audio_dub"),
                                )
                            }
                            item(key = "audio_hi") {
                                LiquidGlassPill(
                                    label = "HINDI DUB",
                                    selected = state.audio == "hi",
                                    onClick = { viewModel.switchAudio("hi") },
                                    modifier = Modifier.testTag("watch_audio_hi"),
                                )
                            }
                            if (state.useNativeSource && state.stream?.sources?.isNotEmpty() == true) {
                                item(key = "speed") {
                                    LiquidGlassPill(
                                        label = "${state.playbackSpeed}x",
                                        selected = state.playbackSpeed != 1.0f,
                                        leadingIcon = Icons.Rounded.Speed,
                                        onClick = viewModel::cyclePlaybackSpeed,
                                    )
                                }
                                item(key = "autonext") {
                                    LiquidGlassPill(
                                        label = if (state.autoNextEnabled) "Auto-Next On" else "Auto-Next Off",
                                        selected = state.autoNextEnabled,
                                        onClick = viewModel::toggleAutoNext,
                                    )
                                }
                            }
                            when {
                                state.useNativeSource && state.hasNativeSources -> {
                                    item(key = "native_status") {
                                        LiquidGlassPill(
                                            label = "Active: ${state.stream?.provider ?: "SoraiX Native"}",
                                            selected = true,
                                            onClick = viewModel::nextServer,
                                        )
                                    }
                                }
                                state.activeServer != null -> {
                                    state.activeServer?.let { srv ->
                                        item(key = "server_status") {
                                            LiquidGlassPill(
                                                label = "Active: ${srv.name} • Tap to switch",
                                                selected = false,
                                                onClick = viewModel::nextServer,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        state.fallbackNotice?.let { notice ->
                            Spacer(Modifier.height(10.dp))
                            LiquidGlassPanel(
                                cornerRadius = 12.dp,
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }
                }

                // Servers picker (Native HLS + Embed servers)
                val sources = state.stream?.sources.orEmpty()
                val servers = state.stream?.servers.orEmpty()
                if (sources.isNotEmpty() || servers.isNotEmpty()) {
                    item(key = "servers") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "STREAM SERVERS",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val browserUrl = if (state.useNativeSource) {
                                    servers.firstOrNull()?.url
                                } else {
                                    state.activeServer?.url
                                }
                                browserUrl?.let { openUrl ->
                                    LiquidGlassPill(
                                        label = "Browser",
                                        selected = false,
                                        leadingIcon = Icons.Rounded.OpenInBrowser,
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(openUrl)),
                                                )
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                                    )
                                }
                                if (servers.size > 1 || (sources.isNotEmpty() && servers.isNotEmpty())) {
                                    LiquidGlassPill(
                                        label = "Switch Server",
                                        selected = true,
                                        leadingIcon = Icons.Rounded.SkipNext,
                                        onClick = viewModel::nextServer,
                                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (sources.isNotEmpty()) {
                                itemsIndexed(
                                    sources,
                                    key = { idx, src -> "src_${idx}_${src.url}" },
                                    contentType = { _, _ -> "stream_pill" },
                                ) { srcIdx, source ->
                                    val selected = state.useNativeSource && srcIdx == state.selectedSourceIndex
                                    LiquidGlassPill(
                                        label = if (sources.size == 1) "SoraiX Native HLS" else "Native ${source.quality ?: srcIdx + 1}",
                                        selected = selected,
                                        onClick = { viewModel.switchToNativeSource(srcIdx) },
                                    )
                                }
                            }
                            itemsIndexed(
                                servers,
                                key = { idx, srv -> "srv_${idx}_${srv.name}" },
                                contentType = { _, _ -> "stream_pill" },
                            ) { index, server ->
                                val selected = !state.useNativeSource && index == state.selectedServerIndex
                                val hasFailed = index in state.failedServerIndices
                                LiquidGlassPill(
                                    label = if (hasFailed) "${server.name} (!)" else server.name,
                                    selected = selected,
                                    onClick = { viewModel.selectServer(index) },
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                }

                // Episode list & filter
                item(key = "episodes_header") {
                    val dubInfo = state.dubAvailability
                    val epSubtitle = when {
                        state.audio == "dub" && dubInfo?.hasEnglishDub == true &&
                            (dubInfo.isOngoingDub || state.displayedTotalEpisodes < state.totalEpisodes) ->
                            "${state.displayedTotalEpisodes} dubbed episodes (Ongoing • ${state.totalEpisodes} SUB)"
                        state.audio == "dub" && dubInfo?.hasEnglishDub == true ->
                            "${state.displayedTotalEpisodes} dubbed episodes"
                        else -> "${state.displayedTotalEpisodes} total episodes"
                    }
                    SectionHeader(
                        title = "Episodes",
                        subtitle = epSubtitle,
                    )
                    if (state.displayedTotalEpisodes > 18) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = state.episodeSearch,
                            onValueChange = viewModel::updateEpisodeSearch,
                            placeholder = { Text("Jump to episode number…") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                items(
                    items = chunkedEpisodeRows,
                    key = { rowEps -> "ep_row_${rowEps.first()}" },
                    contentType = { "episode_row" },
                ) { rowEps ->
                    val primary = MaterialTheme.colorScheme.primary
                    val activeEpisodeBrush = remember(primary) {
                        Brush.verticalGradient(
                            listOf(primary, primary.copy(alpha = 0.82f)),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowEps.forEach { ep ->
                            val isCurrent = ep == state.currentEpisode
                            val isWatched = ep in watchedSet
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isCurrent) {
                                            activeEpisodeBrush
                                        } else {
                                            liquidGlassBrush(
                                                highlighted = isWatched,
                                                accent = primary,
                                            )
                                        },
                                    )
                                    .liquidGlassRim(
                                        cornerRadius = 12.dp,
                                        rimHighlightColor = MaterialTheme.colorScheme.onBackground,
                                        highlighted = isCurrent || isWatched,
                                        accent = primary,
                                    )
                                    .clickable { viewModel.selectEpisode(ep) },
                            ) {
                                Text(
                                    text = ep.toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onBackground
                                    },
                                )
                            }
                        }
                        repeat(5 - rowEps.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        state.unavailablePopup?.let { popup ->
            AlertDialog(
                onDismissRequest = viewModel::dismissUnavailablePopup,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                title = {
                    Text(
                        text = popup.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                text = {
                    Text(
                        text = popup.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    val latestEp = popup.latestAvailableEpisode
                    if (latestEp != null && latestEp > 0) {
                        Button(
                            onClick = viewModel::watchLatestDubEpisode,
                            modifier = Modifier.testTag("audio_popup_latest_dub"),
                        ) {
                            Text("Watch EP $latestEp (DUB)")
                        }
                    } else {
                        Button(
                            onClick = viewModel::dismissUnavailablePopup,
                            modifier = Modifier.testTag("audio_popup_ok"),
                        ) {
                            Text("Continue Watching SUB")
                        }
                    }
                },
                dismissButton = {
                    if (popup.latestAvailableEpisode != null) {
                        TextButton(
                            onClick = viewModel::dismissUnavailablePopup,
                            modifier = Modifier.testTag("audio_popup_stay_sub"),
                        ) {
                            Text("Stay on SUB")
                        }
                    }
                },
                modifier = Modifier.testTag("audio_unavailable_dialog"),
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ExoStreamPlayer(
    url: String,
    isHls: Boolean,
    subtitleUrl: String?,
    preferredAudioLanguage: String?,
    resumePositionMs: Long,
    playbackSpeed: Float,
    introStartSec: Int?,
    introEndSec: Int?,
    hasNextEpisode: Boolean,
    nextEpisodeNumber: Int,
    autoNextEnabled: Boolean,
    isInPip: Boolean,
    onPlayNextEpisode: () -> Unit,
    onPositionChanged: (Long) -> Unit,
    onPlaybackFailure: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val player = remember(url) {
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(SORAIX_MOBILE_USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            .setDefaultRequestProperties(
                mapOf(
                    "Referer" to "https://soraix.vercel.app/",
                    "Origin" to "https://soraix.vercel.app",
                ),
            )
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpDataSourceFactory))
            .build()
            .apply {
                if (!preferredAudioLanguage.isNullOrBlank()) {
                    trackSelectionParameters = trackSelectionParameters.buildUpon()
                        .setPreferredAudioLanguage(preferredAudioLanguage)
                        .build()
                }
                val builder = Media3Item.Builder().setUri(url)
                if (isHls) builder.setMimeType(MimeTypes.APPLICATION_M3U8)
                if (!subtitleUrl.isNullOrBlank()) {
                    builder.setSubtitleConfigurations(
                        listOf(
                            Media3Item.SubtitleConfiguration.Builder(Uri.parse(subtitleUrl))
                                .setMimeType(MimeTypes.TEXT_VTT)
                                .setLanguage("en")
                                .build(),
                        ),
                    )
                }
                setMediaItem(builder.build())
                if (resumePositionMs > 2000L) {
                    seekTo(resumePositionMs)
                }
                prepare()
                playWhenReady = true
            }
    }

    var currentPosSec by remember(url) { mutableIntStateOf(0) }
    var endedCountdown by remember(url) { mutableIntStateOf(-1) }
    var lastSavedAtMs by remember(url) { mutableLongStateOf(0L) }
    var hasBecomeReady by remember(url) { mutableStateOf(false) }

    LaunchedEffect(player, playbackSpeed) {
        player.setPlaybackSpeed(playbackSpeed)
    }

    // 12-second load watchdog matching SoraiX web player: auto-fallback if HLS stalls
    LaunchedEffect(player, url) {
        delay(12_000L)
        if (!hasBecomeReady && !player.isPlaying) {
            onPlaybackFailure()
        }
    }

    LaunchedEffect(player) {
        while (true) {
            currentPosSec = (player.currentPosition / 1000L).toInt()
            val now = System.currentTimeMillis()
            if (player.isPlaying && now - lastSavedAtMs > 5000L) {
                lastSavedAtMs = now
                onPositionChanged(player.currentPosition)
            }
            delay(500L)
        }
    }

    DisposableEffect(player, hasNextEpisode, autoNextEnabled) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    hasBecomeReady = true
                }
                if (playbackState == Player.STATE_ENDED && hasNextEpisode && autoNextEnabled) {
                    endedCountdown = 5
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                onPlaybackFailure()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            onPositionChanged(player.currentPosition)
            player.release()
        }
    }

    LaunchedEffect(endedCountdown) {
        if (endedCountdown > 0) {
            delay(1000L)
            endedCountdown -= 1
        } else if (endedCountdown == 0) {
            endedCountdown = -1
            onPlayNextEpisode()
        }
    }

    val canSkipIntro = !isInPip &&
        introStartSec != null &&
        introEndSec != null &&
        introEndSec > introStartSec &&
        currentPosSec in introStartSec..introEndSec

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { view ->
                view.player = player
                view.useController = !isInPip
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (canSkipIntro && introEndSec != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 56.dp)
                    .shadow(12.dp, RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xD6222533), Color(0xE80A0C12)),
                        ),
                    )
                    .liquidGlassRim(
                        cornerRadius = 999.dp,
                        rimHighlightColor = Color.White,
                        highlighted = true,
                        accent = MaterialTheme.colorScheme.primary,
                    )
                    .clickable { player.seekTo(introEndSec * 1000L) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Skip Intro",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }

        if (!isInPip && endedCountdown >= 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBD06070B)),
                contentAlignment = Alignment.Center,
            ) {
                LiquidGlassPanel(
                    cornerRadius = 22.dp,
                    highlighted = true,
                    modifier = Modifier.padding(horizontal = 24.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Up Next • Episode $nextEpisodeNumber",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Starting in ${endedCountdown}s…",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC2C8DA),
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    endedCountdown = -1
                                    onPlayNextEpisode()
                                },
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text("Play Now")
                            }
                            LiquidGlassPill(
                                label = "Cancel",
                                selected = false,
                                onClick = { endedCountdown = -1 },
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val SORAIX_MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

private val BLOCKED_AD_DOMAINS = listOf(
    "doubleclick.net",
    "googlesyndication.com",
    "googleadservices.com",
    "popads.net",
    "popcash.net",
    "propellerads.com",
    "adsterra.com",
    "exoclick.com",
    "juicyads.com",
    "hilltopads.net",
    "clickadu.com",
    "monetag.com",
    "trafficjunky.com",
    "tsyndicate.com",
    "onclkds.com",
    "realsrv.com",
    "acscdn.com",
    "histats.com",
    "yandex.ru",
    "mc.yandex.ru",
    "adsco.re",
    "adtng.com",
    "butchestusker.com",
    "bet365",
    "1xbet",
)

private fun isKnownAdOrTrackerHost(host: String): Boolean {
    val lower = host.lowercase()
    return BLOCKED_AD_DOMAINS.any { ad -> lower == ad || lower.endsWith(".$ad") || lower.contains(ad) }
}

private fun escapeHtmlAttr(value: String): String =
    value.replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

private fun buildEmbedIframeHtml(embedUrl: String): String {
    val safeUrl = escapeHtmlAttr(embedUrl)
    return """
        <!doctype html>
        <html lang="en">
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no" />
          <style>
            html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
            iframe { position: fixed; inset: 0; width: 100%; height: 100%; border: 0; background: #000; }
          </style>
        </head>
        <body>
          <iframe
            id="soraix-frame"
            src="$safeUrl"
            referrerpolicy="origin"
            allow="autoplay; fullscreen; picture-in-picture; encrypted-media; accelerometer; gyroscope"
            allowfullscreen></iframe>
          <script>
            (function() {
              var f = document.getElementById('soraix-frame');
              f && f.addEventListener('load', function() {
                try {
                  f.contentWindow && f.contentWindow.postMessage({ ns: 'anipm.player', v: 1, cmd: 'hello', args: {} }, 'https://ani.pm');
                } catch (e) {}
              });
            })();
          </script>
        </body>
        </html>
    """.trimIndent()
}

@SuppressLint("SetJavaScriptEnabled", "NewApi")
@Composable
private fun IsolatedEmbedPlayer(
    embedUrl: String,
    hasMultipleServers: Boolean,
    onNextServer: () -> Unit,
    onServerFailure: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var hasRendererCrashed by remember(embedUrl) { mutableStateOf(false) }
    var pageErrorMessage by remember(embedUrl) { mutableStateOf<String?>(null) }
    var loadProgress by remember(embedUrl) { mutableIntStateOf(0) }
    var showSlowServerHint by remember(embedUrl) { mutableStateOf(false) }
    var reloadNonce by remember(embedUrl) { mutableIntStateOf(0) }
    var customFullscreenView by remember(embedUrl) { mutableStateOf<View?>(null) }
    var customViewCallback by remember(embedUrl) { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    LaunchedEffect(embedUrl, reloadNonce) {
        showSlowServerHint = false
        delay(14_000L)
        if (loadProgress < 100 && pageErrorMessage == null && !hasRendererCrashed) {
            showSlowServerHint = true
        }
    }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> webViewRef?.onPause()
                Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (hasRendererCrashed || pageErrorMessage != null) {
        Column(
            modifier = modifier
                .background(Color(0xFF0A0B10))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = if (hasRendererCrashed) {
                    "Player renderer stopped on this server"
                } else {
                    pageErrorMessage ?: "This server did not load"
                },
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Reload the stream or switch to another backup server.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB6BDD0),
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        hasRendererCrashed = false
                        pageErrorMessage = null
                        reloadNonce += 1
                    },
                ) {
                    Text("Reload")
                }
                if (hasMultipleServers) {
                    OutlinedButton(onClick = onNextServer) {
                        Text("Next Server", color = Color.White)
                    }
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(embedUrl)),
                            )
                        }
                    },
                ) {
                    Text("Browser", color = Color.White)
                }
            }
        }
        return
    }

    Box(modifier = modifier.background(Color.Black)) {
        key(embedUrl, reloadNonce) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setBackgroundColor(android.graphics.Color.BLACK)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
                        }
                        runCatching {
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        }
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            userAgentString = SORAIX_MOBILE_USER_AGENT
                            setSupportMultipleWindows(false)
                            javaScriptCanOpenWindowsAutomatically = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                safeBrowsingEnabled = false
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                                if (newProgress >= 100) {
                                    showSlowServerHint = false
                                }
                            }

                            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                if (view == null) {
                                    callback?.onCustomViewHidden()
                                    return
                                }
                                customFullscreenView = view
                                customViewCallback = callback
                            }

                            override fun onHideCustomView() {
                                customViewCallback?.onCustomViewHidden()
                                customViewCallback = null
                                customFullscreenView = null
                            }

                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: Message?,
                            ): Boolean = false

                            override fun onJsAlert(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                result: JsResult?,
                            ): Boolean {
                                result?.cancel()
                                return true
                            }

                            override fun onJsConfirm(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                result: JsResult?,
                            ): Boolean {
                                result?.cancel()
                                return true
                            }

                            override fun onJsPrompt(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                defaultValue: String?,
                                result: JsPromptResult?,
                            ): Boolean {
                                result?.cancel()
                                return true
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val uri = request?.url ?: return true
                                val scheme = uri.scheme?.lowercase().orEmpty()
                                if (scheme !in setOf("http", "https", "about")) {
                                    return true
                                }
                                val host = uri.host?.lowercase().orEmpty()
                                if (isKnownAdOrTrackerHost(host)) {
                                    return true
                                }
                                // Keep top-level container anchored on https://soraix.vercel.app/
                                if (request.isForMainFrame && host != "soraix.vercel.app") {
                                    return true
                                }
                                return false
                            }

                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): WebResourceResponse? {
                                val host = request?.url?.host?.lowercase().orEmpty()
                                if (host.isNotEmpty() && isKnownAdOrTrackerHost(host)) {
                                    return WebResourceResponse(
                                        "text/plain",
                                        "utf-8",
                                        ByteArrayInputStream(ByteArray(0)),
                                    )
                                }
                                return super.shouldInterceptRequest(view, request)
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?,
                            ) {
                                val reqUrl = request?.url?.toString().orEmpty()
                                val isTargetDoc = request?.isForMainFrame == true ||
                                    reqUrl == embedUrl
                                if (isTargetDoc) {
                                    if (hasMultipleServers) {
                                        onServerFailure("connection error")
                                    } else {
                                        pageErrorMessage = "Server connection failed. Try switching server."
                                    }
                                }
                            }

                            override fun onReceivedHttpError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                errorResponse: WebResourceResponse?,
                            ) {
                                val code = errorResponse?.statusCode ?: 0
                                val reqUrl = request?.url?.toString().orEmpty()
                                val isTargetDoc = request?.isForMainFrame == true ||
                                    reqUrl == embedUrl
                                if (isTargetDoc && code >= 400) {
                                    if (hasMultipleServers) {
                                        onServerFailure("HTTP $code")
                                    } else {
                                        pageErrorMessage = "Server returned HTTP $code. Switch server."
                                    }
                                }
                            }

                            override fun onRenderProcessGone(
                                view: WebView?,
                                detail: RenderProcessGoneDetail?,
                            ): Boolean {
                                view?.let { crashedView ->
                                    (crashedView.parent as? ViewGroup)?.removeView(crashedView)
                                    crashedView.stopLoading()
                                    crashedView.destroy()
                                }
                                if (webViewRef === view) {
                                    webViewRef = null
                                }
                                hasRendererCrashed = true
                                return true
                            }
                        }
                        webViewRef = this
                    }
                },
                update = { webView ->
                    webViewRef = webView
                    if (webView.tag != embedUrl) {
                        webView.tag = embedUrl
                        pageErrorMessage = null
                        loadProgress = 10
                        webView.loadDataWithBaseURL(
                            "https://soraix.vercel.app/",
                            buildEmbedIframeHtml(embedUrl),
                            "text/html",
                            "UTF-8",
                            null,
                        )
                    }
                },
                onRelease = { webView ->
                    webView.onPause()
                    webView.stopLoading()
                    webView.webChromeClient = null
                    webView.loadUrl("about:blank")
                    webView.clearHistory()
                    webView.removeAllViews()
                    webView.destroy()
                    if (webViewRef === webView) {
                        webViewRef = null
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .height(2.dp),
            )
        }

        if (showSlowServerHint && hasMultipleServers) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xCC13131B),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                onClick = onNextServer,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
            ) {
                Text(
                    text = "Slow server? Tap for backup",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        customFullscreenView?.let { fsView ->
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        addView(
                            fsView,
                            ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
