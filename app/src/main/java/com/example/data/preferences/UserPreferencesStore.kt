package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BackupPreferences
import com.example.data.model.MediaTypeFilter
import com.example.data.model.ReaderTint
import com.example.data.model.SubtitleStyle
import com.example.data.model.TitleLanguage
import com.example.data.model.UserPreferences
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.soraixDataStore: DataStore<Preferences> by preferencesDataStore(name = "soraix_prefs")

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TITLE_LANGUAGE = stringPreferencesKey("title_language")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_MEDIA_FILTER = stringPreferencesKey("default_media_filter")
        val AUTO_SKIP_INTRO_OUTRO = booleanPreferencesKey("auto_skip_intro_outro")
        val SUBTITLE_SIZE_SCALE = floatPreferencesKey("subtitle_size_scale")
        val SUBTITLE_STYLE = stringPreferencesKey("subtitle_style")
        val SUBTITLE_BOTTOM_OFFSET = booleanPreferencesKey("subtitle_bottom_offset")
        val READER_TINT = stringPreferencesKey("reader_tint")
        val READER_DIMMER = floatPreferencesKey("reader_dimmer")
        val AUTO_SCROLL_SPEED = floatPreferencesKey("auto_scroll_speed")
        val VOLUME_KEY_PAGING = booleanPreferencesKey("volume_key_paging")
    }

    val preferences: Flow<UserPreferences> = context.soraixDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            UserPreferences(
                themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                    ?: ThemeMode.JAPANESE_DARK,
                titleLanguage = TitleLanguage.entries.firstOrNull { it.name == prefs[Keys.TITLE_LANGUAGE] }
                    ?: TitleLanguage.ENGLISH,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
                defaultMediaFilter = MediaTypeFilter.entries.firstOrNull { it.name == prefs[Keys.DEFAULT_MEDIA_FILTER] }
                    ?: MediaTypeFilter.ALL,
                autoSkipIntroOutro = prefs[Keys.AUTO_SKIP_INTRO_OUTRO] ?: true,
                subtitleSizeScale = (prefs[Keys.SUBTITLE_SIZE_SCALE] ?: 1.0f).coerceIn(0.75f, 1.6f),
                subtitleStyle = SubtitleStyle.entries.firstOrNull { it.name == prefs[Keys.SUBTITLE_STYLE] }
                    ?: SubtitleStyle.CLASSIC,
                subtitleBottomOffset = prefs[Keys.SUBTITLE_BOTTOM_OFFSET] ?: false,
                readerTint = ReaderTint.entries.firstOrNull { it.name == prefs[Keys.READER_TINT] }
                    ?: ReaderTint.NONE,
                readerDimmer = (prefs[Keys.READER_DIMMER] ?: 0f).coerceIn(0f, 0.65f),
                autoScrollSpeed = (prefs[Keys.AUTO_SCROLL_SPEED] ?: 1.0f).coerceIn(0.5f, 2.5f),
                volumeKeyPaging = prefs[Keys.VOLUME_KEY_PAGING] ?: true,
            )
        }

    suspend fun current(): UserPreferences = preferences.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.soraixDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setTitleLanguage(language: TitleLanguage) {
        context.soraixDataStore.edit { it[Keys.TITLE_LANGUAGE] = language.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.soraixDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDefaultMediaFilter(filter: MediaTypeFilter) {
        context.soraixDataStore.edit { it[Keys.DEFAULT_MEDIA_FILTER] = filter.name }
    }

    suspend fun setAutoSkipIntroOutro(enabled: Boolean) {
        context.soraixDataStore.edit { it[Keys.AUTO_SKIP_INTRO_OUTRO] = enabled }
    }

    suspend fun setSubtitleSizeScale(scale: Float) {
        context.soraixDataStore.edit { it[Keys.SUBTITLE_SIZE_SCALE] = scale.coerceIn(0.75f, 1.6f) }
    }

    suspend fun setSubtitleStyle(style: SubtitleStyle) {
        context.soraixDataStore.edit { it[Keys.SUBTITLE_STYLE] = style.name }
    }

    suspend fun setSubtitleBottomOffset(raised: Boolean) {
        context.soraixDataStore.edit { it[Keys.SUBTITLE_BOTTOM_OFFSET] = raised }
    }

    suspend fun setReaderTint(tint: ReaderTint) {
        context.soraixDataStore.edit { it[Keys.READER_TINT] = tint.name }
    }

    suspend fun setReaderDimmer(dimmer: Float) {
        context.soraixDataStore.edit { it[Keys.READER_DIMMER] = dimmer.coerceIn(0f, 0.65f) }
    }

    suspend fun setAutoScrollSpeed(speed: Float) {
        context.soraixDataStore.edit { it[Keys.AUTO_SCROLL_SPEED] = speed.coerceIn(0.5f, 2.5f) }
    }

    suspend fun setVolumeKeyPaging(enabled: Boolean) {
        context.soraixDataStore.edit { it[Keys.VOLUME_KEY_PAGING] = enabled }
    }

    suspend fun applyBackupPreferences(backup: BackupPreferences) {
        context.soraixDataStore.edit { prefs ->
            backup.themeMode?.let { raw ->
                ThemeMode.entries.firstOrNull { it.name == raw }?.let { prefs[Keys.THEME_MODE] = it.name }
            }
            backup.titleLanguage?.let { raw ->
                TitleLanguage.entries.firstOrNull { it.name == raw }?.let { prefs[Keys.TITLE_LANGUAGE] = it.name }
            }
            backup.notificationsEnabled?.let { prefs[Keys.NOTIFICATIONS_ENABLED] = it }
            backup.defaultMediaFilter?.let { raw ->
                MediaTypeFilter.entries.firstOrNull { it.name == raw }?.let { prefs[Keys.DEFAULT_MEDIA_FILTER] = it.name }
            }
            backup.autoSkipIntroOutro?.let { prefs[Keys.AUTO_SKIP_INTRO_OUTRO] = it }
            backup.subtitleSizeScale?.let { prefs[Keys.SUBTITLE_SIZE_SCALE] = it.coerceIn(0.75f, 1.6f) }
            backup.subtitleStyle?.let { raw ->
                SubtitleStyle.entries.firstOrNull { it.name == raw }?.let { prefs[Keys.SUBTITLE_STYLE] = it.name }
            }
            backup.subtitleBottomOffset?.let { prefs[Keys.SUBTITLE_BOTTOM_OFFSET] = it }
            backup.readerTint?.let { raw ->
                ReaderTint.entries.firstOrNull { it.name == raw }?.let { prefs[Keys.READER_TINT] = it.name }
            }
            backup.readerDimmer?.let { prefs[Keys.READER_DIMMER] = it.coerceIn(0f, 0.65f) }
            backup.autoScrollSpeed?.let { prefs[Keys.AUTO_SCROLL_SPEED] = it.coerceIn(0.5f, 2.5f) }
            backup.volumeKeyPaging?.let { prefs[Keys.VOLUME_KEY_PAGING] = it }
        }
    }
}
