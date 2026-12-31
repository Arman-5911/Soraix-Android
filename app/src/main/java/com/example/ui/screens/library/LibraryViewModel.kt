package com.example.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LibraryEntryEntity
import com.example.data.model.LibraryTab
import com.example.data.model.TitleLanguage
import com.example.data.model.WatchStatus
import com.example.data.repository.LibraryRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LibrarySort(val label: String) {
    RECENT("Recently Updated"),
    TITLE("Title A–Z"),
    RATING("Highest Rated"),
}

data class LibraryUiState(
    val entries: List<LibraryEntryEntity> = emptyList(),
    val totalSavedCount: Int = 0,
    val counts: Map<LibraryTab, Int> = emptyMap(),
    val selectedTab: LibraryTab = LibraryTab.ALL,
    val searchQuery: String = "",
    val sort: LibrarySort = LibrarySort.RECENT,
)

data class LibraryNotice(
    val message: String,
    val undoEntry: LibraryEntryEntity? = null,
)

@OptIn(FlowPreview::class)
class LibraryViewModel(
    private val libraryRepository: LibraryRepository,
) : ViewModel() {
    private val _selectedTab = MutableStateFlow(LibraryTab.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _sort = MutableStateFlow(LibrarySort.RECENT)

    private val _optimisticStatus = MutableStateFlow<Map<Int, WatchStatus?>>(emptyMap())
    private val _optimisticFavorite = MutableStateFlow<Map<Int, Boolean>>(emptyMap())
    private val _optimisticRemoved = MutableStateFlow<Set<Int>>(emptySet())
    private val _notice = MutableStateFlow<LibraryNotice?>(null)

    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    val sort: StateFlow<LibrarySort> = _sort.asStateFlow()
    val notice: StateFlow<LibraryNotice?> = _notice.asStateFlow()

    private val debouncedQuery = _searchQuery.debounce(180L)

    private val effectiveEntries = combine(
        libraryRepository.allEntries,
        _optimisticStatus,
        _optimisticFavorite,
        _optimisticRemoved,
    ) { all, statusOverrides, favOverrides, removedIds ->
        all.asSequence()
            .filter { it.mediaId !in removedIds }
            .map { entry ->
                val hasStatus = statusOverrides.containsKey(entry.mediaId)
                val hasFav = favOverrides.containsKey(entry.mediaId)
                if (!hasStatus && !hasFav) {
                    entry
                } else {
                    entry.copy(
                        watchStatus = if (hasStatus) statusOverrides[entry.mediaId]?.name else entry.watchStatus,
                        isFavorite = if (hasFav) favOverrides[entry.mediaId] == true else entry.isFavorite,
                    )
                }
            }
            .filter { it.watchStatus != null || it.isFavorite }
            .toList()
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        effectiveEntries,
        _selectedTab,
        debouncedQuery,
        _sort,
    ) { all, tab, query, sortMode ->
        val counts = mapOf(
            LibraryTab.ALL to all.size,
            LibraryTab.WATCHING to all.count { it.watchStatus == WatchStatus.WATCHING.name },
            LibraryTab.COMPLETED to all.count { it.watchStatus == WatchStatus.COMPLETED.name },
            LibraryTab.PLAN_TO_WATCH to all.count { it.watchStatus == WatchStatus.PLAN_TO_WATCH.name },
            LibraryTab.ON_HOLD to all.count { it.watchStatus == WatchStatus.ON_HOLD.name },
            LibraryTab.DROPPED to all.count { it.watchStatus == WatchStatus.DROPPED.name },
            LibraryTab.FAVORITES to all.count { it.isFavorite },
        )

        val tabFiltered = when (tab) {
            LibraryTab.ALL -> all
            LibraryTab.WATCHING -> all.filter { it.watchStatus == WatchStatus.WATCHING.name }
            LibraryTab.COMPLETED -> all.filter { it.watchStatus == WatchStatus.COMPLETED.name }
            LibraryTab.PLAN_TO_WATCH -> all.filter { it.watchStatus == WatchStatus.PLAN_TO_WATCH.name }
            LibraryTab.ON_HOLD -> all.filter { it.watchStatus == WatchStatus.ON_HOLD.name }
            LibraryTab.DROPPED -> all.filter { it.watchStatus == WatchStatus.DROPPED.name }
            LibraryTab.FAVORITES -> all.filter { it.isFavorite }
        }

        val q = query.trim().lowercase()
        val searchFiltered = if (q.isEmpty()) {
            tabFiltered
        } else {
            tabFiltered.filter { entity ->
                entity.titleEnglish?.lowercase()?.contains(q) == true ||
                    entity.titleRomaji?.lowercase()?.contains(q) == true ||
                    entity.titleNative?.lowercase()?.contains(q) == true
            }
        }

        val sorted = when (sortMode) {
            LibrarySort.RECENT -> searchFiltered.sortedByDescending { it.updatedAt }
            LibrarySort.TITLE -> searchFiltered.sortedBy {
                it.toMediaItem().displayTitle(TitleLanguage.ENGLISH).lowercase()
            }
            LibrarySort.RATING -> searchFiltered.sortedByDescending { it.averageScore ?: -1 }
        }

        LibraryUiState(
            entries = sorted,
            totalSavedCount = all.size,
            counts = counts,
            selectedTab = tab,
            searchQuery = query,
            sort = sortMode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState(),
    )

    fun clearNotice() {
        _notice.value = null
    }

    fun selectTab(tab: LibraryTab) {
        _selectedTab.value = tab
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun selectSort(sort: LibrarySort) {
        _sort.value = sort
    }

    fun updateStatus(entry: LibraryEntryEntity, status: WatchStatus?) {
        _optimisticStatus.update { it + (entry.mediaId to status) }
        viewModelScope.launch {
            runCatching {
                libraryRepository.setWatchStatus(entry.toMediaItem(), status)
            }.onSuccess {
                _optimisticStatus.update { it - entry.mediaId }
            }.onFailure {
                _optimisticStatus.update { it - entry.mediaId }
                _notice.value = LibraryNotice("Could not update status — rolled back automatically.")
            }
        }
    }

    fun toggleFavorite(entry: LibraryEntryEntity) {
        val nextFav = !entry.isFavorite
        _optimisticFavorite.update { it + (entry.mediaId to nextFav) }
        viewModelScope.launch {
            runCatching {
                libraryRepository.toggleFavorite(entry.toMediaItem())
            }.onSuccess {
                _optimisticFavorite.update { it - entry.mediaId }
            }.onFailure {
                _optimisticFavorite.update { it - entry.mediaId }
                _notice.value = LibraryNotice("Could not update favorite — rolled back automatically.")
            }
        }
    }

    fun removeEntry(entry: LibraryEntryEntity) {
        _optimisticRemoved.update { it + entry.mediaId }
        viewModelScope.launch {
            runCatching {
                libraryRepository.removeEntry(entry.mediaId)
            }.onSuccess {
                _optimisticRemoved.update { it - entry.mediaId }
                val label = entry.titleEnglish ?: entry.titleRomaji ?: "Title"
                _notice.value = LibraryNotice(
                    message = "Removed \"$label\"",
                    undoEntry = entry,
                )
            }.onFailure {
                _optimisticRemoved.update { it - entry.mediaId }
                _notice.value = LibraryNotice("Could not remove item — restored automatically.")
            }
        }
    }

    fun undoRemove(entry: LibraryEntryEntity) {
        _optimisticRemoved.update { it - entry.mediaId }
        _notice.value = null
        viewModelScope.launch {
            runCatching {
                libraryRepository.restoreEntry(entry)
            }.onFailure {
                _notice.value = LibraryNotice("Could not restore entry right now.")
            }
        }
    }

    class Factory(private val libraryRepository: LibraryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LibraryViewModel(libraryRepository) as T
    }
}
