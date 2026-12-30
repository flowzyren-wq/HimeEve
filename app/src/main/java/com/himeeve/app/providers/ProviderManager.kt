package com.himeeve.app.providers

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.OpenVideoRepository
import com.himeeve.app.utils.ContentDeduplicator
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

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
        registeredAdapters.firstOrNull { it.ownsId(numericId) }?.let { adapter ->
            val found = adapter.resolveSources(numericId)
            if (found.isNotEmpty()) return found
        }
        if (OpenVideoRepository.isOpenVideoId(numericId)) {
            return openVideo.resolvePlayableSources(numericId)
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

    suspend fun searchAll(query: String): List<Movie> = coroutineScope {
        val clean = query.trim()
        if (clean.length < 2) return@coroutineScope emptyList()
        val curatedDef = async {
            runCatching {
                CuratedCatalogAdapter.search(
                    ProviderConfig(displayName = "Curated", value = "curated", type = "all", sourceType = "curated_catalog"),
                    clean
                )
            }.getOrDefault(emptyList())
        }
        val backendDef = async {
            kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                runCatching { BackendCatalogAdapter.search(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val vidPrimeDef = async {
            runCatching { VidPrimeAdapter.search(clean) }.getOrDefault(emptyList())
        }
        val samehadakuDef = async {
            kotlinx.coroutines.withTimeoutOrNull(10_000L) {
                runCatching { SamehadakuAdapter.search(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val anirakuDef = async {
            kotlinx.coroutines.withTimeoutOrNull(12_000L) {
                runCatching { AnirakuAdapter.search(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val donghuaDef = async {
            kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                runCatching { DonghuaAdapter.search(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val donghubKompiDef = async {
            kotlinx.coroutines.withTimeoutOrNull(10_000L) {
                runCatching { DonghubAnimekompiAdapter.search(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val nimegamiWinbuDef = async {
            kotlinx.coroutines.withTimeoutOrNull(8_500L) {
                runCatching { NimegamiWinbuAdapter.search(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val anoboyDef = async {
            kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                runCatching { AnoboyAdapter.search(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val plutoDef = async {
            kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                runCatching { PlutoVodAdapter.search(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val dailymotionDef = async {
            kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                runCatching { DailymotionAdapter.search(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val peertubeFedDef = async {
            kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                runCatching { PeerTubeFederatedAdapter.search(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val blenderDef = async {
            runCatching {
                val needle = clean.lowercase()
                openVideo.fetchBlenderOpenMovies(25).filter {
                    it.title.lowercase().contains(needle) ||
                        it.description.lowercase().contains(needle) ||
                        needle == "blender" || needle == "anime" || needle == "animasi"
                }
            }.getOrDefault(emptyList())
        }
        val locDef = async {
            kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                runCatching {
                    LocScreeningRoomAdapter.search(
                        ProviderConfig(displayName = "LOC", value = "loc", type = "film", sourceType = "loc_screening_room"),
                        clean
                    )
                }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val wikiDef = async {
            kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                runCatching {
                    WikimediaCommonsAdapter.search(
                        ProviderConfig(displayName = "Wikimedia", value = "wikimedia", type = "film", sourceType = "wikimedia_commons", query = "Category:Videos_of_films_in_the_public_domain"),
                        clean
                    )
                }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val iptvDef = async {
            runCatching {
                IptvOrgAdapter.search(
                    ProviderConfig(displayName = "IPTV", value = "iptv", type = "film", sourceType = "iptv_org"),
                    clean
                )
            }.getOrDefault(emptyList())
        }
        val customConfigs = ProviderRegistry.getCachedBySourceType("custom_json")
        val customDefs = customConfigs.map { cfg ->
            async {
                kotlinx.coroutines.withTimeoutOrNull(7_000L) {
                    runCatching { CustomJsonProviderAdapter.search(cfg, clean) }.getOrDefault(emptyList())
                }.orEmpty()
            }
        }

        val combined = (
            vidPrimeDef.await() +
                anirakuDef.await() +
                samehadakuDef.await() +
                donghubKompiDef.await() +
                donghuaDef.await() +
                nimegamiWinbuDef.await() +
                anoboyDef.await() +
                plutoDef.await() +
                dailymotionDef.await() +
                peertubeFedDef.await() +
                backendDef.await() +
                curatedDef.await() +
                blenderDef.await() +
                customDefs.flatMap { it.await() } +
                locDef.await() +
                wikiDef.await() +
                iptvDef.await()
            ).filter { com.himeeve.app.utils.StreamingContentFilter.isValidStreamingMovie(it) }

        ContentDeduplicator.deduplicate(combined)
    }
}
