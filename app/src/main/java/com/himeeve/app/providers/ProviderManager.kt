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

    fun markUnavailable(numericId: Int) {
        if (numericId > 0) {
            resolvedSourcesCache.get(numericId)?.let { /* keep or evict */ }
            unavailableIdsCache.put(numericId, true)
        }
    }

    fun isMarkedUnavailable(numericId: Int): Boolean =
        numericId > 0 && (unavailableIdsCache.get(numericId) == true)

    private val registeredAdapters: List<ProviderAdapter> = listOf(
        CuratedCatalogAdapter,
        LocScreeningRoomAdapter,
        WikimediaCommonsAdapter,
        IptvOrgAdapter,
        CustomJsonProviderAdapter,
        SamehadakuAdapter,
        AnoboyAdapter,
        BackendCatalogAdapter,
        VidPrimeAdapter,
        AnirakuAdapter,
        DonghuaAdapter,
        NimegamiWinbuAdapter,
        PlutoVodAdapter,
        DailymotionAdapter,
        PeerTubeFederatedAdapter,
        DonghubAnimekompiAdapter
    )

    fun ownsId(numericId: Int): Boolean =
        registeredAdapters.any { it.ownsId(numericId) } ||
            OpenVideoRepository.isOpenVideoId(numericId)

    suspend fun resolveSources(numericId: Int): List<Source> {
        if (isMarkedUnavailable(numericId)) return emptyList()
        resolvedSourcesCache.get(numericId)?.takeIf { it.isNotEmpty() }?.let { return it }

        registeredAdapters.firstOrNull { it.ownsId(numericId) }?.let { adapter ->
            val found = adapter.resolveSources(numericId)
            if (found.isNotEmpty()) {
                resolvedSourcesCache.put(numericId, found)
                return found
            }
        }
        if (OpenVideoRepository.isOpenVideoId(numericId)) {
            val found = openVideo.resolvePlayableSources(numericId)
            if (found.isNotEmpty()) {
                resolvedSourcesCache.put(numericId, found)
                return found
            }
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

    /**
     * Streams search results progressively as fastest providers respond (Curated / Backend / Pluto /
     * Dailymotion / AnimeGG / Samehadaku / VidPrime / etc.), enforcing strict per-provider timeouts
     * so slow or stalled providers never block fast results.
     */
    fun searchStreaming(query: String): Flow<List<Movie>> = channelFlow {
        val clean = query.trim()
        if (clean.length < 2) {
            send(emptyList())
            return@channelFlow
        }

        val tasks: List<Pair<Long, suspend () -> List<Movie>>> = buildList {
            // Instant / Local in-memory providers
            add(1_500L to {
                CuratedCatalogAdapter.search(
                    ProviderConfig(displayName = "Curated", value = "curated", type = "all", sourceType = "curated_catalog"),
                    clean
                )
            })
            add(1_500L to {
                IptvOrgAdapter.search(
                    ProviderConfig(displayName = "IPTV", value = "iptv", type = "film", sourceType = "iptv_org"),
                    clean
                )
            })
            // Fast centralized Cloudflare Worker catalog
            add(4_500L to { BackendCatalogAdapter.search(clean) })
            // Open / VOD / Federated adapters
            add(4_500L to {
                val needle = clean.lowercase()
                openVideo.fetchBlenderOpenMovies(25).filter {
                    it.title.lowercase().contains(needle) ||
                        it.description.lowercase().contains(needle) ||
                        needle == "blender" || needle == "anime" || needle == "animasi"
                }
            })
            add(5_500L to { PlutoVodAdapter.search(clean) })
            add(5_500L to { DailymotionAdapter.search(clean) })
            add(5_500L to { PeerTubeFederatedAdapter.search(clean) })
            add(5_500L to { VidPrimeAdapter.search(clean) })
            // Anime / Donghua / Sub-Indo adapters
            add(6_500L to { AnirakuAdapter.search(clean) })
            add(6_500L to { SamehadakuAdapter.search(clean) })
            add(6_000L to { DonghubAnimekompiAdapter.search(clean) })
            add(5_500L to { DonghuaAdapter.search(clean) })
            add(6_000L to { NimegamiWinbuAdapter.search(clean) })
            add(5_500L to { AnoboyAdapter.search(clean) })
            // Archive-free public domain adapters
            add(4_500L to {
                LocScreeningRoomAdapter.search(
                    ProviderConfig(displayName = "LOC", value = "loc", type = "film", sourceType = "loc_screening_room"),
                    clean
                )
            })
            add(4_500L to {
                WikimediaCommonsAdapter.search(
                    ProviderConfig(
                        displayName = "Wikimedia",
                        value = "wikimedia",
                        type = "film",
                        sourceType = "wikimedia_commons",
                        query = "Category:Videos_of_films_in_the_public_domain"
                    ),
                    clean
                )
            })
            ProviderRegistry.getCachedBySourceType("custom_json").forEach { cfg ->
                add(4_500L to { CustomJsonProviderAdapter.search(cfg, clean) })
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

        coroutineScope {
            tasks.map { (timeoutMs, block) ->
                launch {
                    val found = withTimeoutOrNull(timeoutMs) {
                        runCatching { block() }.getOrDefault(emptyList())
                    }.orEmpty().filter {
                        !isMarkedUnavailable(it.id) &&
                            com.himeeve.app.utils.StreamingContentFilter.isValidStreamingMovie(it)
                    }
                    if (found.isNotEmpty()) {
                        mutex.withLock { accumulated.addAll(found) }
                        notifyChannel.trySend(Unit)
                    }
                }
            }.forEach { it.join() }
        }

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
