package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Series
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 100% playable-only series/episodic repository backed by verified Archive.org serials,
 * classic cartoons, Japanese animation, and Blender Open Movies.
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
                    val jp = runCatching { archive.fetchPublicDomainJapaneseAnime(page) }.getOrDefault(emptyList())
                    val cartoons = runCatching { archive.fetchPublicDomainClassicCartoons(page) }.getOrDefault(emptyList())
                    val blender = if (page == 0) runCatching { openVideo.fetchBlenderOpenMovies(12) }.getOrDefault(emptyList()) else emptyList()
                    (jp + cartoons + blender)
                }
                102 -> {
                    val serials = runCatching { archive.fetchPublicDomainSciFiSerials(page) }.getOrDefault(emptyList())
                    val heroes = runCatching { archive.fetchPublicDomainHeroSerials(page) }.getOrDefault(emptyList())
                    val kaiju = runCatching { archive.fetchPublicDomainTokusatsu(page) }.getOrDefault(emptyList())
                    (serials + heroes + kaiju)
                }
                else -> {
                    val serials = runCatching { archive.fetchPublicDomainSciFiSerials(page) }.getOrDefault(emptyList())
                    val cartoons = runCatching { archive.fetchPublicDomainClassicCartoons(page) }.getOrDefault(emptyList())
                    val jp = if (page == 0) runCatching { archive.fetchPublicDomainJapaneseAnime(0) }.getOrDefault(emptyList()) else emptyList()
                    (serials + jp + cartoons)
                }
            }
            val result = movies
                .distinctBy { it.title.lowercase().trim() }
                .map { m ->
                    Series(
                        id = m.id,
                        type = "movie", // resolves directly via playable stream ID ranges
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
