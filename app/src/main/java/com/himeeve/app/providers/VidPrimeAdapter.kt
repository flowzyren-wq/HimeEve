package com.himeeve.app.providers

import com.himeeve.app.models.Episode
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Season
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * VidPrime / Vidora adapter — commercial catalog for Film, Series, Anime & Tokusatsu.
 *
 * Two independent lanes:
 *  - **Metadata**: TMDB (`/trending`, `/movie/popular`, `/tv/popular`, `/discover`, `/search`)
 *    gives poster, overview, year, rating and the TMDB id.
 *  - **Streams**: `https://vidprime.top/api/vidora/v1/{movie|tv}/{tmdbId}[/{season}/{episode}]`
 *    with header `x-player-key`. The API is flaky (one title can 502/500 on `p9fx` while
 *    another source key answers 200), so every lookup races the source keys in parallel
 *    and takes the first usable answer.
 *
 * Two URL shapes come back:
 *  - `dash-mpd?blob=<base64>` — blob carries the real CDN base (`.../index.mpd`) plus the
 *    `Edge-Cache-Cookie` the CDN needs. The playable URL keeps the cookie in a `vcookie=`
 *    query param so PlayerScreen can replay it as a header.
 *  - `https://img*.hscow.com/hls/.../index.m3u8?Expires=...&Signature=...` — a plain signed
 *    HLS playlist (mostly tokusatsu / older series). Played as-is.
 *
 * Catalog entries are vet-checked: a title only enters the catalog when its stream resolves,
 * so the list never shows a dead poster. Results are cached for the process lifetime.
 */
object VidPrimeAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "vidprime"

    private const val ID_MIN = 19_000_000
    private const val ID_MAX = 19_999_999
    private const val ID_SPAN = 900_000

    private const val TMDB_BASE = "https://api.themoviedb.org/3"
    private const val TMDB_KEY = "4e44d9029b1270a757cddc766a1bcb63"
    private const val VIDORA_BASE = "https://vidprime.top/api/vidora/v1"
    private const val PLAYER_KEY = "f3b72e73c80c9a996574379798703796a1936efa3516a7105cb0e43048b46b5a"
    private const val IMG_BASE = "https://image.tmdb.org/t/p/w500"

    /**
     * Source keys, raced in parallel. `p9fx`/`x9pv` answer with DASH for most films and
     * anime; `vjej`/`w7dn` cover tokusatsu and older TV that `p9fx` refuses (signed HLS).
     */
    private val SOURCE_KEYS = listOf("p9fx", "x9pv", "vjej", "w7dn")

    private val movieCache = ConcurrentHashMap<Int, Movie>()
    private val tmdbIdCache = ConcurrentHashMap<Int, Int>()          // numericId -> tmdb id
    private val mediaTypeCache = ConcurrentHashMap<Int, String>()    // numericId -> movie|tv
    private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()
    private val catalogCache = ConcurrentHashMap<String, List<Movie>>()
    private val vetCache = ConcurrentHashMap<Int, Boolean>()
    private val popularityCache = ConcurrentHashMap<Int, Double>()  // numericId -> TMDB popularity
    private val searchCache = com.himeeve.app.network.HimeEveHttpClient.TtlCache<String, List<Movie>>(24, 180_000L)

    /**
     * Shares HimeEve's warm connection pool with tight fast-fail timeouts (3s connect / 4s read / 5s call)
     * so flaky vidora keys fail fast without stalling search or stream lookup.
     */
    private val vidoraClient: OkHttpClient
        get() = com.himeeve.app.network.HimeEveHttpClient.fastProbeClient

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    /** Remembers a Movie handed back from the catalog so a later Details click can resolve it. */
    fun remember(movie: Movie?) {
        if (movie == null || !ownsId(movie.id)) return
        movieCache[movie.id] = movie
    }

    /** The last known Movie for an id (null when the map is cold). */
    fun getMovie(numericId: Int): Movie? = movieCache[numericId]

    /** Looks the id up in the already-built catalog pages (cheap, no network). */
    fun findInCatalog(numericId: Int): Movie? {
        movieCache[numericId]?.let { return it }
        for (page in catalogCache.values) {
            page.firstOrNull { it.id == numericId }?.let { return it }
        }
        return null
    }

    /**
     * Resolves the TMDB id for a numeric id, rebuilding the mapping from the cached Movie
     * when the process is cold (deep link, recents, restored player).
     */
    private suspend fun ensureTmdbId(numericId: Int): Int? {
        tmdbIdCache[numericId]?.let { return it }
        val movie = findInCatalog(numericId) ?: return null
        val title = movie.title.trim()
        if (title.isBlank()) return null
        val type = if (movie.type == "movie") "movie" else "tv"
        val results = runCatching {
            tmdb("/search/$type?query=${enc(title)}&language=id-ID&include_adult=false")
        }.getOrNull() ?: return null
        val arr = results.optJSONArray("results") ?: return null
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val candTitle = obj.optString("title", obj.optString("name", "")).trim()
            val candYear = obj.optString("release_date", obj.optString("first_air_date", ""))
                .take(4).toIntOrNull() ?: 0
            val yearOk = movie.year == 0 || candYear == 0 || candYear == movie.year
            if (candTitle.equals(title, ignoreCase = true) && yearOk) {
                val tmdbId = obj.optInt("id", 0)
                if (tmdbId > 0) {
                    tmdbIdCache[numericId] = tmdbId
                    mediaTypeCache[numericId] = type
                    return tmdbId
                }
            }
        }
        return null
    }

    // ---------------------------------------------------------------- catalog

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> {
        if (!ENABLED) return emptyList()
        return when (category.lowercase()) {
            "anime" -> catalogFor("anime", page)
            "tokusatsu" -> catalogFor("tokusatsu", page)
            "film" -> catalogFor("film", page)
            else -> catalogFor("all", page)
        }.map { movie ->
            // The same title is requested once per category tab (the manifest entry is
            // registered for film, anime and tokusatsu); stamp the badge for this tab.
            val badge = when (category.lowercase()) {
                "anime" -> Genre(101, "Anime")
                "tokusatsu" -> Genre(102, "Tokusatsu")
                "film" -> Genre(103, "Film")
                else -> null
            }
            if (badge != null) movie.copy(genres = (listOf(badge) + movie.genres).distinctBy { it.id })
            else movie
        }
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    /**
     * Searches TMDB and keeps only titles whose stream actually resolves. TMDB returns
     * metadata-only hits too, so the vet step is what keeps search honest.
     */
    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        if (!ENABLED) return@withContext emptyList()
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val cacheKey = clean.lowercase()
        searchCache.get(cacheKey)?.let { return@withContext it }

        runCatching {
            val encQ = enc(clean)
            val (multi, movRes, tvRes) = coroutineScope {
                val mDef = async { runCatching { tmdb("/search/multi?query=$encQ&include_adult=false&language=id-ID") }.getOrNull() }
                val fDef = async { runCatching { tmdb("/search/movie?query=$encQ&include_adult=false&language=id-ID") }.getOrNull() }
                val tDef = async { runCatching { tmdb("/search/tv?query=$encQ&include_adult=false&language=id-ID") }.getOrNull() }
                Triple(mDef.await(), fDef.await(), tDef.await())
            }
            val candidates = mutableListOf<Movie>()
            val seen = mutableSetOf<Int>()
            fun add(obj: JSONObject, mediaType: String) {
                val movie = toMovie(obj, mediaType)
                if (seen.add(movie.id)) candidates.add(movie)
            }
            multi?.optJSONArray("results")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val mediaType = obj.optString("media_type", "")
                    if (mediaType == "movie" || mediaType == "tv") add(obj, mediaType)
                }
            }
            for ((type, res) in listOf("movie" to movRes, "tv" to tvRes)) {
                val arr = res?.optJSONArray("results") ?: continue
                val byPopularity = buildList {
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(toMovie(it, type)) }
                }.sortedByDescending { popularityCache[it.id] ?: 0.0 }
                byPopularity.take(4).forEach { m ->
                    if (candidates.none { it.id == m.id }) candidates.add(m)
                }
            }
            val vetted = coroutineScope {
                candidates.take(8).map { movie ->
                    async {
                        withTimeoutOrNull(3_000L) {
                            if (isPlayable(movie)) movie else null
                        }
                    }
                }.awaitAll().filterNotNull()
            }
            if (vetted.isNotEmpty()) searchCache.put(cacheKey, vetted)
            vetted
        }.getOrDefault(emptyList())
    }

    /**
     * Builds one catalog page: pull TMDB candidates, vet them concurrently, cache the
     * vetted page so the next page turn is instant. A title whose stream does not resolve
     * is dropped, never shown.
     */
    private suspend fun catalogFor(category: String, page: Int): List<Movie> {
        val key = "$category:$page"
        catalogCache[key]?.let { return it }

        val candidates = when (category) {
            "anime" -> tmdbAnime(page)
            "tokusatsu" -> tmdbTokusatsu(page)
            "film" -> tmdbFilm(page)
            else -> tmdbTrending(page)
        }
        if (candidates.isEmpty()) {
            catalogCache[key] = emptyList()
            return emptyList()
        }
        val vetted = coroutineScope {
            candidates.map { movie ->
                async {
                    if (isPlayable(movie)) {
                        // Anime/Tokusatsu tabs: make sure the category badge is present even
                        // when the TMDB genre list is sparse (Japanese animation has no
                        // "Animation" id on some titles).
                        val badge = when (category) {
                            "anime" -> Genre(101, "Anime")
                            "tokusatsu" -> Genre(102, "Tokusatsu")
                            "film" -> Genre(103, "Film")
                            else -> null
                        }
                        if (badge != null) movie.copy(genres = (listOf(badge) + movie.genres).distinctBy { it.id })
                        else movie
                    } else null
                }
            }.awaitAll().filterNotNull()
        }
        // Remember every vetted movie so Details/Player can resolve it after a cold start.
        vetted.forEach { movie -> movieCache[movie.id] = movie }
        catalogCache[key] = vetted
        return vetted
    }

    /** True when the title has a resolvable stream (cached per tmdb id). */
    private suspend fun isPlayable(movie: Movie): Boolean {
        vetCache[movie.id]?.let { return it }
        val ok = runCatching { resolveSources(movie.id).isNotEmpty() }.getOrDefault(false)
        // Only remember hits: a "no" is often one flaky vidora key, so the next page
        // turn gets a fresh chance instead of the title being dead for the session.
        if (ok) vetCache[movie.id] = true
        return ok
    }

    private suspend fun tmdbTrending(page: Int): List<Movie> = withContext(Dispatchers.IO) {
        runCatching {
            val json = tmdb("/trending/all/week?language=id-ID&page=${page + 1}")
            val results = json.optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val mediaType = obj.optString("media_type", "")
                    if (mediaType != "movie" && mediaType != "tv") continue
                    add(toMovie(obj, mediaType))
                }
            }
        }.getOrDefault(emptyList())
    }

    private const val ENABLED = false

    suspend fun fetchLatestNowPlayingMovies(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        if (!ENABLED) return@withContext emptyList()
        val cacheKey = "now_playing:$page"
        catalogCache[cacheKey]?.let { return@withContext it }
        val nowMs = System.currentTimeMillis()
        val cutoffMs = 92L * 24L * 60L * 60L * 1000L
        val candidates = runCatching {
            val json = tmdb("/movie/now_playing?language=id-ID&page=${page + 1}")
            val results = json.optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val m = toMovie(obj, "movie", Genre(103, "Film"))
                    val age = nowMs - m.releaseTimestampMs
                    if (m.releaseTimestampMs > 0L && m.year >= 2026 && age in -86_400_000L..cutoffMs) {
                        add(m)
                    }
                }
            }
        }.getOrDefault(emptyList())
        val vetted = coroutineScope {
            candidates.take(12).map { m ->
                async {
                    if (withTimeoutOrNull(3_200L) { isPlayable(m) } == true) {
                        movieCache[m.id] = m
                        m
                    } else null
                }
            }.awaitAll().filterNotNull()
        }
        if (vetted.isNotEmpty()) catalogCache[cacheKey] = vetted
        vetted
    }

    suspend fun fetchLatestOnTheAirSeries(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        if (!ENABLED) return@withContext emptyList()
        val cacheKey = "on_the_air:$page"
        catalogCache[cacheKey]?.let { return@withContext it }
        val nowMs = System.currentTimeMillis()
        val candidates = runCatching {
            val json = tmdb("/tv/on_the_air?language=id-ID&page=${page + 1}")
            val results = json.optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "")
                    val orig = obj.optString("original_name", "")
                    val gArr = obj.optJSONArray("genre_ids")
                    val isAnim = (0 until (gArr?.length() ?: 0)).any { gArr?.optInt(it) == 16 }
                    val isJp = obj.optString("original_language", "").equals("ja", true)
                    val isToku = isTokusatsu(name) || isTokusatsu(orig)
                    val badge = when {
                        isToku -> Genre(102, "Tokusatsu")
                        isAnim && isJp -> Genre(101, "Anime")
                        else -> Genre(103, "Film")
                    }
                    val m = toMovie(obj, "tv", badge)
                    // Keep only 2026+ releases from on_the_air (or live-action tokusatsu/anime)
                    val age = nowMs - m.releaseTimestampMs
                    if (m.year >= 2026 && m.releaseTimestampMs > 0L && age <= 92L * 86_400_000L) {
                        add(m)
                    }
                }
            }
        }.getOrDefault(emptyList())
        val vetted = coroutineScope {
            candidates.take(10).map { m ->
                async {
                    if (withTimeoutOrNull(3_200L) { isPlayable(m) } == true) {
                        movieCache[m.id] = m
                        m
                    } else null
                }
            }.awaitAll().filterNotNull()
        }
        if (vetted.isNotEmpty()) catalogCache[cacheKey] = vetted
        vetted
    }

    private suspend fun tmdbFilm(page: Int): List<Movie> = withContext(Dispatchers.IO) {
        runCatching {
            val json = tmdb("/movie/popular?language=id-ID&page=${page + 1}")
            val results = json.optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    add(toMovie(obj, "movie", Genre(103, "Film")))
                }
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun tmdbTokusatsu(page: Int): List<Movie> = withContext(Dispatchers.IO) {
        runCatching {
            val pages = coroutineScope {
                TOKUSATSU_KEYWORDS.map { kw ->
                    async {
                        runCatching {
                            tmdb("/search/tv?query=${enc(kw)}&language=id-ID&page=${page + 1}")
                        }.getOrNull()
                    }
                }.awaitAll()
            }
            val seen = mutableSetOf<Int>()
            val out = mutableListOf<Movie>()
            for (json in pages) {
                val results = json?.optJSONArray("results") ?: continue
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val tmdbId = obj.optInt("id", 0)
                    if (tmdbId <= 0 || !seen.add(tmdbId)) continue
                    val name = obj.optString("name", "")
                    val original = obj.optString("original_name", "")
                    if (!isTokusatsu(name) && !isTokusatsu(original)) continue
                    out.add(toMovie(obj, "tv", Genre(102, "Tokusatsu")))
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    private suspend fun tmdbAnime(page: Int): List<Movie> = withContext(Dispatchers.IO) {
        runCatching {
            val (discoverJson, kwResults) = coroutineScope {
                val discDef = async {
                    runCatching {
                        tmdb(
                            "/discover/tv?language=id-ID&with_genres=16&with_original_language=ja" +
                                "&sort_by=popularity.desc&page=${page + 1}"
                        )
                    }.getOrNull()
                }
                val kwDefs = if (page < 2) {
                    ANIME_KEYWORDS.take(10).map { kw ->
                        async {
                            runCatching { tmdb("/search/tv?query=${enc(kw)}&language=id-ID&page=${page + 1}") }.getOrNull()
                        }
                    }
                } else emptyList()
                discDef.await() to kwDefs.awaitAll()
            }
            val seen = mutableSetOf<Int>()
            val out = mutableListOf<Movie>()
            fun add(obj: JSONObject) {
                if (obj.optInt("id", 0) <= 0) return
                val movie = toMovie(obj, "tv", Genre(101, "Anime"))
                if (seen.add(movie.id)) out.add(movie)
            }
            discoverJson?.optJSONArray("results")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let(::add)
            }
            for (res in kwResults) {
                val arr = res?.optJSONArray("results") ?: continue
                for (i in 0 until minOf(arr.length(), 6)) arr.optJSONObject(i)?.let(::add)
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun isTokusatsu(title: String): Boolean =
        Regex(
            "\\b(kamen rider|ultraman|super sentai|sentai|garo|metal hero|godzilla|kaiju|power rangers|tokusatsu|ranger)\\b",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(title)

    private fun toMovie(obj: JSONObject, mediaType: String, badge: Genre? = null): Movie {
        val tmdbId = obj.optInt("id", 0)
        val title = obj.optString("title", "").ifBlank { obj.optString("name", "") }.trim()
        val rawDateStr = obj.optString("release_date", "")
            .ifBlank { obj.optString("first_air_date", "") }
            .trim()
        val parsedDate = com.himeeve.app.utils.ReleaseDateParser.parse(rawDateStr)
        val year = parsedDate.isoDate.take(4).toIntOrNull()
            ?: rawDateStr.take(4).toIntOrNull()
            ?: 0
        val poster = obj.optString("poster_path", "")
            .takeIf { it.isNotBlank() }
            ?.let { "$IMG_BASE$it" }
            .orEmpty()
        val numericId = ID_MIN + (abs("$mediaType:$tmdbId".hashCode()) % ID_SPAN)
        tmdbIdCache[numericId] = tmdbId
        mediaTypeCache[numericId] = mediaType
        val popularity = obj.optDouble("popularity", 0.0)
        if (!popularity.isNaN() && popularity > 0.0) popularityCache[numericId] = popularity
        val genres = buildList {
            badge?.let { add(it) }
            val arr = obj.optJSONArray("genre_ids")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val gid = arr.optInt(i, 0)
                    val label = TMDB_GENRES[gid] ?: continue
                    add(Genre(500 + (abs(label.lowercase().hashCode()) % 400), label))
                }
            }
        }
        val vote = obj.optDouble("vote_average", 0.0)
        val score = if (vote.isNaN() || vote >= 10.0) 0.0 else vote
        val movie = Movie(
            id = numericId,
            type = if (mediaType == "movie") "movie" else "serie",
            title = title,
            description = obj.optString("overview", "").trim(),
            year = year,
            imdb = score,
            rating = score,
            image = poster,
            cover = poster,
            genres = genres,
            sources = emptyList(),
            originalTitle = obj.optString("original_title", obj.optString("original_name", "")).trim(),
            hasPlayableStream = true,
            streamHealth = "active",
            releaseDate = parsedDate.isoDate,
            releaseTimestampMs = parsedDate.timestampMs
        )
        return movie
    }

    // ---------------------------------------------------------------- episodes

    suspend fun getSeasons(numericId: Int): List<Season> = withContext(Dispatchers.IO) {
        val tmdbId = ensureTmdbId(numericId) ?: return@withContext emptyList()
        val mediaType = mediaTypeCache[numericId] ?: "tv"
        if (mediaType == "movie") return@withContext emptyList()
        runCatching {
            val json = tmdb("/tv/$tmdbId?language=id-ID")
            val seasonsArr = json.optJSONArray("seasons") ?: return@runCatching emptyList()
            val seasons = mutableListOf<Season>()
            for (si in 0 until seasonsArr.length()) {
                val sObj = seasonsArr.optJSONObject(si) ?: continue
                val seasonNumber = sObj.optInt("season_number", -1)
                if (seasonNumber < 1) continue
                val epCount = sObj.optInt("episode_count", 0).coerceAtMost(60)
                val poster = sObj.optString("poster_path", "")
                    .takeIf { it.isNotBlank() }?.let { "$IMG_BASE$it" }.orEmpty()
                val episodes = mutableListOf<Episode>()
                for (ep in 1..epCount) {
                    val epId = episodeId(numericId, seasonNumber, ep)
                    episodes.add(
                        Episode(
                            id = epId,
                            title = "Episode $ep",
                            image = poster,
                            sources = emptyList()
                        )
                    )
                }
                if (episodes.isNotEmpty()) {
                    seasons.add(Season(id = seasonNumber, title = "Season $seasonNumber", episodes = episodes))
                }
            }
            seasons
        }.getOrDefault(emptyList())
    }

    private fun episodeId(baseId: Int, season: Int, episode: Int): Int =
        baseId * 1000 + (season.coerceAtMost(9) * 100) + episode.coerceAtMost(99)

    // ---------------------------------------------------------------- sources

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }

        val isEpisode = numericId % 1000 != 0
        val baseId = if (isEpisode) numericId / 1000 else numericId
        val tmdbId = ensureTmdbId(baseId) ?: return@withContext emptyList()
        val mediaType = mediaTypeCache[baseId] ?: mediaTypeCache[numericId] ?: "movie"

        val resolved = when {
            mediaType == "movie" -> fetchMovieSource(tmdbId)
            else -> {
                val season = if (isEpisode) ((numericId % 1000) / 100).coerceAtLeast(1) else 1
                val episode = if (isEpisode) (numericId % 100).coerceAtLeast(1) else 1
                fetchTvSource(tmdbId, season, episode)
            }
        }
        if (resolved.isNotEmpty()) sourcesCache[numericId] = resolved
        resolved
    }

    private suspend fun fetchMovieSource(tmdbId: Int): List<Source> =
        raceSources("/movie/$tmdbId")

    private suspend fun fetchTvSource(tmdbId: Int, season: Int, episode: Int): List<Source> =
        raceSources("/tv/$tmdbId/$season/$episode")

    /**
     * Queries every source key in parallel and returns the first key that answers with a
     * usable stream. `vidoraClient` caps each call at 4s, so the worst case for a dead
     * lookup is bounded (~4s) instead of the old sequential 4 x 8s.
     */
    @Volatile
    private var vidoraFailures = 0
    @Volatile
    private var vidoraCooldownUntilMs = 0L

    private fun isVidoraCoolingDown(): Boolean =
        System.currentTimeMillis() < vidoraCooldownUntilMs

    private suspend fun raceSources(path: String): List<Source> = coroutineScope {
        if (isVidoraCoolingDown()) return@coroutineScope emptyList()
        val winner = CompletableDeferred<List<Source>>()
        val jobs = SOURCE_KEYS.map { src ->
            launch {
                val found = runCatching {
                    parseSources(vidora("$path?source=$src")).orEmpty()
                }.getOrDefault(emptyList())
                if (found.isNotEmpty()) winner.complete(found)
            }
        }
        val first = withTimeoutOrNull(3_800) { winner.await() }
        jobs.forEach { it.cancel() }
        val result = first.orEmpty()
        if (result.isNotEmpty()) {
            vidoraFailures = 0
            vidoraCooldownUntilMs = 0L
        } else {
            val fails = ++vidoraFailures
            if (fails >= 3) {
                vidoraCooldownUntilMs = System.currentTimeMillis() + 5L * 60_000L
            }
        }
        result
    }

    /**
     * Converts a vidora response into HimeEve [Source]s. Handles both the DASH wrapper
     * (decoded to a real `.../index.mpd` with the CDN cookie attached) and plain signed
     * HLS playlists.
     */
    private fun parseSources(body: String): List<Source>? = runCatching {
        val root = JSONObject(body)
        if (!root.optBoolean("result", false)) return null
        val arr = root.optJSONArray("sources") ?: return null
        val out = mutableListOf<Source>()
        for (i in 0 until arr.length()) {
            val s = arr.optJSONObject(i) ?: continue
            val rawUrl = s.optString("url", "").trim()
            if (rawUrl.isBlank()) continue
            val isDash = rawUrl.contains("dash-mpd", ignoreCase = true)
            val playable = normalizePlayableUrl(rawUrl)
            val type = when {
                playable.contains(".mpd", true) || isDash -> "dash"
                playable.contains(".m3u8", true) -> "hls"
                else -> "mp4"
            }
            val url = if (isDash) appendCookieParam(playable, rawUrl) else playable
            out.add(
                Source(
                    id = out.size + 1,
                    quality = if (type == "dash") "HD (DASH)" else "HD",
                    type = type,
                    url = url
                )
            )
        }
        out
    }.getOrNull()

    /**
     * Resolves the DASH wrapper (`https://cd.../dash-mpd?blob=<base64>`) to the real
     * `https://<cdn>/<base>/index.mpd` URL that ExoPlayer can open directly.
     */
    private fun normalizePlayableUrl(rawUrl: String): String {
        if (!rawUrl.contains("dash-mpd", ignoreCase = true)) return rawUrl
        val blob = rawUrl.substringAfter("blob=", "").substringBefore("&")
        if (blob.isBlank()) return rawUrl
        return runCatching {
            val obj = JSONObject(decodeBlob(blob))
            val base = obj.optString("base", "").trim()
            if (base.isBlank()) return rawUrl
            if (base.endsWith(".mpd", true)) base else base.trimEnd('/') + "/index.mpd"
        }.getOrDefault(rawUrl)
    }

    /**
     * Appends the CDN `Edge-Cache-Cookie` (stored in the blob) as a query param so the
     * player can replay the required header for every MPD/segment request.
     */
    private fun appendCookieParam(playableUrl: String, rawUrl: String): String {
        if (!rawUrl.contains("dash-mpd", ignoreCase = true)) return playableUrl
        val blob = rawUrl.substringAfter("blob=", "").substringBefore("&")
        if (blob.isBlank()) return playableUrl
        return runCatching {
            val cookie = JSONObject(decodeBlob(blob)).optString("cookie", "").trim()
            if (cookie.isBlank()) playableUrl
            else {
                val sep = if (playableUrl.contains("?")) "&" else "?"
                "$playableUrl${sep}vcookie=${enc(cookie)}"
            }
        }.getOrDefault(playableUrl)
    }

    private fun decodeBlob(blob: String): String {
        val padded = blob + "=".repeat((4 - blob.length % 4) % 4)
        return String(android.util.Base64.decode(padded, android.util.Base64.DEFAULT), Charsets.UTF_8)
    }

    // ---------------------------------------------------------------- http

    private suspend fun vidora(path: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$VIDORA_BASE$path")
            .header("x-player-key", PLAYER_KEY)
            .header("Referer", "https://vidprime.top/")
            .header("Accept", "application/json")
            .build()
        vidoraClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("vidora HTTP ${response.code} for $path")
            response.body?.string() ?: throw Exception("empty vidora body for $path")
        }
    }

    private suspend fun tmdb(path: String): JSONObject = withContext(Dispatchers.IO) {
        val sep = if (path.contains("?")) "&" else "?"
        val url = "$TMDB_BASE$path${sep}api_key=$TMDB_KEY"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("TMDB HTTP ${response.code} for $path")
            val raw = response.body?.string() ?: throw Exception("empty TMDB body for $path")
            JSONObject(raw)
        }
    }

    private fun enc(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.toString()).replace("+", "%20")

    private val ANIME_KEYWORDS = listOf(
        "one piece", "naruto", "jujutsu kaisen", "demon slayer", "attack on titan",
        "dragon ball", "bleach", "my hero academia", "solo leveling", "chainsaw man",
        "spy x family", "hunter x hunter", "fullmetal alchemist", "sword art online",
        "detective conan", "doraemon", "pokemon", "slam dunk", "frieren", "dandadan"
    )

    private val TOKUSATSU_KEYWORDS = listOf(
        "ultraman", "kamen rider", "super sentai", "tokusatsu", "metal hero", "garo",
        "power rangers", "ultraman taro", "ultraman leo", "ultraman geed"
    )

    private val TMDB_GENRES = mapOf(
        28 to "Action", 12 to "Adventure", 16 to "Animation", 35 to "Comedy", 80 to "Crime",
        99 to "Documentary", 18 to "Drama", 10751 to "Family", 14 to "Fantasy", 36 to "History",
        27 to "Horror", 10402 to "Music", 9648 to "Mystery", 10749 to "Romance", 878 to "Sci-Fi",
        10770 to "TV Movie", 53 to "Thriller", 10752 to "War", 37 to "Western",
        10759 to "Action & Adventure", 10762 to "Kids", 10763 to "News", 10764 to "Reality",
        10765 to "Sci-Fi & Fantasy", 10766 to "Soap", 10767 to "Talk", 10768 to "War & Politics"
    )
}
