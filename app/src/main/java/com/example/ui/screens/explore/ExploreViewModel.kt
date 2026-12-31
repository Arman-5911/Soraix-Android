package com.example.ui.screens.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SearchHistoryEntity
import com.example.data.model.MediaItem
import com.example.data.model.MediaTypeFilter
import com.example.data.model.SortOption
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExploreUiState(
    val query: String = "",
    val selectedFilter: MediaTypeFilter = MediaTypeFilter.ALL,
    val selectedGenre: String? = null,
    val selectedSort: SortOption = SortOption.POPULARITY,
    val items: List<MediaItem> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNextPage: Boolean = false,
    val currentPage: Int = 1,
    val errorMessage: String? = null,
    val searchFocusNonce: Int = 0,
)

class ExploreViewModel(
    private val mediaRepository: MediaRepository,
    private val libraryRepository: LibraryRepository,
    initialFilter: MediaTypeFilter,
    initialGenre: String?,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        ExploreUiState(
            selectedFilter = initialFilter,
            selectedGenre = initialGenre,
        ),
    )
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    val recentSearches: StateFlow<List<SearchHistoryEntity>> = libraryRepository.recentSearches
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private var searchJob: Job? = null
    private var searchExecutionJob: Job? = null

    init {
        executeSearch(resetPage = true, saveQuery = false)
    }

    fun requestSearchFocus() {
        _uiState.update { it.copy(searchFocusNonce = it.searchFocusNonce + 1) }
    }

    fun applyPreset(filter: MediaTypeFilter, genre: String?) {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                selectedFilter = filter,
                selectedGenre = genre,
            )
        }
        executeSearch(resetPage = true, saveQuery = false)
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350L)
            executeSearch(resetPage = true, saveQuery = false)
        }
    }

    fun submitQuery() {
        searchJob?.cancel()
        val trimmed = _uiState.value.query.trim()
        if (trimmed.isNotEmpty()) {
            viewModelScope.launch { runCatching { libraryRepository.addSearchQuery(trimmed) } }
        }
        executeSearch(resetPage = true, saveQuery = false)
    }

    fun pickHistoryQuery(query: String) {
        searchJob?.cancel()
        _uiState.update { it.copy(query = query) }
        viewModelScope.launch { runCatching { libraryRepository.addSearchQuery(query) } }
        executeSearch(resetPage = true, saveQuery = false)
    }

    fun removeHistoryQuery(query: String) {
        viewModelScope.launch { runCatching { libraryRepository.removeSearchQuery(query) } }
    }

    fun clearHistory() {
        viewModelScope.launch { runCatching { libraryRepository.clearSearchHistory() } }
    }

    fun selectFilter(filter: MediaTypeFilter) {
        searchJob?.cancel()
        _uiState.update { it.copy(selectedFilter = filter) }
        executeSearch(resetPage = true, saveQuery = false)
    }

    fun toggleGenre(genre: String) {
        searchJob?.cancel()
        _uiState.update { current ->
            val next = if (current.selectedGenre == genre) null else genre
            current.copy(selectedGenre = next)
        }
        executeSearch(resetPage = true, saveQuery = false)
    }

    fun selectSort(sort: SortOption) {
        searchJob?.cancel()
        _uiState.update { it.copy(selectedSort = sort) }
        executeSearch(resetPage = true, saveQuery = false)
    }

    fun loadMore() {
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || !current.hasNextPage) return
        executeSearch(resetPage = false, saveQuery = false)
    }

    fun retry() {
        val current = _uiState.value
        if (current.items.isNotEmpty() && current.hasNextPage) {
            executeSearch(resetPage = false, saveQuery = false)
        } else {
            executeSearch(resetPage = true, saveQuery = false)
        }
    }

    private fun executeSearch(resetPage: Boolean, saveQuery: Boolean) {
        if (resetPage) {
            searchExecutionJob?.cancel()
        } else if (searchExecutionJob?.isActive == true) {
            return
        }
        val snapshot = _uiState.value
        val targetPage = if (resetPage) 1 else snapshot.currentPage + 1
        searchExecutionJob = viewModelScope.launch {
            if (saveQuery && snapshot.query.isNotBlank()) {
                runCatching { libraryRepository.addSearchQuery(snapshot.query) }
            }
            _uiState.update {
                if (resetPage) {
                    it.copy(isLoading = true, isLoadingMore = false, errorMessage = null)
                } else {
                    it.copy(isLoadingMore = true, errorMessage = null)
                }
            }
            mediaRepository.searchMedia(
                query = snapshot.query,
                filter = snapshot.selectedFilter,
                genre = snapshot.selectedGenre,
                sort = snapshot.selectedSort,
                page = targetPage,
            ).onSuccess { result ->
                _uiState.update { cur ->
                    val merged = if (resetPage) {
                        result.items
                    } else {
                        (cur.items + result.items).distinctBy(MediaItem::mediaKey)
                    }
                    cur.copy(
                        items = merged,
                        isLoading = false,
                        isLoadingMore = false,
                        hasNextPage = result.hasNextPage,
                        currentPage = result.currentPage,
                        errorMessage = null,
                    )
                }
            }.onFailure { err ->
                val message = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Failed to load catalog results."
                _uiState.update { cur ->
                    cur.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = message,
                    )
                }
            }
        }
    }

    class Factory(
        private val mediaRepository: MediaRepository,
        private val libraryRepository: LibraryRepository,
        private val initialFilter: MediaTypeFilter,
        private val initialGenre: String?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ExploreViewModel(mediaRepository, libraryRepository, initialFilter, initialGenre) as T
    }
}
