package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Series
import com.himeeve.app.providers.CuratedCatalogAdapter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 100% playable-only series/episodic repository backed by verified curated catalog items,
 * Archive.org serials, classic cartoons, Japanese animation, and Blender Open Movies.
 */
class SeriesRepository : BaseRepository() {

    private val archive = ArchiveOrgRepository()
    private val openVideo = OpenVideoRepository()

    suspend fun getSeries(
        page: Int = 0,
        genreId: Int = 0,
        filterType: FilterType = FilterType.DEFAULT
    ): List<Series> = withContext(Dispatchers.IO) {
        try {
            val movies: List<Movie> = when (genreId) {
                101 -> {
                    val curated = if (page == 0) CuratedCatalogAdapter.getByCategory("anime") else emptyList()
                    val jp = runCatching { archive.fetchPublicDomainJapaneseAnime(page) }.getOrDefault(emptyList())
                    val cartoons = runCatching { archive.fetchPublicDomainClassicCartoons(page) }.getOrDefault(emptyList())
                    val blender = if (page == 0) runCatching { openVideo.fetchBlenderOpenMovies(12) }.getOrDefault(emptyList()) else emptyList()
                    curated + jp + cartoons + blender
                }
                102 -> {
                    val curated = if (page == 0) CuratedCatalogAdapter.getByCategory("tokusatsu") else emptyList()
                    val serials = runCatching { archive.fetchPublicDomainSciFiSerials(page) }.getOrDefault(emptyList())
                    val heroes = runCatching { archive.fetchPublicDomainHeroSerials(page) }.getOrDefault(emptyList())
                    curated + serials + heroes
                }
                else -> {
                    val curated = if (page == 0) {
                        CuratedCatalogAdapter.getByCategory("tokusatsu") + CuratedCatalogAdapter.getByCategory("anime")
                    } else emptyList()
                    val serials = runCatching { archive.fetchPublicDomainSciFiSerials(page) }.getOrDefault(emptyList())
                    val cartoons = runCatching { archive.fetchPublicDomainClassicCartoons(page) }.getOrDefault(emptyList())
                    curated + serials + cartoons
                }
            }
            val result = movies
                .distinctBy { it.title.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim() }
                .map { m ->
                    Series(
                        id = m.id,
                        type = "movie", // resolves directly via ProviderManager
                        title = m.title,
                        description = m.description,
                        year = m.year,
                        imdb = m.imdb,
                        rating = m.rating,
                        duration = m.duration,
                        image = m.image,
                        cover = m.cover,
                        genres = m.genres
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
            throw Exception("Gagal memuat serial playable: ${e.message}", e)
        }
    }
}
