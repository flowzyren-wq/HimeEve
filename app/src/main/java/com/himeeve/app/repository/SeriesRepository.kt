package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Series
import com.himeeve.app.providers.AnirakuAdapter
import com.himeeve.app.providers.AnoboyAdapter
import com.himeeve.app.providers.BackendCatalogAdapter
import com.himeeve.app.providers.CuratedCatalogAdapter
import com.himeeve.app.providers.DailymotionAdapter
import com.himeeve.app.providers.DonghuaAdapter
import com.himeeve.app.providers.DonghubAnimekompiAdapter
import com.himeeve.app.providers.IptvOrgAdapter
import com.himeeve.app.providers.NimegamiWinbuAdapter
import com.himeeve.app.providers.PeerTubeFederatedAdapter
import com.himeeve.app.providers.PlutoVodAdapter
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Modular series/episodic repository backed strictly by playable providers
 * (Aniraku, Samehadaku, Donghua, Nimegami/Winbu, Anoboy, Pluto VOD, Dailymotion,
 * PeerTube Federated, Backend Catalog, Curated, Blender, IPTV-org, and custom_json).
 */
class SeriesRepository : BaseRepository() {

    private val openVideo = OpenVideoRepository()

    fun getSeriesStreaming(
        page: Int = 0,
        genreId: Int = 0,
        filterType: FilterType = FilterType.DEFAULT
    ): Flow<List<Series>> = channelFlow {
        if (page > 0) {
            send(getSeries(page, genreId, filterType))
            return@channelFlow
        }
        val cat = when (genreId) {
            101, 3 -> "anime"
            102 -> "tokusatsu"
            103 -> "film"
            else -> "anime"
        }
        val curated = CuratedCatalogAdapter.getByCategory(cat)
        val fastSeed = (curated + runCatching {
            withTimeoutOrNull(1_800L) {
                BackendCatalogAdapter.fetchByCategory(cat, limitPerProvider = 12)
            }.orEmpty()
        }.getOrDefault(emptyList()))
            .filter { it.id > 0 && it.title.isNotBlank() && it.hasPlayableStream }
            .distinctBy { "${it.type}_${it.id}" }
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
        if (fastSeed.isNotEmpty()) {
            send(fastSeed)
        }
        val full = getSeries(page = 0, genreId = genreId, filterType = filterType)
        if (full.isNotEmpty() || fastSeed.isEmpty()) {
            send(full)
        }
    }.flowOn(Dispatchers.IO)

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
                        val blenderDef = async {
                            if (page == 0) withTimeoutOrNull(3_500L) { runCatching { openVideo.fetchBlenderOpenMovies(12) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val anirakuDef = async { withTimeoutOrNull(4_200L) { runCatching { AnirakuAdapter.fetchPopular(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val samehadakuDef = async {
                            withTimeoutOrNull(4_000L) {
                                runCatching {
                                    if (page == 0) SamehadakuAdapter.fetchPopular(0) + SamehadakuAdapter.fetchMovies(0)
                                    else SamehadakuAdapter.fetchRecent(page) + SamehadakuAdapter.fetchMovies(page)
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                        val donghubKompiDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghubAnimekompiAdapter.fetchHome(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val donghuaDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghuaAdapter.fetchHome(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val nimeDef = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) NimegamiWinbuAdapter.fetchNimegamiHome() + NimegamiWinbuAdapter.fetchWinbuAnime(0) else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                        val dmAnimeDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchAnimeCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val ptAnimeDef = async { withTimeoutOrNull(3_800L) { runCatching { PeerTubeFederatedAdapter.fetchAnimeCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val plutoAnimeDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchAnime(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val anoboyDef = async {
                            withTimeoutOrNull(3_800L) {
                                runCatching { AnoboyAdapter.fetchHome(page) }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                        val backendAnimeDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("anime", 20) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val dynamicAnimeDef = async { fetchCategoryDynamic("anime", Genre(101, "Anime"), page) }
                        val vidPrimeDef = async {
                            withTimeoutOrNull(4_000L) {
                                runCatching {
                                    VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "anime", sourceType = "vidprime"), page, "anime")
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                        vidPrimeDef.await() + anirakuDef.await() + samehadakuDef.await() + donghubKompiDef.await() +
                            donghuaDef.await() + nimeDef.await() + dmAnimeDef.await() + ptAnimeDef.await() +
                            plutoAnimeDef.await() + anoboyDef.await() + backendAnimeDef.await() + curated + blenderDef.await() + dynamicAnimeDef.await()
                    }
                    102 -> {
                        val curated = if (page == 0) CuratedCatalogAdapter.getByCategory("tokusatsu") else emptyList()
                        val plutoTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchTokusatsu(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val dmTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchTokusatsuCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val ptTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { PeerTubeFederatedAdapter.fetchTokusatsuCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val nimeTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) NimegamiWinbuAdapter.fetchNimegamiTokusatsu() else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                        val backendTokuDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("tokusatsu", 20) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val anoboyTokuDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { AnoboyAdapter.search("kamen rider") }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val samehaTokuDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { SamehadakuAdapter.search("kamen rider") }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val dynamicTokuDef = async { fetchCategoryDynamic("tokusatsu", Genre(102, "Tokusatsu"), page) }
                        val vidPrimeTokuDef = async {
                            withTimeoutOrNull(4_000L) {
                                runCatching {
                                    VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "tokusatsu", sourceType = "vidprime"), page, "tokusatsu")
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                        (vidPrimeTokuDef.await() + plutoTokuDef.await() + dmTokuDef.await() + ptTokuDef.await() + nimeTokuDef.await() +
                            backendTokuDef.await() + anoboyTokuDef.await() + samehaTokuDef.await() + curated + dynamicTokuDef.await())
                            .map { m -> m.copy(genres = (listOf(Genre(102, "Tokusatsu")) + m.genres).distinctBy { it.id }) }
                    }
                    103 -> {
                        val plutoFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchMovies(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val winbuFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { NimegamiWinbuAdapter.fetchWinbuFilms(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val dmFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchFilmCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val ptFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { PeerTubeFederatedAdapter.fetchFilmCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val backendFilmDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("film", 20) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val vidPrimeFilmDef = async {
                            withTimeoutOrNull(4_000L) {
                                runCatching {
                                    VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "film", sourceType = "vidprime"), page, "film")
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                        val dynamicFilmDef = async { fetchCategoryDynamic("film", Genre(103, "Film"), page) }
                        vidPrimeFilmDef.await() + plutoFilmDef.await() + winbuFilmDef.await() + dmFilmDef.await() + ptFilmDef.await() +
                            backendFilmDef.await() + dynamicFilmDef.await()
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
                        val samehaDef = async { withTimeoutOrNull(3_800L) { runCatching { SamehadakuAdapter.fetchPopular(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val backendAllDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("all", 10) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        (samehaDef.await() + backendAllDef.await()).filter { m ->
                            kw.any { k ->
                                m.genres.any { it.title.lowercase().contains(k) } ||
                                    m.title.lowercase().contains(k) ||
                                    m.description.lowercase().contains(k)
                            }
                        }
                    }
                    else -> {
                        val curated = if (page == 0) CuratedCatalogAdapter.getByCategory("anime") else emptyList()
                        val anirakuDef = async { withTimeoutOrNull(4_200L) { runCatching { AnirakuAdapter.fetchPopular(page).take(10) }.getOrDefault(emptyList()) }.orEmpty() }
                        val samehadakuDef = async {
                            withTimeoutOrNull(4_000L) {
                                runCatching {
                                    if (page == 0) SamehadakuAdapter.fetchPopular(0).take(12) else SamehadakuAdapter.fetchRecent(page).take(10)
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                        val donghubKompiDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghubAnimekompiAdapter.fetchHome(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
                        val donghuaDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghuaAdapter.fetchHome(page).take(10) }.getOrDefault(emptyList()) }.orEmpty() }
                        val plutoTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchTokusatsu(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
                        val anoboyDef = async {
                            withTimeoutOrNull(3_800L) {
                                runCatching { AnoboyAdapter.fetchHome(page).take(10) }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                        val backendAnimeDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("anime", 12) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val backendTokuDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("tokusatsu", 12) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val dynamicAnime = async { fetchCategoryDynamic("anime", Genre(101, "Anime"), page) }
                        val dynamicToku = async { fetchCategoryDynamic("tokusatsu", Genre(102, "Tokusatsu"), page) }
                        val liveAnim = async {
                            withTimeoutOrNull(3_500L) {
                                runCatching {
                                    IptvOrgAdapter.fetchCatalog(ProviderConfig("IPTV", "iptv", type = "anime", sourceType = "iptv_org"), page, "anime")
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                        val vidPrimeAll = async {
                            withTimeoutOrNull(4_000L) {
                                runCatching {
                                    VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "all", sourceType = "vidprime"), page, "all")
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                        vidPrimeAll.await() + anirakuDef.await() + samehadakuDef.await() + donghubKompiDef.await() +
                            donghuaDef.await() + plutoTokuDef.await() + anoboyDef.await() +
                            backendAnimeDef.await() + backendTokuDef.await() +
                            curated + dynamicAnime.await() + dynamicToku.await() + liveAnim.await()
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
            async {
                withTimeoutOrNull(3_800L) {
                    ProviderManager.fetchFromConfig(cfg, page, category, badge)
                }.orEmpty()
            }
        }.flatMap { it.await() }
    }
}
