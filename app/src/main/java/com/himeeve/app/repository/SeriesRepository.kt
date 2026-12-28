package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Series
import com.himeeve.app.providers.CuratedCatalogAdapter
import com.himeeve.app.providers.IptvOrgAdapter
import com.himeeve.app.providers.ProviderConfig
import com.himeeve.app.utils.ContentDeduplicator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 100% ZERO-ARCHIVE.ORG series/episodic repository backed by verified Blender Open Movies,
 * Wikimedia Commons PD animations, and iptv-org free-to-air animation live channels.
 */
class SeriesRepository : BaseRepository() {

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
                    val blender = if (page == 0) runCatching { openVideo.fetchBlenderOpenMovies(16) }.getOrDefault(emptyList()) else emptyList()
                    val liveAnim = runCatching {
                        IptvOrgAdapter.fetchCatalog(ProviderConfig("IPTV", "iptv", type = "anime", sourceType = "iptv_org"), page, "anime")
                    }.getOrDefault(emptyList())
                    curated + blender + liveAnim
                }
                102 -> {
                    // Honest availability: zero fake Tokusatsu streams when Archive.org is excluded.
                    if (page == 0) CuratedCatalogAdapter.getByCategory("tokusatsu") else emptyList()
                }
                else -> {
                    val curated = if (page == 0) CuratedCatalogAdapter.getByCategory("anime") else emptyList()
                    val liveAnim = runCatching {
                        IptvOrgAdapter.fetchCatalog(ProviderConfig("IPTV", "iptv", type = "anime", sourceType = "iptv_org"), page, "anime")
                    }.getOrDefault(emptyList())
                    curated + liveAnim
                }
            }
            val result = ContentDeduplicator.deduplicate(movies)
                .map { m ->
                    Series(
                        id = m.id,
                        type = "movie",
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
