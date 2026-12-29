package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Series
import com.himeeve.app.providers.AnoboyAdapter
import com.himeeve.app.providers.BackendCatalogAdapter
import com.himeeve.app.providers.CuratedCatalogAdapter
import com.himeeve.app.providers.IptvOrgAdapter
import com.himeeve.app.providers.ProviderConfig
import com.himeeve.app.providers.ProviderManager
import com.himeeve.app.providers.ProviderRegistry
import com.himeeve.app.providers.SamehadakuAdapter
import com.himeeve.app.providers.VidPrimeAdapter
import com.himeeve.app.utils.ContentDeduplicator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Modular series/episodic repository backed strictly by playable providers
 * (Samehadaku, Anoboy, Backend Catalog, Curated, Blender, IPTV-org, and custom_json).
 */
class SeriesRepository : BaseRepository() {

    private val openVideo = OpenVideoRepository()

    suspend fun getSeries(
        page: Int = 0,
        genreId: Int = 0,
        filterType: FilterType = FilterType.DEFAULT
    ): List<Series> = withContext(Dispatchers.IO) {
        try {
            val movies: List<Movie> = coroutineScope {
                when (genreId) {
                    101, 3 -> {
                        val curated = if (page == 0) CuratedCatalogAdapter.getByCategory("anime") else emptyList()
                        val blender = if (page == 0) runCatching { openVideo.fetchBlenderOpenMovies(12) }.getOrDefault(emptyList()) else emptyList()
                        val samehadakuDef = async {
                            runCatching {
                                if (page == 0) SamehadakuAdapter.fetchPopular(0) else SamehadakuAdapter.fetchRecent(page)
                            }.getOrDefault(emptyList())
                        }
                        val anoboyDef = async {
                            runCatching { AnoboyAdapter.fetchHome(page) }.getOrDefault(emptyList())
                        }
                        val backendAnimeDef = async {
                            if (page == 0) runCatching { BackendCatalogAdapter.fetchByCategory("anime", 15) }.getOrDefault(emptyList())
                            else emptyList()
                        }
                        val dynamicAnime = fetchCategoryDynamic("anime", Genre(101, "Anime"), page)
                        val vidPrimeDef = async {
                            runCatching {
                                VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "anime", sourceType = "vidprime"), page, "anime")
                            }.getOrDefault(emptyList())
                        }
                        vidPrimeDef.await() + samehadakuDef.await() + anoboyDef.await() + backendAnimeDef.await() + curated + blender + dynamicAnime
                    }
                    102 -> {
                        val curated = if (page == 0) CuratedCatalogAdapter.getByCategory("tokusatsu") else emptyList()
                        val backendTokuDef = async {
                            if (page == 0) runCatching { BackendCatalogAdapter.fetchByCategory("tokusatsu", 15) }.getOrDefault(emptyList())
                            else emptyList()
                        }
                        val anoboyTokuDef = async {
                            if (page == 0) runCatching { AnoboyAdapter.search("kamen rider") }.getOrDefault(emptyList())
                            else emptyList()
                        }
                        val samehaTokuDef = async {
                            if (page == 0) runCatching { SamehadakuAdapter.search("kamen rider") }.getOrDefault(emptyList())
                            else emptyList()
                        }
                        val dynamicToku = fetchCategoryDynamic("tokusatsu", Genre(102, "Tokusatsu"), page)
                        val vidPrimeTokuDef = async {
                            runCatching {
                                VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "tokusatsu", sourceType = "vidprime"), page, "tokusatsu")
                            }.getOrDefault(emptyList())
                        }
                        (vidPrimeTokuDef.await() + backendTokuDef.await() + anoboyTokuDef.await() + samehaTokuDef.await() + curated + dynamicToku)
                            .map { m -> m.copy(genres = (listOf(Genre(102, "Tokusatsu")) + m.genres).distinctBy { it.id }) }
                    }
                    103 -> {
                        val backendFilmDef = async {
                            if (page == 0) runCatching { BackendCatalogAdapter.fetchByCategory("film", 15) }.getOrDefault(emptyList())
                            else emptyList()
                        }
                        val vidPrimeFilmDef = async {
                            runCatching {
                                VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "film", sourceType = "vidprime"), page, "film")
                            }.getOrDefault(emptyList())
                        }
                        vidPrimeFilmDef.await() + backendFilmDef.await() + fetchCategoryDynamic("film", Genre(103, "Film"), page)
                    }
                    4, 7, 8, 105, 106, 107, 108, 109, 110 -> {
                        val kw = when (genreId) {
                            4 -> listOf("komedi", "comedy")
                            7 -> listOf("sci-fi", "scifi")
                            8 -> listOf("misteri", "mystery", "thriller")
                            105 -> listOf("noir", "misteri")
                            106 -> listOf("western")
                            107 -> listOf("horor", "horror")
                            108 -> listOf("dokumenter", "documentary")
                            109 -> listOf("bisu", "silent")
                            else -> listOf("live", "tv")
                        }
                        val sameha = runCatching { SamehadakuAdapter.fetchPopular(page) }.getOrDefault(emptyList())
                        val backendAll = if (page == 0) runCatching { BackendCatalogAdapter.fetchByCategory("all", 10) }.getOrDefault(emptyList()) else emptyList()
                        (sameha + backendAll).filter { m ->
                            kw.any { k ->
                                m.genres.any { it.title.lowercase().contains(k) } ||
                                    m.title.lowercase().contains(k) ||
                                    m.description.lowercase().contains(k)
                            }
                        }
                    }
                    else -> {
                        val curated = if (page == 0) CuratedCatalogAdapter.getByCategory("anime") else emptyList()
                        val samehadakuDef = async {
                            runCatching {
                                if (page == 0) SamehadakuAdapter.fetchPopular(0).take(14) else SamehadakuAdapter.fetchRecent(page).take(10)
                            }.getOrDefault(emptyList())
                        }
                        val anoboyDef = async {
                            runCatching { AnoboyAdapter.fetchHome(page).take(12) }.getOrDefault(emptyList())
                        }
                        val backendAnimeDef = async {
                            if (page == 0) runCatching { BackendCatalogAdapter.fetchByCategory("anime", 10) }.getOrDefault(emptyList())
                            else emptyList()
                        }
                        val backendTokuDef = async {
                            if (page == 0) runCatching { BackendCatalogAdapter.fetchByCategory("tokusatsu", 10) }.getOrDefault(emptyList())
                            else emptyList()
                        }
                        val dynamicAnime = async { fetchCategoryDynamic("anime", Genre(101, "Anime"), page) }
                        val dynamicToku = async { fetchCategoryDynamic("tokusatsu", Genre(102, "Tokusatsu"), page) }
                        val liveAnim = async {
                            runCatching {
                                IptvOrgAdapter.fetchCatalog(ProviderConfig("IPTV", "iptv", type = "anime", sourceType = "iptv_org"), page, "anime")
                            }.getOrDefault(emptyList())
                        }
                        val vidPrimeAll = async {
                            runCatching {
                                VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "all", sourceType = "vidprime"), page, "all")
                            }.getOrDefault(emptyList())
                        }
                        vidPrimeAll.await() + samehadakuDef.await() + anoboyDef.await() + backendAnimeDef.await() + backendTokuDef.await() + curated + dynamicAnime.await() + dynamicToku.await() + liveAnim.await()
                    }
                }
            }.filter { it.hasPlayableStream }
            movies.filter { VidPrimeAdapter.ownsId(it.id) }.forEach { VidPrimeAdapter.remember(it) }
            val result = ContentDeduplicator.deduplicate(movies)
                .map { m ->
                    Series(
                        id = m.id,
                        type = if (m.type == "serie") "serie" else "movie",
                        title = m.title,
                        description = m.description,
                        year = m.year,
                        imdb = m.imdb,
                        rating = m.rating,
                        duration = m.duration,
                        image = m.image,
                        cover = m.cover,
                        genres = m.genres,
                        originalTitle = m.originalTitle,
                        status = m.status,
                        episodeCount = m.episodeCount,
                        hasPlayableStream = m.hasPlayableStream,
                        streamHealth = m.streamHealth
                    )
                }
            when (filterType) {
                FilterType.BY_YEAR -> result.sortedByDescending { it.year }
                FilterType.BY_IMDB -> result.sortedByDescending { it.imdb }
                FilterType.DEFAULT -> result
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            throw Exception("Gagal memuat katalog serial: ${e.message}", e)
        }
    }

    private suspend fun fetchCategoryDynamic(category: String, badge: Genre, page: Int): List<Movie> = coroutineScope {
        val configs = ProviderRegistry.getCachedActiveByCategory(category)
            .filter { it.sourceType != "curated_catalog" && it.sourceType != "archive_org" }
            .take(8)
        configs.map { cfg ->
            async { ProviderManager.fetchFromConfig(cfg, page, category, badge) }
        }.flatMap { it.await() }
    }
}
