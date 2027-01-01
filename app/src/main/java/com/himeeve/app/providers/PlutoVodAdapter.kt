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
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Playable Pluto TV VOD adapter (`https://boot.pluto.tv/v4/start` + `service-vod.clusters.pluto.tv`).
 *
 * Unlocks verified multi-bitrate HLS + VTT subtitles across:
 * - Tokusatsu (Ultraman Omega/Geed/Return, Kamen Rider Kuuga/Zero-One/Ryuki, Gridman)
 * - Anime Movies & Shows (Inuyasha, Naruto, Yashahime, RWBY)
 * - Film & Hollywood Action / Sci-Fi / Horror / Comedy / Martial Arts / TV Series.
 */
object PlutoVodAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "pluto_vod"

    private const val ID_MIN = 22_000_000
    private const val ID_MAX = 22_999_999

    private const val CAT_TOKUSATSU = "5e7a5f672075160007d89633"
    private const val CAT_ANIME_MOVIES = "60d6289d1cd46e0007152945"
    private const val CAT_ANIME_SHOWS = "5b898cc9ba333d799e517686"
    private const val CAT_ACTION_MOVIES = "5963dbe4491f7ff12f5a718c"
    private const val CAT_HORROR_MOVIES = "58c4a1c775a5eeec6a74529d"
    private const val CAT_SCIFI_MOVIES = "5b8eb1dfaff98879a8ee8ddf"

    private data class PlutoSession(val token: String, val vodBase: String, val stitcherBase: String, val expiresAtMs: Long)
    private data class PlutoItemRef(val plutoId: String, val isSeries: Boolean, val stitchedPath: String, val catTag: String)

    @Volatile
    private var cachedSession: PlutoSession? = null
    private val itemRefCache = ConcurrentHashMap<Int, PlutoItemRef>()
    private val epPathCache = ConcurrentHashMap<Int, String>()
    private val categoryCache = com.himeeve.app.network.HimeEveHttpClient.TtlCache<String, List<Movie>>(16, 5L * 60 * 1000L)

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> {
        val catId = config.channel.trim().ifBlank {
            when (category.lowercase()) {
                "tokusatsu" -> CAT_TOKUSATSU
                "anime" -> if (page % 2 == 0) CAT_ANIME_MOVIES else CAT_ANIME_SHOWS
                else -> when (page) {
                    0 -> CAT_ACTION_MOVIES
                    1 -> CAT_SCIFI_MOVIES
                    else -> CAT_HORROR_MOVIES
                }
            }
        }
        return fetchCategory(catId, category = category.ifBlank { "film" }, page = page)
    }

    suspend fun fetchCategory(catId: String, category: String, page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val cacheKey = "$catId:$category:$page"
        categoryCache.get(cacheKey)?.let { return@withContext it }
        val sess = getOrBootSession() ?: return@withContext emptyList()
        val parsed = runCatching {
            val url = "${sess.vodBase}/v4/vod/categories/$catId/items?offset=20&page=${page + 1}"
            val raw = authedGet(url, sess.token)
            val arr = JSONObject(raw).optJSONArray("items") ?: JSONArray()
            parseItems(arr, category, sess)
        }.getOrDefault(emptyList())
        if (parsed.isNotEmpty()) categoryCache.put(cacheKey, parsed)
        parsed
    }

    suspend fun fetchTokusatsu(page: Int = 0): List<Movie> =
        fetchCategory(CAT_TOKUSATSU, category = "tokusatsu", page = page)

    suspend fun fetchMovies(page: Int = 0): List<Movie> = coroutineScope {
        if (page > 1) return@coroutineScope emptyList()
        val ids = if (page == 0) listOf(CAT_ACTION_MOVIES, CAT_SCIFI_MOVIES) else listOf(CAT_HORROR_MOVIES)
        ids.map { cid -> async { fetchCategory(cid, "film", 0).take(10) } }.awaitAll().flatten().distinctBy { it.id }
    }

    suspend fun fetchAnime(page: Int = 0): List<Movie> = coroutineScope {
        if (page > 1) return@coroutineScope emptyList()
        listOf(CAT_ANIME_MOVIES, CAT_ANIME_SHOWS)
            .map { cid -> async { fetchCategory(cid, "anime", page).take(10) } }
            .awaitAll()
            .flatten()
            .distinctBy { it.id }
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val sess = getOrBootSession() ?: return@withContext emptyList()
        val enc = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString()).replace("+", "%20")

        val needle = clean.lowercase()
        val (hitSlugs, pool) = coroutineScope {
            val slugsDef = async {
                withTimeoutOrNull(3_500L) {
                    runCatching {
                        val raw = authedGet("https://service-media-search.clusters.pluto.tv/v1/search?q=$enc&limit=10", sess.token)
                        val dataArr = JSONObject(raw).optJSONArray("data") ?: JSONArray()
                        buildSet {
                            for (i in 0 until dataArr.length()) {
                                dataArr.optJSONObject(i)?.optString("slug", "")?.takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
                                dataArr.optJSONObject(i)?.optString("id", "")?.takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
                            }
                        }
                    }.getOrDefault(emptySet())
                }.orEmpty()
            }
            val poolDef = async {
                listOf(
                    CAT_TOKUSATSU to "tokusatsu",
                    CAT_ANIME_MOVIES to "anime",
                    CAT_ANIME_SHOWS to "anime",
                    CAT_ACTION_MOVIES to "film",
                    CAT_SCIFI_MOVIES to "film",
                    CAT_HORROR_MOVIES to "film"
                ).map { (cid, cat) ->
                    async {
                        withTimeoutOrNull(4_000L) { fetchCategory(cid, cat, 0) }.orEmpty()
                    }
                }.awaitAll().flatten().distinctBy { it.id }
            }
            slugsDef.await() to poolDef.await()
        }

        pool.filter { m ->
            val ref = itemRefCache[m.id]
            m.title.lowercase().contains(needle) ||
                m.description.lowercase().contains(needle) ||
                (ref != null && hitSlugs.contains(ref.plutoId.lowercase()))
        }.take(12)
    }

    private fun parseItems(arr: JSONArray, category: String, sess: PlutoSession): List<Movie> {
        val out = mutableListOf<Movie>()
        for (i in 0 until arr.length()) {
            val it = arr.optJSONObject(i) ?: continue
            val pid = it.optString("_id", "").trim().ifBlank { continue }
            val name = it.optString("name", "").trim().ifBlank { continue }
            val typeStr = it.optString("type", "movie").lowercase()
            val isSeries = typeStr == "series"
            val stitchedPath = it.optJSONObject("stitched")?.optString("path", "").orEmpty().trim()
            if (!isSeries && stitchedPath.isBlank()) continue
            val durMs = it.optLong("duration", it.optLong("originalContentDuration", 0L))
            if (category.equals("film", ignoreCase = true) && !isSeries) {
                val lowerName = name.lowercase()
                if (lowerName.contains("trailer") || lowerName.contains("teaser") ||
                    lowerName.contains("promo") || lowerName.contains("behind the scenes")
                ) {
                    continue
                }
                if (durMs in 1L..1_800_000L) continue
            }

            val poster = pickCover(it.optJSONArray("covers"))
            val genresArr = it.optString("genre", "").split(",").map { g -> g.trim() }.filter { g -> g.isNotBlank() }
            val primaryGenre = when (category.lowercase()) {
                "tokusatsu" -> Genre(102, "Tokusatsu")
                "anime" -> Genre(101, "Anime")
                else -> Genre(103, "Film")
            }
            val genreObjs = (listOf(primaryGenre) + genresArr.take(2).mapIndexed { idx, g ->
                Genre(2200 + idx, g)
            }).distinctBy { g -> g.id }

            val numId = ID_MIN + (abs("pluto:$pid".hashCode()) % 450_000)
            itemRefCache[numId] = PlutoItemRef(pid, isSeries, stitchedPath, category)

            val immediateSources = if (!isSeries && stitchedPath.isNotBlank()) {
                val m3u = buildHlsUrl(sess, stitchedPath)
                if (SeasonsRepository.isDirectPlayableVideoUrl(m3u)) {
                    listOf(Source(1, "Pluto HLS + Subtitle", "m3u8", m3u))
                } else emptyList()
            } else emptyList()

            out.add(
                Movie(
                    id = numId,
                    type = if (isSeries) "serie" else "movie",
                    title = name,
                    description = it.optString("summary", it.optString("description", "")).trim(),
                    duration = if (durMs > 60_000L) "${durMs / 60_000L} min" else null,
                    image = poster,
                    cover = poster,
                    genres = genreObjs,
                    sources = immediateSources,
                    status = "Pluto TV VOD",
                    hasPlayableStream = true,
                    streamHealth = "active"
                )
            )
        }
        return out
    }

    suspend fun getSeasons(numericId: Int): List<Season> = withContext(Dispatchers.IO) {
        val ref = itemRefCache[numericId] ?: return@withContext emptyList()
        if (!ref.isSeries) return@withContext emptyList()
        val sess = getOrBootSession() ?: return@withContext emptyList()
        runCatching {
            val seasonMap = linkedMapOf<Int, MutableList<Pair<Int, Episode>>>()
            val seenEpIds = HashSet<Int>()
            for (page in 1..10) {
                val raw = authedGet("${sess.vodBase}/v4/vod/series/${ref.plutoId}/seasons?offset=50&page=$page", sess.token)
                val seasonsArr = JSONObject(raw).optJSONArray("seasons") ?: break
                if (seasonsArr.length() == 0) break
                var addedOnPage = 0
                for (sIdx in 0 until seasonsArr.length()) {
                    val sObj = seasonsArr.optJSONObject(sIdx) ?: continue
                    val sNum = sObj.optInt("number", sIdx + 1)
                    val epsArr = sObj.optJSONArray("episodes") ?: continue
                    val list = seasonMap.getOrPut(sNum) { mutableListOf() }
                    for (eIdx in 0 until epsArr.length()) {
                        val ep = epsArr.optJSONObject(eIdx) ?: continue
                        val path = ep.optJSONObject("stitched")?.optString("path", "").orEmpty().trim()
                        if (path.isBlank()) continue
                        val epNumId = ID_MIN + 500_000 + (abs("${ref.plutoId}:$sNum:${ep.optString("_id")}".hashCode()) % 450_000)
                        if (!seenEpIds.add(epNumId)) continue
                        epPathCache[epNumId] = path
                        val hlsUrl = buildHlsUrl(sess, path)
                        val epImg = pickCover(ep.optJSONArray("covers"))
                        val epNumber = ep.optInt("number", eIdx + 1)
                        val rawName = ep.optString("name", "Episode $epNumber").trim()
                        val epTitle = if (rawName.startsWith("Episode", ignoreCase = true) || rawName.startsWith("Ep", ignoreCase = true)) {
                            rawName
                        } else {
                            "Ep $epNumber · $rawName"
                        }
                        list.add(
                            epNumber to Episode(
                                id = epNumId,
                                title = epTitle,
                                description = ep.optString("description", "").trim(),
                                image = epImg,
                                sources = listOf(Source(1, "Pluto HLS + Subtitle", "m3u8", hlsUrl))
                            )
                        )
                        addedOnPage++
                    }
                }
                if (addedOnPage == 0) break
            }
            seasonMap.entries.sortedBy { it.key }.mapNotNull { (sNum, eps) ->
                val sortedEps = eps.sortedWith(compareBy<Pair<Int, Episode>> { it.first }.thenBy { it.second.id }).map { it.second }
                if (sortedEps.isEmpty()) null else Season(id = sNum, title = "Season $sNum", episodes = sortedEps)
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        val sess = getOrBootSession() ?: return@withContext emptyList()
        epPathCache[numericId]?.let { path ->
            val u = buildHlsUrl(sess, path)
            return@withContext if (SeasonsRepository.isDirectPlayableVideoUrl(u)) {
                listOf(Source(1, "Pluto HLS + Subtitle", "m3u8", u))
            } else emptyList()
        }
        val ref = itemRefCache[numericId] ?: return@withContext emptyList()
        if (!ref.isSeries && ref.stitchedPath.isNotBlank()) {
            val u = buildHlsUrl(sess, ref.stitchedPath)
            return@withContext if (SeasonsRepository.isDirectPlayableVideoUrl(u)) {
                listOf(Source(1, "Pluto HLS + Subtitle", "m3u8", u))
            } else emptyList()
        }
        val seasons = getSeasons(numericId)
        seasons.firstOrNull()?.episodes?.firstOrNull()?.sources.orEmpty()
    }

    private fun buildHlsUrl(sess: PlutoSession, stitchedPath: String): String {
        val base = if (stitchedPath.startsWith("http")) stitchedPath else "${sess.stitcherBase}/v2$stitchedPath"
        val sep = if (base.contains("?")) "&" else "?"
        return "$base${sep}jwt=${sess.token}&masterJWTPassthrough=true"
    }

    private fun pickCover(covers: JSONArray?): String {
        if (covers == null) return ""
        var fallback = ""
        for (i in 0 until covers.length()) {
            val c = covers.optJSONObject(i) ?: continue
            val u = c.optString("url", "").trim()
            if (!u.startsWith("https://")) continue
            if (fallback.isBlank()) fallback = u
            val ratio = c.optString("aspectRatio", "")
            if (ratio == "347:500" || u.contains("poster", ignoreCase = true)) return u
        }
        return fallback
    }

    @Synchronized
    private fun getOrBootSession(): PlutoSession? {
        val cur = cachedSession
        val now = System.currentTimeMillis()
        if (cur != null && now < cur.expiresAtMs) return cur
        return runCatching {
            val bootUrl = "https://boot.pluto.tv/v4/start?appName=web&appVersion=8.0.0&deviceVersion=124.0&deviceModel=web&deviceMake=chrome&deviceType=web&clientID=${UUID.randomUUID()}&clientModelNumber=1.0.0"
            val req = Request.Builder().url(bootUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36")
                .build()
            val body = fastClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@runCatching null
                res.body?.string().orEmpty()
            }
            val j = JSONObject(body)
            val tok = j.optString("sessionToken", "").trim().ifBlank { return@runCatching null }
            val srvs = j.optJSONObject("servers") ?: return@runCatching null
            val vod = srvs.optString("vod", "").trim().trimEnd('/').ifBlank { return@runCatching null }
            val stitcher = srvs.optString("stitcher", "").trim().trimEnd('/').ifBlank { return@runCatching null }
            PlutoSession(tok, vod, stitcher, now + 10L * 60L * 1000L).also { cachedSession = it }
        }.getOrNull()
    }

    private fun authedGet(url: String, token: String): String {
        val req = Request.Builder().url(url)
            .header("User-Agent", "Mozilla/5.0")
            .header("Authorization", "Bearer $token")
            .build()
        fastClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw RuntimeException("Pluto HTTP ${res.code}")
            return res.body?.string().orEmpty()
        }
    }
}
