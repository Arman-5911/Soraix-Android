package com.example.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LibraryEntryEntity
import com.example.data.local.ReadProgressEntity
import com.example.data.local.WatchProgressEntity
import com.example.data.model.ChapterItem
import com.example.data.model.DataSource
import com.example.data.model.MediaDetail
import com.example.data.model.WatchStatus
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Success(val detail: MediaDetail, val source: DataSource) : DetailUiState
    data class Error(val message: String) : DetailUiState
}

data class ChaptersSectionState(
    val isLoading: Boolean = false,
    val chapters: List<ChapterItem> = emptyList(),
    val resolvedMediaKey: String = "",
    val availableLanguages: List<String> = listOf("en"),
    val selectedLanguage: String = "en",
    val provider: String? = null,
)

data class OptimisticLibraryState(
    val watchStatus: WatchStatus? = null,
    val isFavorite: Boolean = false,
)

class DetailViewModel(
    private val mediaKey: String,
    private val mediaRepository: MediaRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    private val _chaptersState = MutableStateFlow(ChaptersSectionState(resolvedMediaKey = mediaKey))
    val chaptersState: StateFlow<ChaptersSectionState> = _chaptersState.asStateFlow()

    private val _optimisticOverride = MutableStateFlow<OptimisticLibraryState?>(null)
    private val _rollbackMessage = MutableStateFlow<String?>(null)
    val rollbackMessage: StateFlow<String?> = _rollbackMessage.asStateFlow()
    private var mutationSeq = 0L

    val libraryEntry: StateFlow<LibraryEntryEntity?> = libraryRepository.observeEntryByKey(mediaKey)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    val libraryDisplayState: StateFlow<OptimisticLibraryState> = combine(
        libraryEntry,
        _optimisticOverride,
    ) { entry, override ->
        override ?: OptimisticLibraryState(
            watchStatus = WatchStatus.fromName(entry?.watchStatus),
            isFavorite = entry?.isFavorite == true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OptimisticLibraryState(),
    )

    val watchProgress: StateFlow<WatchProgressEntity?> =
        libraryRepository.observeWatchProgress(mediaKey).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    val readProgress: StateFlow<ReadProgressEntity?> =
        libraryRepository.observeReadProgress(mediaKey).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    init {
        load()
    }

    fun clearRollbackMessage() {
        _rollbackMessage.value = null
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = DetailUiState.Loading
            mediaRepository.loadMediaDetail(mediaKey)
                .onSuccess { (detail, source) ->
                    _uiState.value = DetailUiState.Success(detail, source)
                    runCatching { libraryRepository.recordBrowse(detail.item) }
                    if (detail.item.isReadableComic) {
                        loadChapters(
                            titleHint = detail.item.titleEnglish ?: detail.item.titleRomaji,
                            modeHint = detail.item.mode,
                            language = _chaptersState.value.selectedLanguage,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.value = DetailUiState.Error(
                        err.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Unable to load details for this title.",
                    )
                }
        }
    }

    fun switchChapterLanguage(language: String) {
        val item = (_uiState.value as? DetailUiState.Success)?.detail?.item ?: return
        _chaptersState.value = _chaptersState.value.copy(selectedLanguage = language)
        loadChapters(
            titleHint = item.titleEnglish ?: item.titleRomaji,
            modeHint = item.mode,
            language = language,
        )
    }

    private fun loadChapters(
        titleHint: String?,
        modeHint: String?,
        language: String,
    ) {
        viewModelScope.launch {
            _chaptersState.value = _chaptersState.value.copy(isLoading = true)
            mediaRepository.loadChapters(
                mediaKey = mediaKey,
                titleHint = titleHint,
                modeHint = modeHint,
                language = language,
            ).onSuccess { result ->
                val ordered = result.chapters.sortedBy {
                    it.number.toDoubleOrNull() ?: Double.MAX_VALUE
                }
                _chaptersState.value = _chaptersState.value.copy(
                    isLoading = false,
                    chapters = ordered,
                    resolvedMediaKey = result.resolvedMediaKey,
                    availableLanguages = result.availableLanguages,
                    provider = result.provider,
                )
            }.onFailure {
                _chaptersState.value = _chaptersState.value.copy(isLoading = false)
            }
        }
    }

    fun setWatchStatus(status: WatchStatus?) {
        val item = (_uiState.value as? DetailUiState.Success)?.detail?.item ?: return
        val current = _optimisticOverride.value ?: OptimisticLibraryState(
            watchStatus = WatchStatus.fromName(libraryEntry.value?.watchStatus),
            isFavorite = libraryEntry.value?.isFavorite == true,
        )
        val seq = ++mutationSeq
        _optimisticOverride.value = current.copy(watchStatus = status)
        viewModelScope.launch {
            runCatching {
                libraryRepository.setWatchStatus(item, status)
            }.onSuccess {
                if (mutationSeq == seq) {
                    _optimisticOverride.value = null
                }
            }.onFailure {
                if (mutationSeq == seq) {
                    _optimisticOverride.value = null
                }
                _rollbackMessage.value = "Could not save watchlist status — rolled back automatically."
            }
        }
    }

    fun toggleFavorite() {
        val item = (_uiState.value as? DetailUiState.Success)?.detail?.item ?: return
        val current = _optimisticOverride.value ?: OptimisticLibraryState(
            watchStatus = WatchStatus.fromName(libraryEntry.value?.watchStatus),
            isFavorite = libraryEntry.value?.isFavorite == true,
        )
        val seq = ++mutationSeq
        _optimisticOverride.value = current.copy(isFavorite = !current.isFavorite)
        viewModelScope.launch {
            runCatching {
                libraryRepository.toggleFavorite(item)
            }.onSuccess {
                if (mutationSeq == seq) {
                    _optimisticOverride.value = null
                }
            }.onFailure {
                if (mutationSeq == seq) {
                    _optimisticOverride.value = null
                }
                _rollbackMessage.value = "Could not update favorite — rolled back automatically."
            }
        }
    }

    class Factory(
        private val mediaKey: String,
        private val mediaRepository: MediaRepository,
        private val libraryRepository: LibraryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DetailViewModel(mediaKey, mediaRepository, libraryRepository) as T
    }
}
