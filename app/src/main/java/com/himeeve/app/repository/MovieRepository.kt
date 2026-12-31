package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.effectiveReleaseTimestampMs
import com.himeeve.app.models.isEligibleForRilisBaru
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
        val fastSeed = filterAndEnrichValidMedia(
            curated + runCatching {
                withTimeoutOrNull(1_800L) {
                    BackendCatalogAdapter.fetchByCategory(cat, limitPerProvider = 12)
                }.orEmpty()
            }.getOrDefault(emptyList()),
            resolveMissingPosters = false
        )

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
            val items = when {
                genreId == 0 && filterType == FilterType.BY_YEAR && page == 0 -> fetchLatestReleases()
                genreId == 101 -> fetchCategoryCatalog("anime", Genre(101, "Anime"), page)
                genreId == 102 -> fetchCategoryCatalog("tokusatsu", Genre(102, "Tokusatsu"), page)
                genreId == 103 -> fetchCategoryCatalog("film", Genre(103, "Film"), page)
                genreId == 105 -> fetchByGenreKeyword("noir", "misteri", page = page)
                genreId == 106 -> fetchByGenreKeyword("western", page = page)
                genreId == 107 -> fetchByGenreKeyword("horor", "horror", page = page)
                genreId == 108 -> fetchByGenreKeyword("dokumenter", "documentary", page = page)
                genreId == 109 -> fetchByGenreKeyword("bisu", "silent", page = page)
                genreId == 110 -> IptvOrgAdapter.fetchCatalog(
                    ProviderConfig("IPTV", "iptv", type = "film", sourceType = "iptv_org"),
                    page,
                    "all"
                ) + fetchByGenreKeyword("live", page = page)
                genreId == 3 -> fetchCategoryCatalog("anime", Genre(3, "Animasi"), page)
                genreId == 4 -> fetchByGenreKeyword("komedi", "comedy", page = page)
                genreId == 7 -> fetchByGenreKeyword("sci-fi", "scifi", "cyberpunk", page = page)
                genreId == 8 -> fetchByGenreKeyword("misteri", "mystery", "thriller", page = page)
                else -> fetchBalancedHomeCatalog(page)
            }

            items.filter { VidPrimeAdapter.ownsId(it.id) }.forEach { VidPrimeAdapter.remember(it) }
            val deduped = filterAndEnrichValidMedia(items)

            when (filterType) {
                FilterType.BY_YEAR -> deduped.sortedWith(
                    compareByDescending<Movie> { it.effectiveReleaseTimestampMs() }
                        .thenByDescending { it.year }
                )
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
            val oploverzDef = async { withTimeoutOrNull(4_000L) { runCatching { OploverzAdapter.fetchLatest(0).take(14) }.getOrDefault(emptyList()) }.orEmpty() }
            val samehadakuRecentDef = async { withTimeoutOrNull(3_800L) { runCatching { SamehadakuAdapter.fetchRecent(0).take(10) }.getOrDefault(emptyList()) }.orEmpty() }
            val anirakuRecentDef = async { withTimeoutOrNull(3_800L) { runCatching { AnirakuAdapter.fetchRecentReleases().take(10) }.getOrDefault(emptyList()) }.orEmpty() }
            val vidPrimeNowPlayingDef = async { withTimeoutOrNull(4_200L) { runCatching { VidPrimeAdapter.fetchLatestNowPlayingMovies(0).take(10) }.getOrDefault(emptyList()) }.orEmpty() }
            val dmRecentTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchRecentTokusatsu().take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val backendAnimeDef = async { withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("anime", 8) }.getOrDefault(emptyList()) }.orEmpty() }
            val backendFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("film", 8) }.getOrDefault(emptyList()) }.orEmpty() }
            val backendTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { BackendCatalogAdapter.fetchByCategory("tokusatsu", 10) }.getOrDefault(emptyList()) }.orEmpty() }
            val samehadakuDef = async { withTimeoutOrNull(3_800L) { runCatching { SamehadakuAdapter.fetchPopular(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val donghuaDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghuaAdapter.fetchHome(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val donghubKompiDef = async { withTimeoutOrNull(3_800L) { runCatching { DonghubAnimekompiAdapter.fetchHome(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val winbuFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { NimegamiWinbuAdapter.fetchWinbuFilms(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val plutoTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchTokusatsu(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val plutoFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchMovies(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
            val dmTokuDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchTokusatsuCatalog(0).take(6) }.getOrDefault(emptyList()) }.orEmpty() }
            val anoboyDef = async { withTimeoutOrNull(3_800L) { runCatching { AnoboyAdapter.fetchHome(0).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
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

            val merged = interleave(
                listOf(
                    oploverzDef.await(),
                    samehadakuRecentDef.await(),
                    anirakuRecentDef.await(),
                    vidPrimeNowPlayingDef.await(),
                    dmRecentTokuDef.await(),
                    samehadakuDef.await(),
                    plutoTokuDef.await(),
                    plutoFilmDef.await(),
                    vidPrimeFilmDef.await(),
                    vidPrimeAllDef.await(),
                    donghubKompiDef.await(),
                    winbuFilmDef.await(),
                    donghuaDef.await(),
                    dmTokuDef.await(),
                    anoboyDef.await(),
                    backendAnimeDef.await(),
                    backendFilmDef.await(),
                    backendTokuDef.await(),
                    liveDef.await()
                )
            ).filter { com.himeeve.app.utils.StreamingContentFilter.isValidStreamingMovie(it) }
            return@coroutineScope filterAndEnrichValidMedia(merged)
        }

        val samehadakuRecentDef = async { withTimeoutOrNull(3_800L) { runCatching { SamehadakuAdapter.fetchRecent(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
        val anirakuMoreDef = async { withTimeoutOrNull(3_800L) { runCatching { AnirakuAdapter.fetchPopular(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
        val plutoMoreDef = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchMovies(1).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
        val dmFilmDef = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchFilmCatalog(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
        val anoboyPageDef = async { withTimeoutOrNull(3_800L) { runCatching { AnoboyAdapter.fetchHome(page).take(8) }.getOrDefault(emptyList()) }.orEmpty() }
        val mergedMore = interleave(
            listOf(
                anirakuMoreDef.await(),
                samehadakuRecentDef.await(),
                plutoMoreDef.await(),
                dmFilmDef.await(),
                anoboyPageDef.await()
            )
        ).filter { com.himeeve.app.utils.StreamingContentFilter.isValidStreamingMovie(it) }
        filterAndEnrichValidMedia(mergedMore)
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
                    val oploverz = async { withTimeoutOrNull(3_800L) { runCatching { OploverzAdapter.fetchLatest(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val donghubKompi = async { withTimeoutOrNull(3_800L) { runCatching { DonghubAnimekompiAdapter.fetchHome(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val donghua = async { withTimeoutOrNull(3_800L) { runCatching { DonghuaAdapter.fetchHome(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val nime = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) NimegamiWinbuAdapter.fetchNimegamiHome() + NimegamiWinbuAdapter.fetchWinbuAnime(0) else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                    val anoboy = async { withTimeoutOrNull(3_800L) { runCatching { AnoboyAdapter.fetchHome(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val dmAnime = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchAnimeCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val pluto = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchAnime(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    interleave(listOf(oploverz.await(), vidPrime.await(), aniraku.await(), sameha.await(), donghubKompi.await(), donghua.await(), nime.await(), anoboy.await(), dmAnime.await(), pluto.await()))
                }
                "film" -> {
                    val vidPrime = async { withTimeoutOrNull(4_000L) { runCatching { VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "film", sourceType = "vidprime"), page, "film") }.getOrDefault(emptyList()) }.orEmpty() }
                    val pluto = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchMovies(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val winbu = async { withTimeoutOrNull(3_800L) { runCatching { NimegamiWinbuAdapter.fetchWinbuFilms(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val samehaMovies = async { withTimeoutOrNull(3_800L) { runCatching { SamehadakuAdapter.fetchMovies(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val dm = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchFilmCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    interleave(listOf(vidPrime.await(), pluto.await(), winbu.await(), samehaMovies.await(), dm.await()))
                }
                "tokusatsu" -> {
                    val vidPrime = async { withTimeoutOrNull(4_000L) { runCatching { VidPrimeAdapter.fetchCatalog(ProviderConfig("VidPrime", "vidprime", type = "tokusatsu", sourceType = "vidprime"), page, "tokusatsu") }.getOrDefault(emptyList()) }.orEmpty() }
                    val pluto = async { withTimeoutOrNull(3_800L) { runCatching { PlutoVodAdapter.fetchTokusatsu(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val dm = async { withTimeoutOrNull(3_800L) { runCatching { DailymotionAdapter.fetchTokusatsuCatalog(page) }.getOrDefault(emptyList()) }.orEmpty() }
                    val nime = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) NimegamiWinbuAdapter.fetchNimegamiTokusatsu() else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                    val s1 = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) AnirakuAdapter.search("kamen rider") else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                    val s2 = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) SamehadakuAdapter.search("kamen rider") else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                    val s3 = async { withTimeoutOrNull(3_800L) { runCatching { if (page == 0) AnoboyAdapter.search("kamen rider") else emptyList() }.getOrDefault(emptyList()) }.orEmpty() }
                    interleave(listOf(vidPrime.await(), pluto.await(), dm.await(), nime.await(), s1.await(), s2.await(), s3.await())).map { m ->
                        m.copy(genres = (listOf(Genre(102, "Tokusatsu")) + m.genres).distinctBy { it.id })
                    }
                }
                else -> emptyList()
            }
        }

        val filtered = (categoryExtrasDef.await() + backendDef.await() + liveDef.await())
            .filter { com.himeeve.app.utils.StreamingContentFilter.isValidStreamingMovie(it) }
        filterAndEnrichValidMedia(filtered)
    }

    /**
     * Dedicated "Rilis Baru" / New Release aggregator across Anime, Film, and Tokusatsu.
     * Enforces strict real-date windows:
     * - Anime & Tokusatsu: <= 21 days (from Latest/Ongoing feeds)
     * - Film: <= 92 days (1-3 months from TMDB now_playing / active resolvers)
     * Sorted strictly by newest release/post timestamp first.
     */
    suspend fun fetchLatestReleases(forceRefresh: Boolean = false): List<Movie> = coroutineScope {
        val oploverzDef = async { withTimeoutOrNull(4_500L) { runCatching { OploverzAdapter.fetchLatest(0, forceRefresh) }.getOrDefault(emptyList()) }.orEmpty() }
        val samehadakuDef = async { withTimeoutOrNull(4_500L) { runCatching { SamehadakuAdapter.fetchRecent(0, forceRefresh) }.getOrDefault(emptyList()) }.orEmpty() }
        val anirakuDef = async { withTimeoutOrNull(4_500L) { runCatching { AnirakuAdapter.fetchRecentReleases(forceRefresh) }.getOrDefault(emptyList()) }.orEmpty() }
        val anoboyDef = async { withTimeoutOrNull(4_000L) { runCatching { AnoboyAdapter.fetchHome(0) }.getOrDefault(emptyList()) }.orEmpty() }
        val donghuaDef = async { withTimeoutOrNull(4_000L) { runCatching { DonghuaAdapter.fetchHome(0) }.getOrDefault(emptyList()) }.orEmpty() }
        val donghubDef = async { withTimeoutOrNull(4_000L) { runCatching { DonghubAnimekompiAdapter.fetchHome(0) }.getOrDefault(emptyList()) }.orEmpty() }
        val vidPrimeFilmsDef = async { withTimeoutOrNull(5_000L) { runCatching { VidPrimeAdapter.fetchLatestNowPlayingMovies(0) }.getOrDefault(emptyList()) }.orEmpty() }
        val vidPrimeSeriesDef = async { withTimeoutOrNull(4_500L) { runCatching { VidPrimeAdapter.fetchLatestOnTheAirSeries(0) }.getOrDefault(emptyList()) }.orEmpty() }
        val dmTokuDef = async { withTimeoutOrNull(4_500L) { runCatching { DailymotionAdapter.fetchRecentTokusatsu(forceRefresh) }.getOrDefault(emptyList()) }.orEmpty() }

        val rawCombined = listOf(
            oploverzDef.await(),
            samehadakuDef.await(),
            anirakuDef.await(),
            vidPrimeFilmsDef.await(),
            dmTokuDef.await(),
            vidPrimeSeriesDef.await(),
            donghuaDef.await(),
            donghubDef.await(),
            anoboyDef.await()
        ).flatten()

        val nowMs = System.currentTimeMillis()
        filterAndEnrichValidMedia(
            rawCombined.filter { it.isEligibleForRilisBaru(nowMs) }
        ).sortedByDescending { it.effectiveReleaseTimestampMs(nowMs) }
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

    companion object {
        /**
         * Global Data Gate (Zero Broken Poster & Zero Dead Stream):
         * 1. Rejects non-streaming spam, dead hosts, unavailable IDs, and items without playable streams.
         * 2. Deduplicates entries.
         * 3. Validates `posterUrl` (`http`/`https` & not a low-quality video frame); resolves missing
         *    artwork via AniList / Jikan / Kitsu / Cinemeta / TVMaze and drops any item still lacking
         *    a valid poster URL so blank/fallback cards never reach the UI.
         */
        suspend fun filterAndEnrichValidMedia(
            items: List<Movie>,
            resolveMissingPosters: Boolean = true
        ): List<Movie> = coroutineScope {
            if (items.isEmpty()) return@coroutineScope emptyList()
            val validStreamItems = ContentDeduplicator.deduplicate(
                items.filter {
                    it.id > 0 &&
                        it.title.isNotBlank() &&
                        !ProviderManager.isMarkedUnavailable(it.id) &&
                        com.himeeve.app.utils.StreamingContentFilter.isValidStreamingMovie(it)
                }
            )
            if (validStreamItems.isEmpty()) return@coroutineScope emptyList()

            validStreamItems.map { item ->
                async {
                    val rawImg = item.image.trim()
                    val rawCover = item.cover.trim()
                    val best = rawImg.ifBlank { rawCover }
                    val isValid = best.startsWith("http", ignoreCase = true) &&
                        !com.himeeve.app.utils.PosterArtworkResolver.isLowQualityVideoThumbnail(best)
                    if (isValid) {
                        if (rawImg.isBlank()) item.copy(image = best) else item
                    } else {
                        val cached = com.himeeve.app.utils.PosterArtworkResolver.getCached(item.title, item.year)
                        val resolvedUrl = cached?.posterUrl?.trim().takeIf { !it.isNullOrBlank() } ?: if (resolveMissingPosters) {
                            val cat = item.genres.firstOrNull()?.title.orEmpty()
                            withTimeoutOrNull(1_400L) {
                                runCatching {
                                    com.himeeve.app.utils.PosterArtworkResolver.resolveOfficialPoster(
                                        title = item.title,
                                        year = item.year,
                                        category = cat,
                                        type = item.type
                                    )?.posterUrl?.trim()
                                }.getOrNull()
                            }.orEmpty()
                        } else ""

                        if (resolvedUrl.startsWith("http", ignoreCase = true) &&
                            !com.himeeve.app.utils.PosterArtworkResolver.isLowQualityVideoThumbnail(resolvedUrl)
                        ) {
                            item.copy(image = resolvedUrl, cover = rawCover.ifBlank { resolvedUrl })
                        } else {
                            null
                        }
                    }
                }
            }.mapNotNull { it.await() }
        }
    }
}
