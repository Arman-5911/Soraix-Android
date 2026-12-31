package com.example.ui.screens.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.model.MediaTypeFilter
import com.example.data.model.TitleLanguage
import com.example.ui.AppIconManager
import com.example.ui.AppIconVariant
import com.example.ui.components.LiquidGlassPanel
import com.example.ui.components.LocalFloatingDockBottomClearance
import com.example.ui.components.NoirHankoSeal
import com.example.ui.components.liquidGlassRim
import com.example.ui.theme.DarkAccent
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DimBg
import com.example.ui.theme.GlassAccent
import com.example.ui.theme.GlassBg
import com.example.ui.theme.JapaneseBg
import com.example.ui.theme.JapaneseBgDeep
import com.example.ui.theme.JapaneseHanko
import com.example.ui.theme.PearlAccent
import com.example.ui.theme.PearlBg
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    modifier: Modifier = Modifier,
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val activeIconVariant by AppIconManager.activeVariant.collectAsStateWithLifecycle()
    val autoRotateIcon by AppIconManager.autoRotateOnClose.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Episode notifications enabled"
                else "Notification permission denied",
            )
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonResult = viewModel.exportBackupJson()
                jsonResult.onSuccess { json ->
                    runCatching {
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(json.toByteArray(Charsets.UTF_8))
                            }
                        }
                    }.onSuccess {
                        snackbarHostState.showSnackbar("Backup exported (library, progress, bookmarks & settings)")
                    }.onFailure {
                        snackbarHostState.showSnackbar("Could not export backup")
                    }
                }.onFailure {
                    snackbarHostState.showSnackbar("Could not prepare backup")
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val rawResult = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: ""
                    }
                }
                rawResult.onSuccess { raw ->
                    viewModel.importBackupJson(raw)
                        .onSuccess { summary ->
                            val parts = buildList {
                                add("${summary.libraryCount} titles")
                                if (summary.watchProgressCount > 0) add("${summary.watchProgressCount} watch logs")
                                if (summary.readProgressCount > 0) add("${summary.readProgressCount} read logs")
                                if (summary.bookmarkCount > 0) add("${summary.bookmarkCount} bookmarks")
                                if (summary.restoredPreferences) add("settings")
                            }
                            snackbarHostState.showSnackbar("Restored ${parts.joinToString(", ")}")
                        }
                        .onFailure { err ->
                            snackbarHostState.showSnackbar(err.message ?: "Invalid backup file")
                        }
                }.onFailure {
                    snackbarHostState.showSnackbar("Could not read backup file")
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 12.dp,
                    end = 16.dp,
                    bottom = 16.dp + LocalFloatingDockBottomClearance.current,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.profile_title),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                // Profile identity card
                item {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_soraix_avatar)
                    } else {
                        null
                    }
                    LiquidGlassPanel(
                        cornerRadius = 22.dp,
                        highlighted = false,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                AsyncImage(
                                    model = R.drawable.img_soraix_avatar,
                                    contentDescription = stringResource(R.string.cd_avatar),
                                    placeholder = previewPainter,
                                    error = previewPainter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.profile_guest_name),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "ソライX  •  Local Collection",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround,
                            ) {
                                MiniStat("Saved", stats.total)
                                MiniStat("Watching", stats.watching)
                                MiniStat("Completed", stats.completed)
                                MiniStat("Favorites", stats.favorites)
                            }
                        }
                    }
                }

                // Exact soraix.vercel.app 5-Theme Switcher (Japanese Dark · 黒, Glass, Pearl, Midnight, Dim)
                item {
                    SectionLabel("Appearance • SoraiX Themes")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ThemeSwatchCard(
                                mode = ThemeMode.JAPANESE_DARK,
                                bgTop = JapaneseBg,
                                bgBottom = JapaneseBgDeep,
                                accent = JapaneseHanko,
                                selected = prefs.themeMode == ThemeMode.JAPANESE_DARK,
                                onClick = { viewModel.setThemeMode(ThemeMode.JAPANESE_DARK) },
                                modifier = Modifier
                                    .weight(1.15f)
                                    .testTag("theme_japanese_dark_card"),
                            )
                            ThemeSwatchCard(
                                mode = ThemeMode.PEARL,
                                bgTop = PearlBg,
                                bgBottom = Color(0xFF171E2B),
                                accent = PearlAccent,
                                selected = prefs.themeMode == ThemeMode.PEARL,
                                onClick = { viewModel.setThemeMode(ThemeMode.PEARL) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_pearl_card"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ThemeSwatchCard(
                                mode = ThemeMode.GLASS,
                                bgTop = GlassBg,
                                bgBottom = Color(0xFF1B2533),
                                accent = GlassAccent,
                                selected = prefs.themeMode == ThemeMode.GLASS,
                                onClick = { viewModel.setThemeMode(ThemeMode.GLASS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_glass_card"),
                            )
                            ThemeSwatchCard(
                                mode = ThemeMode.DARK,
                                bgTop = DarkBg,
                                bgBottom = Color(0xFF13131B),
                                accent = DarkAccent,
                                selected = prefs.themeMode == ThemeMode.DARK,
                                onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_dark_card"),
                            )
                            ThemeSwatchCard(
                                mode = ThemeMode.DIM,
                                bgTop = DimBg,
                                bgBottom = Color(0xFF1B1B26),
                                accent = DarkAccent,
                                selected = prefs.themeMode == ThemeMode.DIM,
                                onClick = { viewModel.setThemeMode(ThemeMode.DIM) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_dim_card"),
                            )
                        }
                    }
                }

                // Multi-Icon Switcher & Auto-Rotate on Close
                item {
                    SectionLabel("App Icon")
                    LiquidGlassPanel(
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                        .liquidGlassRim(
                                            cornerRadius = 10.dp,
                                            rimHighlightColor = Color.White,
                                            highlighted = true,
                                            accent = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 0.65.dp,
                                        ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Rotate Icon on Close",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "Switches to next icon when closing & reopening SoraiX",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = autoRotateIcon,
                                    onCheckedChange = { enabled ->
                                        AppIconManager.setAutoRotateEnabled(context, enabled)
                                    },
                                    modifier = Modifier.testTag("app_icon_auto_rotate_switch"),
                                )
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.testTag("app_icon_picker_row"),
                            ) {
                                items(AppIconVariant.entries, key = { it.id }) { variant ->
                                    val selected = variant == activeIconVariant
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(84.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                if (selected) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f)
                                                },
                                            )
                                            .border(
                                                width = if (selected) 1.4.dp else 0.75.dp,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                            )
                                            .clickable {
                                                AppIconManager.selectVariant(context, variant)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Launcher icon set to ${variant.title}")
                                                }
                                            }
                                            .padding(8.dp)
                                            .testTag("app_icon_option_${variant.id}"),
                                    ) {
                                        Box {
                                            Image(
                                                painter = painterResource(variant.previewRes),
                                                contentDescription = variant.title,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(60.dp),
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Active",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(18.dp)
                                                        .background(Color.Black.copy(alpha = 0.7f), CircleShape),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = variant.title,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Preferences Section
                item {
                    SectionLabel("Preferences")
                    LiquidGlassPanel(
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            SettingsRow(
                                icon = Icons.Rounded.Language,
                                title = stringResource(R.string.pref_language),
                                value = prefs.titleLanguage.label,
                                onClick = { showLanguageDialog = true },
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsRow(
                                icon = Icons.Rounded.FilterList,
                                title = stringResource(R.string.pref_default_filter),
                                value = prefs.defaultMediaFilter.label,
                                onClick = { showFilterDialog = true },
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                        .liquidGlassRim(
                                            cornerRadius = 10.dp,
                                            rimHighlightColor = Color.White,
                                            highlighted = true,
                                            accent = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 0.65.dp,
                                        ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.pref_notifications),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "Alerts for upcoming airing episodes",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = prefs.notificationsEnabled,
                                    onCheckedChange = { wantEnabled ->
                                        if (!wantEnabled) {
                                            viewModel.setNotificationsEnabled(false)
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS,
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                viewModel.setNotificationsEnabled(true)
                                            } else {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        } else {
                                            viewModel.setNotificationsEnabled(true)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                // Backup & Restore (matches soraix.vercel.app BackupControls)
                item {
                    SectionLabel("Backup & History")
                    LiquidGlassPanel(
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            SettingsRow(
                                icon = Icons.Rounded.Download,
                                title = "Export Library Backup",
                                value = "JSON",
                                onClick = { exportBackupLauncher.launch("soraix-backup.json") },
                                modifier = Modifier.testTag("export_backup_row"),
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsRow(
                                icon = Icons.Rounded.Upload,
                                title = "Import Library Backup",
                                value = "JSON",
                                onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.testTag("import_backup_row"),
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsRow(
                                icon = Icons.Rounded.DeleteSweep,
                                title = stringResource(R.string.pref_clear_history),
                                value = "Clear",
                                onClick = {
                                    viewModel.clearSearchHistory()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Search history cleared")
                                    }
                                },
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsRow(
                                icon = Icons.Rounded.History,
                                title = "Clear Continue Browsing",
                                value = "Clear",
                                onClick = {
                                    viewModel.clearBrowseHistory()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Browsing history cleared")
                                    }
                                },
                            )
                        }
                    }
                }

                // About
                item {
                    SectionLabel("About")
                    LiquidGlassPanel(
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            SettingsRow(
                                icon = Icons.Rounded.Info,
                                title = stringResource(R.string.about_soraix),
                                value = "v${BuildConfig.VERSION_NAME}",
                                onClick = { showAboutDialog = true },
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsRow(
                                icon = Icons.Rounded.PrivacyTip,
                                title = stringResource(R.string.privacy_policy),
                                value = "View",
                                onClick = { showPrivacyDialog = true },
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = LocalFloatingDockBottomClearance.current),
            )
        }
    }

    if (showLanguageDialog) {
        OptionPickerDialog(
            title = stringResource(R.string.pref_language),
            options = TitleLanguage.entries.map { it to it.label },
            selected = prefs.titleLanguage,
            onSelect = {
                viewModel.setTitleLanguage(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showFilterDialog) {
        OptionPickerDialog(
            title = stringResource(R.string.pref_default_filter),
            options = MediaTypeFilter.entries.map { it to it.label },
            selected = prefs.defaultMediaFilter,
            onSelect = {
                viewModel.setDefaultFilter(it)
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About SoraiX (ソライX)") },
            text = {
                Text(
                    "SoraiX — Anime, Manga, Manhwa, Manhua & Donghua.\n\n" +
                        "Built as the native Android companion matching soraix.vercel.app's Japanese Dark (黒), Pearl, Glass, Midnight, and Dim themes, Manrope & DM Sans typography, local library backup, synopsis narration, and weekly broadcast schedule.\n\n" +
                        "Version ${BuildConfig.VERSION_NAME}",
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.privacy_policy)) },
            text = {
                Text(
                    "SoraiX respects your privacy. No account registration is required.\n\n" +
                        "• Your library, favorites, watch statuses, browsing history, and search history stay locally on your device inside Room Database.\n" +
                        "• Backups are exported and imported directly via Android's Storage Access Framework.\n" +
                        "• Network requests are sent only to the public AniList GraphQL API (graphql.anilist.co).",
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got It") }
            },
        )
    }
}

@Composable
private fun ThemeSwatchCard(
    mode: ThemeMode,
    bgTop: Color,
    bgBottom: Color,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardCorner = if (mode == ThemeMode.JAPANESE_DARK) 8.dp else 16.dp
    val previewCorner = if (mode == ThemeMode.JAPANESE_DARK) 6.dp else 10.dp
    Surface(
        shape = RoundedCornerShape(cardCorner),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 0.8.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
        ),
        onClick = onClick,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(previewCorner))
                    .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                    .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(previewCorner)),
            ) {
                if (mode == ThemeMode.JAPANESE_DARK) {
                    NoirHankoSeal(
                        sealColor = accent,
                        alpha = 0.9f,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(26.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .size(width = 24.dp, height = 7.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = accent,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(16.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = mode.label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) accent else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = when (mode) {
                    ThemeMode.JAPANESE_DARK -> "Hanko Noir"
                    ThemeMode.DARK -> "Obsidian"
                    ThemeMode.DIM -> "Slate"
                    ThemeMode.GLASS -> "Ice Glow"
                    ThemeMode.PEARL -> "Sapphire"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MiniStat(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp, top = 4.dp),
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                .liquidGlassRim(
                    cornerRadius = 10.dp,
                    rimHighlightColor = Color.White,
                    highlighted = true,
                    accent = MaterialTheme.colorScheme.primary,
                    strokeWidth = 0.65.dp,
                ),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = value == selected,
                            onClick = { onSelect(value) },
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
