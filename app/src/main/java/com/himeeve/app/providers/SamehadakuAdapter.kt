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

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        when {
            category.equals("tokusatsu", ignoreCase = true) -> search("kamen rider")
            page == 0 -> fetchPopular(0)
            else -> fetchRecent(page)
        }

    suspend fun fetchPopular(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val p = page + 1
        fetchAnimeList("$BASE/popular?page=$p")
    }

    suspend fun fetchRecent(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val p = page + 1
        fetchAnimeList("$BASE/recent?page=$p")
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
        val combined = coroutineScope {
            queries.map { q ->
                async {
                    val enc = URLEncoder.encode(q, StandardCharsets.UTF_8.toString()).replace("+", "%20")
                    kotlinx.coroutines.withTimeoutOrNull(3_000L) {
                        fetchAnimeList("$BASE/search?q=$enc")
                    }.orEmpty()
                }
            }.awaitAll().flatten()
        }.distinctBy { it.id }.toMutableList()

        // Fallback: search full Samehadaku A-Z catalog list when /search?q crashes (500) or returns empty
        if (combined.isEmpty()) {
            combined.addAll(searchFromListIndex(queries))
        }

        // Pre-verify top search candidates in parallel with strict per-item timeout
        val verified = coroutineScope {
            combined.take(5).map { candidate ->
                async {
                    val resolved = kotlinx.coroutines.withTimeoutOrNull(2_800L) {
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
                                            genres = if (isToku) listOf(Genre(102, "Tokusatsu"), Genre(101, "Anime")) else listOf(Genre(101, "Anime")),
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
            "a silent voice" to "koe no katachi"
        )
        aliasMap.forEach { (k, v) ->
            if (lower.contains(k)) aliases.add(v)
        }
        return aliases.distinct().take(3)
    }

    suspend fun getSeasons(numericId: Int): List<Season> = withContext(Dispatchers.IO) {
        val animeId = animeIdCache[numericId] ?: return@withContext emptyList()
        runCatching {
            val raw = executeRequest("$BASE/anime/$animeId")
            val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
            val epArr = data.optJSONArray("episodeList") ?: return@runCatching emptyList()
            val poster = data.optString("poster", "").trim()
            val episodes = mutableListOf<Episode>()
            val total = epArr.length()
            for (i in total - 1 downTo 0) {
                val ep = epArr.optJSONObject(i) ?: continue
                val epIdStr = ep.optString("episodeId", "").trim().ifBlank { continue }
                val epNum = ep.optString("title", "${total - i}").trim()
                val epNumericId = ID_MIN + 500_000 + (abs(epIdStr.hashCode()) % 450_000)
                episodeIdCache[epNumericId] = epIdStr
                episodes.add(
                    Episode(
                        id = epNumericId,
                        title = if (epNum.startsWith("Episode", ignoreCase = true)) epNum else "Episode $epNum",
                        image = poster,
                        sources = emptyList()
                    )
                )
            }
            if (episodes.isEmpty()) return@runCatching emptyList()
            // Pre-resolve the first episode immediately so Details opens fast and Watch is instant;
            // remaining episodes are resolved on-demand or via background prefetch when selected.
            val firstResolved = kotlinx.coroutines.withTimeoutOrNull(4_000L) {
                resolveEpisodeSources(episodes.first().id)
            }.orEmpty()
            val updated = episodes.mapIndexed { idx, ep ->
                if (idx == 0 && firstResolved.isNotEmpty()) ep.copy(sources = firstResolved) else ep
            }
            listOf(Season(id = 1, title = "Episode (Sub Indo)", episodes = updated))
        }.getOrDefault(emptyList())
    }

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        if (episodeIdCache.containsKey(numericId)) {
            return@withContext resolveEpisodeSources(numericId)
        }
        val animeId = animeIdCache[numericId] ?: return@withContext emptyList()
        runCatching {
            val raw = executeRequest("$BASE/anime/$animeId")
            val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
            val epArr = data.optJSONArray("episodeList") ?: return@runCatching emptyList()
            if (epArr.length() == 0) return@runCatching emptyList()
            val epObj = epArr.optJSONObject(epArr.length() - 1) ?: return@runCatching emptyList()
            val epIdStr = epObj.optString("episodeId", "").trim().ifBlank { return@runCatching emptyList() }
            val sources = fetchEpisodeStreamsBySlug(epIdStr)
            if (sources.isNotEmpty()) sourcesCache[numericId] = sources
            sources
        }.getOrDefault(emptyList())
    }

    suspend fun resolveEpisodeSources(epNumericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[epNumericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        val epSlug = episodeIdCache[epNumericId] ?: return@withContext emptyList()
        val sources = fetchEpisodeStreamsBySlug(epSlug)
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
            val genres = mutableListOf(Genre(101, "Anime"))
            if (isTokusatsuTitle(title)) {
                genres.add(Genre(102, "Tokusatsu"))
            }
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
            val numericId = ID_MIN + (abs(animeId.hashCode()) % 490_000)
            animeIdCache[numericId] = animeId
            out.add(
                Movie(
                    id = numericId,
                    type = typeStr,
                    title = title,
                    description = "$title — Anime Subtitle Indonesia via Samehadaku.",
                    imdb = score,
                    rating = score,
                    image = poster,
                    cover = poster,
                    genres = genres,
                    sources = emptyList(),
                    status = status,
                    hasPlayableStream = true,
                    streamHealth = "active"
                )
            )
        }
        out
    }.getOrDefault(emptyList())
}
