package com.example.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BrowseHistoryEntity
import com.example.data.model.HomeFeedData
import com.example.data.model.MediaItem
import com.example.data.model.MediaTypeFilter
import com.example.data.model.SortOption
import com.example.data.model.WatchStatus
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeTab(val label: String) {
    ALL("All"),
    ANIME("Anime"),
    COMICS("Manga & Comics"),
}

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Success(val feed: HomeFeedData, val isRefreshing: Boolean = false) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

data class HomeQuickStats(
    val saved: Int = 0,
    val watching: Int = 0,
    val favorites: Int = 0,
)

data class ContinueResumeItem(
    val mediaKey: String,
    val title: String,
    val coverUrl: String?,
    val isComic: Boolean,
    val badgeText: String,
    val actionText: String,
    val episode: Int = 1,
    val chapterId: String? = null,
    val progressFraction: Float? = null,
    val updatedAt: Long,
)

data class ComicsShowcase(
    val isLoading: Boolean = false,
    val manga: List<MediaItem> = emptyList(),
    val manhwa: List<MediaItem> = emptyList(),
    val manhua: List<MediaItem> = emptyList(),
)

class HomeViewModel(
    private val mediaRepository: MediaRepository,
    libraryRepository: LibraryRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _selectedTab = MutableStateFlow(HomeTab.ALL)
    val selectedTab: StateFlow<HomeTab> = _selectedTab.asStateFlow()

    private val _comicsShowcase = MutableStateFlow(ComicsShowcase())
    val comicsShowcase: StateFlow<ComicsShowcase> = _comicsShowcase.asStateFlow()

    val continueBrowsing: StateFlow<List<BrowseHistoryEntity>> = libraryRepository.continueBrowsing
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val continueResumeItems: StateFlow<List<ContinueResumeItem>> = combine(
        libraryRepository.recentWatchProgress,
        libraryRepository.recentReadProgress,
        libraryRepository.allEntries,
        libraryRepository.continueBrowsing,
    ) { watchList, readList, libEntries, browseList ->
        val libByKey = libEntries.associateBy { it.mediaKey } + libEntries.associateBy { it.mediaId.toString() }
        val browseByKey = browseList.associateBy { it.mediaKey } + browseList.associateBy { it.mediaId.toString() }

        val watchItems = watchList.map { wp ->
            val lib = libByKey[wp.mediaKey]
            val br = browseByKey[wp.mediaKey]
            val title = wp.title ?: lib?.titleEnglish ?: lib?.titleRomaji ?: br?.titleEnglish ?: br?.titleRomaji ?: "Anime"
            val cover = wp.coverUrl ?: lib?.coverUrl ?: br?.coverUrl
            val totalEps = wp.totalEpisodes ?: lib?.episodes
            val frac = if (totalEps != null && totalEps > 0) {
                (wp.lastEpisode.toFloat() / totalEps.toFloat()).coerceIn(0.05f, 1f)
            } else {
                null
            }
            ContinueResumeItem(
                mediaKey = wp.mediaKey,
                title = title,
                coverUrl = cover,
                isComic = false,
                badgeText = "Ep ${wp.lastEpisode} • ${wp.audio.uppercase()}",
                actionText = "Tap to watch",
                episode = wp.lastEpisode,
                progressFraction = frac,
                updatedAt = wp.updatedAt,
            )
        }

        val readItems = readList.map { rp ->
            val lib = libByKey[rp.mediaKey]
            val br = browseByKey[rp.mediaKey]
            val title = rp.title ?: lib?.titleEnglish ?: lib?.titleRomaji ?: br?.titleEnglish ?: br?.titleRomaji ?: "Manga"
            val cover = rp.coverUrl ?: lib?.coverUrl ?: br?.coverUrl
            ContinueResumeItem(
                mediaKey = rp.mediaKey,
                title = title,
                coverUrl = cover,
                isComic = true,
                badgeText = "Ch. ${rp.lastChapterNumber}",
                actionText = "Tap to read",
                chapterId = rp.lastChapterId,
                updatedAt = rp.updatedAt,
            )
        }

        (watchItems + readItems).sortedByDescending { it.updatedAt }.take(12)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val quickStats: StateFlow<HomeQuickStats> = libraryRepository.allEntries
        .map { entries ->
            HomeQuickStats(
                saved = entries.size,
                watching = entries.count { it.watchStatus == WatchStatus.WATCHING.name },
                favorites = entries.count { it.isFavorite },
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HomeQuickStats(),
        )

    init {
        load(forceRefresh = false)
    }

    fun selectTab(tab: HomeTab) {
        _selectedTab.value = tab
        if (tab == HomeTab.COMICS && _comicsShowcase.value.manga.isEmpty() && !_comicsShowcase.value.isLoading) {
            loadComicsShowcase()
        }
    }

    private fun loadComicsShowcase() {
        viewModelScope.launch {
            _comicsShowcase.value = _comicsShowcase.value.copy(isLoading = true)
            val mangaDef = async {
                mediaRepository.searchMedia("", MediaTypeFilter.MANGA, null, SortOption.POPULARITY, 1)
            }
            val manhwaDef = async {
                mediaRepository.searchMedia("", MediaTypeFilter.MANHWA, null, SortOption.POPULARITY, 1)
            }
            val manhuaDef = async {
                mediaRepository.searchMedia("", MediaTypeFilter.MANHUA, null, SortOption.POPULARITY, 1)
            }
            val manga = mangaDef.await().getOrNull()?.items.orEmpty()
            val manhwa = manhwaDef.await().getOrNull()?.items.orEmpty()
            val manhua = manhuaDef.await().getOrNull()?.items.orEmpty()
            _comicsShowcase.value = ComicsShowcase(
                isLoading = false,
                manga = manga,
                manhwa = manhwa,
                manhua = manhua,
            )
        }
    }

    fun load(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            val current = _uiState.value
            if (current is HomeUiState.Success) {
                _uiState.value = current.copy(isRefreshing = true)
            } else {
                _uiState.value = HomeUiState.Loading
            }
            mediaRepository.loadHomeFeed(forceRefresh = forceRefresh)
                .onSuccess { feed ->
                    _uiState.value = HomeUiState.Success(feed = feed, isRefreshing = false)
                }
                .onFailure { err ->
                    val message = err.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Unable to reach SoraiX right now. Please check your internet connection."
                    _uiState.value = if (current is HomeUiState.Success) {
                        current.copy(isRefreshing = false)
                    } else {
                        HomeUiState.Error(message)
                    }
                }
        }
    }

    class Factory(
        private val mediaRepository: MediaRepository,
        private val libraryRepository: LibraryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(mediaRepository, libraryRepository) as T
    }
}
