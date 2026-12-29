package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Series
import com.himeeve.app.providers.CinemetaCatalogAdapter
import com.himeeve.app.providers.CuratedCatalogAdapter
import com.himeeve.app.providers.IptvOrgAdapter
import com.himeeve.app.providers.JikanAnimeAdapter
import com.himeeve.app.providers.ProviderConfig
import com.himeeve.app.providers.ProviderManager
import com.himeeve.app.providers.ProviderRegistry
import com.himeeve.app.providers.TvMazeTokusatsuAdapter
import com.himeeve.app.utils.ContentDeduplicator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Modular series/episodic repository combining playable anime/tokusatsu streams
 * and rich metadata catalogs from Jikan, Cinemeta, and TVMaze.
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
                    101 -> {
                        val curated = if (page == 0) CuratedCatalogAdapter.getByCategory("anime") else emptyList()
                        val blender = if (page == 0) runCatching { openVideo.fetchBlenderOpenMovies(12) }.getOrDefault(emptyList()) else emptyList()
                        val dynamicAnime = fetchCategoryDynamic("anime", Genre(101, "Anime"), page)
                        val jikanDef = async { runCatching { JikanAnimeAdapter.fetchPopular(page, limit = 15) }.getOrDefault(emptyList()) }
                        curated + blender + dynamicAnime + jikanDef.await()
                    }
                    102 -> {
                        val curated = if (page == 0) CuratedCatalogAdapter.getByCategory("tokusatsu") else emptyList()
                        val dynamicToku = fetchCategoryDynamic("tokusatsu", Genre(102, "Tokusatsu"), page)
                        val tvMazeDef = async { runCatching { TvMazeTokusatsuAdapter.fetchTokusatsuCatalog(page) }.getOrDefault(emptyList()) }
                        curated + dynamicToku + tvMazeDef.await()
                    }
                    103 -> {
                        val dynamicFilm = fetchCategoryDynamic("film", Genre(103, "Film"), page)
                        val cinemetaDef = async { runCatching { CinemetaCatalogAdapter.fetchTopSeries(page) }.getOrDefault(emptyList()) }
                        dynamicFilm + cinemetaDef.await()
                    }
                    else -> {
                        val curated = if (page == 0) CuratedCatalogAdapter.getByCategory("anime") else emptyList()
                        val liveAnim = async {
                            runCatching {
                                IptvOrgAdapter.fetchCatalog(ProviderConfig("IPTV", "iptv", type = "anime", sourceType = "iptv_org"), page, "anime")
                            }.getOrDefault(emptyList())
                        }
                        val jikanDef = async { runCatching { JikanAnimeAdapter.fetchTrending(10) }.getOrDefault(emptyList()) }
                        val cinemetaDef = async { runCatching { CinemetaCatalogAdapter.fetchTopSeries(page).take(10) }.getOrDefault(emptyList()) }
                        val tokuDef = async { runCatching { TvMazeTokusatsuAdapter.fetchTokusatsuCatalog(page).take(8) }.getOrDefault(emptyList()) }
                        curated + liveAnim.await() + jikanDef.await() + cinemetaDef.await() + tokuDef.await()
                    }
                }
            }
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
            .take(6)
        configs.map { cfg ->
            async { ProviderManager.fetchFromConfig(cfg, page, category, badge) }
        }.flatMap { it.await() }
    }
}
