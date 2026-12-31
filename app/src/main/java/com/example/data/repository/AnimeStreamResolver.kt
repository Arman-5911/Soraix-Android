package com.example.data.repository

import com.example.data.model.DubAvailabilityInfo
import com.example.data.model.StreamCaption
import com.example.data.model.StreamPayload
import com.example.data.model.StreamServer
import com.example.data.model.StreamSource
import com.example.data.remote.SoraiXApi
import com.example.data.remote.resolveSoraiXUrl
import com.example.data.remote.toDomain
import kotlinx.coroutines.delay
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

/**
 * Resolves anime video streams across SUB, English DUB, and Hindi DUB tracks
 * with strict per-language server isolation, multi-ID fallback (MAL ID -> AniList ID),
 * Cloudflare-avoidant server ranking, transient busy retry, and subtitle fallback.
 */
class AnimeStreamResolver(
    private val soraiXApi: SoraiXApi,
    private val dubEpisodeProbe: (suspend (malId: Int, episode: Int) -> Boolean?)? = null,
) {
    private val dubAvailabilityCache = ConcurrentHashMap<String, DubAvailabilityInfo>()

    suspend fun checkDubAvailability(
        primaryStreamId: Int,
        anilistId: Int? = null,
        totalSubEpisodes: Int,
        metadataDubEpisodes: Int? = null,
        title: String? = null,
        romaji: String? = null,
        type: String? = null,
        country: String? = null,
        year: Int? = null,
    ): DubAvailabilityInfo {
        val safeTotal = totalSubEpisodes.coerceAtLeast(1)
        val cacheKey = "$primaryStreamId:$safeTotal"
        dubAvailabilityCache[cacheKey]?.let { return it }

        val computed = computeDubAvailability(
            primaryStreamId = primaryStreamId,
            anilistId = anilistId,
            safeTotal = safeTotal,
            metadataDubEpisodes = metadataDubEpisodes,
            title = title,
            romaji = romaji,
            type = type,
            country = country,
            year = year,
        )
        if (computed.checkedFromSource) {
            dubAvailabilityCache[cacheKey] = computed
        }
        return computed
    }

    private suspend fun computeDubAvailability(
        primaryStreamId: Int,
        anilistId: Int?,
        safeTotal: Int,
        metadataDubEpisodes: Int?,
        title: String?,
        romaji: String?,
        type: String?,
        country: String?,
        year: Int?,
    ): DubAvailabilityInfo {
        if (metadataDubEpisodes != null) {
            if (metadataDubEpisodes <= 0) {
                return DubAvailabilityInfo(hasEnglishDub = false, dubEpisodeCount = 0)
            }
            val capped = metadataDubEpisodes.coerceAtMost(safeTotal)
            return DubAvailabilityInfo(
                hasEnglishDub = true,
                dubEpisodeCount = capped,
                isOngoingDub = capped < safeTotal,
            )
        }

        val probe = dubEpisodeProbe
        if (primaryStreamId <= 0 || probe == null) {
            return DubAvailabilityInfo(
                hasEnglishDub = true,
                dubEpisodeCount = safeTotal,
                isOngoingDub = false,
                checkedFromSource = false,
            )
        }

        val ep1Probed = runCatching { probe(primaryStreamId, 1) }.getOrNull()
        if (ep1Probed == false) {
            // Double-check if SoraiX Native English HLS has episode 1 directly
            val hasNativeDub = runCatching {
                soraiXApi.getStream(
                    streamId = primaryStreamId,
                    episode = 1,
                    language = "dub",
                    anilistId = anilistId,
                    title = title?.take(140),
                    romaji = romaji?.take(140),
                    type = type?.take(20),
                    country = country?.take(4),
                    year = year,
                ).media?.sources.orEmpty().any { !it.url.isNullOrBlank() }
            }.getOrDefault(false)

            return if (hasNativeDub) {
                DubAvailabilityInfo(
                    hasEnglishDub = true,
                    dubEpisodeCount = safeTotal,
                    isOngoingDub = false,
                )
            } else {
                DubAvailabilityInfo(
                    hasEnglishDub = false,
                    dubEpisodeCount = 0,
                    isOngoingDub = false,
                )
            }
        }

        if (ep1Probed == null) {
            return DubAvailabilityInfo(
                hasEnglishDub = true,
                dubEpisodeCount = safeTotal,
                isOngoingDub = false,
                checkedFromSource = false,
            )
        }

        if (safeTotal <= 1) {
            return DubAvailabilityInfo(
                hasEnglishDub = true,
                dubEpisodeCount = 1,
                isOngoingDub = false,
            )
        }

        val latestProbed = runCatching { probe(primaryStreamId, safeTotal) }.getOrNull()
        return when (latestProbed) {
            true -> DubAvailabilityInfo(
                hasEnglishDub = true,
                dubEpisodeCount = safeTotal,
                isOngoingDub = false,
            )
            false -> {
                // Ongoing dub: binary search highest dubbed episode between 1 and (safeTotal - 1)
                var low = 1
                var high = safeTotal - 1
                var best = 1
                while (low <= high) {
                    val mid = (low + high) / 2
                    when (runCatching { probe(primaryStreamId, mid) }.getOrNull()) {
                        true -> {
                            best = mid
                            low = mid + 1
                        }
                        false -> {
                            high = mid - 1
                        }
                        null -> {
                            best = maxOf(best, low - 1).coerceAtLeast(1)
                            break
                        }
                    }
                }
                DubAvailabilityInfo(
                    hasEnglishDub = true,
                    dubEpisodeCount = best,
                    isOngoingDub = best < safeTotal,
                )
            }
            null -> DubAvailabilityInfo(
                hasEnglishDub = true,
                dubEpisodeCount = safeTotal,
                isOngoingDub = false,
                checkedFromSource = false,
            )
        }
    }
    suspend fun resolveStream(
        primaryStreamId: Int,
        episode: Int,
        audio: String,
        anilistId: Int? = null,
        title: String? = null,
        romaji: String? = null,
        type: String? = null,
        country: String? = null,
        year: Int? = null,
    ): StreamPayload {
        val normalizedLang = normalizeAudio(audio)
        val candidateIds = buildList {
            if (primaryStreamId > 0) add(primaryStreamId)
            if (anilistId != null && anilistId > 0 && anilistId != primaryStreamId) {
                add(anilistId)
            }
        }

        var lastError: Throwable? = null
        var bestPayload: StreamPayload? = null

        for (candidateId in candidateIds) {
            var attemptIndex = 0
            while (attemptIndex < 2) {
                val attempt = runCatching {
                    soraiXApi.getStream(
                        streamId = candidateId,
                        episode = episode,
                        language = normalizedLang,
                        anilistId = anilistId,
                        title = title?.take(140),
                        romaji = romaji?.take(140),
                        type = type?.take(20),
                        country = country?.take(4),
                        year = year,
                    ).toDomain(requestedAudio = normalizedLang, fallbackEp = episode)
                }

                var shouldRetryBusy = false
                attempt.onSuccess { rawPayload ->
                    val filtered = rankAndFilterForAudio(rawPayload, normalizedLang)
                    if (bestPayload == null ||
                        (filtered.errorMessage != null && bestPayload?.errorMessage == null)
                    ) {
                        bestPayload = filtered
                    }
                    if (filtered.sources.isNotEmpty() || filtered.servers.isNotEmpty()) {
                        return attachFallbackCaptionsIfNeeded(
                            payload = filtered,
                            streamId = candidateId,
                            episode = episode,
                            language = normalizedLang,
                        )
                    }
                    val errText = filtered.errorMessage.orEmpty().lowercase()
                    if (attemptIndex == 0 && (errText.contains("busy") || errText.contains("try again"))) {
                        shouldRetryBusy = true
                    }
                }.onFailure { err ->
                    lastError = err
                }

                if (shouldRetryBusy) {
                    attemptIndex++
                    delay(550L)
                } else {
                    break
                }
            }
        }

        bestPayload?.let { return it }
        throw (lastError ?: IllegalStateException("No streaming sources found for episode $episode."))
    }

    private suspend fun attachFallbackCaptionsIfNeeded(
        payload: StreamPayload,
        streamId: Int,
        episode: Int,
        language: String,
    ): StreamPayload {
        if (payload.sources.isEmpty() || payload.captions.isNotEmpty() || language == "hi") {
            return payload
        }
        val extraCaptions = runCatching {
            soraiXApi.getSubtitles(streamId = streamId, episode = episode, external = 1)
                .captions.orEmpty()
                .mapNotNull { cap ->
                    val resolvedUrl = resolveSoraiXUrl(cap.url)
                    val vtt = cap.vtt?.takeIf { it.isNotBlank() }
                    if (resolvedUrl == null && vtt == null) return@mapNotNull null
                    StreamCaption(
                        url = resolvedUrl,
                        vtt = vtt,
                        language = cap.language,
                        label = cap.label,
                    )
                }
        }.getOrDefault(emptyList())

        return if (extraCaptions.isNotEmpty()) {
            payload.copy(captions = extraCaptions)
        } else {
            payload
        }
    }

    companion object {
        fun normalizeAudio(audio: String?): String =
            when (audio?.trim()?.lowercase()) {
                "dub", "english", "eng", "en" -> "dub"
                "hi", "hindi", "hin" -> "hi"
                else -> "sub"
            }

        fun rankAndDeduplicate(payload: StreamPayload): StreamPayload =
            rankAndFilterForAudio(payload, normalizeAudio(payload.audio))

        fun rankAndFilterForAudio(
            payload: StreamPayload,
            requestedAudio: String,
        ): StreamPayload {
            val lang = normalizeAudio(requestedAudio)
            val validSources = payload.sources
                .filter { it.url.isNotBlank() }
                .distinctBy { it.url }

            val matchingSources = validSources.filter { src ->
                val srcAudio = src.audio?.let(::normalizeAudio)
                srcAudio == null || srcAudio == lang
            }.ifEmpty { validSources }

            val rankedSources = matchingSources.sortedWith(
                compareBy<StreamSource> { sourcePriority(it) }
                    .thenByDescending { parseQualityScore(it.quality) },
            )

            val validServers = payload.servers
                .filter { it.url.isNotBlank() }
                .distinctBy { it.url }

            val matchingServers = filterServersByAudio(validServers, lang)
            val rankedServers = matchingServers.sortedBy { serverPriority(it, lang) }

            return payload.copy(
                audio = lang,
                sources = rankedSources,
                servers = rankedServers,
            )
        }

        private fun filterServersByAudio(
            servers: List<StreamServer>,
            lang: String,
        ): List<StreamServer> {
            if (servers.isEmpty()) return emptyList()
            return when (lang) {
                "sub" -> {
                    val dedicatedSub = servers.filter { srv ->
                        val n = srv.name.lowercase()
                        val u = srv.url.lowercase()
                        val isMultiAudio = n.contains("multi-audio") || n.contains("multi audio")
                        val isExplicitDub = n.contains("english dub") || n.contains("hindi") ||
                            u.endsWith("/dub") || u.contains("dub=1") || u.contains("dub=true")
                        !isMultiAudio && !isExplicitDub
                    }
                    dedicatedSub.ifEmpty { servers }
                }
                "dub" -> {
                    val dedicatedDub = servers.filter { srv ->
                        val n = srv.name.lowercase()
                        val u = srv.url.lowercase()
                        val isExplicitSubOnly = (n.contains("· sub") || n.endsWith(" sub") || u.endsWith("/sub")) &&
                            !n.contains("dub")
                        val isHindiOnly = n.contains("hindi") && !n.contains("multi-audio")
                        !isExplicitSubOnly && !isHindiOnly
                    }
                    dedicatedDub.ifEmpty { servers }
                }
                "hi" -> {
                    val hindiCompatible = servers.filter { srv ->
                        val n = srv.name.lowercase()
                        val u = srv.url.lowercase()
                        n.contains("hindi") || n.contains("hi/") || n.contains("(hi") ||
                            n.contains("multi-audio") || n.contains("multi audio") ||
                            u.contains("ravok") || u.contains("/hi")
                    }
                    hindiCompatible.ifEmpty { servers }
                }
                else -> servers
            }
        }

        private fun sourcePriority(source: StreamSource): Int {
            val isHls = source.type.equals("hls", ignoreCase = true) ||
                source.url.contains(".m3u8", ignoreCase = true)
            return if (isHls) 0 else 1
        }

        private fun parseQualityScore(quality: String?): Int {
            val digits = quality?.let { Regex("(\\d+)").find(it)?.groupValues?.getOrNull(1)?.toIntOrNull() }
            return digits ?: 720
        }

        /**
         * Orders embed backup servers by Android WebView reliability:
         * non-Cloudflare direct-playing embeds first (MegaPlay, VidNest, VidLink, Videasy, VidRift),
         * heavier or Cloudflare-challenged players (Ani.pm) as later backups, and Multi-Audio matched to audio.
         */
        private fun serverPriority(server: StreamServer, lang: String): Int {
            val lowerUrl = server.url.lowercase()
            val host = runCatching { URI(server.url).host?.lowercase().orEmpty() }.getOrDefault("")
            val name = server.name.lowercase()
            val isRavok = host.contains("ravok") || lowerUrl.contains("ravok") || name.contains("ravok")
            if (lang == "hi") {
                return when {
                    isRavok -> 0
                    name.contains("hindi") || name.contains("hi/") || name.contains("(hi") -> 1
                    else -> 2
                }
            }
            return when {
                host.contains("megaplay") -> 0
                host.contains("vidnest") && !name.contains("animepahe") -> 1
                host.contains("vidlink") -> 2
                host.contains("videasy") -> 3
                host.contains("vidrift.net") -> 4
                host.contains("vidnest") -> 5
                host.contains("vidrift.in") -> 6
                host.contains("zokoanime") -> 7
                host.contains("ani.pm") -> 8
                isRavok -> 9
                else -> 10
            }
        }
    }
}
