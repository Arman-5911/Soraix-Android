package com.example.ui.screens.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PageBookmarkEntity
import com.example.data.local.ReadProgressEntity
import com.example.data.model.ChapterItem
import com.example.data.model.MediaDetail
import com.example.data.model.ReaderTint
import com.example.data.model.UserPreferences
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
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
    val nextChapterPages: List<String> = emptyList(),
    val isNextChapterPreloaded: Boolean = false,
    val pendingRestorePageIndex: Int? = null,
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
    private val preferencesStore: UserPreferencesStore? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ReaderUiState(resolvedMediaKey = mediaKey))
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    val readerPreferences: StateFlow<UserPreferences> =
        (preferencesStore?.preferences ?: flowOf(UserPreferences())).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences(),
        )

    val readProgress: StateFlow<ReadProgressEntity?> =
        libraryRepository.observeReadProgress(mediaKey).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    val bookmarks: StateFlow<List<PageBookmarkEntity>> =
        libraryRepository.observeBookmarks(mediaKey).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private var preloadedForChapterId: String? = null

    init {
        loadInitial()
    }

    private fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingChapters = true, errorMessage = null) }
            val detail = mediaRepository.loadMediaDetail(mediaKey).getOrNull()?.first
            val savedRead = runCatching { libraryRepository.getReadProgress(mediaKey) }.getOrNull()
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
                } ?: savedRead?.lastChapterId?.let { lastId ->
                    ordered.indexOfFirst { it.id == lastId }.takeIf { it >= 0 }
                } ?: 0
                val startChapter = ordered.getOrNull(startIdx)
                val restorePage = if (startChapter != null && savedRead?.lastChapterId == startChapter.id && savedRead.lastPageIndex > 0) {
                    savedRead.lastPageIndex
                } else {
                    null
                }
                _uiState.update {
                    it.copy(
                        resolvedMediaKey = result.resolvedMediaKey,
                        chapters = ordered,
                        availableLanguages = result.availableLanguages,
                        currentChapterIndex = startIdx,
                        isLoadingChapters = false,
                    )
                }
                startChapter?.let { loadChapterPages(it, restorePageIndex = restorePage) }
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

    fun selectChapter(index: Int, restorePageIndex: Int? = null) {
        val ch = _uiState.value.chapters.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                currentChapterIndex = index,
                nextChapterPages = emptyList(),
                isNextChapterPreloaded = false,
            )
        }
        preloadedForChapterId = null
        loadChapterPages(ch, restorePageIndex = restorePageIndex)
    }

    fun jumpToBookmark(bookmark: PageBookmarkEntity) {
        val idx = _uiState.value.chapters.indexOfFirst { it.id == bookmark.chapterId }
        if (idx < 0) return
        if (idx == _uiState.value.currentChapterIndex) {
            _uiState.update { it.copy(pendingRestorePageIndex = bookmark.pageIndex) }
        } else {
            selectChapter(idx, restorePageIndex = bookmark.pageIndex)
        }
    }

    fun consumePendingRestorePage() {
        _uiState.update { it.copy(pendingRestorePageIndex = null) }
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

    fun setReaderTint(tint: ReaderTint) {
        viewModelScope.launch { preferencesStore?.setReaderTint(tint) }
    }

    fun setReaderDimmer(dimmer: Float) {
        viewModelScope.launch { preferencesStore?.setReaderDimmer(dimmer) }
    }

    fun setAutoScrollSpeed(speed: Float) {
        viewModelScope.launch { preferencesStore?.setAutoScrollSpeed(speed) }
    }

    fun setVolumeKeyPaging(enabled: Boolean) {
        viewModelScope.launch { preferencesStore?.setVolumeKeyPaging(enabled) }
    }

    fun savePageIndex(pageIndex: Int) {
        val ch = _uiState.value.currentChapter ?: return
        viewModelScope.launch {
            libraryRepository.updateReadPageIndex(
                mediaKey = mediaKey,
                chapterId = ch.id,
                chapterNumber = ch.number,
                pageIndex = pageIndex,
            )
        }
    }

    fun toggleBookmark(pageIndex: Int, onResult: (Boolean) -> Unit = {}) {
        val ch = _uiState.value.currentChapter ?: return
        val total = _uiState.value.pages.size
        viewModelScope.launch {
            val added = libraryRepository.togglePageBookmark(
                mediaKey = mediaKey,
                chapterId = ch.id,
                chapterNumber = ch.number,
                chapterTitle = ch.title,
                pageIndex = pageIndex,
                totalPages = total,
            )
            onResult(added)
        }
    }

    fun deleteBookmark(bookmarkKey: String) {
        viewModelScope.launch {
            libraryRepository.deleteBookmark(bookmarkKey)
        }
    }

    fun ensureNextChapterPreloaded() {
        val nextCh = _uiState.value.nextChapterItem ?: return
        if (preloadedForChapterId == nextCh.id) return
        preloadedForChapterId = nextCh.id
        viewModelScope.launch {
            mediaRepository.getOrFetchChapterPages(
                chapterId = nextCh.id,
                language = _uiState.value.language,
                source = nextCh.source,
            ).onSuccess { result ->
                if (_uiState.value.nextChapterItem?.id == nextCh.id) {
                    _uiState.update {
                        it.copy(
                            nextChapterPages = result.pages,
                            isNextChapterPreloaded = result.pages.isNotEmpty(),
                        )
                    }
                }
            }
        }
    }

    fun retryPages() {
        val ch = _uiState.value.currentChapter
        if (ch != null) loadChapterPages(ch) else loadInitial()
    }

    private fun loadChapterPages(chapter: ChapterItem, restorePageIndex: Int? = null) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingPages = true,
                    errorMessage = null,
                    pages = emptyList(),
                    pendingRestorePageIndex = null,
                    nextChapterPages = emptyList(),
                    isNextChapterPreloaded = false,
                )
            }
            mediaRepository.getOrFetchChapterPages(
                chapterId = chapter.id,
                language = _uiState.value.language,
                source = chapter.source,
            ).onSuccess { result ->
                val safeRestore = restorePageIndex?.takeIf { it in result.pages.indices }
                _uiState.update {
                    it.copy(
                        pages = result.pages,
                        pendingRestorePageIndex = safeRestore,
                        isLoadingPages = false,
                        errorMessage = null,
                    )
                }
                val item = _uiState.value.detail?.item
                libraryRepository.recordReadProgress(
                    mediaKey = mediaKey,
                    chapterId = chapter.id,
                    chapterNumber = chapter.number,
                    pageIndex = safeRestore ?: 0,
                    title = item?.titleEnglish ?: item?.titleRomaji,
                    coverUrl = item?.coverUrl,
                )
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
        private val preferencesStore: UserPreferencesStore? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ReaderViewModel(mediaKey, initialChapterId, mediaRepository, libraryRepository, preferencesStore) as T
    }
}
