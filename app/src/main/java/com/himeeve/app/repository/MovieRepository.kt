package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.providers.AnoboyAdapter
import com.himeeve.app.providers.BackendCatalogAdapter
import com.himeeve.app.providers.CuratedCatalogAdapter
import com.himeeve.app.providers.IptvOrgAdapter
import com.himeeve.app.providers.LocScreeningRoomAdapter
import com.himeeve.app.providers.ProviderConfig
import com.himeeve.app.providers.ProviderManager
import com.himeeve.app.providers.ProviderRegistry
import com.himeeve.app.providers.SamehadakuAdapter
import com.himeeve.app.providers.VidPrimeAdapter
import com.himeeve.app.providers.WikimediaCommonsAdapter
import com.himeeve.app.utils.ContentDeduplicator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Modular catalog repository for HimeEve.
 *
 * Combines live backend (/api/catalog), Samehadaku, Anoboy, Curated Catalog,
 * Blender Open Movies, Library of Congress, Wikimedia Commons, IPTV-org,
 * and dynamic custom_json manifests. Strictly enforces playable-only gating.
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
                105 -> fetchByGenreKeyword("noir", "misteri", page = page)
                106 -> fetchByGenreKeyword("western", page = page)
                107 -> fetchByGenreKeyword("horor", "horror", page = page)
                108 -> fetchByGenreKeyword("dokumenter", "documentary", page = page) +
                    if (page == 0) runCatching {
                        LocScreeningRoomAdapter.fetchCatalog(
                            ProviderConfig("LOC", "loc", type = "film", sourceType = "loc_screening_room"),
                            page,
                            "film"
                        )
                    }.getOrDefault(emptyList()) else emptyList()
                109 -> fetchByGenreKeyword("bisu", "silent", page = page) +
                    if (page == 0) runCatching {
                        WikimediaCommonsAdapter.fetchCatalog(
                            ProviderConfig("WikiSilent", "wikiSilent", type = "film", sourceType = "wikimedia_commons", query = "Category:Silent_films"),
                            page,
                            "film"
                        )
                    }.getOrDefault(emptyList()) else emptyList()
                110 -> IptvOrgAdapter.fetchCatalog(
                    ProviderConfig("IPTV", "iptv", type = "film", sourceType = "iptv_org"),
                    page,
                    "all"
                ) + fetchByGenreKeyword("live", page = page)
                3 -> fetchCategoryCatalog("anime", Genre(3, "Animasi"), page)
                4 -> fetchByGenreKeyword("komedi", "comedy", page = page)
                7 -> fetchByGenreKeyword("sci-fi", "scifi", "cyberpunk", page = page)
                8 -> fetchByGenreKeyword("misteri", "mystery", "thriller", page = page)
                else -> fetchBalancedHomeCatalog(page)
            }

            items.filter { VidPrimeAdapter.ownsId(it.id) }.forEach { VidPrimeAdapter.remember(it) }
            val deduped = ContentDeduplicator.deduplicate(items.filter { it.id > 0 && it.title.isNotBlank() && it.hasPlayableStream })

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

    private suspend fun fetchByGenreKeyword(vararg keywords: String, page: Int): List<Movie> = coroutineScope {
        if (page > 1) return@coroutineScope emptyList()
        val lowered = keywords.map { it.lowercase() }
        val curatedMatches = CuratedCatalogAdapter.getAllCached().filter { movie ->
            lowered.any { kw ->
                movie.genres.any { it.title.lowercase().contains(kw) } ||
                    movie.title.lowercase().contains(kw) ||
                    movie.description.lowercase().contains(kw)
            }
        }
        val backendDef = async {
            runCatching {
                BackendCatalogAdapter.fetchByCategory("all", limitPerProvider = 10).filter { movie ->
                    lowered.any { kw ->
                        movie.genres.any { it.title.lowercase().contains(kw) } ||
                            movie.title.lowercase().contains(kw) ||
                            movie.description.lowercase().contains(kw) ||
                            movie.status.lowercase().contains(kw)
                    }
                }
            }.getOrDefault(emptyList())
        }
        val animeSearchDef = async {
            if (lowered.any { it in setOf("komedi", "comedy", "sci-fi", "horor", "horror", "misteri", "mystery") }) {
                runCatching {
                    SamehadakuAdapter.fetchPopular(page).filter { movie ->
                        lowered.any { kw -> movie.genres.any { it.title.lowercase().contains(kw) } }
                    }
                }.getOrDefault(emptyList())
            } else emptyList()
        }
        (curatedMatches + backendDef.await() + animeSearchDef.await()).filter { it.hasPlayableStream }
    }

    private suspend fun fetchBalancedHomeCatalog(page: Int): List<Movie> = coroutineScope {
        if (page >= 2) return@coroutineScope emptyList()
        if (page == 0) {
            val curated = CuratedCatalogAdapter.getBalancedHome()
            val backendAnimeDef = async { runCatching { BackendCatalogAdapter.fetchByCategory("anime", 8) }.getOrDefault(emptyList()) }
            val backendFilmDef = async { runCatching { BackendCatalogAdapter.fetchByCategory("film", 8) }.getOrDefault(emptyList()) }
            val backendTokuDef = async { runCatching { BackendCatalogAdapter.fetchByCategory("tokusatsu", 10) }.getOrDefault(emptyList()) }
            val samehadakuDef = async { runCatching { SamehadakuAdapter.fetchPopular(0).take(14) }.getOrDefault(emptyList()) }
            val anoboyDef = async { runCatching { AnoboyAdapter.fetchHome(0).take(12) }.getOrDefault(emptyList()) }
            val locDef = async {
                runCatching {
                    LocScreeningRoomAdapter.fetchCatalog(
                        ProviderConfig("LOC", "loc", type = "film", sourceType = "loc_screening_room"),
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
            val vidPrimeFilmDef = async {
                runCatching {
                    VidPrimeAdapter.fetchCatalog(
                        ProviderConfig("VidPrime", "vidprime", type = "film", sourceType = "vidprime"), 0, "film"
                    )
                }.getOrDefault(emptyList())
            }
            val vidPrimeAllDef = async {
                runCatching {
                    VidPrimeAdapter.fetchCatalog(
                        ProviderConfig("VidPrime", "vidprime", type = "all", sourceType = "vidprime"), 0, "all"
                    )
                }.getOrDefault(emptyList())
            }

            val liveExtras = interleave(
                listOf(
                    vidPrimeFilmDef.await(),
                    vidPrimeAllDef.await(),
                    samehadakuDef.await(),
                    anoboyDef.await(),
                    backendAnimeDef.await(),
                    backendFilmDef.await(),
                    backendTokuDef.await(),
                    blenderDef.await(),
                    locDef.await(),
                    liveDef.await()
                )
            ).filter { it.hasPlayableStream }
            return@coroutineScope if (curated.isNotEmpty()) curated + liveExtras else liveExtras
        }

        val samehadakuRecentDef = async { runCatching { SamehadakuAdapter.fetchRecent(page).take(10) }.getOrDefault(emptyList()) }
        val samehadakuMoviesDef = async { runCatching { SamehadakuAdapter.fetchMovies(0).take(10) }.getOrDefault(emptyList()) }
        val anoboyPageDef = async { runCatching { AnoboyAdapter.fetchHome(page).take(10) }.getOrDefault(emptyList()) }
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
        interleave(
            listOf(
                samehadakuRecentDef.await(),
                samehadakuMoviesDef.await(),
                anoboyPageDef.await(),
                locDef.await(),
                iptvDef.await()
            )
        ).filter { it.hasPlayableStream }
    }

    private suspend fun fetchCategoryCatalog(
        category: String,
        badge: Genre,
        page: Int
    ): List<Movie> = coroutineScope {
        val curated = if (page == 0) CuratedCatalogAdapter.getByCategory(category) else emptyList()
        val backendDef = async {
            if (page == 0) {
                runCatching { BackendCatalogAdapter.fetchByCategory(category, limitPerProvider = 15) }.getOrDefault(emptyList())
            } else emptyList()
        }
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

        val animeExtrasDef = async {
            when (category.lowercase()) {
                "anime" -> {
                    val sameha = runCatching {
                        if (page == 0) SamehadakuAdapter.fetchPopular(0) + SamehadakuAdapter.fetchMovies(0)
                        else SamehadakuAdapter.fetchRecent(page)
                    }.getOrDefault(emptyList())
                    val anoboy = runCatching { AnoboyAdapter.fetchHome(page) }.getOrDefault(emptyList())
                    val vidPrime = runCatching { VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "anime", sourceType = "vidprime"), page, "anime") }.getOrDefault(emptyList())
                    interleave(listOf(vidPrime, sameha, anoboy))
                }
                "tokusatsu" -> {
                    if (page == 0) {
                        val s1 = async { runCatching { SamehadakuAdapter.search("kamen rider") }.getOrDefault(emptyList()) }
                        val s2 = async { runCatching { SamehadakuAdapter.search("ultraman") }.getOrDefault(emptyList()) }
                        val s3 = async { runCatching { AnoboyAdapter.search("kamen rider") }.getOrDefault(emptyList()) }
                        val vidPrime = async { runCatching { VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "tokusatsu", sourceType = "vidprime"), 0, "tokusatsu") }.getOrDefault(emptyList()) }
                        (vidPrime.await() + s1.await() + s2.await() + s3.await()).map { m ->
                            m.copy(genres = (listOf(Genre(102, "Tokusatsu")) + m.genres).distinctBy { it.id })
                        }
                    } else emptyList()
                }
                "film" -> runCatching {
                    VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "film", sourceType = "vidprime"), page, "film")
                }.getOrDefault(emptyList())
                else -> emptyList()
            }
        }

        (animeExtrasDef.await() + backendDef.await() + curated + liveDef.await())
            .filter { it.hasPlayableStream }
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
