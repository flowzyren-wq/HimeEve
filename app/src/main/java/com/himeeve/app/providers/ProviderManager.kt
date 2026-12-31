package com.himeeve.app.providers

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.OpenVideoRepository
import com.himeeve.app.utils.ContentDeduplicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Central modular router coordinating all ZERO-ARCHIVE.ORG playable provider adapters.
 *
 * Active backends:
 * - [CuratedCatalogAdapter] (`video.blender.org` + `commons.wikimedia.org` curated flagship)
 * - [OpenVideoRepository] (`video.blender.org` PeerTube HLS)
 * - [LocScreeningRoomAdapter] (`www.loc.gov` National Screening Room HD MP4)
 * - [WikimediaCommonsAdapter] (`commons.wikimedia.org` PD WebM cinema)
 * - [IptvOrgAdapter] (`iptv-org.github.io` free-to-air live HTTPS HLS TV)
 * - [CustomJsonProviderAdapter] (pluggable external JSON feeds via remote `manifest.json`)
 *
 * Archive.org is strictly excluded from all routes, search, and fallbacks.
 */
object ProviderManager {

    private val openVideo = OpenVideoRepository()

    private val resolvedSourcesCache =
        com.himeeve.app.network.HimeEveHttpClient.TtlCache<Int, List<Source>>(
            maxEntries = 160,
            ttlMs = 20L * 60 * 1000L
        )
    private val unavailableIdsCache =
        com.himeeve.app.network.HimeEveHttpClient.TtlCache<Int, Boolean>(
            maxEntries = 200,
            ttlMs = 30L * 60 * 1000L
        )

    private const val CIRCUIT_FAILURE_THRESHOLD = 2
    private const val CIRCUIT_COOLDOWN_MS = 5L * 60 * 1000L

    private data class CircuitState(
        val consecutiveFailures: Int = 0,
        val openUntilMs: Long = 0L
    )

    private val circuitStates = java.util.concurrent.ConcurrentHashMap<String, CircuitState>()

    fun isCircuitOpen(providerKey: String): Boolean {
        val state = circuitStates[providerKey] ?: return false
        val now = System.currentTimeMillis()
        if (state.openUntilMs > now) return true
        if (state.openUntilMs > 0L) {
            circuitStates.remove(providerKey)
        }
        return false
    }

    fun recordProviderSuccess(providerKey: String) {
        circuitStates.remove(providerKey)
    }

    fun recordProviderFailure(providerKey: String) {
        circuitStates.compute(providerKey) { _, prev ->
            val nextFailures = (prev?.consecutiveFailures ?: 0) + 1
            if (nextFailures >= CIRCUIT_FAILURE_THRESHOLD) {
                CircuitState(
                    consecutiveFailures = nextFailures,
                    openUntilMs = System.currentTimeMillis() + CIRCUIT_COOLDOWN_MS
                )
            } else {
                CircuitState(consecutiveFailures = nextFailures, openUntilMs = 0L)
            }
        }
    }

    fun resetCircuitBreakers() {
        circuitStates.clear()
    }

    fun markUnavailable(numericId: Int) {
        if (numericId > 0) {
            resolvedSourcesCache.remove(numericId)
            unavailableIdsCache.put(numericId, true)
        }
    }

    fun isMarkedUnavailable(numericId: Int): Boolean =
        numericId > 0 && (unavailableIdsCache.get(numericId) == true)

    private val registeredAdapters: List<ProviderAdapter> = listOf(
        CuratedCatalogAdapter,
        IptvOrgAdapter,
        CustomJsonProviderAdapter,
        OploverzAdapter,
        SamehadakuAdapter,
        AnoboyAdapter,
        BackendCatalogAdapter,
        VidPrimeAdapter,
        AnirakuAdapter,
        DonghuaAdapter,
        NimegamiWinbuAdapter,
        PlutoVodAdapter,
        DailymotionAdapter,
        DonghubAnimekompiAdapter
    )

    fun ownsId(numericId: Int): Boolean =
        registeredAdapters.any { it.ownsId(numericId) } ||
            OpenVideoRepository.isOpenVideoId(numericId)

    fun providerNameForId(numericId: Int): String? =
        registeredAdapters.firstOrNull { it.ownsId(numericId) }?.sourceType

    suspend fun resolveSources(numericId: Int, fallbackTitle: String = ""): List<Source> {
        if (isMarkedUnavailable(numericId)) return emptyList()
        resolvedSourcesCache.get(numericId)?.takeIf { it.isNotEmpty() }?.let { return it }

        registeredAdapters.firstOrNull { it.ownsId(numericId) }?.let { adapter ->
            if (!isCircuitOpen(adapter.sourceType)) {
                val found = runCatching { adapter.resolveSources(numericId) }.getOrNull()
                if (!found.isNullOrEmpty()) {
                    recordProviderSuccess(adapter.sourceType)
                    resolvedSourcesCache.put(numericId, found)
                    return found
                } else {
                    recordProviderFailure(adapter.sourceType)
                }
            }
        }
        if (OpenVideoRepository.isOpenVideoId(numericId)) {
            val found = openVideo.resolvePlayableSources(numericId)
            if (found.isNotEmpty()) {
                resolvedSourcesCache.put(numericId, found)
                return found
            }
        }
        val cleanFallback = fallbackTitle.trim()
        if (cleanFallback.length >= 2) {
            val recovered = recoverSourcesByTitle(numericId, cleanFallback)
            if (recovered.isNotEmpty()) {
                resolvedSourcesCache.put(numericId, recovered)
                return recovered
            }
        }
        return emptyList()
    }

