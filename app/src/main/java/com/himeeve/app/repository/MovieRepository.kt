package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.providers.CinemetaCatalogAdapter
import com.himeeve.app.providers.CuratedCatalogAdapter
import com.himeeve.app.providers.IptvOrgAdapter
import com.himeeve.app.providers.JikanAnimeAdapter
import com.himeeve.app.providers.LocScreeningRoomAdapter
import com.himeeve.app.providers.ProviderConfig
import com.himeeve.app.providers.ProviderManager
import com.himeeve.app.providers.ProviderRegistry
import com.himeeve.app.providers.TvMazeTokusatsuAdapter
import com.himeeve.app.providers.WikimediaCommonsAdapter
import com.himeeve.app.utils.ContentDeduplicator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * 100% ZERO-ARCHIVE.ORG modular catalog repository for HimeEve v1.4.
 *
 * Interleaves verified playable content from:
 * - [CuratedCatalogAdapter] (Blender Open Movies HD/4K + Wikimedia Commons PD Anime/Films)
 * - [LocScreeningRoomAdapter] (Library of Congress National Screening Room HD MP4)
 * - [WikimediaCommonsAdapter] (Wikimedia Commons WebM cinema)
 * - [OpenVideoRepository] (Blender PeerTube)
 * - [IptvOrgAdapter] (free-to-air live TV `.m3u8` channels)
 * - [CustomJsonProviderAdapter] (pluggable remote JSON feeds)
 */
class MovieRepository : BaseRepository() {

    private val openVideo = OpenVideoRepository()

