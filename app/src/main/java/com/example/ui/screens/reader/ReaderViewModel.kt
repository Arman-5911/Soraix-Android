package com.example.ui.screens.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ReadProgressEntity
import com.example.data.model.ChapterItem
import com.example.data.model.MediaDetail
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReaderMode(val label: String) {
    WEBTOON("Vertical"),
    PAGED("Paged"),
}

enum class ReadingDirection(val label: String) {
    LTR("LTR"),
    RTL("RTL"),
}

data class ReaderUiState(
    val detail: MediaDetail? = null,
    val resolvedMediaKey: String = "",
    val chapters: List<ChapterItem> = emptyList(),
    val currentChapterIndex: Int = 0,
    val pages: List<String> = emptyList(),
    val availableLanguages: List<String> = listOf("en"),
    val language: String = "en",
    val readerMode: ReaderMode = ReaderMode.WEBTOON,
    val readingDirection: ReadingDirection = ReadingDirection.LTR,
    val isLoadingChapters: Boolean = true,
    val isLoadingPages: Boolean = false,
    val errorMessage: String? = null,
) {
    val currentChapter: ChapterItem?
        get() = chapters.getOrNull(currentChapterIndex)
    val nextChapterItem: ChapterItem?
        get() = chapters.getOrNull(currentChapterIndex + 1)
    val hasPrevChapter: Boolean
        get() = currentChapterIndex > 0
    val hasNextChapter: Boolean
        get() = currentChapterIndex in 0 until (chapters.size - 1)
}

class ReaderViewModel(
    private val mediaKey: String,
    private val initialChapterId: String?,
    private val mediaRepository: MediaRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ReaderUiState(resolvedMediaKey = mediaKey))
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    val readProgress: StateFlow<ReadProgressEntity?> =
        libraryRepository.observeReadProgress(mediaKey).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    init {
        loadInitial()
    }

    private fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingChapters = true, errorMessage = null) }
            val detail = mediaRepository.loadMediaDetail(mediaKey).getOrNull()?.first
            _uiState.update { it.copy(detail = detail) }

            val titleHint = detail?.item?.titleEnglish ?: detail?.item?.titleRomaji
            val modeHint = detail?.item?.mode

            mediaRepository.loadChapters(
                mediaKey = mediaKey,
                titleHint = titleHint,
                modeHint = modeHint,
                language = _uiState.value.language,
            ).onSuccess { result ->
                val ordered = result.chapters.sortedBy {
                    it.number.toDoubleOrNull() ?: Double.MAX_VALUE
                }
                val startIdx = initialChapterId?.let { target ->
                    ordered.indexOfFirst { it.id == target }.takeIf { it >= 0 }
                } ?: 0
                _uiState.update {
                    it.copy(
                        resolvedMediaKey = result.resolvedMediaKey,
                        chapters = ordered,
                        availableLanguages = result.availableLanguages,
                        currentChapterIndex = startIdx,
                        isLoadingChapters = false,
                    )
                }
                ordered.getOrNull(startIdx)?.let { loadChapterPages(it) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingChapters = false,
                        errorMessage = err.localizedMessage ?: "Chapters unavailable for this title.",
                    )
                }
            }
        }
    }

    fun selectChapter(index: Int) {
        val ch = _uiState.value.chapters.getOrNull(index) ?: return
        _uiState.update { it.copy(currentChapterIndex = index) }
        loadChapterPages(ch)
    }

    fun prevChapter() {
        if (_uiState.value.hasPrevChapter) selectChapter(_uiState.value.currentChapterIndex - 1)
    }

    fun nextChapter() {
        if (_uiState.value.hasNextChapter) selectChapter(_uiState.value.currentChapterIndex + 1)
    }

    fun setReaderMode(mode: ReaderMode) {
        _uiState.update { it.copy(readerMode = mode) }
    }

    fun toggleReadingDirection() {
        _uiState.update {
            val next = if (it.readingDirection == ReadingDirection.LTR) {
                ReadingDirection.RTL
            } else {
                ReadingDirection.LTR
            }
            it.copy(readingDirection = next)
        }
    }

    fun switchLanguage(lang: String) {
        if (lang == _uiState.value.language) return
        _uiState.update { it.copy(language = lang) }
        loadInitial()
    }

    fun retryPages() {
        val ch = _uiState.value.currentChapter
        if (ch != null) loadChapterPages(ch) else loadInitial()
    }

    private fun loadChapterPages(chapter: ChapterItem) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPages = true, errorMessage = null, pages = emptyList()) }
            mediaRepository.loadChapterPages(
                chapterId = chapter.id,
                language = _uiState.value.language,
                source = chapter.source,
            ).onSuccess { result ->
                _uiState.update {
                    it.copy(
                        pages = result.pages,
                        isLoadingPages = false,
                        errorMessage = null,
                    )
                }
                val item = _uiState.value.detail?.item
                libraryRepository.recordReadProgress(
                    mediaKey = mediaKey,
                    chapterId = chapter.id,
                    chapterNumber = chapter.number,
                    title = item?.titleEnglish ?: item?.titleRomaji,
                    coverUrl = item?.coverUrl,
                )
                _uiState.value.nextChapterItem?.let { nextCh ->
                    mediaRepository.prefetchChapterPages(
                        chapterId = nextCh.id,
                        language = _uiState.value.language,
                        source = nextCh.source,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingPages = false,
                        errorMessage = err.localizedMessage ?: "Could not load chapter pages.",
                    )
                }
            }
        }
    }

    class Factory(
        private val mediaKey: String,
        private val initialChapterId: String?,
        private val mediaRepository: MediaRepository,
        private val libraryRepository: LibraryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ReaderViewModel(mediaKey, initialChapterId, mediaRepository, libraryRepository) as T
    }
}