    fun clearCachedSources(numericId: Int) {
        if (numericId > 0) {
            resolvedSourcesCache.remove(numericId)
            unavailableIdsCache.remove(numericId)
        }
    }

    suspend fun resolveEpisodeWithFallback(
        episodeId: Int,
        seriesTitle: String = "",
        episodeNumber: Int = 1
    ): List<Source> {
        val primary = resolveSources(episodeId)
        if (primary.isNotEmpty()) return primary

        val cleanTitle = seriesTitle
            .replace(Regex("\\(\\s*(18|19|20)\\d{2}\\s*\\)"), "")
            .replace(Regex("\\[.*?\\]"), "")
            .trim()
        if (cleanTitle.length < 2) return emptyList()

        val failedProvider = providerNameForId(episodeId)
        val variants = buildList {
            add(cleanTitle)
            val stripped = cleanTitle
                .replace(Regex("\\b(?:Part|Cour|Season|Musim|S)\\s*\\d+\\b", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (stripped.length >= 2 && stripped != cleanTitle) add(stripped)
        }

        val seasonsRepo = com.himeeve.app.repository.SeasonsRepository()
        for (q in variants) {
            val hits = runCatching { searchAll(q) }.getOrDefault(emptyList())
                .filter { it.type == "serie" }
                .sortedBy { if (providerNameForId(it.id) == failedProvider) 1 else 0 }
            for (hit in hits.take(4)) {
                if (providerNameForId(hit.id) == failedProvider && hit.id == episodeId) continue
                val seasons = runCatching { seasonsRepo.getSeasonsStrict(hit.id) }.getOrDefault(emptyList())
                val eps = seasons.flatMap { it.episodes }
                if (eps.isEmpty()) continue
                val targetEp = eps.firstOrNull { ep ->
                    Regex("\\b0*${episodeNumber}\\b").containsMatchIn(ep.title)
                } ?: eps.getOrNull((episodeNumber - 1).coerceIn(0, eps.lastIndex))
                    ?: continue
                val direct = targetEp.sources.filter {
                    com.himeeve.app.repository.SeasonsRepository.isDirectPlayableVideoUrl(it.url)
                }
                if (direct.isNotEmpty()) {
                    resolvedSourcesCache.put(episodeId, direct)
                    return direct
                }
                if (ownsId(targetEp.id)) {
                    val resolved = runCatching { resolveSources(targetEp.id) }.getOrDefault(emptyList())
                    if (resolved.isNotEmpty()) {
                        resolvedSourcesCache.put(episodeId, resolved)
                        return resolved
                    }
                }
            }
        }
        return emptyList()
    }

    private suspend fun recoverSourcesByTitle(numericId: Int, title: String): List<Source> {
        val adapter = registeredAdapters.firstOrNull { it.ownsId(numericId) }
        if (adapter != null) {
            val hits = runCatching {
                adapter.search(
                    ProviderConfig(displayName = adapter.sourceType, value = adapter.sourceType, type = "all", sourceType = adapter.sourceType),
                    title
                )
            }.getOrDefault(emptyList())
            val exact = hits.firstOrNull { it.id == numericId } ?: hits.firstOrNull()
            if (exact != null) {
                if (exact.sources.isNotEmpty()) return exact.sources
                val resolved = runCatching { adapter.resolveSources(exact.id) }.getOrDefault(emptyList())
                if (resolved.isNotEmpty()) return resolved
            }
        }
        val fallbackHits = runCatching { searchAll(title) }.getOrDefault(emptyList())
        for (hit in fallbackHits.take(3)) {
            if (hit.sources.isNotEmpty()) return hit.sources
            val resolved = runCatching {
                registeredAdapters.firstOrNull { it.ownsId(hit.id) }?.resolveSources(hit.id)
            }.getOrNull().orEmpty()
            if (resolved.isNotEmpty()) return resolved
        }
        return emptyList()
    }

    suspend fun fetchFromConfig(
        config: ProviderConfig,
        page: Int,
        category: String,
        badge: Genre
    ): List<Movie> = runCatching {
        if (config.sourceType == "archive_org" || config.baseUrl.contains("archive.org", ignoreCase = true)) {
            return@runCatching emptyList()
        }
        val normalizedType = when (config.sourceType) {
            "anoboy" -> "anoboy_api"
            "samehadaku" -> "samehadaku_api"
            "donghub", "animekompi" -> "donghub_kompi"
            else -> config.sourceType
        }
        registeredAdapters.firstOrNull { it.sourceType == normalizedType }?.let { adapter ->
            return@runCatching adapter.fetchCatalog(config, page, category)
        }
        when (config.sourceType) {
            "peertube_channel" -> if (config.origin.isNotBlank() && config.channel.isNotBlank() && page == 0) {
                openVideo.fetchPeerTubeChannel(config.origin, config.channel, count = 16)
            } else emptyList()
            else -> emptyList()
        }
    }.getOrDefault(emptyList())

    private data class SearchTask(
        val key: String,
        val timeoutMs: Long,
        val block: suspend () -> List<Movie>
    )

    /**
     * Streams search results progressively as fastest providers respond (Curated / Backend / Pluto /
     * Dailymotion / Samehadaku / Aniraku / etc.), enforcing a hard 3.3s cap and per-provider circuit
     * breakers so slow or stalled providers never block fast results.
     */
    fun searchStreaming(query: String): Flow<List<Movie>> = channelFlow {
        val clean = query.trim()
        if (clean.length < 2) {
            send(emptyList())
            return@channelFlow
        }

        val tasks: List<SearchTask> = buildList {
            // Instant / Local in-memory providers
            add(SearchTask("curated_catalog", 900L) {
                CuratedCatalogAdapter.search(
                    ProviderConfig(displayName = "Curated", value = "curated", type = "all", sourceType = "curated_catalog"),
                    clean
                )
            })
            add(SearchTask("iptv_org", 900L) {
                IptvOrgAdapter.search(
                    ProviderConfig(displayName = "IPTV", value = "iptv", type = "film", sourceType = "iptv_org"),
                    clean
                )
            })
            // Fast centralized Cloudflare Worker catalog
            add(SearchTask("backend_catalog", 2_500L) { BackendCatalogAdapter.search(clean) })
            // Oploverz (1,000+ series index + direct filedon/blogger MP4)
            add(SearchTask("oploverz", 3_000L) { OploverzAdapter.search(clean) })
            // VOD & Tokusatsu adapters
            add(SearchTask("pluto_vod", 3_000L) { PlutoVodAdapter.search(clean) })
            add(SearchTask("dailymotion", 3_000L) { DailymotionAdapter.search(clean) })
            add(SearchTask("vidprime", 3_000L) { VidPrimeAdapter.search(clean) })
            // Anime / Donghua / Sub-Indo adapters
            add(SearchTask("aniraku", 4_600L) { AnirakuAdapter.search(clean) })
            add(SearchTask("samehadaku_api", 4_600L) { SamehadakuAdapter.search(clean) })
            add(SearchTask("donghub_kompi", 3_200L) { DonghubAnimekompiAdapter.search(clean) })
            add(SearchTask("donghua", 3_000L) { DonghuaAdapter.search(clean) })
            add(SearchTask("nimegami_winbu", 3_000L) { NimegamiWinbuAdapter.search(clean) })
            add(SearchTask("anoboy_api", 3_000L) { AnoboyAdapter.search(clean) })
            ProviderRegistry.getCachedBySourceType("custom_json").forEach { cfg ->
                add(SearchTask("custom_json_${cfg.value}", 2_800L) { CustomJsonProviderAdapter.search(cfg, clean) })
            }
        }

        val mutex = Mutex()
        val accumulated = mutableListOf<Movie>()
        val notifyChannel = Channel<Unit>(Channel.CONFLATED)

        val emitterJob = launch {
            for (ignored in notifyChannel) {
                val snapshot = mutex.withLock {
                    ContentDeduplicator.deduplicate(accumulated)
                }
                send(snapshot)
            }
        }

        val fanoutJob = launch {
            tasks.filter { !isCircuitOpen(it.key) }.forEach { task ->
                launch {
                    var timedOutOrFailed = false
                    val found = withTimeoutOrNull(task.timeoutMs) {
                        runCatching { task.block() }
                            .onFailure { timedOutOrFailed = true }
                            .getOrDefault(emptyList())
                    }
                    if (found == null || timedOutOrFailed) {
                        recordProviderFailure(task.key)
                    } else {
                        recordProviderSuccess(task.key)
                    }
                    val valid = found.orEmpty().filter {
                        !isMarkedUnavailable(it.id) &&
                            com.himeeve.app.utils.StreamingContentFilter.isValidStreamingMovie(it)
                    }
                    if (valid.isNotEmpty()) {
                        mutex.withLock { accumulated.addAll(valid) }
                        notifyChannel.trySend(Unit)
                    }
                }
            }
        }
        withTimeoutOrNull(4_800L) {
            fanoutJob.join()
        }
        fanoutJob.cancel()

        notifyChannel.close()
        emitterJob.join()

        val finalSnapshot = mutex.withLock {
            ContentDeduplicator.deduplicate(accumulated)
        }
        send(finalSnapshot)
    }.flowOn(Dispatchers.IO)

    suspend fun searchAll(query: String): List<Movie> =
        searchStreaming(query).lastOrNull().orEmpty()
}