    suspend fun getMovies(
        page: Int = 0,
        genreId: Int = 0,
        filterType: FilterType = FilterType.DEFAULT
    ): List<Movie> = withContext(Dispatchers.IO) {
        try {
            val items = when (genreId) {
                101 -> fetchCategoryCatalog("anime", Genre(101, "Anime"), page)
                102 -> fetchCategoryCatalog("tokusatsu", Genre(102, "Tokusatsu"), page)
                103 -> fetchCategoryCatalog("film", Genre(103, "Film"), page)
                105 -> fetchCuratedByGenre("noir") + fetchCuratedByGenre("misteri")
                106 -> fetchCuratedByGenre("western")
                107 -> fetchCuratedByGenre("horor")
                108 -> fetchCuratedByGenre("dokumenter") +
                    LocScreeningRoomAdapter.fetchCatalog(
                        ProviderConfig("LOC", "loc", type = "film", sourceType = "loc_screening_room"),
                        page,
                        "film"
                    )
                109 -> fetchCuratedByGenre("bisu") +
                    WikimediaCommonsAdapter.fetchCatalog(
                        ProviderConfig("WikiSilent", "wikiSilent", type = "film", sourceType = "wikimedia_commons", query = "Category:Silent_films"),
                        page,
                        "film"
                    )
                110 -> IptvOrgAdapter.fetchCatalog(
                    ProviderConfig("IPTV", "iptv", type = "film", sourceType = "iptv_org"),
                    page,
                    "all"
                )
                3 -> fetchCategoryCatalog("anime", Genre(3, "Animasi"), page)
                4 -> fetchCuratedByGenre("komedi")
                7 -> fetchCuratedByGenre("sci-fi")
                8 -> fetchCuratedByGenre("misteri")
                else -> fetchBalancedHomeCatalog(page)
            }

            val deduped = ContentDeduplicator.deduplicate(items.filter { it.id > 0 && it.title.isNotBlank() })

            when (filterType) {
                FilterType.BY_YEAR -> deduped.sortedByDescending { it.year }
                FilterType.BY_IMDB -> deduped.sortedByDescending { it.imdb }
                FilterType.DEFAULT -> deduped
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            throw Exception("Gagal memuat katalog playable: ${e.message}", e)
        }
    }

    private fun fetchCuratedByGenre(keyword: String): List<Movie> =
        CuratedCatalogAdapter.getAllCached().filter { movie ->
            movie.genres.any { it.title.lowercase().contains(keyword) }
        }

    private suspend fun fetchBalancedHomeCatalog(page: Int): List<Movie> = coroutineScope {
        if (page >= 2) return@coroutineScope emptyList()
        if (page == 0) {
            val curated = CuratedCatalogAdapter.getBalancedHome()
            val locDef = async {
                runCatching {
                    LocScreeningRoomAdapter.fetchCatalog(
                        ProviderConfig("LOC", "loc", type = "film", sourceType = "loc_screening_room"),
                        page = 0,
                        category = "film"
                    ).take(8)
                }.getOrDefault(emptyList())
            }
            val wikiDef = async {
                runCatching {
                    WikimediaCommonsAdapter.fetchCatalog(
                        ProviderConfig("Wikimedia", "wikimedia", type = "film", sourceType = "wikimedia_commons", query = "Category:Videos_of_films_in_the_public_domain"),
                        page = 0,
                        category = "film"
                    ).take(8)
                }.getOrDefault(emptyList())
            }
            val liveDef = async {
                runCatching {
                    IptvOrgAdapter.fetchCatalog(
                        ProviderConfig("IPTV", "iptv", type = "film", sourceType = "iptv_org"),
                        page = 0,
                        category = "all"
                    ).take(8)
                }.getOrDefault(emptyList())
            }
            val blenderDef = async {
                if (curated.none { it.genres.any { g -> g.id == 101 } }) {
                    runCatching { openVideo.fetchBlenderOpenMovies(12) }.getOrDefault(emptyList())
                } else emptyList()
            }
            val dynamicAnimeDef = async {
                fetchCategorySample("anime", Genre(101, "Anime"), maxConfigs = 6, perConfigLimit = 5)
            }
            val dynamicFilmDef = async {
                fetchCategorySample("film", Genre(103, "Film"), maxConfigs = 6, perConfigLimit = 5)
            }
            val dynamicTokuDef = async {
                fetchCategorySample("tokusatsu", Genre(102, "Tokusatsu"), maxConfigs = 4, perConfigLimit = 6)
            }
            val trendingAnimeDef = async {
                runCatching { JikanAnimeAdapter.fetchTrending(limit = 10) }.getOrDefault(emptyList())
            }
            val trendingFilmDef = async {
                runCatching { CinemetaCatalogAdapter.fetchTopMovies(0).take(10) }.getOrDefault(emptyList())
            }
            val trendingTokuDef = async {
                runCatching { TvMazeTokusatsuAdapter.fetchTokusatsuCatalog(0).take(10) }.getOrDefault(emptyList())
            }
            val liveExtras = interleave(
                listOf(
                    dynamicAnimeDef.await(),
                    dynamicFilmDef.await(),
                    dynamicTokuDef.await(),
                    trendingAnimeDef.await(),
                    trendingFilmDef.await(),
                    trendingTokuDef.await(),
                    blenderDef.await(),
                    locDef.await(),
                    wikiDef.await(),
                    liveDef.await()
                )
            )
            return@coroutineScope if (curated.isNotEmpty()) curated + liveExtras else liveExtras
        }

        val locDef = async {
            runCatching {
                LocScreeningRoomAdapter.fetchCatalog(
                    ProviderConfig("LOC", "loc", type = "film", sourceType = "loc_screening_room"),
                    page = page,
                    category = "film"
                ).take(8)
            }.getOrDefault(emptyList())
        }
        val iptvDef = async {
            runCatching {
                IptvOrgAdapter.fetchCatalog(
                    ProviderConfig("IPTV", "iptv", type = "film", sourceType = "iptv_org"),
                    page = page,
                    category = "all"
                ).take(8)
            }.getOrDefault(emptyList())
        }
        interleave(listOf(locDef.await(), iptvDef.await()))
    }

    private suspend fun fetchCategorySample(
        category: String,
        badge: Genre,
        maxConfigs: Int,
        perConfigLimit: Int
    ): List<Movie> = coroutineScope {
        val configs = ProviderRegistry.getCachedActiveByCategory(category)
            .filter { it.sourceType == "custom_json" }
            .take(maxConfigs)
        if (configs.isEmpty()) return@coroutineScope emptyList()
        val lists = configs.map { cfg ->
            async {
                runCatching {
                    ProviderManager.fetchFromConfig(
                        config = cfg,
                        page = 0,
                        category = category,
                        badge = badge
                    ).take(perConfigLimit)
                }.getOrDefault(emptyList())
            }
        }.map { it.await() }
        interleave(lists)
    }

    private suspend fun fetchCategoryCatalog(
        category: String,
        badge: Genre,
        page: Int
    ): List<Movie> = coroutineScope {
        val curated = if (page == 0) CuratedCatalogAdapter.getByCategory(category) else emptyList()
        val dynamicConfigs = ProviderRegistry.getCachedActiveByCategory(category)
            .filter { it.sourceType != "curated_catalog" && it.sourceType != "archive_org" }

        val liveDef = async {
            if (dynamicConfigs.isNotEmpty()) {
                val lists = dynamicConfigs.map { cfg ->
                    async {
                        ProviderManager.fetchFromConfig(
                            config = cfg,
                            page = page,
                            category = category,
                            badge = badge
                        )
                    }
                }.map { it.await() }
                interleave(lists)
            } else emptyList()
        }

        val metadataDef = async {
            when (category.lowercase()) {
                "anime" -> runCatching { JikanAnimeAdapter.fetchPopular(page, limit = 15) }.getOrDefault(emptyList())
                "tokusatsu" -> runCatching { TvMazeTokusatsuAdapter.fetchTokusatsuCatalog(page) }.getOrDefault(emptyList())
                "film" -> runCatching { CinemetaCatalogAdapter.fetchTopMovies(page).take(15) }.getOrDefault(emptyList())
                else -> emptyList()
            }
        }

        curated + liveDef.await() + metadataDef.await()
    }

    private fun <T> interleave(lists: List<List<T>>): List<T> {
        val maxLen = lists.maxOfOrNull { it.size } ?: 0
        if (maxLen == 0) return emptyList()
        return buildList {
            for (i in 0 until maxLen) {
                for (l in lists) {
                    if (i < l.size) add(l[i])
                }
            }
        }
    }
}
