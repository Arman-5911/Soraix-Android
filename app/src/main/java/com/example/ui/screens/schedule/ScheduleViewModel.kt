package com.example.ui.screens.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.DataSource
import com.example.data.model.ScheduleEntry
import com.example.data.model.WatchStatus
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class ScheduleDayTab(
    val index: Int, // 0 = Monday .. 6 = Sunday
    val shortLabel: String, // Mon .. Sun
    val dayNumber: String, // "29"
    val fullLabel: String, // "Monday, Dec 29"
    val dayKey: String, // "2026-12-29"
    val startEpochSeconds: Long,
    val endEpochSeconds: Long,
    val isToday: Boolean,
)

data class ScheduleUiState(
    val days: List<ScheduleDayTab> = emptyList(),
    val selectedDayIndex: Int = 0,
    val entries: List<ScheduleEntry> = emptyList(),
    val source: DataSource = DataSource.LIVE,
    val timezoneLabel: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

class ScheduleViewModel(
    private val mediaRepository: MediaRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    val reminderKeys: StateFlow<Set<String>> = libraryRepository.episodeReminders
        .map { list -> list.map { it.reminderKey }.toSet() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet(),
        )

    val watchingKeys: StateFlow<Set<String>> = libraryRepository.allEntries
        .map { list ->
            list.filter { it.watchStatus == WatchStatus.WATCHING.name }
                .flatMap { listOf(it.mediaKey, it.mediaId.toString()) }
                .toSet()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet(),
        )

    init {
        val tz = TimeZone.getDefault()
        val tabs = buildCurrentWeekTabs(tz)
        val todayIndex = tabs.indexOfFirst { it.isToday }.takeIf { it >= 0 } ?: 0
        val tzName = tz.getDisplayName(false, TimeZone.SHORT, Locale.getDefault()) ?: tz.id
        _uiState.value = ScheduleUiState(
            days = tabs,
            selectedDayIndex = todayIndex,
            timezoneLabel = "$tzName (${tz.id})",
        )
        loadDay(todayIndex)
    }

    fun selectDay(index: Int) {
        if (index == _uiState.value.selectedDayIndex && _uiState.value.entries.isNotEmpty()) return
        _uiState.update { it.copy(selectedDayIndex = index) }
        loadDay(index)
    }

    fun retry() {
        loadDay(_uiState.value.selectedDayIndex)
    }

    fun toggleReminder(entry: ScheduleEntry, displayTitle: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val enabled = libraryRepository.toggleEpisodeReminder(
                mediaKey = entry.media.mediaKey,
                title = displayTitle,
                episode = entry.episode,
                airingAtEpochSeconds = entry.airingAtEpochSeconds,
            )
            onDone(enabled)
        }
    }

    private fun loadDay(index: Int) {
        val day = _uiState.value.days.getOrNull(index) ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            mediaRepository.loadDaySchedule(
                dayKey = "${day.dayKey}_${TimeZone.getDefault().id}",
                startEpochSeconds = day.startEpochSeconds,
                endEpochSeconds = day.endEpochSeconds,
            ).onSuccess { (entries, source) ->
                _uiState.update {
                    it.copy(
                        entries = entries,
                        source = source,
                        isLoading = false,
                        errorMessage = null,
                    )
                }
                libraryRepository.syncWatchingReminders(entries)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage?.takeIf { m -> m.isNotBlank() }
                            ?: "Unable to load airing schedule.",
                    )
                }
            }
        }
    }

    private fun buildCurrentWeekTabs(timeZone: TimeZone): List<ScheduleDayTab> {
        val nowCal = Calendar.getInstance(timeZone)
        val todayYear = nowCal.get(Calendar.YEAR)
        val todayDayOfYear = nowCal.get(Calendar.DAY_OF_YEAR)

        val mondayCal = (nowCal.clone() as Calendar).apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val dow = get(Calendar.DAY_OF_WEEK)
            val offsetFromMonday = when (dow) {
                Calendar.SUNDAY -> -6
                else -> Calendar.MONDAY - dow
            }
            add(Calendar.DAY_OF_MONTH, offsetFromMonday)
        }

        val shortFmt = SimpleDateFormat("EEE", Locale.getDefault()).apply { this.timeZone = timeZone }
        val numFmt = SimpleDateFormat("d", Locale.getDefault()).apply { this.timeZone = timeZone }
        val fullFmt = SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).apply { this.timeZone = timeZone }
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }

        return (0..6).map { i ->
            val start = (mondayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            val end = (start.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.SECOND, -1)
            }
            val isToday = start.get(Calendar.YEAR) == todayYear &&
                start.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
            ScheduleDayTab(
                index = i,
                shortLabel = shortFmt.format(start.time).take(3),
                dayNumber = numFmt.format(start.time),
                fullLabel = fullFmt.format(start.time),
                dayKey = keyFmt.format(start.time),
                startEpochSeconds = start.timeInMillis / 1000L,
                endEpochSeconds = end.timeInMillis / 1000L,
                isToday = isToday,
            )
        }
    }

    class Factory(
        private val mediaRepository: MediaRepository,
        private val libraryRepository: LibraryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ScheduleViewModel(mediaRepository, libraryRepository) as T
    }
}
