package com.example.ui.screens.schedule

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DataSource
import com.example.data.model.ScheduleEntry
import com.example.data.model.TitleLanguage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LocalFloatingDockBottomClearance
import com.example.ui.components.OfflineBanner
import com.example.ui.components.RatingPill
import com.example.ui.components.ShimmerBox
import com.example.ui.components.liquidGlassBrush
import com.example.ui.components.liquidGlassRim
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LuminousViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel,
    language: TitleLanguage,
    onMediaClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val reminderKeys by viewModel.reminderKeys.collectAsStateWithLifecycle()
    val watchingKeys by viewModel.watchingKeys.collectAsStateWithLifecycle()
    val selectedDay = state.days.getOrNull(state.selectedDayIndex)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingEntryForPermission by remember { mutableStateOf<ScheduleEntry?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val pending = pendingEntryForPermission
        pendingEntryForPermission = null
        if (granted && pending != null) {
            val title = pending.media.displayTitle(language)
            viewModel.toggleReminder(pending, title) { enabled ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (enabled) "Alert set for $title Ep ${pending.episode}"
                        else "Alert removed",
                    )
                }
            }
        } else if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Enable notification permission to get episode alerts")
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 1120.dp)
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    text = stringResource(R.string.schedule_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "${selectedDay?.fullLabel.orEmpty()}  •  ${state.timezoneLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Monday - Sunday calendar strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("schedule_day_strip"),
        ) {
            itemsIndexed(state.days, key = { _, d -> d.dayKey }) { index, day ->
                val selected = index == state.selectedDayIndex
                val accent = MaterialTheme.colorScheme.primary
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .shadow(
                            elevation = if (selected) 10.dp else 4.dp,
                            shape = RoundedCornerShape(16.dp),
                            spotColor = if (selected) accent.copy(alpha = 0.35f) else Color.Black,
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (selected) {
                                Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.80f)))
                            } else {
                                liquidGlassBrush(highlighted = day.isToday, accent = accent)
                            },
                        )
                        .liquidGlassRim(
                            cornerRadius = 16.dp,
                            rimHighlightColor = MaterialTheme.colorScheme.onBackground,
                            highlighted = selected || day.isToday,
                            accent = accent,
                        )
                        .clickable { viewModel.selectDay(index) },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = day.shortLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = day.dayNumber,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
        }

        if (state.source == DataSource.CACHED) {
            OfflineBanner()
        }

        when {
            state.isLoading -> {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    repeat(6) {
                        ShimmerBox(
                            modifier = Modifier.fillMaxWidth().height(92.dp),
                            cornerRadius = 14.dp,
                        )
                    }
                }
            }
            state.errorMessage != null && state.entries.isEmpty() -> {
                ErrorStateView(
                    message = state.errorMessage.orEmpty(),
                    onRetry = viewModel::retry,
                )
            }
            state.entries.isEmpty() -> {
                EmptyStateView(
                    title = stringResource(R.string.schedule_empty_title),
                    subtitle = stringResource(R.string.schedule_empty_subtitle),
                    actionLabel = "Refresh Schedule",
                    onAction = viewModel::retry,
                )
            }
            else -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val onEntryToggleAlert: (ScheduleEntry) -> Unit = { entry ->
                        val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) != PackageManager.PERMISSION_GRANTED
                        if (needsPerm) {
                            pendingEntryForPermission = entry
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val title = entry.media.displayTitle(language)
                            viewModel.toggleReminder(entry, title) { enabled ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (enabled) "Alert set for $title Ep ${entry.episode}"
                                        else "Alert removed",
                                    )
                                }
                            }
                        }
                    }

                    if (maxWidth >= 600.dp) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 320.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 10.dp,
                                end = 16.dp,
                                bottom = 20.dp + LocalFloatingDockBottomClearance.current,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("schedule_list"),
                        ) {
                            gridItems(state.entries, key = { it.scheduleId }) { entry ->
                                val reminderKey = "${entry.media.mediaKey}_${entry.episode}"
                                val isWatching = entry.media.mediaKey in watchingKeys || entry.media.id.toString() in watchingKeys
                                val hasAlert = reminderKey in reminderKeys
                                ScheduleCard(
                                    entry = entry,
                                    language = language,
                                    isWatching = isWatching,
                                    hasAlert = hasAlert,
                                    onClick = { onMediaClick(entry.media.mediaKey) },
                                    onToggleAlert = { onEntryToggleAlert(entry) },
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 10.dp,
                                end = 16.dp,
                                bottom = 20.dp + LocalFloatingDockBottomClearance.current,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("schedule_list"),
                        ) {
                            items(state.entries, key = { it.scheduleId }) { entry ->
                                val reminderKey = "${entry.media.mediaKey}_${entry.episode}"
                                val isWatching = entry.media.mediaKey in watchingKeys || entry.media.id.toString() in watchingKeys
                                val hasAlert = reminderKey in reminderKeys
                                ScheduleCard(
                                    entry = entry,
                                    language = language,
                                    isWatching = isWatching,
                                    hasAlert = hasAlert,
                                    onClick = { onMediaClick(entry.media.mediaKey) },
                                    onToggleAlert = { onEntryToggleAlert(entry) },
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = LocalFloatingDockBottomClearance.current),
        )
    }
}

@Composable
private fun ScheduleCard(
    entry: ScheduleEntry,
    language: TitleLanguage,
    isWatching: Boolean,
    hasAlert: Boolean,
    onClick: () -> Unit,
    onToggleAlert: () -> Unit,
) {
    val timeText = remember(entry.airingAtEpochSeconds) {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        sdf.timeZone = TimeZone.getDefault()
        sdf.format(Date(entry.airingAtEpochSeconds * 1000L))
    }
    val hasAired = remember(entry.airingAtEpochSeconds) {
        entry.airingAtEpochSeconds * 1000L < System.currentTimeMillis()
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isWatching) 1.dp else 0.8.dp,
            color = if (isWatching) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Time badge column
            Column(
                modifier = Modifier.width(54.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (hasAired) MaterialTheme.colorScheme.onSurfaceVariant else ElectricBlue,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (hasAired) "Aired" else "Soon",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasAired) MaterialTheme.colorScheme.onSurfaceVariant else LuminousViolet,
                )
            }

            // Poster
            val coverRequest = com.example.ui.components.rememberSizedImageRequest(
                data = entry.media.coverUrl,
                width = 58.dp,
                height = 83.dp,
            )
            AsyncImage(
                model = coverRequest,
                contentDescription = entry.media.displayTitle(language),
                error = painterResource(R.drawable.img_soraix_hero),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(58.dp)
                    .aspectRatio(0.70f)
                    .clip(RoundedCornerShape(10.dp)),
            )

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.media.displayTitle(language),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "Ep ${entry.episode}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    if (isWatching) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "Watching",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                    entry.media.formattedScore?.let { score ->
                        RatingPill(score = score)
                    }
                }
            }

            if (!hasAired) {
                IconButton(onClick = onToggleAlert) {
                    Icon(
                        imageVector = if (hasAlert) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                        contentDescription = if (hasAlert) "Cancel episode alert" else "Notify when episode airs",
                        tint = if (hasAlert) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
