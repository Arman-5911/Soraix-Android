package com.example.ui.screens.watch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.WatchProgressEntity
import com.example.data.model.DubAvailabilityInfo
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.StreamPayload
import com.example.data.model.StreamServer
import com.example.data.model.SubtitleStyle
import com.example.data.model.UserPreferences
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.AnimeStreamResolver
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AudioUnavailablePopup(
    val requestedAudio: String,
    val title: String,
    val message: String,
    val latestAvailableEpisode: Int? = null,
)

data class WatchUiState(
    val detail: MediaDetail? = null,
    val currentEpisode: Int = 1,
    val totalEpisodes: Int = 1,
    val audio: String = "sub", // sub | dub | hi
    val stream: StreamPayload? = null,
    val selectedSourceIndex: Int = 0,
    val selectedServerIndex: Int = 0,
    val failedSourceIndices: Set<Int> = emptySet(),
    val failedServerIndices: Set<Int> = emptySet(),
    val useNativeSource: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val autoNextEnabled: Boolean = true,
    val resumePositionMs: Long = 0L,
    val isLoadingDetail: Boolean = true,
    val isLoadingStream: Boolean = false,
    val errorMessage: String? = null,
    val fallbackNotice: String? = null,
    val episodeSearch: String = "",
    val dubAvailability: DubAvailabilityInfo? = null,
    val isCheckingDub: Boolean = false,
    val unavailablePopup: AudioUnavailablePopup? = null,
) {
    val activeServer: StreamServer?
        get() = stream?.servers?.getOrNull(selectedServerIndex)
    val displayedTotalEpisodes: Int
        get() = when {
            audio == "dub" && dubAvailability?.hasEnglishDub == true && dubAvailability.dubEpisodeCount > 0 ->
                dubAvailability.dubEpisodeCount.coerceAtMost(totalEpisodes)
            else -> totalEpisodes
        }
    val hasNextEpisode: Boolean
        get() = currentEpisode < displayedTotalEpisodes
    val hasNativeSources: Boolean
        get() = !stream?.sources.isNullOrEmpty()
}

