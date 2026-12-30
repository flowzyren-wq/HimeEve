package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.providers.AnirakuAdapter
import com.himeeve.app.providers.AnoboyAdapter
import com.himeeve.app.providers.BackendCatalogAdapter
import com.himeeve.app.providers.CuratedCatalogAdapter
import com.himeeve.app.providers.DailymotionAdapter
import com.himeeve.app.providers.DonghuaAdapter
import com.himeeve.app.providers.DonghubAnimekompiAdapter
import com.himeeve.app.providers.IptvOrgAdapter
import com.himeeve.app.providers.LocScreeningRoomAdapter
import com.himeeve.app.providers.NimegamiWinbuAdapter
import com.himeeve.app.providers.PeerTubeFederatedAdapter
import com.himeeve.app.providers.PlutoVodAdapter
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Modular catalog repository for HimeEve.
 *
 * Combines live backend (/api/catalog), Samehadaku, Anoboy, Curated Catalog,
 * Blender Open Movies, Library of Congress, Wikimedia Commons, IPTV-org,
 * and dynamic custom_json manifests. Strictly enforces playable-only gating.
 */
class MovieRepository : BaseRepository() {

    private val openVideo = OpenVideoRepository()

    fun getMoviesStreaming(
        page: Int = 0,
        genreId: Int = 0,
        filterType: FilterType = FilterType.DEFAULT
    ): Flow<List<Movie>> = channelFlow {
        if (page > 0) {
            send(getMovies(page, genreId, filterType))
            return@channelFlow
        }
        val cat = when (genreId) {
            101, 3 -> "anime"
            102 -> "tokusatsu"
            103 -> "film"
            else -> "all"
        }
        val curated = if (cat == "all") {
            CuratedCatalogAdapter.getBalancedHome()
        } else {
            CuratedCatalogAdapter.getByCategory(cat)
        }
        val fastSeed = (curated + runCatching {
            withTimeoutOrNull(1_800L) {
                BackendCatalogAdapter.fetchByCategory(cat, limitPerProvider = 12)
            }.orEmpty()
        }.getOrDefault(emptyList()))
            .filter {
                it.id > 0 &&
                    it.title.isNotBlank() &&
                    it.hasPlayableStream &&
                    !ProviderManager.isMarkedUnavailable(it.id) &&
                    com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(it.title, it.description)
            }
            .distinctBy { "${it.type}_${it.id}" }

        if (fastSeed.isNotEmpty()) {
            send(fastSeed)
        }
        val full = getMovies(page = 0, genreId = genreId, filterType = filterType)
        if (full.isNotEmpty() || fastSeed.isEmpty()) {
            send(full)
        }
    }.flowOn(Dispatchers.IO)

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
            val deduped = ContentDeduplicator.deduplicate(
                items.filter {
                    it.id > 0 &&
                        it.title.isNotBlank() &&
                        it.hasPlayableStream &&
                        !ProviderManager.isMarkedUnavailable(it.id) &&
                        com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(it.title, it.description)
                }
            )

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
            val backendAnimeDef = async { withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("anime", 8) }.getOrDefault(emptyList()) }.orEmpty() }
            val backendFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("film", 8) }.getOrDefault(emptyList()) }.orEmpty() }
            val backendTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("tokusatsu", 10) }.getOrDefault(emptyList()) }.orEmpty() }
            val samehadakuDef = async { withTimeoutOrNull(3_800L) { runCatching { SamehadakuAdapter.fetchPopular(0).take(10) }.getOrDefault(emptyList()) }.orEmpty() }
            val anirakuDef = async { withTimeoutOrNull(3_800L) { runCatching { AnirakuAdapter.fetchPopular(0).take(10) }.getOrDefault(emptyList()) }.orEmpty() }
            val donghuaDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghuaAdapter.fetchHome(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val donghubKompiDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghubAnimekompiAdapter.fetchHome(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val winbuFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { NimegamiWinbuAdapter.fetchWinbuFilms(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val plutoTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchTokusatsu(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val plutoFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchMovies(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val dmTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchTokusatsuCatalog(0).take(6) }.getOrDefault(emptyList()) }.orEmpty() }
            val anoboyDef = async { withTimeoutOrNull(3_800L) { runCatching { AnoboyAdapter.fetchHome(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val locDef = async {
                withTimeoutOrNull(3_800L) {
                    runCatching {
                        LocScreeningRoomAdapter.fetchCatalog(
                            ProviderConfig("LOC", "loc", type = "film", sourceType = "loc_screening_room"),
                            page = 0,
                            category = "film"
                        ).take(8)
                    }.getOrDefault(emptyList())
                }.orEmpty()
            }
            val liveDef = async {
                withTimeoutOrNull(3_500L) {
                    runCatching {
                        IptvOrgAdapter.fetchCatalog(
                            ProviderConfig("IPTV", "iptv", type = "film", sourceType = "iptv_org"),
                            page = 0,
                            category = "all"
                        ).take(6)
                    }.getOrDefault(emptyList())
                }.orEmpty()
            }
            val blenderDef = async {
                if (curated.none { it.genres.any { g -> g.id == 101 } }) {
                    withTimeoutOrNull(3_500L) {
                        runCatching { openVideo.fetchBlenderOpenMovies(10) }.getOrDefault(emptyList())
                    }.orEmpty()
                } else emptyList()
            }
            val vidPrimeFilmDef = async {
                withTimeoutOrNull(4_000L) {
                    runCatching {
                        VidPrimeAdapter.fetchCatalog(
                            ProviderConfig("VidPrime", "vidprime", type = "film", sourceType = "vidprime"), 0, "film"
                        )
                    }.getOrDefault(emptyList())
                }.orEmpty()
            }
            val vidPrimeAllDef = async {
                withTimeoutOrNull(4_000L) {
                    runCatching {
                        VidPrimeAdapter.fetchCatalog(
                            ProviderConfig("VidPrime", "vidprime", type = "all", sourceType = "vidprime"), 0, "all"
                        )
                    }.getOrDefault(emptyList())
                }.orEmpty()
            }

            val liveExtras = interleave(
                listOf(
                    vidPrimeFilmDef.await(),
                    vidPrimeAllDef.await(),
                    anirakuDef.await(),
                    samehadakuDef.await(),
                    donghubKompiDef.await(),
                    plutoFilmDef.await(),
                    plutoTokuDef.await(),
                    winbuFilmDef.await(),
                    donghuaDef.await(),
                    dmTokuDef.await(),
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

        val samehadakuRecentDef = async { withTimeoutOrNull(3_800L) { runCatching { SamehadakuAdapter.fetchRecent(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
        val anirakuMoreDef = async { withTimeoutOrNull(3_800L) { runCatching { AnirakuAdapter.fetchPopular(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
        val plutoMoreDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchMovies(1).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
        val dmFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchFilmCatalog(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
        val ptTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { PeerTubeFederatedAdapter.fetchTokusatsuCatalog(page).take(6) }.getOrDefault(emptyList()) }.orEmpty() }
        val anoboyPageDef = async { withTimeoutOrNull(3_800L) { runCatching { AnoboyAdapter.fetchHome(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
        val locDef = async {
            withTimeoutOrNull(3_800L) {
                runCatching {
                    LocScreeningRoomAdapter.fetchCatalog(
                        ProviderConfig("LOC", "loc", type = "film", sourceType = "loc_screening_room"),
                        page = page,
                        category = "film"
                    ).take(8)
                }.getOrDefault(emptyList())
            }.orEmpty()
        }
        interleave(
            listOf(
                anirakuMoreDef.await(),
                samehadakuRecentDef.await(),
                plutoMoreDef.await(),
                dmFilmDef.await(),
                ptTokuDef.await(),
                anoboyPageDef.await(),
                locDef.await()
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
                withTimeoutOrNull(3_800L) {
                    runCatching { BackendCatalogAdapter.fetchByCategory(category, limitPerProvider = 20) }.getOrDefault(emptyList())
                }.orEmpty()
            } else emptyList()
        }
        val dynamicConfigs = ProviderRegistry.getCachedActiveByCategory(category)
            .filter { it.sourceType != "curated_catalog" && it.sourceType != "archive_org" }

        val liveDef = async {
            if (dynamicConfigs.isNotEmpty()) {
                val lists = dynamicConfigs.map { cfg ->
                    async {
                        withTimeoutOrNull(3_800L) {
                            ProviderManager.fetchFromConfig(
                                config = cfg,
                                page = page,
                                category = category,
                                badge = badge
                            )
                        }.orEmpty()
                    }
                }.map { it.await() }
                interleave(lists)
            } else emptyList()
        }

        val categoryExtrasDef = async {
            when (category.lowercase()) {
                "anime" -> {
                    val vidPrime = async { withTimeoutOrNull(4_000L) { runCatching { VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "anime", sourceType = "vidprime"), page, "anime") }.getOrDefault(emptyList()) }.orEmpty() }
                    val aniraku = async { withTimeoutOrNull(4_200L) { runCatching { AnirakuAdapter.fetchPopular(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val sameha = async {
                        withTimeoutOrNull(4_000L) {
                            runCatching {
                                if (page == 0) SamehadakuAdapter.fetchPopular(0) + SamehadakuAdapter.fetchMovies(0)
                                else SamehadakuAdapter.fetchRecent(page) + SamehadakuAdapter.fetchMovies(page)
                            }.getOrDefault(emptyList())
                        }.orEmpty()
                    }
                    val donghubKompi = async { withTimeoutOrNull(3_800L) { runCatching { DonghubAnimekompiAdapter.fetchHome(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val donghua = async { withTimeoutOrNull(3_800L) { runCatching { DonghuaAdapter.fetchHome(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val nime = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) NimegamiWinbuAdapter.fetchNimegamiHome() + NimegamiWinbuAdapter.fetchWinbuAnime(0) else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                    val anoboy = async { withTimeoutOrNull(3_800L) { runCatching { AnoboyAdapter.fetchHome(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val dmAnime = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchAnimeCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val ptAnime = async { withTimeoutOrNull(3_800L) { runCatching { PeerTubeFederatedAdapter.fetchAnimeCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val pluto = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchAnime(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    interleave(listOf(vidPrime.await(), aniraku.await(), sameha.await(), donghubKompi.await(), donghua.await(), nime.await(), anoboy.await(), dmAnime.await(), ptAnime.await(), pluto.await()))
                }
                "film" -> {
                    val vidPrime = async { withTimeoutOrNull(4_000L) { runCatching { VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "film", sourceType = "vidprime"), page, "film") }.getOrDefault(emptyList()) }.orEmpty() }
                    val pluto = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchMovies(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val winbu = async { withTimeoutOrNull(3_800L) { runCatching { NimegamiWinbuAdapter.fetchWinbuFilms(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val samehaMovies = async { withTimeoutOrNull(3_800L) { runCatching { SamehadakuAdapter.fetchMovies(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val dm = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchFilmCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val pt = async { withTimeoutOrNull(3_800L) { runCatching { PeerTubeFederatedAdapter.fetchFilmCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    interleave(listOf(vidPrime.await(), pluto.await(), winbu.await(), samehaMovies.await(), dm.await(), pt.await()))
                }
                "tokusatsu" -> {
                    val vidPrime = async { withTimeoutOrNull(4_000L) { runCatching { VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "tokusatsu", sourceType = "vidprime"), page, "tokusatsu") }.getOrDefault(emptyList()) }.orEmpty() }
                    val pluto = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchTokusatsu(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val dm = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchTokusatsuCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val pt = async { withTimeoutOrNull(3_800L) { runCatching { PeerTubeFederatedAdapter.fetchTokusatsuCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val nime = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) NimegamiWinbuAdapter.fetchNimegamiTokusatsu() else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                    val s1 = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) AnirakuAdapter.search("kamen rider") else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                    val s2 = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) SamehadakuAdapter.search("kamen rider") else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                    val s3 = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) AnoboyAdapter.search("kamen rider") else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                    interleave(listOf(vidPrime.await(), pluto.await(), dm.await(), pt.await(), nime.await(), s1.await(), s2.await(), s3.await())).map { m ->
                        m.copy(genres = (listOf(Genre(102, "Tokusatsu")) + m.genres).distinctBy { it.id })
                    }
                }
                else -> emptyList()
            }
        }

        (categoryExtrasDef.await() + backendDef.await() + curated + liveDef.await())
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
