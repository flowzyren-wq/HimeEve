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
import com.himeeve.app.providers.OploverzAdapter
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
            101 -> "anime"
            104 -> "donghua"
            102 -> "tokusatsu"
            103 -> "film"
            else -> "anime"
        }
        val fastSeed = MovieRepository.filterAndEnrichValidMedia(
            runCatching {
                withTimeoutOrNull(1_800L) {
                    BackendCatalogAdapter.fetchByCategory(cat, limitPerProvider = 16)
                }.orEmpty()
            }.getOrDefault(emptyList()),
            resolveMissingPosters = false
        )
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
                    101 -> {
                        val anirakuDef = async { withTimeoutOrNull(4_200L) { runCatching { AnirakuAdapter.fetchPopular(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val samehadakuDef = async {
                            withTimeoutOrNull(4_000L) {
                                runCatching {
                                    if (page == 0) SamehadakuAdapter.fetchPopular(0) + SamehadakuAdapter.fetchMovies(0)
                                    else SamehadakuAdapter.fetchRecent(page) + SamehadakuAdapter.fetchMovies(page)
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                        val oploverzDef = async { withTimeoutOrNull(3_800L) { runCatching { OploverzAdapter.fetchLatest(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val donghubKompiDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghubAnimekompiAdapter.fetchHome(page).filter { m -> m.genres.any { it.id == 101 } } }.getOrDefault(emptyList()) }.orEmpty() }
                        val dmAnimeDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchAnimeCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val plutoAnimeDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchAnime(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val backendAnimeDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("anime", 20) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val dynamicAnimeDef = async { fetchCategoryDynamic("anime", Genre(101, "Anime"), page) }
                        oploverzDef.await() + anirakuDef.await() + samehadakuDef.await() + donghubKompiDef.await() +
                            dmAnimeDef.await() + plutoAnimeDef.await() + backendAnimeDef.await() + dynamicAnimeDef.await()
                    }
                    104 -> {
                        val donghuaDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghuaAdapter.fetchHome(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val donghiveDef = async { withTimeoutOrNull(4_500L) { runCatching { DonghubAnimekompiAdapter.fetchDonghuaHome(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val dmDonghuaDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchDonghuaCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val backendDonghuaDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("donghua", 20) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val dynamicDonghuaDef = async { fetchCategoryDynamic("donghua", Genre(104, "Donghua"), page) }
                        (donghiveDef.await() + donghuaDef.await() + dmDonghuaDef.await() + backendDonghuaDef.await() + dynamicDonghuaDef.await())
                            .map { m -> m.copy(genres = (listOf(Genre(104, "Donghua")) + m.genres.filter { it.id != 101 && it.id != 4 }).distinctBy { it.id }) }
                    }
                    102 -> {
                        val plutoTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchTokusatsu(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val dmTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchTokusatsuCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val backendTokuDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("tokusatsu", 20) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val samehaTokuDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { SamehadakuAdapter.search("kamen rider") }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val dynamicTokuDef = async { fetchCategoryDynamic("tokusatsu", Genre(102, "Tokusatsu"), page) }
                        (plutoTokuDef.await() + dmTokuDef.await() +
                            backendTokuDef.await() + samehaTokuDef.await() + dynamicTokuDef.await())
                            .map { m -> m.copy(genres = (listOf(Genre(102, "Tokusatsu")) + m.genres.filter { it.id != 101 && it.id != 103 && it.id != 104 }).distinctBy { it.id }) }
                    }
                    103 -> {
                        val plutoFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchMovies(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val dmFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchFilmCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                        val backendFilmDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("film", 20) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val dynamicFilmDef = async { fetchCategoryDynamic("film", Genre(103, "Film"), page) }
                        plutoFilmDef.await() + dmFilmDef.await() + backendFilmDef.await() + dynamicFilmDef.await()
                    }
                    1, 2, 4, 5, 6, 7, 8, 9, 107 -> {
                        val kw = when (genreId) {
                            1 -> listOf("aksi", "action")
                            2 -> listOf("petualangan", "adventure")
                            4 -> listOf("komedi", "comedy")
                            5 -> listOf("drama")
                            6 -> listOf("fantasi", "fantasy")
                            7 -> listOf("sci-fi", "scifi")
                            8 -> listOf("misteri", "mystery", "thriller")
                            9 -> listOf("romansa", "romance")
                            else -> listOf("horor", "horror")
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
                        val oploverzDef = async { withTimeoutOrNull(3_800L) { runCatching { OploverzAdapter.fetchLatest(page).take(10) }.getOrDefault(emptyList()) }.orEmpty() }
                        val anirakuDef = async { withTimeoutOrNull(4_200L) { runCatching { AnirakuAdapter.fetchPopular(page).take(10) }.getOrDefault(emptyList()) }.orEmpty() }
                        val samehadakuDef = async {
                            withTimeoutOrNull(4_000L) {
                                runCatching {
                                    if (page == 0) SamehadakuAdapter.fetchPopular(0).take(12) else SamehadakuAdapter.fetchRecent(page).take(10)
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                        val donghuaDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghuaAdapter.fetchHome(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
                        val donghubKompiDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghubAnimekompiAdapter.fetchHome(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
                        val plutoTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchTokusatsu(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
                        val backendAnimeDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("anime", 12) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val backendDonghuaDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("donghua", 10) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val backendTokuDef = async {
                            if (page == 0) withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("tokusatsu", 12) }.getOrDefault(emptyList()) }.orEmpty()
                            else emptyList()
                        }
                        val dynamicAnime = async { fetchCategoryDynamic("anime", Genre(101, "Anime"), page) }
                        val dynamicDonghua = async { fetchCategoryDynamic("donghua", Genre(104, "Donghua"), page) }
                        val dynamicToku = async { fetchCategoryDynamic("tokusatsu", Genre(102, "Tokusatsu"), page) }
                        oploverzDef.await() + anirakuDef.await() + samehadakuDef.await() + donghuaDef.await() + donghubKompiDef.await() +
                            plutoTokuDef.await() +
                            backendAnimeDef.await() + backendDonghuaDef.await() + backendTokuDef.await() +
                            dynamicAnime.await() + dynamicDonghua.await() + dynamicToku.await()
                    }
                }
            }.let { MovieRepository.filterAndEnrichValidMedia(it) }
            val result = movies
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
            .filter {
                it.sourceType != "curated_catalog" &&
                    it.sourceType != "archive_org" &&
                    it.sourceType != "iptv_org" &&
                    it.sourceType != "peertube_federated" &&
                    it.sourceType != "peertube_channel"
            }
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
