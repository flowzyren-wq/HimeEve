package com.himeeve.app.providers

import com.himeeve.app.models.Episode
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Season
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import com.himeeve.app.repository.SeasonsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Playable Samehadaku adapter (`https://www.sankavollerei.web.id/anime/samehadaku`)
 * providing Indonesian-subbed Anime & Movies with full episode lists and direct
 * playable Pixeldrain / Blogspot MP4 streams.
 */
object SamehadakuAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "samehadaku_api"

    private const val ID_MIN = 16_000_000
    private const val ID_MAX = 16_999_999
    private const val BASE = "https://www.sankavollerei.web.id/anime/samehadaku"

    private val animeIdCache = ConcurrentHashMap<Int, String>()
    private val episodeIdCache = ConcurrentHashMap<Int, String>()
    private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()
    private val searchCache = com.himeeve.app.network.HimeEveHttpClient.TtlCache<String, List<Movie>>(24, 180_000L)
    private val recentCache = com.himeeve.app.network.HimeEveHttpClient.TtlCache<Int, List<Movie>>(6, 12L * 60_000L)

    @Volatile
    private var apiCooldownUntilMs: Long = 0L

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        when {
            category.equals("tokusatsu", ignoreCase = true) -> search("kamen rider")
            page == 0 -> fetchPopular(0)
            else -> fetchRecent(page)
        }

    suspend fun fetchPopular(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val p = page + 1
        fetchAnimeList("$BASE/popular?page=$p").ifEmpty {
            if (page == 0) fetchDirectSamehadakuHome() else emptyList()
        }
    }

    suspend fun fetchRecent(page: Int = 0, forceRefresh: Boolean = false): List<Movie> = withContext(Dispatchers.IO) {
        if (!forceRefresh) recentCache.get(page)?.let { return@withContext it }
        val p = page + 1
        val fromDirect = if (page <= 1) fetchDirectSamehadakuTerbaru(page) else emptyList()
        val fromApi = fetchAnimeList("$BASE/recent?page=$p")
        val combined = (fromDirect + fromApi).distinctBy { it.id }
            .ifEmpty { if (page == 0) fetchDirectSamehadakuHome() else emptyList() }
        if (combined.isNotEmpty()) recentCache.put(page, combined)
        combined
    }

    suspend fun fetchMovies(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val p = page + 1
        fetchAnimeList("$BASE/movies?page=$p")
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val cacheKey = clean.lowercase()
        searchCache.get(cacheKey)?.let { return@withContext it }

        val queries = buildSearchQueries(clean)
        val recentMatches = recentCache.get(0).orEmpty().filter { m ->
            val hay = m.title.lowercase()
            queries.any { q ->
                val qt = q.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }
                hay.contains(q.lowercase()) || (qt.isNotEmpty() && qt.all { hay.contains(it) })
            }
        }
        val combined = coroutineScope {
            val apiJob = async {
                queries.map { q ->
                    async {
                        val enc = URLEncoder.encode(q, StandardCharsets.UTF_8.toString()).replace("+", "%20")
                        kotlinx.coroutines.withTimeoutOrNull(3_000L) {
                            fetchAnimeList("$BASE/search?q=$enc")
                        }.orEmpty()
                    }
                }.awaitAll().flatten()
            }
            val directJob = async {
                kotlinx.coroutines.withTimeoutOrNull(3_500L) {
                    searchDirectSamehadakuHtml(clean)
                }.orEmpty()
            }
            (recentMatches + directJob.await() + apiJob.await())
        }.distinctBy { it.id }.toMutableList()

        // Fallback: search full Samehadaku A-Z catalog list when /search?q crashes (500) or returns empty
        if (combined.isEmpty()) {
            combined.addAll(searchFromListIndex(queries))
        }

        val needle = clean.lowercase()
        val ranked = combined.sortedWith(
            compareByDescending<Movie> { it.title.trim().equals(needle, ignoreCase = true) }
                .thenByDescending { it.title.trim().lowercase().startsWith(needle) }
                .thenByDescending { it.title.lowercase().contains(needle) }
                .thenBy { it.title.length }
        )

        // Pre-verify top search candidates in parallel with strict per-item timeout
        val verified = coroutineScope {
            ranked.take(5).map { candidate ->
                async {
                    val resolved = kotlinx.coroutines.withTimeoutOrNull(4_500L) {
                        runCatching { resolveSources(candidate.id) }.getOrDefault(emptyList())
                    }.orEmpty()
                    if (resolved.isNotEmpty()) {
                        candidate.copy(sources = resolved, hasPlayableStream = true, streamHealth = "active")
                    } else null
                }
            }.awaitAll().filterNotNull()
        }
        if (verified.isNotEmpty()) searchCache.put(cacheKey, verified)
        verified
    }

    @Volatile
    private var cachedIndexList: List<Movie> = emptyList()

    private suspend fun searchFromListIndex(queries: List<String>): List<Movie> = runCatching {
        if (cachedIndexList.isEmpty()) {
            coroutineScope {
                val listDef = async {
                    runCatching {
                        val raw = executeRequestFast("$BASE/list")
                        val sections = JSONObject(raw).optJSONObject("data")?.optJSONArray("list")
                        val items = mutableListOf<Movie>()
                        if (sections != null) {
                            for (s in 0 until sections.length()) {
                                val arr = sections.optJSONObject(s)?.optJSONArray("animeList") ?: continue
                                for (i in 0 until arr.length()) {
                                    val obj = arr.optJSONObject(i) ?: continue
                                    val title = obj.optString("title", "").trim().ifBlank { continue }
                                    val animeId = obj.optString("animeId", "").trim().ifBlank { continue }
                                    val numericId = ID_MIN + (abs("samehadaku:$animeId".hashCode()) % 450_000)
                                    animeIdCache[numericId] = animeId
                                    val isToku = isTokusatsuTitle(title)
                                    items.add(
                                        Movie(
                                            id = numericId,
                                            type = "serie",
                                            title = title,
                                            image = obj.optString("poster", "").trim(),
                                            cover = obj.optString("poster", "").trim(),
                                            genres = when {
                                                isToku -> listOf(Genre(102, "Tokusatsu"))
                                                com.himeeve.app.utils.StreamingContentFilter.isDonghuaTitle(title) -> listOf(Genre(104, "Donghua"))
                                                else -> listOf(Genre(101, "Anime"))
                                            },
                                            status = "Samehadaku Sub Indo",
                                            hasPlayableStream = true,
                                            streamHealth = "active"
                                        )
                                    )
                                }
                            }
                        }
                        items
                    }.getOrDefault(emptyList())
                }
                val movieP1Def = async { runCatching { fetchAnimeList("$BASE/movies?page=1") }.getOrDefault(emptyList()) }
                val movieP2Def = async { runCatching { fetchAnimeList("$BASE/movies?page=2") }.getOrDefault(emptyList()) }
                val parsed = listDef.await() + movieP1Def.await() + movieP2Def.await()
                if (parsed.isNotEmpty()) cachedIndexList = parsed.distinctBy { it.id }
            }
        }
        val queryTokenSets = queries.map { q ->
            q.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }
        }.filter { it.isNotEmpty() }
        cachedIndexList.filter { item ->
            val hay = "${item.title} ${animeIdCache[item.id].orEmpty()}".lowercase()
            queryTokenSets.any { qt -> qt.all { hay.contains(it) } }
        }.ifEmpty {
            val flatTokens = queryTokenSets.flatten().filter { it.length >= 4 }.distinct()
            cachedIndexList.filter { item ->
                val hay = "${item.title} ${animeIdCache[item.id].orEmpty()}".lowercase()
                flatTokens.any { hay.contains(it) }
            }
        }.take(8)
    }.getOrDefault(emptyList())

    private fun buildSearchQueries(query: String): List<String> {
        val lower = query.lowercase().trim()
        val aliases = mutableListOf(query.trim())
        val aliasMap = mapOf(
            "kimi no na wa" to "kimi no nawa",
            "kimi no nawa" to "kimi no na wa",
            "your name" to "kimi no na wa",
            "class no daikirai" to "class no daikirai na joshi",
            "girl i hate" to "class no daikirai",
            "shingeki no kyojin" to "attack on titan",
            "attack on titan" to "shingeki no kyojin",
            "kimetsu no yaiba" to "demon slayer",
            "demon slayer" to "kimetsu no yaiba",
            "jujutsu kaisen" to "jujutsu",
            "boku no hero" to "my hero academia",
            "my hero academia" to "boku no hero",
            "tensei shitara slime" to "tensura",
            "kage no jitsuryokusha" to "eminence in shadow",
            "kusuriya no hitorigoto" to "apothecary diaries",
            "spirited away" to "sen to chihiro",
            "a silent voice" to "koe no katachi",
            "reincarnated elf" to "majutsu wo kiwamete",
            "tensei elf" to "majutsu wo kiwamete",
            "majutsu wo kiwamete" to "tensei elf"
        )
        aliasMap.forEach { (k, v) ->
            if (lower.contains(k)) aliases.add(v)
        }
        return aliases.distinct().take(3)
    }

    suspend fun getSeasons(numericId: Int): List<Season> = withContext(Dispatchers.IO) {
        val rawId = animeIdCache[numericId] ?: return@withContext emptyList()
        val animeId = if (rawId.startsWith("web:")) {
            val payload = rawId.removePrefix("web:")
            val slug = payload.substringBefore("|")
            val webUrl = payload.substringAfter("|", slug)
            if (slug.startsWith("http")) {
                return@withContext fetchDirectWebSeasons(webUrl)
            }
            val apiSeasons = fetchApiSeasons(slug)
            if (apiSeasons.isNotEmpty()) return@withContext apiSeasons
            return@withContext fetchDirectWebSeasons(webUrl)
        } else rawId
        fetchApiSeasons(animeId)
    }

    private suspend fun fetchApiSeasons(animeId: String): List<Season> = runCatching {
        val raw = executeRequest("$BASE/anime/$animeId")
        val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
        val epArr = data.optJSONArray("episodeList") ?: return@runCatching emptyList()
        val poster = data.optString("poster", "").trim()
        val rawEps = mutableListOf<Pair<Double, Episode>>()
        val total = epArr.length()
        for (i in total - 1 downTo 0) {
            val ep = epArr.optJSONObject(i) ?: continue
            val epIdStr = ep.optString("episodeId", "").trim().ifBlank { continue }
            val epNum = ep.optString("title", "${total - i}").trim()
            val epNumericId = ID_MIN + 500_000 + (abs(epIdStr.hashCode()) % 450_000)
            episodeIdCache[epNumericId] = epIdStr
            val sortKey = epNum.toDoubleOrNull()
                ?: Regex("""(?:episode|eps?\.?)\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                    .find(epNum)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                ?: Regex("""episode[-/](\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                    .find(epIdStr)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                ?: (total - i).toDouble()
            rawEps.add(
                sortKey to Episode(
                    id = epNumericId,
                    title = if (epNum.startsWith("Episode", ignoreCase = true)) epNum else "Episode $epNum",
                    image = poster,
                    sources = emptyList()
                )
            )
        }
        if (rawEps.isEmpty()) return@runCatching emptyList()
        val episodes = rawEps
            .distinctBy { it.second.id }
            .sortedWith(compareBy<Pair<Double, Episode>> { it.first }.thenBy { it.second.id })
            .map { it.second }
        // Pre-resolve the first episode immediately so Details opens fast and Watch is instant;
        // remaining episodes are resolved on-demand or via background prefetch when selected.
        val firstResolved = kotlinx.coroutines.withTimeoutOrNull(5_000L) {
            resolveEpisodeSources(episodes.first().id)
        }.orEmpty()
        val lastResolved = if (firstResolved.isEmpty() && episodes.size > 1) {
            kotlinx.coroutines.withTimeoutOrNull(5_000L) {
                resolveEpisodeSources(episodes.last().id)
            }.orEmpty()
        } else emptyList()
        val updated = episodes.mapIndexed { idx, ep ->
            when {
                idx == 0 && firstResolved.isNotEmpty() -> ep.copy(sources = firstResolved)
                idx == episodes.lastIndex && lastResolved.isNotEmpty() -> ep.copy(sources = lastResolved)
                else -> ep
            }
        }
        listOf(Season(id = 1, title = "Episode (Sub Indo)", episodes = updated))
    }.getOrDefault(emptyList())

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        if (episodeIdCache.containsKey(numericId)) {
            return@withContext resolveEpisodeSources(numericId)
        }
        val rawId = animeIdCache[numericId] ?: return@withContext emptyList()
        val animeId = if (rawId.startsWith("web:")) {
            val payload = rawId.removePrefix("web:")
            val slug = payload.substringBefore("|")
            val webUrl = payload.substringAfter("|", slug)
            if (slug.startsWith("http")) {
                val seasons = fetchDirectWebSeasons(webUrl)
                val ep = seasons.firstOrNull()?.episodes?.firstOrNull() ?: return@withContext emptyList()
                val found = ep.sources.ifEmpty { resolveEpisodeSources(ep.id) }
                if (found.isNotEmpty()) sourcesCache[numericId] = found
                return@withContext found
            }
            slug
        } else rawId
        val now = System.currentTimeMillis()
        val fromApi = if (now < apiCooldownUntilMs) {
            emptyList()
        } else {
            runCatching {
                val raw = executeRequest("$BASE/anime/$animeId")
                val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
                val epArr = data.optJSONArray("episodeList") ?: return@runCatching emptyList()
                if (epArr.length() == 0) return@runCatching emptyList()
                val epObj = epArr.optJSONObject(epArr.length() - 1) ?: return@runCatching emptyList()
                val epIdStr = epObj.optString("episodeId", "").trim().ifBlank { return@runCatching emptyList() }
                fetchEpisodeStreamsBySlug(epIdStr)
            }.onFailure { err ->
                if (err.message?.contains("429") == true) {
                    apiCooldownUntilMs = System.currentTimeMillis() + 60_000L
                }
            }.getOrDefault(emptyList())
        }
        val found = if (fromApi.isNotEmpty()) {
            fromApi
        } else if (rawId.startsWith("web:")) {
            val webUrl = rawId.removePrefix("web:").substringAfter("|", "")
            val seasons = if (webUrl.startsWith("http")) fetchDirectWebSeasons(webUrl) else emptyList()
            val ep = seasons.firstOrNull()?.episodes?.firstOrNull()
            if (ep != null) ep.sources.ifEmpty { resolveEpisodeSources(ep.id) } else emptyList()
        } else emptyList()
        if (found.isNotEmpty()) sourcesCache[numericId] = found
        found
    }

    suspend fun resolveEpisodeSources(epNumericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[epNumericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        val epSlug = episodeIdCache[epNumericId] ?: return@withContext emptyList()
        val sources = if (epSlug.startsWith("web:")) {
            resolveDirectWebEpisode(epSlug.removePrefix("web:"))
        } else {
            fetchEpisodeStreamsBySlug(epSlug)
        }
        if (sources.isNotEmpty()) sourcesCache[epNumericId] = sources
        sources
    }

    private fun isReachableHead(url: String): Boolean = runCatching {
        val req = okhttp3.Request.Builder().url(url).head().build()
        fastClient.newCall(req).execute().use { it.code in 200..399 }
    }.getOrDefault(false)

    private fun unescapeBloggerHtml(raw: String): String = raw
        .replace("\\u003d", "=", ignoreCase = true)
        .replace("\\u0026", "&", ignoreCase = true)
        .replace("\\u002f", "/", ignoreCase = true)
        .replace("\\u0025", "%", ignoreCase = true)
        .replace("\\/", "/")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")

    private suspend fun fetchEpisodeStreamsBySlug(episodeSlug: String): List<Source> = runCatching {
        val raw = executeRequestFast("$BASE/episode/$episodeSlug")
        val root = JSONObject(raw)
        val data = root.optJSONObject("data") ?: root

        // Collect all Pixeldrain candidates first
        val pixeldrainCandidates = mutableListOf<Pair<String, String>>() // quality -> directUrl
        val dlFormats = data.optJSONObject("downloadUrl")?.optJSONArray("formats")
            ?: data.optJSONArray("download")
        if (dlFormats != null) {
            for (fi in 0 until dlFormats.length()) {
                val fmt = dlFormats.optJSONObject(fi) ?: continue
                val qualities = fmt.optJSONArray("qualities") ?: continue
                for (qi in 0 until qualities.length()) {
                    val qObj = qualities.optJSONObject(qi) ?: continue
                    val qTitle = qObj.optString("title", "720p").trim()
                    val urls = qObj.optJSONArray("urls") ?: continue
                    for (ui in 0 until urls.length()) {
                        val uObj = urls.optJSONObject(ui) ?: continue
                        val href = uObj.optString("url", "").trim()
                        val match = Regex("pixeldrain\\.com/u/([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE).find(href)
                        if (match != null) {
                            val directUrl = "https://pixeldrain.com/api/file/${match.groupValues[1]}"
                            if (SeasonsRepository.isDirectPlayableVideoUrl(directUrl) &&
                                pixeldrainCandidates.none { it.second == directUrl }
                            ) {
                                pixeldrainCandidates.add(qTitle to directUrl)
                            }
                        }
                    }
                }
            }
        }

        // Collect Wibufile / Nakama / Blogspot server IDs
        data class ServerCandidate(val title: String, val serverId: String, val kind: String)
        val serverCandidates = mutableListOf<ServerCandidate>()
        val serverArr = data.optJSONObject("server")?.optJSONArray("qualities")
            ?: data.optJSONArray("server")
        if (serverArr != null) {
            for (si in 0 until serverArr.length()) {
                val qObj = serverArr.optJSONObject(si) ?: continue
                val srvList = qObj.optJSONArray("serverList") ?: continue
                for (li in 0 until srvList.length()) {
                    val srv = srvList.optJSONObject(li) ?: continue
                    val srvTitle = srv.optString("title", "").trim()
                    val serverId = srv.optString("serverId", "").trim()
                    if (serverId.isBlank()) continue
                    val kind = when {
                        srvTitle.contains("Wibufile", ignoreCase = true) -> "wibufile"
                        srvTitle.contains("nakama", ignoreCase = true) -> "nakama"
                        srvTitle.contains("Blogspot", ignoreCase = true) -> "blogspot"
                        else -> ""
                    }
                    if (kind.isNotEmpty()) serverCandidates.add(ServerCandidate(srvTitle, serverId, kind))
                }
            }
        }

        // Probe top Pixeldrain mirrors and top streaming servers IN PARALLEL with per-job timeouts
        // so one slow embed never cancels already-resolved fast Pixeldrain streams.
        val verified = coroutineScope {
            val pdrainJobs = pixeldrainCandidates.take(3).mapIndexed { idx, (qTitle, directUrl) ->
                async {
                    kotlinx.coroutines.withTimeoutOrNull(2_400L) {
                        if (isReachableHead(directUrl)) {
                            Source(idx + 1, "Pixeldrain $qTitle".trim(), "mp4", directUrl)
                        } else null
                    }
                }
            }
            val serverJobs = serverCandidates.take(3).mapIndexed { idx, srv ->
                async {
                    kotlinx.coroutines.withTimeoutOrNull(2_800L) {
                        runCatching {
                            val sRaw = executeRequestFast("$BASE/server/${srv.serverId}")
                            val embedUrl = JSONObject(sRaw).optJSONObject("data")?.optString("url", "")?.trim().orEmpty()
                            when {
                                embedUrl.isBlank() -> null
                                srv.kind == "wibufile" && SeasonsRepository.isDirectPlayableVideoUrl(embedUrl) && isReachableHead(embedUrl) ->
                                    Source(10 + idx, srv.title.ifBlank { "Wibufile MP4" }, "mp4", embedUrl)
                                srv.kind == "nakama" && SeasonsRepository.isDirectPlayableVideoUrl(embedUrl) && isReachableHead(embedUrl) ->
                                    Source(10 + idx, "Pixeldrain Mirror", "mp4", embedUrl)
                                embedUrl.contains("blogger.com") -> {
                                    val html = unescapeBloggerHtml(executeRequestFast(embedUrl))
                                    val gv = Regex("https://[a-z0-9-]+\\.googlevideo\\.com/videoplayback[^\"'<>\\s\\\\]+", RegexOption.IGNORE_CASE)
                                        .findAll(html)
                                        .map { it.value }
                                        .firstOrNull { candidate ->
                                            SeasonsRepository.isDirectPlayableVideoUrl(candidate) && isReachableHead(candidate)
                                        }
                                    gv?.let { Source(10 + idx, "Samehadaku MP4", "mp4", it) }
                                }
                                else -> null
                            }
                        }.getOrNull()
                    }
                }
            }
            (pdrainJobs + serverJobs).awaitAll().filterNotNull()
        }

        verified.distinctBy { it.url }.mapIndexed { idx, s -> s.copy(id = idx + 1) }
    }.getOrDefault(emptyList())

    private fun isTokusatsuTitle(title: String): Boolean =
        Regex("\\b(kamen rider|ultraman|super sentai|sentai|garo|metal hero|godzilla|kaiju)\\b", RegexOption.IGNORE_CASE)
            .containsMatchIn(title)

    private suspend fun fetchAnimeList(url: String): List<Movie> = runCatching {
        val raw = executeRequest(url)
        val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
        val arr = data.optJSONArray("animeList")
            ?: data.optJSONObject("recent")?.optJSONArray("animeList")
            ?: return@runCatching emptyList()
        val out = mutableListOf<Movie>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title", "").trim().ifBlank { continue }
            val animeId = obj.optString("animeId", "").trim().ifBlank { continue }
            if (animeId.contains("-episode-") && !animeId.contains("-batch")) continue
            val poster = obj.optString("poster", "").trim()
            val scoreStr = obj.optString("score", "").replace(Regex("[^0-9.]"), "")
            val score = scoreStr.toDoubleOrNull()?.let { if (it in 0.1..9.9) it else 0.0 } ?: 0.0
            val status = obj.optString("status", "").trim()
            val rawType = obj.optString("type", "").trim()
            val typeStr = if (rawType.equals("Movie", ignoreCase = true)) "movie" else "serie"
            val primaryGenre = when {
                isTokusatsuTitle(title) -> Genre(102, "Tokusatsu")
                com.himeeve.app.utils.StreamingContentFilter.isDonghuaTitle(title, status) -> Genre(104, "Donghua")
                else -> Genre(101, "Anime")
            }
            val genres = mutableListOf(primaryGenre)
            val gArr = obj.optJSONArray("genreList")
            if (gArr != null) {
                for (gi in 0 until gArr.length()) {
                    val gTitle = gArr.optJSONObject(gi)?.optString("title", "")?.trim().orEmpty()
                    if (gTitle.isNotBlank() && genres.none { it.title.equals(gTitle, ignoreCase = true) }) {
                        val gid = 500 + (abs(gTitle.lowercase().hashCode()) % 400)
                        genres.add(Genre(gid, gTitle))
                    }
                }
            }
            val releasedRaw = obj.optString(
                "releasedOn",
                obj.optString("releaseDate", obj.optString("updatedAt", obj.optString("time", "")))
            ).trim()
            val parsedDate = com.himeeve.app.utils.ReleaseDateParser.parse(releasedRaw)
            val parsedYear = parsedDate.isoDate.take(4).toIntOrNull() ?: 0
            val numericId = ID_MIN + (abs(animeId.hashCode()) % 490_000)
            animeIdCache[numericId] = animeId
            out.add(
                Movie(
                    id = numericId,
                    type = typeStr,
                    title = title,
                    description = "$title — Anime Subtitle Indonesia via Samehadaku.",
                    year = parsedYear,
                    imdb = score,
                    rating = score,
                    image = poster,
                    cover = poster,
                    genres = genres,
                    sources = emptyList(),
                    status = status,
                    hasPlayableStream = true,
                    streamHealth = "active",
                    releaseDate = parsedDate.isoDate,
                    releaseTimestampMs = parsedDate.timestampMs
                )
            )
        }
        out
    }.getOrDefault(emptyList())

    private fun executeWebGet(url: String, referer: String = "https://v1.samehadaku.how/"): String {
        val req = okhttp3.Request.Builder()
            .url(url)
            .header("User-Agent", com.himeeve.app.network.HimeEveHttpClient.BROWSER_USER_AGENT)
            .header("Referer", referer)
            .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
            .build()
        fastClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw Exception("HTTP ${res.code} for $url")
            return res.body?.string().orEmpty()
        }
    }

    private fun fetchDirectSamehadakuTerbaru(page: Int = 0): List<Movie> = runCatching {
        val suffix = if (page > 0) "page/${page + 1}/" else ""
        val html = executeWebGet("https://v1.samehadaku.how/anime-terbaru/$suffix")
        parseSamehadakuTerbaruListHtml(html)
    }.getOrDefault(emptyList())

    private fun parseSamehadakuTerbaruListHtml(html: String): List<Movie> {
        val out = mutableListOf<Movie>()
        val seen = HashSet<String>()
        val nowMs = System.currentTimeMillis()
        val liRegex = Regex("""<li[^>]*itemscope[^>]*>([\s\S]*?)</li>""", RegexOption.IGNORE_CASE)
        val linkTitleRegex = Regex(
            """<a[^>]+href=["'](https?://[^"']+/anime/([^/"']+)/?)["'][^>]*title=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        val epRegex = Regex("""<b>Episode</b>\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
        val relRegex = Regex("""<b>Released on:</b>\s*([^<\n\r]+)""", RegexOption.IGNORE_CASE)
        val imgRegex = Regex("""src=["']([^"']+wp-content/uploads/[^"']+)["']""", RegexOption.IGNORE_CASE)

        for (m in liRegex.findAll(html)) {
            val block = m.groupValues[1]
            val lm = linkTitleRegex.find(block) ?: continue
            val fullUrl = lm.groupValues[1].trim()
            val slug = lm.groupValues[2].trim()
            if (!seen.add(slug)) continue
            val title = lm.groupValues[3].replace(Regex("\\s+"), " ").trim()
            if (title.length < 2 || !com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(title)) continue

            val epNum = epRegex.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val relRaw = relRegex.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val parsedDate = com.himeeve.app.utils.ReleaseDateParser.parse(relRaw, nowMs)
            val poster = imgRegex.find(block)?.groupValues?.getOrNull(1).orEmpty().ifBlank {
                com.himeeve.app.utils.PosterArtworkResolver.getCached(title, 0)?.posterUrl.orEmpty()
            }
            val numericId = ID_MIN + (abs("web:$slug".hashCode()) % 490_000)
            animeIdCache[numericId] = "web:$slug|$fullUrl"
            val genres = mutableListOf(
                when {
                    isTokusatsuTitle(title) -> Genre(102, "Tokusatsu")
                    com.himeeve.app.utils.StreamingContentFilter.isDonghuaTitle(title) -> Genre(104, "Donghua")
                    else -> Genre(101, "Anime")
                }
            )
            val parsedYear = parsedDate.isoDate.take(4).toIntOrNull() ?: 0
            out.add(
                Movie(
                    id = numericId,
                    type = "serie",
                    title = title,
                    description = "$title — Anime Subtitle Indonesia via Samehadaku.",
                    year = parsedYear,
                    image = poster,
                    cover = poster,
                    genres = genres,
                    sources = emptyList(),
                    status = if (epNum.isNotBlank()) "Ongoing · Ep $epNum" else "Ongoing · Samehadaku",
                    episodeCount = epNum.toIntOrNull() ?: 0,
                    hasPlayableStream = true,
                    streamHealth = "active",
                    releaseDate = parsedDate.isoDate,
                    releaseTimestampMs = parsedDate.timestampMs
                )
            )
            if (out.size >= 16) break
        }
        return out
    }

    private fun fetchDirectSamehadakuHome(): List<Movie> = runCatching {
        val html = executeWebGet("https://v1.samehadaku.how/")
        parseSamehadakuSearchOrHomeHtml(html)
    }.getOrDefault(emptyList())

    private fun searchDirectSamehadakuHtml(query: String): List<Movie> = runCatching {
        val enc = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.toString())
        val html = executeWebGet("https://v1.samehadaku.how/?s=$enc")
        parseSamehadakuSearchOrHomeHtml(html)
    }.getOrDefault(emptyList())

    private fun parseSamehadakuSearchOrHomeHtml(html: String): List<Movie> {
        val out = mutableListOf<Movie>()
        val seen = HashSet<String>()
        val cardRegex = Regex(
            """<a[^>]+href=["'](https?://[^"']+/anime/([^/"']+)/?)["'][^>]*>([\s\S]*?)</a>""",
            RegexOption.IGNORE_CASE
        )
        val imgRegex = Regex("""src=["']([^"']+wp-content/uploads/[^"']+)["']""", RegexOption.IGNORE_CASE)
        val titleAttrRegex = Regex("""title=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        val headingRegex = Regex("""<h[234][^>]*>([\s\S]*?)</h[234]>""", RegexOption.IGNORE_CASE)

        for (m in cardRegex.findAll(html)) {
            val fullUrl = m.groupValues[1].trim()
            val slug = m.groupValues[2].trim()
            if (!seen.add(slug)) continue
            val inner = m.groupValues[3]
            val rawTitle = headingRegex.find(inner)?.groupValues?.getOrNull(1)
                ?: titleAttrRegex.find(m.value)?.groupValues?.getOrNull(1)
                ?: inner.replace(Regex("<[^>]+>"), " ")
            val title = rawTitle.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                .ifBlank { slug.replace("-", " ").replaceFirstChar { it.uppercase() } }
            if (title.length < 2) continue
            val poster = imgRegex.find(inner)?.groupValues?.getOrNull(1).orEmpty()
                .ifBlank {
                    com.himeeve.app.utils.PosterArtworkResolver.getCached(title, 0)?.posterUrl.orEmpty()
                }
            val numericId = ID_MIN + (abs("web:$slug".hashCode()) % 490_000)
            animeIdCache[numericId] = "web:$slug|$fullUrl"
            val genres = mutableListOf(
                when {
                    isTokusatsuTitle(title) -> Genre(102, "Tokusatsu")
                    com.himeeve.app.utils.StreamingContentFilter.isDonghuaTitle(title) -> Genre(104, "Donghua")
                    else -> Genre(101, "Anime")
                }
            )
            out.add(
                Movie(
                    id = numericId,
                    type = "serie",
                    title = title,
                    description = "$title — Anime Subtitle Indonesia via Samehadaku.",
                    image = poster,
                    cover = poster,
                    genres = genres,
                    sources = emptyList(),
                    status = "Samehadaku Sub Indo",
                    hasPlayableStream = true,
                    streamHealth = "active"
                )
            )
            if (out.size >= 16) break
        }
        return out
    }

    private suspend fun fetchDirectWebSeasons(animeUrl: String): List<Season> = runCatching {
        val html = executeWebGet(animeUrl)
        val poster = Regex("""<img[^>]+class=["'][^"']*anmsa[^"']*["'][^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?: Regex("""<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        val epRegex = Regex("""href=["'](https?://[^"']+episode[^"']*)["']""", RegexOption.IGNORE_CASE)
        val seen = HashSet<String>()
        val rawEps = mutableListOf<Pair<Double, Episode>>()
        for (m in epRegex.findAll(html)) {
            val epUrl = m.groupValues[1].trim()
            if (epUrl.contains("/batch/", ignoreCase = true)) continue
            val normUrl = epUrl.trimEnd('/')
            if (!seen.add(normUrl)) continue
            val epNum = Regex("""episode[-/](\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                .find(normUrl)?.groupValues?.getOrNull(1) ?: (rawEps.size + 1).toString()
            val sortKey = epNum.toDoubleOrNull() ?: (rawEps.size + 1).toDouble()
            val epNumId = ID_MIN + 500_000 + (abs("web_ep:$normUrl".hashCode()) % 450_000)
            episodeIdCache[epNumId] = "web:$epUrl"
            rawEps.add(
                sortKey to Episode(
                    id = epNumId,
                    title = "Episode $epNum",
                    image = poster,
                    sources = emptyList()
                )
            )
        }
        if (rawEps.isEmpty()) return@runCatching emptyList()
        val sorted = rawEps
            .distinctBy { it.second.id }
            .sortedWith(compareBy<Pair<Double, Episode>> { it.first }.thenBy { it.second.id })
            .map { it.second }
        val firstResolved = kotlinx.coroutines.withTimeoutOrNull(4_500L) {
            episodeIdCache[sorted.first().id]?.removePrefix("web:")?.let { resolveDirectWebEpisode(it) }.orEmpty()
        }.orEmpty()
        val updated = sorted.mapIndexed { idx, ep ->
            if (idx == 0 && firstResolved.isNotEmpty()) ep.copy(sources = firstResolved) else ep
        }
        listOf(Season(id = 1, title = "Episode (Samehadaku Sub Indo)", episodes = updated))
    }.getOrDefault(emptyList())

    private suspend fun resolveDirectWebEpisode(epUrl: String): List<Source> = runCatching {
        val html = executeWebGet(epUrl)
        val out = mutableListOf<Source>()
        var idx = 1

        val embedRegex = Regex("""data-embed=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        for (m in embedRegex.findAll(html)) {
            val decoded = m.groupValues[1]
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
            val srcUrl = Regex("""src=["'](https?://[^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(decoded)?.groupValues?.getOrNull(1)?.trim() ?: continue
            if (com.himeeve.app.repository.SeasonsRepository.isDirectPlayableVideoUrl(srcUrl)) {
                val type = if (srcUrl.contains(".m3u8", ignoreCase = true)) "m3u8" else "mp4"
                out.add(Source(idx++, "Samehadaku Direct HD", type, srcUrl))
            }
        }

        val pixelRegex = Regex("""https?://pixeldrain\.com/u/([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)
        for (pm in pixelRegex.findAll(html).take(3)) {
            val direct = "https://pixeldrain.com/api/file/${pm.groupValues[1]}"
            if (isReachableHead(direct)) {
                out.add(Source(idx++, "Pixeldrain HD", "mp4", direct))
            }
        }

        val bloggerRegex = Regex("""https?://(?:www\.)?blogger\.com/video\.g\?token=[a-zA-Z0-9_%-]+""", RegexOption.IGNORE_CASE)
        for (bm in bloggerRegex.findAll(html).take(2)) {
            val bHtml = runCatching { unescapeBloggerHtml(executeRequestFast(bm.value)) }.getOrNull().orEmpty()
            val gv = Regex("""https://[a-z0-9-]+\.googlevideo\.com/videoplayback[^"'<>\s\\]+""", RegexOption.IGNORE_CASE)
                .find(bHtml)?.value
            if (!gv.isNullOrBlank() && SeasonsRepository.isDirectPlayableVideoUrl(gv)) {
                out.add(Source(idx++, "Samehadaku MP4", "mp4", gv))
            }
        }
        out.distinctBy { it.url }
    }.getOrDefault(emptyList())
}
