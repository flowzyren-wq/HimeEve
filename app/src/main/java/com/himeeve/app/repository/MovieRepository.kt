package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.providers.CuratedCatalogAdapter
import com.himeeve.app.providers.ProviderManager
import com.himeeve.app.providers.ProviderRegistry
import com.himeeve.app.providers.WikimediaCommonsAdapter
import com.himeeve.app.providers.LocScreeningRoomAdapter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * 100% playable-only modular catalog repository for HimeEve v2.0.
 *
 * Prioritizes verified flagship titles from [CuratedCatalogAdapter] (official portrait posters +
 * `ffprobe + ffmpeg`-verified streams), then seamlessly interleaves live feeds across:
 * - Blender Open Movies (`video.blender.org`)
 * - Library of Congress National Screening Room (`loc.gov`)
 * - Wikimedia Commons public-domain cinema (`commons.wikimedia.org`)
 * - NASA Video Library (`images-api.nasa.gov`)
 * - Internet Archive (`archive.org`)
 * - Any pluggable `custom_json` provider added remotely in `manifest.json`
 */
class MovieRepository : BaseRepository() {

    private val archive = ArchiveOrgRepository()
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
                104 -> openVideo.fetchNasaVideos(pageSize = 20)
                105 -> fetchCuratedByGenre("noir") + archive.fetchPublicDomainFilmNoir(page)
                106 -> fetchCuratedByGenre("western") + archive.fetchPublicDomainWesterns(page)
                107 -> fetchCuratedByGenre("horor") + archive.fetchPublicDomainHorror(page)
                108 -> fetchCuratedByGenre("dokumenter") +
                    LocScreeningRoomAdapter.fetchCatalog(
                        com.himeeve.app.providers.ProviderConfig("LOC", "loc", type = "film", sourceType = "loc_screening_room"),
                        page,
                        "film"
                    )
                109 -> fetchCuratedByGenre("bisu") + archive.fetchPublicDomainSilentFilms(page)
                3 -> fetchCategoryCatalog("anime", Genre(3, "Animasi"), page)
                4 -> fetchCuratedByGenre("komedi") + archive.fetchPublicDomainComedyFilms(page)
                7 -> fetchCuratedByGenre("sci-fi") + archive.fetchPublicDomainSciFiHorror(page)
                8 -> fetchCuratedByGenre("misteri") + archive.fetchPublicDomainMystery(page)
                else -> fetchBalancedHomeCatalog(page)
            }

            val deduped = items
                .filter { it.id > 0 && it.title.isNotBlank() }
                .distinctBy { normalizeTitle(it.title) }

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

    /**
     * Balanced Home feed: flagship curated titles (official portrait posters!) come FIRST,
     * followed by interleaved live feeds from Library of Congress, Wikimedia Commons, Blender,
     * and Internet Archive.
     */
    private suspend fun fetchBalancedHomeCatalog(page: Int): List<Movie> = coroutineScope {
        if (page == 0) {
            val curated = CuratedCatalogAdapter.getBalancedHome()
            val locDef = async {
                runCatching {
                    LocScreeningRoomAdapter.fetchCatalog(
                        com.himeeve.app.providers.ProviderConfig("LOC", "loc", type = "film", sourceType = "loc_screening_room"),
                        page = 0,
                        category = "film"
                    ).take(8)
                }.getOrDefault(emptyList())
            }
            val wikiDef = async {
                runCatching {
                    WikimediaCommonsAdapter.fetchCatalog(
                        com.himeeve.app.providers.ProviderConfig(
                            "Wikimedia",
                            "wikimedia",
                            type = "film",
                            sourceType = "wikimedia_commons",
                            query = "Category:Videos_of_films_in_the_public_domain"
                        ),
                        page = 0,
                        category = "film"
                    ).take(8)
                }.getOrDefault(emptyList())
            }
            val blenderDef = async {
                if (curated.none { it.genres.any { g -> g.id == 101 } }) {
                    runCatching { openVideo.fetchBlenderOpenMovies(10) }.getOrDefault(emptyList())
                } else emptyList()
            }
            val liveExtras = interleave(listOf(blenderDef.await(), locDef.await(), wikiDef.await()))
            if (curated.isNotEmpty()) {
                return@coroutineScope curated + liveExtras
            }
            // Cold-start fallback before curated catalog finishes downloading
            val animeDef = async { runCatching { openVideo.fetchBlenderOpenMovies(8) + archive.fetchPublicDomainJapaneseAnime(0).take(6) }.getOrDefault(emptyList()) }
            val filmDef = async { runCatching { archive.fetchPublicDomainFilms(0).take(10) }.getOrDefault(emptyList()) }
            val tokuDef = async { runCatching { archive.fetchPublicDomainTokusatsu(0).take(6) }.getOrDefault(emptyList()) }
            return@coroutineScope interleave(listOf(animeDef.await(), filmDef.await(), tokuDef.await(), liveExtras))
        }

        // Subsequent pagination pages rotate cleanly across live modular providers
        val animeDef = async { runCatching { archive.fetchPublicDomainClassicCartoons(page).take(6) }.getOrDefault(emptyList()) }
        val filmDef = async {
            withFallback(
                { archive.fetchPublicDomainFilms(page).take(8) },
                { archive.fetchPublicDomainFilmNoir(page).take(8) },
                { archive.fetchPublicDomainComedyFilms(page).take(8) }
            )
        }
        val tokuDef = async { runCatching { archive.fetchPublicDomainHeroSerials(page).take(6) }.getOrDefault(emptyList()) }
        val locDef = async {
            runCatching {
                LocScreeningRoomAdapter.fetchCatalog(
                    com.himeeve.app.providers.ProviderConfig("LOC", "loc", type = "film", sourceType = "loc_screening_room"),
                    page = page,
                    category = "film"
                ).take(6)
            }.getOrDefault(emptyList())
        }
        interleave(listOf(animeDef.await(), filmDef.await(), tokuDef.await(), locDef.await()))
    }

    private suspend fun fetchCategoryCatalog(
        category: String,
        badge: Genre,
        page: Int
    ): List<Movie> = coroutineScope {
        val curated = if (page == 0) CuratedCatalogAdapter.getByCategory(category) else emptyList()
        val dynamicConfigs = ProviderRegistry.getCachedPlayableByCategory(category)
            .filter { it.sourceType != "curated_catalog" }

        val liveItems: List<Movie> = if (dynamicConfigs.isNotEmpty()) {
            val windowSize = 3
            val start = (page * windowSize) % dynamicConfigs.size
            val slice = (0 until minOf(windowSize, dynamicConfigs.size)).map { offset ->
                dynamicConfigs[(start + offset) % dynamicConfigs.size]
            }
            val lists = slice.map { cfg ->
                async {
                    ProviderManager.fetchFromConfig(
                        config = cfg,
                        page = page / maxOf(1, dynamicConfigs.size / windowSize),
                        category = category,
                        badge = badge
                    )
                }
            }.map { it.await() }
            interleave(lists)
        } else {
            when (category) {
                "anime" -> interleave(
                    listOf(
                        if (page == 0) runCatching { openVideo.fetchBlenderOpenMovies(16) }.getOrDefault(emptyList()) else emptyList(),
                        runCatching { archive.fetchPublicDomainJapaneseAnime(page) }.getOrDefault(emptyList()),
                        runCatching { archive.fetchPublicDomainClassicCartoons(page) }.getOrDefault(emptyList())
                    )
                )
                "tokusatsu" -> interleave(
                    listOf(
                        runCatching { archive.fetchPublicDomainTokusatsu(page) }.getOrDefault(emptyList()),
                        runCatching { archive.fetchPublicDomainSciFiSerials(page) }.getOrDefault(emptyList()),
                        runCatching { archive.fetchPublicDomainHeroSerials(page) }.getOrDefault(emptyList())
                    )
                )
                else -> interleave(
                    listOf(
                        runCatching { archive.fetchPublicDomainFilms(page) }.getOrDefault(emptyList()),
                        runCatching { archive.fetchPublicDomainFilmNoir(page) }.getOrDefault(emptyList()),
                        runCatching { archive.fetchPublicDomainComedyFilms(page) }.getOrDefault(emptyList())
                    )
                )
            }
        }
        curated + liveItems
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

    private fun normalizeTitle(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
}
