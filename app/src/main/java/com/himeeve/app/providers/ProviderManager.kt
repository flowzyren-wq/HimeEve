package com.himeeve.app.providers

import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.ArchiveOrgRepository
import com.himeeve.app.repository.OpenVideoRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * Central modular router coordinating all HimeEve playable provider adapters.
 *
 * Adding a new provider remotely in `himeeve-providers/manifest.json` works immediately
 * without modifying repositories or rebuilding the APK.
 */
object ProviderManager {

    private val archive = ArchiveOrgRepository()
    private val openVideo = OpenVideoRepository()

    private val registeredAdapters: List<ProviderAdapter> = listOf(
        CuratedCatalogAdapter,
        LocScreeningRoomAdapter,
        WikimediaCommonsAdapter,
        CustomJsonProviderAdapter
    )

    fun ownsId(numericId: Int): Boolean =
        registeredAdapters.any { it.ownsId(numericId) } ||
            OpenVideoRepository.isOpenVideoId(numericId) ||
            ArchiveOrgRepository.isArchiveId(numericId)

    suspend fun resolveSources(numericId: Int): List<Source> {
        registeredAdapters.firstOrNull { it.ownsId(numericId) }?.let { adapter ->
            val found = adapter.resolveSources(numericId)
            if (found.isNotEmpty()) return found
        }
        if (OpenVideoRepository.isOpenVideoId(numericId)) {
            return openVideo.resolvePlayableSources(numericId)
        }
        if (ArchiveOrgRepository.isArchiveId(numericId)) {
            return archive.resolvePlayableSources(numericId)
        }
        return emptyList()
    }

    /**
     * Fetches catalog items for a category from all healthy modular providers,
     * prioritizing `curated_catalog` (official portrait posters + instant streams) first.
     */
    suspend fun fetchFromConfig(
        config: ProviderConfig,
        page: Int,
        category: String,
        badge: com.himeeve.app.models.Genre
    ): List<Movie> = runCatching {
        registeredAdapters.firstOrNull { it.sourceType == config.sourceType }?.let { adapter ->
            return@runCatching adapter.fetchCatalog(config, page, category)
        }
        when (config.sourceType) {
            "peertube_channel" -> if (config.origin.isNotBlank() && config.channel.isNotBlank() && page == 0) {
                openVideo.fetchPeerTubeChannel(config.origin, config.channel, count = 16)
            } else emptyList()
            "nasa_video" -> if (page == 0) {
                openVideo.fetchNasaVideos(config.query.ifBlank { "earth space" }, pageSize = 12)
            } else emptyList()
            "archive_org" -> if (config.query.isNotBlank()) {
                archive.fetchByQuery(config.query, page, badge, rows = 12)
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
        val locDef = async {
            runCatching {
                LocScreeningRoomAdapter.search(
                    ProviderConfig(displayName = "LOC", value = "loc", type = "film", sourceType = "loc_screening_room"),
                    clean
                )
            }.getOrDefault(emptyList())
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
        val archiveDef = async {
            runCatching { archive.searchPlayable(clean, rows = 16) }.getOrDefault(emptyList())
        }
        val nasaDef = async {
            runCatching { openVideo.fetchNasaVideos(clean, pageSize = 8) }.getOrDefault(emptyList())
        }

        val combined = curatedDef.await() +
            blenderDef.await() +
            locDef.await() +
            archiveDef.await() +
            nasaDef.await()

        combined.distinctBy { it.title.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim() }
    }
}
