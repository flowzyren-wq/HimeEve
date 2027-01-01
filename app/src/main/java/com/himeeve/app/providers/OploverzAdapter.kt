package com.himeeve.app.providers

import com.himeeve.app.models.Episode
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Season
import com.himeeve.app.models.Source
import com.himeeve.app.network.HimeEveHttpClient
import com.himeeve.app.repository.BaseRepository
import com.himeeve.app.repository.SeasonsRepository
import com.himeeve.app.utils.PosterArtworkResolver
import com.himeeve.app.utils.StreamingContentFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * High-completeness Indonesian anime provider backed by Oploverz (`https://oploverz.mov` ->
 * dynamic SvelteKit mirror `https://oploverz.xin`).
 *
 * Features:
 * - Dynamic mirror discovery from `oploverz.mov` (`<link rel="preconnect">` / `/series/` links)
 * - 1,000+ series catalog via `/series/__data.json` with fast in-memory search
 * - Latest Releases / Trending / Popular via `/__data.json` (automatically flagged `NEW`)
 * - Direct MP4 resolution from `filedon.co` (Cloudflare R2 MP4) & `blogger.com/video.g` (googlevideo MP4)
 * - Automatic poster fallback via AniList / Jikan / TMDB ([PosterArtworkResolver])
 */
object OploverzAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "oploverz"

    private const val ID_MIN = 27_000_000
    private const val ID_MAX = 27_999_999

    private const val ENTRY_URL = "https://oploverz.mov/"
    private val FALLBACK_BASES = listOf("https://oploverz.xin", "https://oploverz.plus", "https://oploverz.mov")

    @Volatile
    private var activeBaseUrl: String = "https://oploverz.xin"

    @Volatile
    private var lastBaseResolvedAtMs: Long = 0L

    private data class SeriesMeta(
        val slug: String,
        val title: String,
        val japaneseTitle: String,
        val poster: String,
        val description: String,
        val status: String,
        val score: Double,
        val releaseYear: Int,
        val totalEpisodes: Int,
        val genres: List<Genre>,
        val isNew: Boolean,
        val releaseDateStr: String = "",
        val updatedAtMs: Long = 0L
    )

    private data class EpRef(
        val seriesSlug: String,
        val episodeNumber: String,
        val title: String
    )

    private val seriesSlugMap = ConcurrentHashMap<Int, String>()
    private val episodeRefMap = ConcurrentHashMap<Int, EpRef>()
    private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()

    private val catalogCache = HimeEveHttpClient.TtlCache<String, List<SeriesMeta>>(8, 25L * 60L * 1000L)
    private val homeCache = HimeEveHttpClient.TtlCache<String, List<Movie>>(8, 12L * 60L * 1000L)

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> {
        val cat = category.lowercase()
        if (cat == "film" || cat == "tokusatsu") return emptyList()
        val raw = if (page == 0) fetchLatest(0) else fetchAllSeries(page)
        return when (cat) {
            "donghua" -> raw.filter { m -> m.genres.any { it.id == 104 || it.title.equals("Donghua", ignoreCase = true) } }
            "anime" -> raw.filter { m ->
                m.genres.any { it.id == 101 || it.title.equals("Anime", ignoreCase = true) } &&
                    m.genres.none { it.id == 104 || it.id == 102 || it.title.equals("Donghua", ignoreCase = true) }
            }
            else -> raw
        }
    }

    suspend fun fetchLatestAnime(page: Int = 0, forceRefresh: Boolean = false): List<Movie> =
        fetchLatest(page, forceRefresh).filter { m ->
            m.genres.any { it.id == 101 || it.title.equals("Anime", ignoreCase = true) } &&
                m.genres.none { it.id == 104 || it.id == 102 || it.title.equals("Donghua", ignoreCase = true) }
        }

    suspend fun fetchLatest(page: Int = 0, forceRefresh: Boolean = false): List<Movie> = withContext(Dispatchers.IO) {
        if (page > 0) return@withContext fetchAllSeries(page)
        if (!forceRefresh) homeCache.get("latest")?.let { return@withContext it }
        runCatching {
            val base = resolveActiveBase()
            val raw = executeGet("$base/__data.json")
            val nodes = JSONObject(raw).optJSONArray("nodes") ?: return@runCatching emptyList()
            val pageNode = findPageDataArray(nodes) ?: return@runCatching emptyList()
            val root = decodeSvelteValue(pageNode, 0) as? JSONObject ?: return@runCatching emptyList()

            val out = mutableListOf<Movie>()
            val seenSlugs = HashSet<String>()

            fun addFromArray(arr: JSONArray?, fromLatestEpisodeFeed: Boolean) {
                if (arr == null) return
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val serObj = item.optJSONObject("series") ?: item
                    val epDate = item.optString("updatedAt", item.optString("createdAt", ""))
                    val epNum = item.optString("episodeNumber", "").trim()
                    val meta = parseSeriesMeta(
                        obj = serObj,
                        forceNew = fromLatestEpisodeFeed,
                        episodeDateOverride = epDate,
                        latestEpisodeNum = epNum
                    ) ?: continue
                    if (!seenSlugs.add(meta.slug)) continue
                    out += toMovie(meta)
                }
            }

            addFromArray(root.optJSONObject("latestEpisodes")?.optJSONArray("data"), fromLatestEpisodeFeed = true)
            addFromArray(root.optJSONObject("recently")?.optJSONArray("data"), fromLatestEpisodeFeed = false)
            addFromArray(root.optJSONObject("trending")?.optJSONArray("data"), fromLatestEpisodeFeed = false)
            addFromArray(root.optJSONObject("popular")?.optJSONArray("daily"), fromLatestEpisodeFeed = false)
            addFromArray(root.optJSONObject("popular")?.optJSONArray("weekly"), fromLatestEpisodeFeed = false)

            if (out.isEmpty()) {
                return@runCatching fetchAllSeries(0)
            }
            if (out.isNotEmpty()) {
                homeCache.put("latest", out)
            }
            out
        }.getOrDefault(emptyList())
    }

    suspend fun fetchAllSeries(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val list = loadFullSeriesIndex()
        val pageSize = 24
        val start = page * pageSize
        if (start >= list.size) return@withContext emptyList()
        list.subList(start, (start + pageSize).coerceAtMost(list.size)).map { toMovie(it) }
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    private fun buildSearchVariants(clean: String): List<String> {
        val out = mutableListOf(clean)
        val aliases = listOf(
            "majutsu wo kiwamete" to listOf("reincarnated elf", "master his magic"),
            "tensei elf" to listOf("reincarnated elf"),
            "reincarnated elf" to listOf("majutsu wo kiwamete", "tensei elf"),
            "kimi no nawa" to listOf("kimi no na wa", "your name"),
            "kimi no na wa" to listOf("your name"),
            "class no daikirai" to listOf("daikirai", "girl i hate"),
            "shingeki no kyojin" to listOf("attack on titan"),
            "kimetsu no yaiba" to listOf("demon slayer"),
            "tantei wa mou" to listOf("detective is already dead")
        )
        aliases.forEach { (needle, alts) ->
            if (clean.contains(needle)) out.addAll(alts)
        }
        return out.distinct()
    }

    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim().lowercase()
        if (clean.length < 2) return@withContext emptyList()
        val variants = buildSearchVariants(clean)
        val index = loadFullSeriesIndex()
        val indexMatches = index.mapNotNull { meta ->
            val hay = "${meta.title} ${meta.japaneseTitle} ${meta.slug}".lowercase()
            var bestScore = 0
            for (v in variants) {
                val exact = hay.contains(v)
                val vTokens = v.split(Regex("\\s+")).filter { it.length >= 2 }
                val allTokens = vTokens.isNotEmpty() && vTokens.all { hay.contains(it) }
                if (exact) bestScore = maxOf(bestScore, 2)
                else if (allTokens) bestScore = maxOf(bestScore, 1)
            }
            if (bestScore == 0) null else bestScore to toMovie(meta)
        }.sortedByDescending { it.first }
            .take(16)
            .map { it.second }

        val homeMatches = homeCache.get("latest").orEmpty().filter { m ->
            val hay = "${m.title} ${m.originalTitle}".lowercase()
            variants.any { v ->
                val vTokens = v.split(Regex("\\s+")).filter { it.length >= 2 }
                hay.contains(v) || (vTokens.isNotEmpty() && vTokens.all { hay.contains(it) })
            }
        }
        (homeMatches + indexMatches).distinctBy { it.id }.take(16)
    }

    suspend fun getSeasons(numericId: Int): List<Season> = withContext(Dispatchers.IO) {
        val slug = seriesSlugMap[numericId] ?: return@withContext emptyList()
        runCatching {
            val base = resolveActiveBase()
            val raw = executeGet("$base/series/$slug/__data.json")
            val nodes = JSONObject(raw).optJSONArray("nodes") ?: return@runCatching emptyList()
            val pageNode = findPageDataArray(nodes) ?: return@runCatching emptyList()
            val root = decodeSvelteValue(pageNode, 0) as? JSONObject ?: return@runCatching emptyList()
            val serObj = root.optJSONObject("series") ?: root
            val poster = normalizePoster(serObj.optString("poster", ""))
            val epsArr = root.optJSONArray("episodes")
                ?: root.optJSONArray("allEpisodes")
                ?: serObj.optJSONArray("episodes")
                ?: return@runCatching emptyList()

            val rawEps = mutableListOf<Pair<Double, Episode>>()
            for (i in 0 until epsArr.length()) {
                val epObj = epsArr.optJSONObject(i) ?: continue
                val epNumStr = epObj.opt("episodeNumber")?.toString()?.trim()?.ifBlank { null }
                    ?: (i + 1).toString()
                val epTitle = epObj.optString("title", "").trim()
                    .ifBlank { "Episode $epNumStr" }
                val epNumId = ID_MIN + 500_000 + (abs("opl_ep:$slug:$epNumStr".hashCode()) % 450_000)
                episodeRefMap[epNumId] = EpRef(slug, epNumStr, epTitle)
                val sortKey = epNumStr.toDoubleOrNull()
                    ?: Regex("""(?:episode|eps?\.?)\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                        .find(epTitle)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                    ?: (i + 1).toDouble()
                rawEps += sortKey to Episode(
                    id = epNumId,
                    title = if (epTitle.startsWith("Episode", ignoreCase = true) || epTitle.startsWith("Ep", ignoreCase = true)) {
                        epTitle
                    } else {
                        "Episode $epNumStr · $epTitle"
                    },
                    image = poster,
                    sources = emptyList()
                )
            }
            if (rawEps.isEmpty()) return@runCatching emptyList()
            val sorted = rawEps
                .distinctBy { it.second.id }
                .sortedWith(compareBy<Pair<Double, Episode>> { it.first }.thenBy { it.second.id })
                .map { it.second }
            val firstResolved = withTimeoutOrNull(7_500L) { resolveEpisode(sorted.first().id) }.orEmpty()
            val lastResolved = if (firstResolved.isEmpty() && sorted.size > 1) {
                withTimeoutOrNull(7_500L) { resolveEpisode(sorted.last().id) }.orEmpty()
            } else emptyList()
            val updated = sorted.mapIndexed { idx, ep ->
                when {
                    idx == 0 && firstResolved.isNotEmpty() -> ep.copy(sources = firstResolved)
                    idx == sorted.lastIndex && lastResolved.isNotEmpty() -> ep.copy(sources = lastResolved)
                    else -> ep
                }
            }
            listOf(Season(1, "Episode (Oploverz Sub Indo)", updated))
        }.getOrDefault(emptyList())
    }

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        if (episodeRefMap.containsKey(numericId)) {
            return@withContext resolveEpisode(numericId)
        }
        val slug = seriesSlugMap[numericId] ?: return@withContext emptyList()
        runCatching {
            val base = resolveActiveBase()
            val raw = executeGet("$base/series/$slug/__data.json")
            val nodes = JSONObject(raw).optJSONArray("nodes") ?: return@runCatching emptyList()
            val pageNode = findPageDataArray(nodes) ?: return@runCatching emptyList()
            val root = decodeSvelteValue(pageNode, 0) as? JSONObject ?: return@runCatching emptyList()
            val serObj = root.optJSONObject("series") ?: root
            val epsArr = root.optJSONArray("episodes")
                ?: root.optJSONArray("allEpisodes")
                ?: serObj.optJSONArray("episodes")
                ?: return@runCatching emptyList()
            if (epsArr.length() == 0) return@runCatching emptyList()

            val candidateEp = epsArr.optJSONObject(0) ?: return@runCatching emptyList()
            val epNumStr = candidateEp.opt("episodeNumber")?.toString()?.trim()?.ifBlank { "1" } ?: "1"
            val epNumId = ID_MIN + 500_000 + (abs("opl_ep:$slug:$epNumStr".hashCode()) % 450_000)
            episodeRefMap[epNumId] = EpRef(slug, epNumStr, "Episode $epNumStr")
            val found = resolveEpisode(epNumId)
            if (found.isNotEmpty()) sourcesCache[numericId] = found
            found
        }.getOrDefault(emptyList())
    }

    private suspend fun resolveEpisode(epNumId: Int): List<Source> {
        sourcesCache[epNumId]?.takeIf { it.isNotEmpty() }?.let { return it }
        val ref = episodeRefMap[epNumId] ?: return emptyList()
        val found = runCatching {
            val base = resolveActiveBase()
            val raw = executeGet("$base/series/${ref.seriesSlug}/episode/${ref.episodeNumber}/__data.json")
            val nodes = JSONObject(raw).optJSONArray("nodes") ?: return@runCatching emptyList()
            val pageNode = findPageDataArray(nodes) ?: return@runCatching emptyList()
            val root = decodeSvelteValue(pageNode, 0) as? JSONObject ?: return@runCatching emptyList()
            val epObj = root.optJSONObject("episode") ?: return@runCatching emptyList()

            val candidates = mutableListOf<Pair<String, String>>()

            val streams = epObj.optJSONArray("streamUrl")
            if (streams != null) {
                for (i in 0 until streams.length()) {
                    val s = streams.optJSONObject(i) ?: continue
                    val q = s.optString("source", "HD").trim().ifBlank { "HD" }
                    val u = s.optString("url", "").trim()
                    if (u.startsWith("http", ignoreCase = true)) {
                        candidates += q to u
                    }
                }
            }

            val dlArr = epObj.optJSONArray("downloadUrl")
            if (dlArr != null) {
                for (i in 0 until dlArr.length()) {
                    val resArr = dlArr.optJSONObject(i)?.optJSONArray("resolutions") ?: continue
                    for (r in 0 until resArr.length()) {
                        val rObj = resArr.optJSONObject(r) ?: continue
                        val q = rObj.optString("quality", "720p").trim()
                        val links = rObj.optJSONArray("download_links") ?: continue
                        for (l in 0 until links.length()) {
                            val linkObj = links.optJSONObject(l) ?: continue
                            val u = linkObj.optString("url", "").trim()
                            if (u.contains("filedon.co", ignoreCase = true) ||
                                u.contains("pixeldrain.com", ignoreCase = true) ||
                                u.contains("blogger.com/video.g", ignoreCase = true)
                            ) {
                                candidates += q to u
                            }
                        }
                    }
                }
            }

            val rawResolved = coroutineScope {
                candidates.distinctBy { it.second }.take(6).mapIndexed { idx, (q, embedUrl) ->
                    async {
                        withTimeoutOrNull(5_500L) {
                            val directUrls = extractDirectStreamUrls(embedUrl, "$base/")
                            directUrls.mapNotNull { direct ->
                                if (SeasonsRepository.isDirectPlayableVideoUrl(direct) && isStreamReachable(direct)) {
                                    val type = if (direct.contains(".m3u8", ignoreCase = true)) "m3u8" else "mp4"
                                    val label = if (q.isNotBlank()) "Oploverz $q" else "Oploverz HD"
                                    Source(idx + 1, label, type, direct)
                                } else null
                            }
                        }.orEmpty()
                    }
                }.awaitAll().flatten().distinctBy { it.url }
            }
            // Prefer Blogger / Filedon CDN streams ahead of Pixeldrain (Pixeldrain can be throttled on some ISPs)
            rawResolved.sortedBy { src ->
                when {
                    src.url.contains("googlevideo.com", ignoreCase = true) -> 0
                    src.url.contains("filedon", ignoreCase = true) || src.url.contains("r2.dev", ignoreCase = true) -> 1
                    else -> 2
                }
            }.mapIndexed { idx, s -> s.copy(id = idx + 1) }
        }.getOrDefault(emptyList())

        if (found.isNotEmpty()) {
            sourcesCache[epNumId] = found
        }
        return found
    }

    private fun extractDirectStreamUrls(rawUrl: String, referer: String): List<String> {
        val lower = rawUrl.lowercase()
        if (lower.endsWith(".mp4") || lower.contains(".mp4?") ||
            lower.endsWith(".m3u8") || lower.contains(".m3u8?")
        ) {
            return listOf(rawUrl)
        }
        if (lower.contains("pixeldrain.com")) {
            val id = Regex("""pixeldrain\.com/(?:u|api/file)/([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)
                .find(rawUrl)?.groupValues?.getOrNull(1)
            if (id != null) return listOf("https://pixeldrain.com/api/file/$id")
        }
        if (lower.contains("filedon.co")) {
            val target = rawUrl.replace("/view/", "/embed/")
            val html = runCatching { executeGet(target, referer = referer) }.getOrNull() ?: return emptyList()
            val encoded = Regex("""data-page=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1) ?: return emptyList()
            val unescaped = encoded
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&#39;", "'")
                .replace("&amp;", "&")
                .replace("\\/", "/")
            val props = runCatching { JSONObject(unescaped).optJSONObject("props") }.getOrNull() ?: return emptyList()
            val out = mutableListOf<String>()
            val direct = props.optString("url", "").trim()
            if (direct.startsWith("http", ignoreCase = true)) out += direct
            val hls = props.optJSONObject("media")?.optString("hls_url", "")?.trim().orEmpty()
            if (hls.startsWith("http", ignoreCase = true)) out += hls
            return out.distinct()
        }
        if (lower.contains("blogger.com/video.g")) {
            val html = runCatching { executeGet(rawUrl, referer = "https://www.blogger.com/") }.getOrNull() ?: return emptyList()
            val normalized = html
                .replace("\\u003d", "=")
                .replace("\\u0026", "&")
                .replace("\\/", "/")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&#39;", "'")
            val gvUrls = Regex("""https?://[a-z0-9.-]+\.googlevideo\.com/videoplayback[^\s"'<>\\]+""", RegexOption.IGNORE_CASE)
                .findAll(normalized)
                .map { it.value }
                .filter { !it.contains("blogger.com", ignoreCase = true) }
                .distinct()
                .sortedBy { u -> if (u.contains("itag=22")) 0 else 1 }
                .toList()
            if (gvUrls.isNotEmpty()) return gvUrls
        }
        return emptyList()
    }

    private fun isStreamReachable(url: String): Boolean {
        val req = Request.Builder()
            .url(url)
            .get()
            .header("Range", "bytes=0-1")
            .header("User-Agent", HimeEveHttpClient.BROWSER_USER_AGENT)
            .build()
        return runCatching {
            HimeEveHttpClient.fastProbeClient.newCall(req).execute().use { res ->
                val ct = res.header("Content-Type").orEmpty()
                res.code in listOf(200, 206) && !ct.contains("text/html", ignoreCase = true)
            }
        }.getOrDefault(false)
    }

    private suspend fun loadFullSeriesIndex(): List<SeriesMeta> {
        catalogCache.get("all")?.let { return it }
        return runCatching {
            val base = resolveActiveBase()
            val raw = executeGet("$base/series/__data.json")
            val nodes = JSONObject(raw).optJSONArray("nodes") ?: return@runCatching emptyList()
            val pageNode = findPageDataArray(nodes) ?: return@runCatching emptyList()
            val root = decodeSvelteValue(pageNode, 0) as? JSONObject ?: return@runCatching emptyList()
            val allSeriesObj = root.optJSONObject("allSeries") ?: return@runCatching emptyList()
            val dataArr = allSeriesObj.optJSONArray("data") ?: return@runCatching emptyList()
            val out = mutableListOf<SeriesMeta>()
            for (i in 0 until dataArr.length()) {
                val item = dataArr.optJSONObject(i) ?: continue
                val meta = parseSeriesMeta(item, forceNew = false) ?: continue
                out += meta
            }
            if (out.isNotEmpty()) {
                catalogCache.put("all", out)
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun resolveActiveBase(): String {
        val current = activeBaseUrl
        val now = System.currentTimeMillis()
        if (lastBaseResolvedAtMs > 0L && (now - lastBaseResolvedAtMs) < 15L * 60_000L) {
            return current
        }
        for (base in (listOf(current) + FALLBACK_BASES).distinct()) {
            val ok = runCatching {
                val req = Request.Builder().url("$base/__data.json").head()
                    .header("User-Agent", HimeEveHttpClient.BROWSER_USER_AGENT)
                    .header("Referer", "$base/")
                    .build()
                HimeEveHttpClient.fastProbeClient.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (ok) {
                activeBaseUrl = base
                lastBaseResolvedAtMs = now
                return base
            }
        }
        val entryHtml = runCatching { executeGet(ENTRY_URL) }.getOrNull()
        if (!entryHtml.isNullOrBlank()) {
            val preconnect = Regex("""rel=["']preconnect["']\s+href=["'](https?://[^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(entryHtml)?.groupValues?.getOrNull(1)?.trimEnd('/')
            val seriesLink = Regex("""href=["'](https?://oploverz\.[^/"']+)/series/""", RegexOption.IGNORE_CASE)
                .find(entryHtml)?.groupValues?.getOrNull(1)?.trimEnd('/')
            val discovered = seriesLink ?: preconnect
            if (!discovered.isNullOrBlank() && discovered.startsWith("http")) {
                activeBaseUrl = discovered
                lastBaseResolvedAtMs = now
                return discovered
            }
        }
        return current
    }

    private fun parseSeriesMeta(
        obj: JSONObject,
        forceNew: Boolean,
        episodeDateOverride: String = "",
        latestEpisodeNum: String = ""
    ): SeriesMeta? {
        val title = obj.optString("title", "").trim().ifBlank { return null }
        val slug = obj.optString("slug", "").trim().ifBlank { return null }
        if (!StreamingContentFilter.isValidStreamingEntry(title, obj.optString("description", ""))) return null

        val japanese = obj.optString("japaneseTitle", "").trim()
        val rawPoster = obj.optString("poster", "").trim()
        val poster = normalizePoster(rawPoster)
        val desc = obj.optString("description", "").replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ").trim()
        val statusRaw = obj.optString("status", "").trim()
        val score = obj.optDouble("score", 0.0).let { if (it in 0.1..9.9) it else 0.0 }
        val seriesRelRaw = obj.optString("releaseDate", "").trim()
        val yearStr = seriesRelRaw.take(4)
        val releaseYear = yearStr.toIntOrNull()?.takeIf { it in 1980..2030 } ?: 0
        val totalEp = obj.optInt("totalEpisodes", 0)
        val epOrSeriesUpdatedRaw = episodeDateOverride.trim()
            .ifBlank { obj.optString("updatedAt", obj.optString("createdAt", "")).trim() }

        val nowMs = System.currentTimeMillis()
        val parsedSeriesMs = com.himeeve.app.models.parseReleaseDateMs(seriesRelRaw, nowMs)
        val parsedEpMs = com.himeeve.app.models.parseReleaseDateMs(epOrSeriesUpdatedRaw, nowMs)
        val isOngoingSeries = statusRaw.equals("Ongoing", ignoreCase = true) ||
            statusRaw.equals("Airing", ignoreCase = true)
        val isOldCompletedArchive = !isOngoingSeries && releaseYear in 1980..2025

        // Only ongoing weekly episodes OR 2026+ releases get a recent timestamp / NEW status;
        // older completed shows touched in DB stay stamped with their real series release date.
        val effectiveTs = when {
            isOldCompletedArchive -> parsedSeriesMs
            forceNew && parsedEpMs > 0L -> parsedEpMs
            parsedEpMs > 0L -> parsedEpMs
            else -> parsedSeriesMs
        }
        val within14Days = effectiveTs > 0L && (nowMs - effectiveTs) in -86_400_000L..(14L * 24L * 60L * 60L * 1000L)
        val isRecentRelease = !isOldCompletedArchive && within14Days
        val cleanDateStr = if (effectiveTs > 0L) {
            com.himeeve.app.utils.ReleaseDateParser.formatIsoDate(effectiveTs)
        } else {
            seriesRelRaw.take(10)
        }

        val parsedGenreNames = buildList {
            val gArr = obj.optJSONArray("genres")
            if (gArr != null) {
                for (i in 0 until gArr.length()) {
                    val gName = gArr.optJSONObject(i)?.optString("name", "")?.trim().orEmpty()
                    if (gName.isNotBlank()) add(gName)
                }
            }
        }
        val hasTokuGenre = parsedGenreNames.any { it.equals("Tokusatsu", ignoreCase = true) }
        val hasDonghuaGenre = parsedGenreNames.any {
            it.equals("Donghua", ignoreCase = true) || it.contains("Chinese", ignoreCase = true)
        }
        val primaryGenre = when {
            hasTokuGenre || com.himeeve.app.utils.StreamingContentFilter.isTokusatsuTitle(title) ->
                Genre(102, "Tokusatsu")
            hasDonghuaGenre || com.himeeve.app.utils.StreamingContentFilter.isDonghuaTitle(title, statusRaw, desc) ->
                Genre(104, "Donghua")
            else -> Genre(101, "Anime")
        }
        val genres = mutableListOf(primaryGenre)
        for (gName in parsedGenreNames) {
            if (genres.none { it.title.equals(gName, ignoreCase = true) }) {
                val gid = 500 + (abs(gName.lowercase().hashCode()) % 400)
                genres += Genre(gid, gName)
            }
        }

        val statusLabel = when {
            isRecentRelease && latestEpisodeNum.isNotBlank() -> "NEW · Ep $latestEpisodeNum"
            isRecentRelease -> "NEW · Ongoing"
            statusRaw.isNotBlank() -> statusRaw
            else -> "Oploverz Sub Indo"
        }

        return SeriesMeta(
            slug = slug,
            title = title,
            japaneseTitle = japanese,
            poster = poster,
            description = desc.ifBlank { "Streaming anime subtitle Indonesia dari Oploverz." },
            status = statusLabel,
            score = score,
            releaseYear = releaseYear,
            totalEpisodes = totalEp,
            genres = genres,
            isNew = isRecentRelease,
            releaseDateStr = cleanDateStr,
            updatedAtMs = effectiveTs
        )
    }

    private fun toMovie(meta: SeriesMeta): Movie {
        val numId = ID_MIN + (abs("oploverz:${meta.slug}".hashCode()) % 450_000)
        seriesSlugMap[numId] = meta.slug
        val resolvedPoster = meta.poster.ifBlank {
            PosterArtworkResolver.getCached(meta.title, meta.releaseYear)?.posterUrl.orEmpty()
        }
        return Movie(
            id = numId,
            type = "serie",
            title = meta.title,
            originalTitle = meta.japaneseTitle,
            description = meta.description,
            year = meta.releaseYear,
            imdb = meta.score,
            rating = meta.score,
            image = resolvedPoster,
            cover = resolvedPoster,
            genres = meta.genres,
            status = meta.status,
            episodeCount = meta.totalEpisodes,
            sources = emptyList(),
            hasPlayableStream = true,
            streamHealth = "active",
            releaseDate = meta.releaseDateStr,
            releaseTimestampMs = meta.updatedAtMs
        )
    }

    private fun normalizePoster(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        return when {
            clean.startsWith("http://", ignoreCase = true) -> clean.replaceFirst("http://", "https://")
            clean.startsWith("https://", ignoreCase = true) -> clean
            clean.startsWith("//") -> "https:$clean"
            clean.startsWith("/") -> "https://backapi.oploverz.ac$clean"
            else -> ""
        }
    }

    private fun findPageDataArray(nodes: JSONArray): JSONArray? {
        for (i in nodes.length() - 1 downTo 0) {
            val node = nodes.optJSONObject(i) ?: continue
            val data = node.optJSONArray("data") ?: continue
            if (data.length() > 0) return data
        }
        return null
    }

    private fun decodeSvelteValue(
        dataArr: JSONArray,
        rawVal: Any?,
        depth: Int = 0,
        memo: HashMap<Int, Any?> = HashMap(),
        visiting: HashSet<Int> = HashSet()
    ): Any? {
        if (depth > 28 || rawVal == null || rawVal == JSONObject.NULL) return null
        if (rawVal is Int) {
            if (rawVal < 0 || rawVal >= dataArr.length()) return rawVal
            if (memo.containsKey(rawVal)) return memo[rawVal]
            if (!visiting.add(rawVal)) return null
            val decoded = decodeSvelteValue(dataArr, dataArr.opt(rawVal), depth + 1, memo, visiting)
            visiting.remove(rawVal)
            memo[rawVal] = decoded
            return decoded
        }
        if (rawVal is JSONObject) {
            val out = JSONObject()
            val keys = rawVal.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out.put(k, decodeSvelteValue(dataArr, rawVal.opt(k), depth + 1, memo, visiting))
            }
            return out
        }
        if (rawVal is JSONArray) {
            val out = JSONArray()
            for (i in 0 until rawVal.length()) {
                out.put(decodeSvelteValue(dataArr, rawVal.opt(i), depth + 1, memo, visiting))
            }
            return out
        }
        return rawVal
    }

    private fun executeGet(url: String, referer: String = ENTRY_URL): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", HimeEveHttpClient.BROWSER_USER_AGENT)
            .header("Referer", referer)
            .header("Accept", "application/json,text/html,application/xhtml+xml,*/*;q=0.8")
            .header("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
            .build()
        HimeEveHttpClient.apiClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw RuntimeException("HTTP ${res.code} for $url")
            return res.body?.string().orEmpty()
        }
    }
}
