package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.MediaTypeFilter
import com.example.data.model.TitleLanguage
import com.example.data.model.UserPreferences
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.soraixDataStore: DataStore<Preferences> by preferencesDataStore(name = "soraix_prefs")

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TITLE_LANGUAGE = stringPreferencesKey("title_language")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_MEDIA_FILTER = stringPreferencesKey("default_media_filter")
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
            )
        }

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
}