class WatchViewModel(
    private val mediaKey: String,
    initialEpisode: Int,
    private val mediaRepository: MediaRepository,
    private val libraryRepository: LibraryRepository,
    private val preferencesStore: UserPreferencesStore? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WatchUiState(currentEpisode = initialEpisode.coerceAtLeast(1)))
    val uiState: StateFlow<WatchUiState> = _uiState.asStateFlow()

    val playerPreferences: StateFlow<UserPreferences> =
        (preferencesStore?.preferences ?: flowOf(UserPreferences())).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences(),
        )

    // Session cache keyed by "$episode:$audio" so toggling SUB <-> DUB <-> HINDI is instant
    private val streamCache = mutableMapOf<String, StreamPayload>()
    private val preferredServerByAudio = mutableMapOf<String, String>()
    private var streamJob: Job? = null
    private var dubCheckJob: Job? = null

    val watchProgress: StateFlow<WatchProgressEntity?> =
        libraryRepository.observeWatchProgress(mediaKey).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    init {
        loadInitial()
    }

    private fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetail = true, errorMessage = null, fallbackNotice = null) }
            val savedProgress = runCatching { libraryRepository.getWatchProgress(mediaKey) }.getOrNull()
            val savedAudio = savedProgress?.audio?.let(AnimeStreamResolver::normalizeAudio) ?: "sub"

            mediaRepository.loadMediaDetail(mediaKey)
                .onSuccess { (detail, _) ->
                    val item = detail.item
                    val epCount = maxOf(
                        item.episodes ?: 0,
                        item.subEpisodes ?: 0,
                        item.dubEpisodes ?: 0,
                        item.nextAiringEpisode?.minus(1) ?: 0,
                        _uiState.value.currentEpisode,
                        1,
                    )
                    _uiState.update {
                        it.copy(
                            detail = detail,
                            totalEpisodes = epCount,
                            audio = savedAudio,
                            isLoadingDetail = false,
                        )
                    }

                    if (savedAudio == "dub") {
                        _uiState.update { it.copy(isCheckingDub = true) }
                        val dubInfo = runCatching { fetchDubAvailability(item, epCount) }.getOrNull()
                        _uiState.update { it.copy(dubAvailability = dubInfo, isCheckingDub = false) }

                        when {
                            dubInfo != null && !dubInfo.hasEnglishDub -> {
                                _uiState.update {
                                    it.copy(
                                        audio = "sub",
                                        unavailablePopup = AudioUnavailablePopup(
                                            requestedAudio = "dub",
                                            title = "English DUB Not Available",
                                            message = "This anime does not have an English DUB version available yet.",
                                        ),
                                    )
                                }
                                loadEpisodeStream(_uiState.value.currentEpisode, "sub", savedProgress)
                            }
                            dubInfo != null && dubInfo.dubEpisodeCount in 1 until _uiState.value.currentEpisode -> {
                                val targetEp = _uiState.value.currentEpisode
                                _uiState.update {
                                    it.copy(
                                        audio = "sub",
                                        unavailablePopup = AudioUnavailablePopup(
                                            requestedAudio = "dub",
                                            title = "Episode $targetEp Not Dubbed Yet",
                                            message = "Only ${dubInfo.dubEpisodeCount} of $epCount episodes are dubbed in English so far.",
                                            latestAvailableEpisode = dubInfo.dubEpisodeCount,
                                        ),
                                    )
                                }
                                loadEpisodeStream(targetEp, "sub", savedProgress)
                            }
                            else -> {
                                loadEpisodeStream(_uiState.value.currentEpisode, savedAudio, savedProgress)
                            }
                        }
                    } else {
                        dubCheckJob = viewModelScope.launch {
                            _uiState.update { it.copy(isCheckingDub = true) }
                            val dubInfo = runCatching { fetchDubAvailability(item, epCount) }.getOrNull()
                            _uiState.update { it.copy(dubAvailability = dubInfo, isCheckingDub = false) }
                        }
                        loadEpisodeStream(_uiState.value.currentEpisode, savedAudio, savedProgress)
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingDetail = false,
                            errorMessage = err.localizedMessage ?: "Failed to load anime details.",
                        )
                    }
                }
        }
    }

    private suspend fun fetchDubAvailability(item: MediaItem, totalSubEpisodes: Int): DubAvailabilityInfo? {
        val streamId = item.streamTargetId ?: return null
        return mediaRepository.checkDubAvailability(
            streamId = streamId,
            anilistId = item.anilistId,
            totalSubEpisodes = totalSubEpisodes,
            metadataDubEpisodes = item.dubEpisodes,
            title = item.titleEnglish ?: item.titleRomaji,
            romaji = item.titleRomaji,
            type = item.format ?: item.type,
            country = item.countryOfOrigin,
            year = item.releaseYear,
        )
    }

    fun selectEpisode(episode: Int) {
        val maxLimit = _uiState.value.displayedTotalEpisodes.coerceAtLeast(1)
        val clamped = episode.coerceIn(1, maxLimit)
        _uiState.update {
            it.copy(
                currentEpisode = clamped,
                selectedSourceIndex = 0,
                selectedServerIndex = 0,
                failedSourceIndices = emptySet(),
                failedServerIndices = emptySet(),
                resumePositionMs = 0L,
                fallbackNotice = null,
            )
        }
        loadEpisodeStream(clamped, _uiState.value.audio)
    }

    fun dismissUnavailablePopup() {
        _uiState.update { it.copy(unavailablePopup = null) }
    }

    fun watchLatestDubEpisode() {
        val state = _uiState.value
        val latestDubEp = state.dubAvailability?.dubEpisodeCount?.takeIf { it > 0 } ?: return
        _uiState.update {
            it.copy(
                unavailablePopup = null,
                audio = "dub",
                currentEpisode = latestDubEp,
                selectedSourceIndex = 0,
                selectedServerIndex = 0,
                failedSourceIndices = emptySet(),
                failedServerIndices = emptySet(),
                resumePositionMs = 0L,
                fallbackNotice = null,
            )
        }
        loadEpisodeStream(latestDubEp, "dub")
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - _uiState.value.playbackSpeed) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        _uiState.update { it.copy(playbackSpeed = next) }
    }

    fun toggleAutoNext() {
        _uiState.update { it.copy(autoNextEnabled = !it.autoNextEnabled) }
    }

    fun setSubtitleSizeScale(scale: Float) {
        viewModelScope.launch { preferencesStore?.setSubtitleSizeScale(scale) }
    }

    fun setSubtitleStyle(style: SubtitleStyle) {
        viewModelScope.launch { preferencesStore?.setSubtitleStyle(style) }
    }

    fun setSubtitleBottomOffset(raised: Boolean) {
        viewModelScope.launch { preferencesStore?.setSubtitleBottomOffset(raised) }
    }

    fun setAutoSkipIntroOutro(enabled: Boolean) {
        viewModelScope.launch { preferencesStore?.setAutoSkipIntroOutro(enabled) }
    }

    fun resetCurrentEpisodePosition() {
        val ep = _uiState.value.currentEpisode
        _uiState.update { it.copy(resumePositionMs = 0L) }
        viewModelScope.launch {
            libraryRepository.resetEpisodePosition(mediaKey, ep)
        }
    }

    fun switchAudio(audio: String) {
        val normalized = AnimeStreamResolver.normalizeAudio(audio)
        val current = _uiState.value
        if (normalized == current.audio) return

        if (normalized == "dub") {
            val existingInfo = current.dubAvailability
            if (existingInfo != null) {
                applyDubSwitchWithAvailability(existingInfo, current)
            } else {
                val detailItem = current.detail?.item ?: return
                viewModelScope.launch {
                    _uiState.update { it.copy(isCheckingDub = true) }
                    dubCheckJob?.join()
                    val resolvedInfo = _uiState.value.dubAvailability
                        ?: runCatching { fetchDubAvailability(detailItem, _uiState.value.totalEpisodes) }.getOrNull()
                    _uiState.update { it.copy(dubAvailability = resolvedInfo, isCheckingDub = false) }
                    if (resolvedInfo != null) {
                        applyDubSwitchWithAvailability(resolvedInfo, _uiState.value)
                    } else {
                        performAudioSwitch("dub", previousAudio = _uiState.value.audio)
                    }
                }
            }
            return
        }

        performAudioSwitch(normalized, previousAudio = current.audio)
    }

    private fun applyDubSwitchWithAvailability(info: DubAvailabilityInfo, state: WatchUiState) {
        if (!info.hasEnglishDub) {
            _uiState.update {
                it.copy(
                    unavailablePopup = AudioUnavailablePopup(
                        requestedAudio = "dub",
                        title = "English DUB Not Available",
                        message = "This anime does not have an English DUB version available yet.",
                    ),
                )
            }
            return
        }
        if (info.dubEpisodeCount > 0 && state.currentEpisode > info.dubEpisodeCount) {
            _uiState.update {
                it.copy(
                    unavailablePopup = AudioUnavailablePopup(
                        requestedAudio = "dub",
                        title = "Episode ${state.currentEpisode} Not Dubbed Yet",
                        message = "Only ${info.dubEpisodeCount} of ${state.totalEpisodes} episodes have been dubbed in English so far (Ongoing).",
                        latestAvailableEpisode = info.dubEpisodeCount,
                    ),
                )
            }
            return
        }
        performAudioSwitch("dub", previousAudio = state.audio)
    }

    private fun performAudioSwitch(targetAudio: String, previousAudio: String) {
        val prevStream = _uiState.value.stream
        val canRevertOnMissing = targetAudio == "hi" && previousAudio != targetAudio && prevStream != null
        _uiState.update {
            it.copy(
                audio = targetAudio,
                selectedSourceIndex = 0,
                selectedServerIndex = 0,
                failedSourceIndices = emptySet(),
                failedServerIndices = emptySet(),
                fallbackNotice = null,
            )
        }
        loadEpisodeStream(
            episode = _uiState.value.currentEpisode,
            audio = targetAudio,
            revertToAudioOnUnavailable = if (canRevertOnMissing) previousAudio else null,
        )
    }

    fun selectServer(index: Int) {
        val server = _uiState.value.stream?.servers?.getOrNull(index) ?: return
        preferredServerByAudio[_uiState.value.audio] = server.name
        _uiState.update {
            it.copy(
                selectedServerIndex = index,
                useNativeSource = false,
                errorMessage = null,
                fallbackNotice = null,
            )
        }
    }

    fun nextServer() {
        val state = _uiState.value
        val servers = state.stream?.servers.orEmpty()
        if (servers.isEmpty()) return

        if (state.useNativeSource) {
            val firstHealthy = servers.indices.firstOrNull { it !in state.failedServerIndices } ?: 0
            selectServer(firstHealthy)
            return
        }

        val candidateAfterCurrent = ((state.selectedServerIndex + 1) until servers.size)
            .plus(0 until state.selectedServerIndex)
        val nextHealthy = candidateAfterCurrent.firstOrNull { it !in state.failedServerIndices }
        if (nextHealthy != null) {
            selectServer(nextHealthy)
        } else {
            // All servers have been tried; reset failure memory and cycle cleanly
            val wrapped = (state.selectedServerIndex + 1) % servers.size
            val srv = servers[wrapped]
            preferredServerByAudio[state.audio] = srv.name
            _uiState.update {
                it.copy(
                    selectedServerIndex = wrapped,
                    failedServerIndices = emptySet(),
                    useNativeSource = false,
                    errorMessage = null,
                    fallbackNotice = "Retrying ${srv.name}…",
                )
            }
        }
    }

    fun fallbackFromNativeError() {
        val current = _uiState.value
        val failedSources = current.failedSourceIndices + current.selectedSourceIndex
        val sources = current.stream?.sources.orEmpty()
        val nextSourceIdx = sources.indices.firstOrNull { it !in failedSources }

        if (nextSourceIdx != null) {
            _uiState.update {
                it.copy(
                    selectedSourceIndex = nextSourceIdx,
                    failedSourceIndices = failedSources,
                    fallbackNotice = "Primary stream timed out — switched to backup native stream.",
                )
            }
            return
        }

        val servers = current.stream?.servers.orEmpty()
        val nextServerIdx = servers.indices.firstOrNull { it !in current.failedServerIndices }
        if (nextServerIdx != null) {
            val srv = servers[nextServerIdx]
            _uiState.update {
                it.copy(
                    useNativeSource = false,
                    selectedServerIndex = nextServerIdx,
                    failedSourceIndices = failedSources,
                    fallbackNotice = "Native stream failed — switched to backup server ${srv.name}.",
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    useNativeSource = false,
                    failedSourceIndices = failedSources,
                    errorMessage = "All native streams failed and no backup servers are available.",
                )
            }
        }
    }

    fun fallbackFromServerError(reason: String? = null) {
        val current = _uiState.value
        if (current.useNativeSource) return
        val servers = current.stream?.servers.orEmpty()
        if (servers.isEmpty()) return

        val failedName = servers.getOrNull(current.selectedServerIndex)?.name ?: "Server"
        val updatedFailed = current.failedServerIndices + current.selectedServerIndex
        val nextIdx = servers.indices.firstOrNull { it !in updatedFailed }

        if (nextIdx != null) {
            val nextServer = servers[nextIdx]
            _uiState.update {
                it.copy(
                    selectedServerIndex = nextIdx,
                    failedServerIndices = updatedFailed,
                    fallbackNotice = "$failedName failed${reason?.let { r -> " ($r)" } ?: ""} — switched to ${nextServer.name}.",
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    failedServerIndices = updatedFailed,
                    fallbackNotice = "All backup servers failed to respond. Tap Reload or try another audio track.",
                )
            }
        }
    }

    fun switchToNativeSource(index: Int = 0) {
        val sources = _uiState.value.stream?.sources.orEmpty()
        if (index in sources.indices) {
            preferredServerByAudio[_uiState.value.audio] = "native"
            _uiState.update {
                it.copy(
                    useNativeSource = true,
                    selectedSourceIndex = index,
                    failedSourceIndices = it.failedSourceIndices - index,
                    errorMessage = null,
                    fallbackNotice = null,
                )
            }
        }
    }

    fun updateEpisodeSearch(query: String) {
        _uiState.update { it.copy(episodeSearch = query) }
    }

    fun retryStream(forceRefresh: Boolean = true) {
        val state = _uiState.value
        if (forceRefresh) {
            streamCache.remove("${state.currentEpisode}:${state.audio}")
        }
        _uiState.update {
            it.copy(
                failedSourceIndices = emptySet(),
                failedServerIndices = emptySet(),
                fallbackNotice = null,
            )
        }
        loadEpisodeStream(state.currentEpisode, state.audio)
    }

    fun savePosition(positionMs: Long, durationMs: Long = 0L) {
        val state = _uiState.value
        val item = state.detail?.item
        viewModelScope.launch {
            libraryRepository.recordWatchProgress(
                mediaKey = mediaKey,
                episode = state.currentEpisode,
                positionMs = positionMs,
                audio = state.audio,
                markWatched = true,
                title = item?.titleEnglish ?: item?.titleRomaji,
                coverUrl = item?.coverUrl,
                totalEpisodes = state.totalEpisodes,
                durationMs = durationMs,
            )
        }
    }

    private fun loadEpisodeStream(
        episode: Int,
        audio: String,
        initialSavedProgress: WatchProgressEntity? = null,
        revertToAudioOnUnavailable: String? = null,
    ) {
        val detail = _uiState.value.detail ?: return
        val item = detail.item
        val streamId = item.streamTargetId
        if (streamId == null) {
            _uiState.update {
                it.copy(
                    isLoadingStream = false,
                    errorMessage = "Streaming ID unavailable for this title.",
                )
            }
            return
        }
        val saved = initialSavedProgress ?: watchProgress.value
        val savedEpPos = saved?.positionForEpisode(episode)
        val resumeMs = if (savedEpPos != null &&
            savedEpPos.positionMs > 10_000L &&
            (savedEpPos.durationMs <= 0L || savedEpPos.progressFraction < 0.94f)
        ) {
            savedEpPos.positionMs
        } else {
            0L
        }
        val cacheKey = "$episode:$audio"
        val cachedPayload = streamCache[cacheKey]
        if (cachedPayload != null) {
            streamJob?.cancel()
            _uiState.update { it.copy(resumePositionMs = resumeMs) }
            applyResolvedPayload(cachedPayload, episode, audio, resumeMs, item.titleEnglish ?: item.titleRomaji, item.coverUrl)
            return
        }

        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingStream = true,
                    errorMessage = null,
                    fallbackNotice = null,
                    resumePositionMs = resumeMs,
                )
            }
            mediaRepository.loadStream(
                streamId = streamId,
                episode = episode,
                audio = audio,
                anilistId = item.anilistId,
                title = item.titleEnglish ?: item.titleRomaji,
                romaji = item.titleRomaji,
                type = item.format ?: item.type,
                country = item.countryOfOrigin,
                year = item.releaseYear,
            ).onSuccess { payload ->
                val hasPlayable = payload.sources.isNotEmpty() || payload.servers.isNotEmpty()
                if (hasPlayable) {
                    streamCache[cacheKey] = payload
                    applyResolvedPayload(
                        payload = payload,
                        episode = episode,
                        audio = audio,
                        resumeMs = resumeMs,
                        title = item.titleEnglish ?: item.titleRomaji,
                        coverUrl = item.coverUrl,
                    )
                } else if (revertToAudioOnUnavailable != null && audio == "hi") {
                    revertHindiUnavailable(
                        revertAudio = revertToAudioOnUnavailable,
                        episode = episode,
                        detailMessage = payload.errorMessage,
                    )
                } else {
                    applyResolvedPayload(
                        payload = payload,
                        episode = episode,
                        audio = audio,
                        resumeMs = resumeMs,
                        title = item.titleEnglish ?: item.titleRomaji,
                        coverUrl = item.coverUrl,
                    )
                }
            }.onFailure { err ->
                if (revertToAudioOnUnavailable != null && audio == "hi") {
                    revertHindiUnavailable(
                        revertAudio = revertToAudioOnUnavailable,
                        episode = episode,
                        detailMessage = "This anime does not have a Hindi DUB available yet.",
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingStream = false,
                            errorMessage = err.localizedMessage ?: "Could not load episode servers.",
                        )
                    }
                }
            }
        }
    }

    private fun revertHindiUnavailable(
        revertAudio: String,
        episode: Int,
        detailMessage: String?,
    ) {
        val prevCached = streamCache["$episode:$revertAudio"]
        val cleanMsg = detailMessage?.takeIf {
            it.isNotBlank() && !it.contains("busy", ignoreCase = true)
        } ?: "This anime does not have a Hindi DUB available yet."
        _uiState.update {
            it.copy(
                audio = revertAudio,
                isLoadingStream = false,
                stream = prevCached ?: it.stream,
                errorMessage = null,
                unavailablePopup = AudioUnavailablePopup(
                    requestedAudio = "hi",
                    title = "Hindi DUB Not Available",
                    message = cleanMsg,
                ),
            )
        }
    }

    private fun applyResolvedPayload(
        payload: StreamPayload,
        episode: Int,
        audio: String,
        resumeMs: Long,
        title: String?,
        coverUrl: String?,
    ) {
        val hasNative = payload.sources.isNotEmpty()
        val hasServers = payload.servers.isNotEmpty()
        val preferredChoice = preferredServerByAudio[audio]
        val preferredServerIdx = if (preferredChoice != null && preferredChoice != "native") {
            payload.servers.indexOfFirst { it.name.equals(preferredChoice, ignoreCase = true) }
        } else {
            -1
        }

        val useNative = when {
            preferredChoice == "native" && hasNative -> true
            preferredServerIdx >= 0 -> false
            else -> hasNative
        }
        val selectedSrvIdx = if (preferredServerIdx >= 0) preferredServerIdx else 0

        val audioLabel = when (audio) {
            "dub" -> "English DUB"
            "hi" -> "Hindi DUB"
            else -> "SUB"
        }
        val emptyError = if (!hasNative && !hasServers) {
            payload.errorMessage
                ?: "$audioLabel is not available for Episode $episode yet. Try switching to SUB or another server."
        } else {
            null
        }

        _uiState.update {
            it.copy(
                stream = payload,
                isLoadingStream = false,
                useNativeSource = useNative,
                selectedSourceIndex = 0,
                selectedServerIndex = selectedSrvIdx,
                failedSourceIndices = emptySet(),
                failedServerIndices = emptySet(),
                errorMessage = emptyError,
            )
        }

        if (hasNative || hasServers) {
            val totalEps = _uiState.value.totalEpisodes
            viewModelScope.launch {
                libraryRepository.recordWatchProgress(
                    mediaKey = mediaKey,
                    episode = episode,
                    positionMs = resumeMs,
                    audio = audio,
                    markWatched = true,
                    title = title,
                    coverUrl = coverUrl,
                    totalEpisodes = totalEps,
                )
            }
        }
    }

    class Factory(
        private val mediaKey: String,
        private val initialEpisode: Int,
        private val mediaRepository: MediaRepository,
        private val libraryRepository: LibraryRepository,
        private val preferencesStore: UserPreferencesStore? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            WatchViewModel(mediaKey, initialEpisode, mediaRepository, libraryRepository, preferencesStore) as T
    }
}
