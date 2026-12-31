package com.example.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.MediaTypeFilter
import com.example.data.model.TitleLanguage
import com.example.data.model.UserPreferences
import com.example.data.model.WatchStatus
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.LibraryRepository
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryStats(
    val total: Int = 0,
    val watching: Int = 0,
    val completed: Int = 0,
    val favorites: Int = 0,
)

class ProfileViewModel(
    private val preferencesStore: UserPreferencesStore,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {
    val preferences: StateFlow<UserPreferences> = preferencesStore.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences(),
        )

    val stats: StateFlow<LibraryStats> = libraryRepository.allEntries
        .map { list ->
            LibraryStats(
                total = list.size,
                watching = list.count { it.watchStatus == WatchStatus.WATCHING.name },
                completed = list.count { it.watchStatus == WatchStatus.COMPLETED.name },
                favorites = list.count { it.isFavorite },
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LibraryStats(),
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesStore.setThemeMode(mode) }
    }

    fun setTitleLanguage(language: TitleLanguage) {
        viewModelScope.launch { preferencesStore.setTitleLanguage(language) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setNotificationsEnabled(enabled) }
    }

    fun setDefaultFilter(filter: MediaTypeFilter) {
        viewModelScope.launch { preferencesStore.setDefaultMediaFilter(filter) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { libraryRepository.clearSearchHistory() }
    }

    fun clearBrowseHistory() {
        viewModelScope.launch { libraryRepository.clearBrowseHistory() }
    }

    suspend fun exportBackupJson(): Result<String> =
        libraryRepository.exportBackupJson(preferencesStore.current())

    suspend fun importBackupJson(rawJson: String): Result<com.example.data.model.BackupImportSummary> =
        libraryRepository.importBackupJson(
            rawJson = rawJson,
            onRestorePreferences = { prefs -> preferencesStore.applyBackupPreferences(prefs) },
        )

    class Factory(
        private val preferencesStore: UserPreferencesStore,
        private val libraryRepository: LibraryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ProfileViewModel(preferencesStore, libraryRepository) as T
    }
}
