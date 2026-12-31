package com.himeeve.app.viewModel

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.himeeve.app.auth.FirebaseAuthRepository
import com.himeeve.app.data.FirestoreSyncRepository
import com.himeeve.app.data.SocialRepository
import com.himeeve.app.models.ContentType
import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.MediaCategory
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Poster
import com.himeeve.app.models.Season
import com.himeeve.app.models.Series
import com.himeeve.app.models.effectiveReleaseTimestampMs
import com.himeeve.app.models.isAllowedCatalogueItem
import com.himeeve.app.models.isEligibleForRilisBaru
import com.himeeve.app.repository.GenreRepository
import com.himeeve.app.repository.MovieRepository
import com.himeeve.app.repository.SearchRepository
import com.himeeve.app.repository.SeasonsRepository
import com.himeeve.app.repository.SeriesRepository
import com.himeeve.app.utils.WatchlistManager
import com.himeeve.app.utils.LastWatchedManager
import com.himeeve.app.utils.WatchHistoryEntry
import com.himeeve.app.utils.WatchHistoryManager
import com.himeeve.app.utils.EpisodeProgress
import com.himeeve.app.utils.EpisodeTrackingLaunch
import com.himeeve.app.utils.EpisodeTrackerManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MovieViewModel : ViewModel() {

    private val movieRepository = MovieRepository()
    private val seriesRepository = SeriesRepository()
    private val genreRepository = GenreRepository()
    private val searchRepository = SearchRepository()
    private val seasonsRepository = SeasonsRepository()

    var state by mutableStateOf(ScreenState())
        private set

    @Volatile
    private var appContext: Context? = null
    private var searchJob: Job? = null
    private var contentJob: Job? = null
    private var detailsJob: Job? = null
    private var recommendationPoolJob: Job? = null
    private val episodeProgressRefreshVersions = mutableMapOf<Int, Long>()
    // Serialize manual watched toggles and refresh reads so an older preference snapshot
    // cannot overtake a user action while running on different IO workers.
    private val episodeProgressMutationMutex = Mutex()
    private var recommendationPoolLoaded = false
    private var syncedCloudUid: String? = null
    private var contentRequestVersion = 0
    private var consecutiveFilteredPages = 0
    private val maxConsecutiveFilteredPages = 4
    private val maxHomePages = 2
    private val maxHomeItems = 80

    init {
        loadGenres()
        loadNextItems()
        loadLatestReleases(forceRefresh = false)
    }

    fun attachContext(context: Context) {
        val ctx = context.applicationContext
        val firstAttach = (appContext == null)
        appContext = ctx
        if (firstAttach) {
            viewModelScope.launch(Dispatchers.IO) {
                com.himeeve.app.utils.PosterArtworkResolver.warmFromDisk(ctx)
            }
            val latestSnap = com.himeeve.app.repository.HomeCatalogDiskCache.load(ctx, RILIS_BARU_CACHE_KEY)
            val safeLatest = latestSnap?.items
                ?.filter { it.isAllowedCatalogueItem() && it.isEligibleForRilisBaru() }
                .orEmpty()
            if (safeLatest.isNotEmpty()) {
                state = state.copy(latestReleases = safeLatest)
                com.himeeve.app.utils.PosterPreloader.preloadBackground(ctx, safeLatest, maxItems = 24)
            }
            if (latestSnap == null || com.himeeve.app.repository.HomeCatalogDiskCache.isRilisBaruStale(latestSnap)) {
                loadLatestReleases(forceRefresh = false)
            }
            val key = currentCatalogCacheKey()
            val cached = com.himeeve.app.repository.HomeCatalogDiskCache.load(ctx, key)
            val safeCached = cached?.items?.filter { it.isAllowedCatalogueItem() }.orEmpty().take(maxHomeItems)
            if (cached != null && safeCached.isNotEmpty() && state.movies.size < safeCached.size) {
                safeCached.forEach { com.himeeve.app.providers.VidPrimeAdapter.remember(it) }
                val isStale = com.himeeve.app.repository.HomeCatalogDiskCache.isStale(cached)
                contentJob?.cancel()
                state = state.copy(
                    movies = safeCached,
                    page = 1,
                    isLoading = false,
                    error = null
                )
                com.himeeve.app.utils.PosterPreloader.preloadBackground(ctx, safeCached, maxItems = 48)
                if (isStale) {
                    val reqVersion = ++contentRequestVersion
                    val reqType = state.contentType
                    val reqGenre = state.selectedGenreId
                    val reqFilter = state.filterType
                    contentJob = viewModelScope.launch {
                        runCatching {
                            val freshItems = if (reqType == ContentType.MOVIES) {
                                movieRepository.getMovies(page = 0, genreId = reqGenre, filterType = reqFilter)
                            } else {
                                seriesRepository.getSeries(page = 0, genreId = reqGenre, filterType = reqFilter)
                                    .map { it.toMovie() }
                            }
                            if (reqVersion != contentRequestVersion) return@runCatching
                            val mergedFresh = deduplicateItems(freshItems).take(maxHomeItems)
                            if (mergedFresh.isNotEmpty()) {
                                com.himeeve.app.repository.HomeCatalogDiskCache.save(appContext, key, mergedFresh)
                                com.himeeve.app.utils.PosterPreloader.preloadBackground(appContext, mergedFresh, maxItems = 48)
                                if (state.page <= 1) {
                                    state = state.copy(movies = mergedFresh, page = 1, isLoading = false, error = null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun loadLatestReleases(forceRefresh: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val items = movieRepository.fetchLatestReleases(forceRefresh = forceRefresh)
                if (items.isNotEmpty()) {
                    com.himeeve.app.repository.HomeCatalogDiskCache.save(appContext, RILIS_BARU_CACHE_KEY, items)
                    com.himeeve.app.utils.PosterPreloader.preloadBackground(appContext, items, maxItems = 24)
                    withContext(Dispatchers.Main) {
                        state = state.copy(latestReleases = items)
                    }
                }
            }
        }
    }

    private fun currentCatalogCacheKey(
        type: ContentType = state.contentType,
        genreId: Int = state.selectedGenreId,
        filterType: FilterType = state.filterType
    ): String = com.himeeve.app.repository.HomeCatalogDiskCache.key(
        contentType = type.name,
        genreId = genreId,
        filterType = filterType.name
    )

    private fun loadGenres() {
        viewModelScope.launch {
            val genresList = genreRepository.getGenres()
            state = state.copy(genres = genresList)
        }
    }

    fun onContentTypeChanged(type: ContentType) {
        if (state.contentType == type) return
        resetCatalog { it.copy(contentType = type) }
    }

    fun onGenreSelected(genreId: Int) {
        if (state.selectedGenreId == genreId) return
        resetCatalog { it.copy(selectedGenreId = genreId) }
    }

    fun onFilterTypeSelected(filterType: FilterType) {
        if (state.filterType == filterType) return
        resetCatalog { it.copy(filterType = filterType) }
    }

    fun onCatalogFiltersChanged(filterType: FilterType, genreId: Int) {
        if (state.filterType == filterType && state.selectedGenreId == genreId) return
        resetCatalog {
            it.copy(filterType = filterType, selectedGenreId = genreId)
        }
    }

    fun onHomeCategorySelected(category: MediaCategory) {
        if (state.selectedHomeCategory == category) return
        state = state.copy(
            selectedHomeCategory = category,
            selectedGenreId = category.genreId,
            selectedHomeSubFilter = "Terbaru"
        )
        if (category != MediaCategory.ALL) {
            loadDedicatedCatalog(category.catalogKey)
        } else if (state.movies.isEmpty() && !state.isLoading) {
            loadNextItems()
        }
    }

    fun onHomeSubFilterSelected(subFilter: String) {
        if (state.selectedHomeSubFilter == subFilter) return
        state = state.copy(selectedHomeSubFilter = subFilter)
    }

    private fun resetCatalog(transform: (ScreenState) -> ScreenState) {
        contentRequestVersion++
        consecutiveFilteredPages = 0
        contentJob?.cancel()
        state = transform(state).copy(
            movies = emptyList(),
            page = 0,
            isEndReached = false,
            isLoading = false,
            error = null
        )
        loadNextItems()
    }

    fun retryCatalog() {
        loadLatestReleases(forceRefresh = true)
        if (state.isLoading) return
        if (state.isEndReached || state.page > 0) {
            contentRequestVersion++
            consecutiveFilteredPages = 0
            state = state.copy(page = 0, isEndReached = false, error = null)
        }
        loadNextItems(forceRefresh = true)
    }

    companion object {
        internal const val RILIS_BARU_CACHE_KEY = "RILIS_BARU_GLOBAL_V1"
    }

    fun loadNextItems(forceRefresh: Boolean = false) {
        if (state.isLoading || state.isEndReached) return
        if (state.page >= maxHomePages || state.movies.size >= maxHomeItems) {
            state = state.copy(isEndReached = true, isLoading = false)
            return
        }

        val requestVersion = contentRequestVersion
        val requestedPage = state.page
        val requestedType = state.contentType
        val requestedGenre = state.selectedGenreId
        val requestedFilter = state.filterType
        val cacheKey = currentCatalogCacheKey(requestedType, requestedGenre, requestedFilter)

        if (requestedPage == 0 && !forceRefresh) {
            val cached = com.himeeve.app.repository.HomeCatalogDiskCache.load(appContext, cacheKey)
            val safeCached = cached?.items?.filter { it.isAllowedCatalogueItem() }.orEmpty().take(maxHomeItems)
            if (cached != null && safeCached.isNotEmpty()) {
                safeCached.forEach { com.himeeve.app.providers.VidPrimeAdapter.remember(it) }
                com.himeeve.app.utils.PosterPreloader.preloadBackground(appContext, safeCached, maxItems = 48)
                state = state.copy(
                    movies = safeCached,
                    page = 1,
                    isLoading = false,
                    error = null
                )
                if (!com.himeeve.app.repository.HomeCatalogDiskCache.isStale(cached)) {
                    return
                }
                // Stale cache displayed immediately: revalidate quietly in the background
                contentJob = viewModelScope.launch {
                    runCatching {
                        val freshItems = if (requestedType == ContentType.MOVIES) {
                            movieRepository.getMovies(page = 0, genreId = requestedGenre, filterType = requestedFilter)
                        } else {
                            seriesRepository.getSeries(page = 0, genreId = requestedGenre, filterType = requestedFilter)
                                .map { it.toMovie() }
                        }
                        if (requestVersion != contentRequestVersion) return@runCatching
                        val mergedFresh = deduplicateItems(freshItems).take(maxHomeItems)
                        if (mergedFresh.isNotEmpty()) {
                            com.himeeve.app.repository.HomeCatalogDiskCache.save(appContext, cacheKey, mergedFresh)
                            com.himeeve.app.utils.PosterPreloader.preloadBackground(appContext, mergedFresh, maxItems = 48)
                            if (state.page <= 1) {
                                state = state.copy(movies = mergedFresh, page = 1, isLoading = false, error = null)
                            }
                        }
                    }
                }
                return
            }
        }

        contentJob = viewModelScope.launch {
            state = state.copy(isLoading = true, error = null)
            try {
                if (requestedPage == 0) {
                    var finalItems = emptyList<Movie>()
                    val stream = if (requestedType == ContentType.MOVIES) {
                        movieRepository.getMoviesStreaming(
                            page = 0,
                            genreId = requestedGenre,
                            filterType = requestedFilter
                        )
                    } else {
                        kotlinx.coroutines.flow.flow {
                            seriesRepository.getSeriesStreaming(
                                page = 0,
                                genreId = requestedGenre,
                                filterType = requestedFilter
                            ).collect { list -> emit(list.map { it.toMovie() }) }
                        }
                    }
                    stream.collect { wave ->
                        if (requestVersion != contentRequestVersion) return@collect
                        val cleanWave = deduplicateItems(wave).take(maxHomeItems)
                        if (cleanWave.isNotEmpty()) {
                            finalItems = cleanWave
                            com.himeeve.app.utils.PosterPreloader.preloadBackground(appContext, cleanWave, maxItems = 48)
                            state = state.copy(
                                movies = cleanWave,
                                page = 1,
                                isLoading = false,
                                isEndReached = false,
                                error = null
                            )
                        }
                    }
                    if (requestVersion != contentRequestVersion) return@launch
                    if (finalItems.isNotEmpty()) {
                        com.himeeve.app.repository.HomeCatalogDiskCache.save(appContext, cacheKey, finalItems)
                        com.himeeve.app.utils.PosterPreloader.preloadBackground(appContext, finalItems, maxItems = 48)
                        consecutiveFilteredPages = 0
                        state = state.copy(
                            movies = finalItems,
                            page = 1,
                            isLoading = false,
                            isEndReached = finalItems.size >= maxHomeItems
                        )
                    } else {
                        state = state.copy(isLoading = false, isEndReached = true)
                    }
                    return@launch
                }

                val newItems: List<Movie> = if (requestedType == ContentType.MOVIES) {
                    movieRepository.getMovies(
                        page = requestedPage,
                        genreId = requestedGenre,
                        filterType = requestedFilter
                    )
                } else {
                    seriesRepository.getSeries(
                        page = requestedPage,
                        genreId = requestedGenre,
                        filterType = requestedFilter
                    ).map { it.toMovie() }
                }

                if (requestVersion != contentRequestVersion) return@launch

                val uniqueItems = deduplicateItems(newItems, existing = state.movies)
                if (uniqueItems.isEmpty() && newItems.isNotEmpty() && consecutiveFilteredPages < maxConsecutiveFilteredPages && requestedPage + 1 < maxHomePages) {
                    consecutiveFilteredPages++
                    state = state.copy(page = requestedPage + 1, isLoading = false, error = null)
                    loadNextItems()
                    return@launch
                }

                val combined = (state.movies + uniqueItems).take(maxHomeItems)
                val nextPage = requestedPage + 1
                val reachedEnd = uniqueItems.isEmpty() || nextPage >= maxHomePages || combined.size >= maxHomeItems
                consecutiveFilteredPages = 0
                state = state.copy(
                    movies = combined,
                    page = nextPage,
                    isLoading = false,
                    isEndReached = reachedEnd
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestVersion == contentRequestVersion) {
                    state = state.copy(
                        error = error.message ?: "Failed to fetch content",
                        isLoading = false
                    )
                }
            }
        }
    }

    private fun deduplicateItems(
        candidates: List<Movie>,
        existing: List<Movie> = emptyList()
    ): List<Movie> {
        val safeItems = candidates.filter { it.isAllowedCatalogueItem() }
        val knownKeys = existing.mapTo(mutableSetOf()) { "${it.type}_${it.id}" }
        val knownTitles = existing.mapTo(mutableSetOf()) { it.title.trim().lowercase() }
        val uniqueItems = mutableListOf<Movie>()
        for (item in safeItems) {
            val key = "${item.type}_${item.id}"
            val normTitle = item.title.trim().lowercase()
            if (key !in knownKeys && (normTitle.isBlank() || normTitle !in knownTitles)) {
                knownKeys.add(key)
                if (normTitle.isNotBlank()) knownTitles.add(normTitle)
                uniqueItems.add(item)
            }
        }
        return uniqueItems
    }

    fun onSearchQueryChanged(query: String) {
        executeSearch(query = query, debounceMs = 250L)
    }

    fun submitSearch(query: String) {
        executeSearch(query = query, debounceMs = 0L)
    }

    private fun executeSearch(query: String, debounceMs: Long) {
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            state = state.copy(
                searchQuery = query,
                searchResults = emptyList(),
                isSearchLoading = false,
                searchError = null
            )
            return
        }
        if (trimmed.length < 2) {
            state = state.copy(
                searchQuery = query,
                searchResults = emptyList(),
                isSearchLoading = false,
                searchError = null
            )
            return
        }

        // Instant hit from in-memory TTL cache without flashing spinner
        searchRepository.getCachedSearch(trimmed)?.let { cached ->
            val allowed = cached.posters.filter { it.isAllowedCatalogueItem() }
            com.himeeve.app.utils.PosterPreloader.preloadSearchResults(appContext, allowed)
            state = state.copy(
                searchQuery = query,
                searchResults = allowed,
                isSearchLoading = false,
                searchError = null
            )
            return
        }

        state = state.copy(
            searchQuery = query,
            searchResults = emptyList(),
            isSearchLoading = true,
            searchError = null
        )
        searchJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            try {
                searchRepository.searchStreaming(trimmed).collect { result ->
                    if (state.searchQuery.trim() != trimmed) return@collect
                    val allowed = result.posters.filter { it.isAllowedCatalogueItem() }
                    com.himeeve.app.utils.PosterPreloader.preloadSearchResults(appContext, allowed)
                    state = state.copy(
                        searchResults = allowed,
                        isSearchLoading = true,
                        searchError = null
                    )
                }
                if (state.searchQuery.trim() == trimmed) {
                    state = state.copy(isSearchLoading = false)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (state.searchQuery.trim() == trimmed) {
                    state = state.copy(
                        searchError = error.message ?: "Search failed",
                        isSearchLoading = false
                    )
                }
            }
        }
    }

    private var catalogJob: Job? = null
    private var catalogRequestVersion = 0

    fun loadDedicatedCatalog(categoryKey: String, forceRefresh: Boolean = false) {
        val key = categoryKey.lowercase()
        if (!forceRefresh && state.catalogCategoryKey == key && state.catalogItems.isNotEmpty()) {
            return
        }
        catalogJob?.cancel()
        val reqVersion = ++catalogRequestVersion
        val nowMs = System.currentTimeMillis()
        val seedPool = (state.latestReleases + state.movies)
            .filter { it.isAllowedCatalogueItem() }
            .distinctBy { "${it.type}_${it.id}" }
        val localSeed = filterForCatalogKey(seedPool, key, nowMs)

        state = state.copy(
            catalogCategoryKey = key,
            catalogItems = localSeed,
            isCatalogLoading = true,
            isCatalogEndReached = false,
            catalogPage = 0
        )

        catalogJob = viewModelScope.launch {
            runCatching {
                val fresh = fetchCatalogKeyPage(key, page = 0, forceRefresh = forceRefresh)
                if (reqVersion != catalogRequestVersion) return@runCatching
                val merged = deduplicateItems(fresh + localSeed)
                com.himeeve.app.utils.PosterPreloader.preloadBackground(appContext, merged, maxItems = 48)
                state = state.copy(
                    catalogItems = merged,
                    isCatalogLoading = false,
                    catalogPage = 1,
                    isCatalogEndReached = fresh.isEmpty()
                )
            }.onFailure {
                if (reqVersion == catalogRequestVersion) {
                    state = state.copy(isCatalogLoading = false)
                }
            }
        }
    }

    fun loadMoreDedicatedCatalog() {
        if (state.isCatalogLoading || state.isCatalogEndReached) return
        val key = state.catalogCategoryKey.ifBlank { return }
        val nextPage = state.catalogPage
        if (nextPage >= 3) {
            state = state.copy(isCatalogEndReached = true)
            return
        }
        val reqVersion = catalogRequestVersion
        state = state.copy(isCatalogLoading = true)
        catalogJob = viewModelScope.launch {
            runCatching {
                val more = fetchCatalogKeyPage(key, page = nextPage, forceRefresh = false)
                if (reqVersion != catalogRequestVersion) return@runCatching
                val uniqueMore = deduplicateItems(more, existing = state.catalogItems)
                com.himeeve.app.utils.PosterPreloader.preloadBackground(appContext, uniqueMore, maxItems = 24)
                state = state.copy(
                    catalogItems = state.catalogItems + uniqueMore,
                    isCatalogLoading = false,
                    catalogPage = nextPage + 1,
                    isCatalogEndReached = uniqueMore.isEmpty() || nextPage + 1 >= 3
                )
            }.onFailure {
                if (reqVersion == catalogRequestVersion) {
                    state = state.copy(isCatalogLoading = false)
                }
            }
        }
    }

    private suspend fun fetchCatalogKeyPage(key: String, page: Int, forceRefresh: Boolean): List<Movie> =
        when (key) {
            "anime" -> seriesRepository.getSeries(page = page, genreId = 101, filterType = FilterType.DEFAULT)
                .map { it.toMovie() }
            "donghua" -> seriesRepository.getSeries(page = page, genreId = 104, filterType = FilterType.DEFAULT)
                .map { it.toMovie() }
            "tokusatsu" -> movieRepository.getMovies(page = page, genreId = 102, filterType = FilterType.DEFAULT)
            "film" -> movieRepository.getMovies(page = page, genreId = 103, filterType = FilterType.DEFAULT)
            "trending" -> movieRepository.getMovies(page = page, genreId = 0, filterType = FilterType.BY_IMDB)
            "new" -> if (page == 0) movieRepository.fetchLatestReleases(forceRefresh = forceRefresh) else emptyList()
            else -> movieRepository.getMovies(page = page, genreId = 0, filterType = FilterType.DEFAULT)
        }

    private fun filterForCatalogKey(items: List<Movie>, key: String, nowMs: Long): List<Movie> = when (key) {
        "anime" -> items.filter { m ->
            !com.himeeve.app.utils.StreamingContentFilter.isDonghua(m) &&
                m.genres.any { it.id == 101 || it.title.equals("Anime", true) || it.title.equals("Animasi", true) }
        }
        "donghua" -> items.filter { m ->
            com.himeeve.app.utils.StreamingContentFilter.isDonghua(m)
        }
        "tokusatsu" -> items.filter { m ->
            val isAnime = m.genres.any { it.id == 101 || it.title.equals("Anime", true) }
            !isAnime && (
                m.genres.any { it.id == 102 || it.title.equals("Tokusatsu", true) } ||
                    m.title.contains("kamen rider", true) ||
                    m.title.contains("ultraman", true) ||
                    m.title.contains("sentai", true) ||
                    m.title.contains("garo", true) ||
                    m.title.contains("godzilla", true)
                )
        }
        "film" -> items.filter { m ->
            val isAnime = m.genres.any { it.id == 101 || it.title.equals("Anime", true) }
            val isToku = m.genres.any { it.id == 102 || it.title.equals("Tokusatsu", true) }
            !isAnime && !isToku && !com.himeeve.app.utils.StreamingContentFilter.isDonghua(m) &&
                (m.genres.any { it.id == 103 || it.title.equals("Film", true) } || m.type == "movie")
        }
        "new" -> items.filter { it.isEligibleForRilisBaru(nowMs) }
            .sortedByDescending { it.effectiveReleaseTimestampMs(nowMs) }
        "trending" -> items.sortedByDescending { it.imdb }
        else -> items
    }

    fun loadMovieDetails(id: Int, isSeries: Boolean, fallbackTitle: String = "") {
        detailsJob?.cancel()
        if (!isSeries) {
            state = state.copy(isDetailsLoading = false, detailsError = null, seasons = emptyList())
            return
        }

        detailsJob = viewModelScope.launch {
            state = state.copy(
                isDetailsLoading = true,
                detailsError = null,
                selectedMovie = null,
                selectedSeries = null,
                seasons = emptyList()
            )
            try {
                // VidPrime catalogs are vetted lazily, so re-remember the movie when the
                // details screen opens from a cold process and its map is empty.
                if (com.himeeve.app.providers.VidPrimeAdapter.ownsId(id) &&
                    com.himeeve.app.providers.VidPrimeAdapter.getMovie(id) == null
                ) {
                    // Cold process / deep link: rebuild the Movie from the cached catalog
                    // page so the adapter can resolve streams for this id.
                    val fromCatalog = com.himeeve.app.providers.VidPrimeAdapter
                        .findInCatalog(id)
                    com.himeeve.app.providers.VidPrimeAdapter.remember(fromCatalog)
                }
                val seasonsList = seasonsRepository.getSeasons(id, fallbackTitle)
                state = state.copy(seasons = seasonsList, isDetailsLoading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state = state.copy(
                    detailsError = error.message ?: "Error loading details",
                    isDetailsLoading = false
                )
            }
        }
    }

    fun setDetailsMovie(movie: Movie) {
        com.himeeve.app.providers.VidPrimeAdapter.remember(movie)
        state = state.copy(selectedMovie = movie)
    }

    internal fun setMoviesForTest(items: List<Movie>) {
        state = state.copy(movies = items)
    }

    /** Remember a VidPrime catalog item so its details screen can resolve streams later. */
    fun rememberVidPrime(movie: Movie) {
        com.himeeve.app.providers.VidPrimeAdapter.remember(movie)
    }

    fun setDetailsSeries(series: Series) {
        state = state.copy(selectedSeries = series)
    }

    /** Stores resolved stream sources for a specific episode (on-demand resolution). */
    fun updateEpisodeSources(episodeId: Int, sources: List<com.himeeve.app.models.Source>) {
        val updated = state.seasons.map { season ->
            season.copy(
                episodes = season.episodes.map { ep ->
                    if (ep.id == episodeId) ep.copy(sources = sources) else ep
                }
            )
        }
        state = state.copy(seasons = updated)
    }

    fun refreshAfterManifestSync() {
        if (state.movies.size < 20 && !state.isLoading) {
            retryCatalog()
        }
    }

    fun loadWatchlist(context: Context) {
        val local = WatchlistManager.getWatchlist(context)
        com.himeeve.app.utils.PosterPreloader.preloadBackground(context, local, maxItems = 24)
        state = state.copy(watchlistMovies = local)
        syncCloudIfSignedIn(context)
    }

    fun loadLastWatched(context: Context) {
        val lastWatched = LastWatchedManager.load(context)
        val history = WatchHistoryManager.getAll(context)
        state = state.copy(lastWatchedMovie = lastWatched, watchHistory = history)
        if (lastWatched != null) loadRecommendationPool()
        syncCloudIfSignedIn(context)
    }

    fun loadWatchHistory(context: Context) {
        val history = WatchHistoryManager.getAll(context)
        state = state.copy(watchHistory = history)
    }

    fun removeWatchHistoryEntry(context: Context, id: Int, type: String) {
        WatchHistoryManager.removeEntry(context, id, type)
        state = state.copy(watchHistory = WatchHistoryManager.getAll(context))
    }

    fun clearWatchHistory(context: Context) {
        WatchHistoryManager.clearAll(context)
        state = state.copy(watchHistory = emptyList())
    }

    fun refreshInboxUnreadCount(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val count = runCatching {
                SocialRepository.fetchInboxNotifications(appContext).count { !it.read }
            }.getOrDefault(0)
            withContext(Dispatchers.Main) {
                state = state.copy(inboxUnreadCount = count)
            }
        }
    }

    /** Called only when a valid stream is selected and playback is about to start. */
    fun recordLastWatched(
        context: Context,
        movie: Movie,
        seasonNumber: Int = 0,
        episodeNumber: Int = 0,
        episodeTitle: String = "",
        positionMs: Long = 0L,
        durationMs: Long = 0L
    ) {
        if (LastWatchedManager.save(context, movie)) {
            state = state.copy(lastWatchedMovie = movie)
            loadRecommendationPool()
            val appContext = context.applicationContext
            viewModelScope.launch(Dispatchers.IO) {
                FirestoreSyncRepository.syncLastWatched(appContext, movie)
            }
        }
        val cat = when {
            movie.genres.any { it.id == 102 || it.title.contains("tokusatsu", true) } -> "tokusatsu"
            movie.genres.any { it.id == 101 || it.title.contains("anime", true) || it.title.contains("animasi", true) } -> "anime"
            else -> "film"
        }
        val entry = WatchHistoryManager.recordPlayback(
            context = context,
            id = movie.id,
            type = movie.type,
            title = movie.title,
            posterUrl = movie.image,
            coverUrl = movie.cover,
            category = cat,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            episodeTitle = episodeTitle,
            positionMs = positionMs,
            durationMs = durationMs
        )
        if (entry != null) {
            state = state.copy(watchHistory = WatchHistoryManager.getAll(context))
            val appContext = context.applicationContext
            viewModelScope.launch(Dispatchers.IO) {
                FirestoreSyncRepository.syncWatchHistoryEntry(appContext, entry)
            }
        }
    }

    private fun syncCloudIfSignedIn(context: Context) {
        val appContext = context.applicationContext
        val user = FirebaseAuthRepository.currentUser(appContext)
        if (user == null) {
            syncedCloudUid = null
            return
        }
        if (syncedCloudUid == user.uid) return
        syncedCloudUid = user.uid

        viewModelScope.launch {
            val (mergedWatchlist, cloudLastWatched) = withContext(Dispatchers.IO) {
                FirestoreSyncRepository.upsertUserProfile(appContext, user)

                val localWatchlist = WatchlistManager.getWatchlist(appContext)
                val cloudWatchlistResult = FirestoreSyncRepository.pullWatchlist(appContext)
                val updatedWatchlist = if (cloudWatchlistResult.isSuccess) {
                    val cloudItems = cloudWatchlistResult.getOrDefault(emptyList())
                    val localByKey = localWatchlist.associateBy { "${it.type}_${it.id}" }
                    val cloudKeys = cloudItems.mapTo(mutableSetOf()) { "${it.type}_${it.id}" }
                    val merged = buildList {
                        cloudItems.forEach { add(localByKey["${it.type}_${it.id}"] ?: it) }
                        localWatchlist.forEach { item ->
                            if ("${item.type}_${item.id}" !in cloudKeys) {
                                add(item)
                                FirestoreSyncRepository.syncWatchlistItem(appContext, item, added = true)
                            }
                        }
                    }.distinctBy { "${it.type}_${it.id}" }
                    WatchlistManager.replaceAll(appContext, merged)
                    WatchlistManager.getWatchlist(appContext)
                } else {
                    null
                }

                // Merge multi-item Watch History
                val localHistory = WatchHistoryManager.getAll(appContext)
                val cloudHistoryResult = FirestoreSyncRepository.pullWatchHistory(appContext)
                if (cloudHistoryResult.isSuccess) {
                    val cloudEntries = cloudHistoryResult.getOrDefault(emptyList())
                    val mergedMap = linkedMapOf<String, WatchHistoryEntry>()
                    (localHistory + cloudEntries).forEach { item ->
                        val prev = mergedMap[item.key]
                        if (prev == null || item.updatedAtMs > prev.updatedAtMs) {
                            mergedMap[item.key] = item
                        }
                    }
                    WatchHistoryManager.replaceAll(appContext, mergedMap.values.toList())
                }

                val localLast = LastWatchedManager.load(appContext)
                val cloudLastResult = FirestoreSyncRepository.pullLastWatched(appContext)
                val resolvedLast = if (cloudLastResult.isSuccess) {
                    val cloudLast = cloudLastResult.getOrNull()
                    when {
                        localLast == null && cloudLast != null -> {
                            LastWatchedManager.save(appContext, cloudLast)
                            cloudLast
                        }
                        localLast != null && cloudLast == null -> {
                            FirestoreSyncRepository.syncLastWatched(appContext, localLast)
                            localLast
                        }
                        else -> localLast
                    }
                } else {
                    null
                }

                updatedWatchlist to resolvedLast
            }

            if (syncedCloudUid == user.uid) {
                state = state.copy(watchHistory = WatchHistoryManager.getAll(appContext))
                if (mergedWatchlist != null) {
                    state = state.copy(watchlistMovies = mergedWatchlist)
                }
                if (cloudLastWatched != null && state.lastWatchedMovie == null) {
                    state = state.copy(lastWatchedMovie = cloudLastWatched)
                    loadRecommendationPool()
                }
                refreshInboxUnreadCount(appContext)
            }
        }
    }

    private fun loadRecommendationPool() {
        if (recommendationPoolLoaded || recommendationPoolJob?.isActive == true) return

        recommendationPoolJob = viewModelScope.launch {
            state = state.copy(isRecommendationLoading = true)
            try {
                val movieRequest = async {
                    try {
                        movieRepository.getMovies(page = 0, genreId = 0, filterType = FilterType.DEFAULT) to true
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        emptyList<Movie>() to false
                    }
                }
                val seriesRequest = async {
                    try {
                        seriesRepository.getSeries(page = 0, genreId = 0, filterType = FilterType.DEFAULT)
                            .map { it.toMovie() } to true
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        emptyList<Movie>() to false
                    }
                }

                val (movieItems, movieRequestSucceeded) = movieRequest.await()
                val (seriesItems, seriesRequestSucceeded) = seriesRequest.await()
                val fetched = (movieItems + seriesItems)
                    .filter { it.isAllowedCatalogueItem() && it.id > 0 && it.title.isNotBlank() }
                    .distinctBy { "${it.type}_${it.id}" }

                if (movieRequestSucceeded || seriesRequestSucceeded) {
                    recommendationPoolLoaded = true
                }
                com.himeeve.app.utils.PosterPreloader.preloadBackground(appContext, fetched, maxItems = 24)
                state = state.copy(
                    recommendationPool = fetched,
                    isRecommendationLoading = false
                )
            } catch (cancelled: CancellationException) {
                state = state.copy(isRecommendationLoading = false)
                throw cancelled
            } catch (_: Exception) {
                state = state.copy(isRecommendationLoading = false)
            }
        }
    }


    fun refreshEpisodeProgress(context: Context, seriesId: Int) {
        if (seriesId <= 0) return
        val requestVersion = (episodeProgressRefreshVersions[seriesId] ?: 0L) + 1L
        episodeProgressRefreshVersions[seriesId] = requestVersion
        viewModelScope.launch {
            val progress = episodeProgressMutationMutex.withLock {
                withContext(Dispatchers.IO) {
                    EpisodeTrackerManager.getSeriesProgress(context.applicationContext, seriesId)
                }
            }
            if (episodeProgressRefreshVersions[seriesId] == requestVersion) {
                // Keep cached progress for other series in the ViewModel. A late player
                // callback must not wipe the currently opened series' progress map.
                val retained = state.episodeProgress.filterValues { it.seriesId != seriesId }
                state = state.copy(episodeProgress = retained + progress)
            }
        }
    }

    fun setEpisodeWatched(context: Context, tracking: EpisodeTrackingLaunch, watched: Boolean) {
        if (tracking.seriesId <= 0 || tracking.progressKey.isBlank()) return
        // Invalidate any refresh already reading the old preference snapshot. Otherwise
        // that older callback could replace the state just after this user's tap.
        val requestVersion = (episodeProgressRefreshVersions[tracking.seriesId] ?: 0L) + 1L
        episodeProgressRefreshVersions[tracking.seriesId] = requestVersion
        viewModelScope.launch {
            val progress = episodeProgressMutationMutex.withLock {
                withContext(Dispatchers.IO) {
                    EpisodeTrackerManager.setWatched(context.applicationContext, tracking, watched)
                    EpisodeTrackerManager.getSeriesProgress(context.applicationContext, tracking.seriesId)
                }
            }
            if (episodeProgressRefreshVersions[tracking.seriesId] == requestVersion) {
                val retained = state.episodeProgress.filterValues { it.seriesId != tracking.seriesId }
                state = state.copy(episodeProgress = retained + progress)
            }
        }
    }

    fun toggleWatchlist(context: Context, movie: Movie) {
        val wasSaved = WatchlistManager.isInWatchlist(context, movie.id, movie.type)
        val added = WatchlistManager.toggleWatchlist(context, movie)
        loadWatchlist(context)
        if (added || wasSaved) {
            val appContext = context.applicationContext
            viewModelScope.launch(Dispatchers.IO) {
                FirestoreSyncRepository.syncWatchlistItem(appContext, movie, added)
            }
        }
    }

    fun markPosterBroken(type: String, id: Int) {
        if (id <= 0) return
        val key = "${type}_$id"
        if (key in state.brokenPosterIds) return
        state = state.copy(brokenPosterIds = state.brokenPosterIds + key)
    }

    fun isInWatchlist(movieId: Int, type: String? = null): Boolean = state.watchlistMovies.any { saved ->
        saved.id == movieId && (type == null || saved.type == type)
    }
}

@androidx.compose.runtime.Immutable
data class ScreenState(
    val contentType: ContentType = ContentType.MOVIES,
    val selectedGenreId: Int = 0,
    val genres: List<Genre> = emptyList(),
    val filterType: FilterType = FilterType.DEFAULT,
    val movies: List<Movie> = emptyList(),
    val latestReleases: List<Movie> = emptyList(),
    val resolvedMovies: List<Movie> = emptyList(),
    val watchlistMovies: List<Movie> = emptyList(),
    val lastWatchedMovie: Movie? = null,
    val recommendationPool: List<Movie> = emptyList(),
    val isRecommendationLoading: Boolean = false,
    val page: Int = 0,
    val isEndReached: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val searchResults: List<Poster> = emptyList(),
    val isSearchLoading: Boolean = false,
    val searchError: String? = null,
    val selectedMovie: Movie? = null,
    val selectedSeries: Series? = null,
    val seasons: List<Season> = emptyList(),
    val isDetailsLoading: Boolean = false,
    val detailsError: String? = null,
    val episodeProgress: Map<String, EpisodeProgress> = emptyMap(),
    val watchHistory: List<WatchHistoryEntry> = emptyList(),
    val inboxUnreadCount: Int = 0,
    val catalogItems: List<Movie> = emptyList(),
    val catalogCategoryKey: String = "",
    val isCatalogLoading: Boolean = false,
    val isCatalogEndReached: Boolean = false,
    val catalogPage: Int = 0,
    val selectedHomeCategory: MediaCategory = MediaCategory.ALL,
    val selectedHomeSubFilter: String = "Terbaru",
    val brokenPosterIds: Set<String> = emptySet()
)
