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
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Multi-engine Indonesian Anime, Donghua & Tokusatsu Adapter:
 * 1) Donghub (`https://donghive.vip` direct HTML/WP + Sankavollerei fallback)
 *    extracting live Dailymotion `.m3u8` and OK.ru (`vkuser.net`) MP4/HLS streams.
 * 2) Animekompi (`https://www.sankavollerei.web.id/anime/animekompi`)
 *    extracting direct OK.ru (`?ok=<id>` -> `vkuser.net`) streams.
 *
 * Strictly verifies playable stream URLs before returning results.
 */
object DonghubAnimekompiAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "donghub_kompi"

    private const val ID_MIN = 26_000_000
    private const val ID_MAX = 26_999_999
    private const val DONGHIVE_BASE = "https://donghive.vip"
    private const val SANKA_BASE = "https://www.sankavollerei.web.id/anime"

    // Key format: "dh_ep:<epUrl>" | "dh_api:<slug>" | "ak:<slug>"
    private val itemKeyCache = ConcurrentHashMap<Int, String>()
    private val epKeyCache = ConcurrentHashMap<Int, String>()
    private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()
    private val homeCache = com.himeeve.app.network.HimeEveHttpClient.TtlCache<Int, List<Movie>>(6, 10L * 60_000L)
    private val searchCache = com.himeeve.app.network.HimeEveHttpClient.TtlCache<String, List<Movie>>(24, 180_000L)

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        withContext(Dispatchers.IO) {
            val cat = category.lowercase()
            when (cat) {
                "donghua" -> fetchDonghuaHome(page)
                "anime" -> fetchHome(page).filter { m -> m.genres.any { it.id == 101 } }
                "", "all" -> fetchHome(page)
                else -> emptyList()
            }
        }

    suspend fun fetchAnimeHome(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        if (page > 0) return@withContext emptyList()
        val ak = withTimeoutOrNull(5_000L) {
            runCatching { fetchAnimekompiHome().take(10) }.getOrDefault(emptyList())
        }.orEmpty()
        filterPlayable(ak).filter { m -> m.genres.any { it.id == 101 } }
    }

    suspend fun fetchDonghuaHome(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        if (page > 1) return@withContext emptyList()
        val direct = withTimeoutOrNull(6_000L) {
            runCatching { fetchDonghiveDirectHome(page).take(10) }.getOrDefault(emptyList())
        }.orEmpty()
        filterPlayable(direct)
    }

    suspend fun fetchHome(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        if (page > 1) return@withContext emptyList()
        homeCache.get(page)?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        val dhDirectDef = async {
            withTimeoutOrNull(6_000L) {
                runCatching { fetchDonghiveDirectHome(page).take(6) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val akHomeDef = async {
            if (page == 0) {
                withTimeoutOrNull(5_000L) {
                    runCatching { fetchAnimekompiHome().take(6) }.getOrDefault(emptyList())
                }.orEmpty()
            } else emptyList()
        }
        val candidates = (dhDirectDef.await() + akHomeDef.await()).distinctBy { it.id }
        val verified = filterPlayable(candidates)
        if (verified.isNotEmpty()) homeCache.put(page, verified)
        verified
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val cacheKey = clean.lowercase()
        searchCache.get(cacheKey)?.let { return@withContext it }

        val enc = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString()).replace("+", "%20")

        val dhDirectDef = async {
            withTimeoutOrNull(4_500L) {
                runCatching { searchDonghiveDirect(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val akSearchDef = async {
            withTimeoutOrNull(4_500L) {
                runCatching { searchAnimekompi(enc) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val candidates = (dhDirectDef.await().take(4) + akSearchDef.await().take(4)).distinctBy { it.id }.take(6)
        val verified = filterPlayable(candidates)
        if (verified.isNotEmpty()) searchCache.put(cacheKey, verified)
        verified
    }

    private suspend fun filterPlayable(candidates: List<Movie>): List<Movie> = coroutineScope {
        candidates.map { item ->
            async {
                val resolved = withTimeoutOrNull(4_500L) {
                    runCatching { resolveSources(item.id) }.getOrDefault(emptyList())
                }.orEmpty()
                if (resolved.isNotEmpty()) {
                    item.copy(sources = resolved, hasPlayableStream = true, streamHealth = "active")
                } else null
            }
        }.awaitAll().filterNotNull()
    }

    private fun fetchDonghiveDirectHome(page: Int): List<Movie> = runCatching {
        val p = if (page > 0) "page/${page + 1}/" else ""
        val html = executeDirectGet("$DONGHIVE_BASE/$p")
        parseDonghiveCards(html)
    }.getOrDefault(emptyList())

    private fun searchDonghiveDirect(query: String): List<Movie> = runCatching {
        val enc = URLEncoder.encode(query, StandardCharsets.UTF_8.toString())
        val html = executeDirectGet("$DONGHIVE_BASE/?s=$enc")
        parseDonghiveCards(html)
    }.getOrDefault(emptyList())

    private fun parseDonghiveCards(html: String): List<Movie> {
        val seen = HashSet<String>()
        val out = mutableListOf<Movie>()
        val cardRegex = Regex(
            """<article[^>]*>([\s\S]*?)</article>""",
            RegexOption.IGNORE_CASE
        )
        for (m in cardRegex.findAll(html)) {
            val block = m.groupValues[1]
            val href = Regex("""href="(https://donghive\.vip/[^"?#]+/)"""", RegexOption.IGNORE_CASE)
                .find(block)?.groupValues?.getOrNull(1)?.trim() ?: continue
            if (href == "$DONGHIVE_BASE/" || !seen.add(href)) continue
            val rawTitle = Regex("""title="([^"]+)"""", RegexOption.IGNORE_CASE)
                .find(block)?.groupValues?.getOrNull(1)?.trim()
                ?: Regex("""<h[23][^>]*>([\s\S]*?)</h[23]>""", RegexOption.IGNORE_CASE)
                    .find(block)?.groupValues?.getOrNull(1)?.replace(Regex("<[^>]+>"), "")?.trim().orEmpty()
            val title = decodeHtmlEntities(rawTitle).replace(Regex("\\s+Subtitle Indonesia.*", RegexOption.IGNORE_CASE), "").trim()
            if (title.length < 2) continue
            val poster = Regex("""(?:data-src|src)="(https?://[^"]+\.(?:jpg|jpeg|png|webp)[^"]*)"""", RegexOption.IGNORE_CASE)
                .find(block)?.groupValues?.getOrNull(1).orEmpty()
            val numId = ID_MIN + (abs("dh:$href".hashCode()) % 450_000)
            itemKeyCache[numId] = "dh_ep:$href"
            out.add(
                Movie(
                    id = numId,
                    type = "serie",
                    title = title,
                    description = "Tersedia via Donghub Sub Indo.",
                    image = poster,
                    cover = poster,
                    genres = inferGenres(title, isDonghive = true),
                    status = "Donghub Sub Indo",
                    hasPlayableStream = true,
                    streamHealth = "active"
                )
            )
            if (out.size >= 12) break
        }
        return out
    }

    private suspend fun fetchAnimekompiHome(): List<Movie> = runCatching {
        val raw = executeRequest("$SANKA_BASE/animekompi/home")
        val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
        val arr = data.optJSONArray("latest") ?: data.optJSONArray("featured") ?: JSONArray()
        mapAnimekompiList(arr)
    }.getOrDefault(emptyList())

    private suspend fun searchAnimekompi(encodedQuery: String): List<Movie> = runCatching {
        val raw = executeRequest("$SANKA_BASE/animekompi/search/$encodedQuery")
        val root = JSONObject(raw)
        val arr = root.optJSONObject("data")?.optJSONArray("results")
            ?: root.optJSONArray("data")
            ?: root.optJSONObject("data")?.optJSONArray("anime")
            ?: JSONArray()
        mapAnimekompiList(arr)
    }.getOrDefault(emptyList())

    private fun mapAnimekompiList(arr: JSONArray): List<Movie> {
        val out = mutableListOf<Movie>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title", "").trim().ifBlank { continue }
            val slug = obj.optString("slug", "").trim().ifBlank { continue }
            val poster = obj.optString("poster", obj.optString("image", "")).trim()
            val numId = ID_MIN + (abs("ak:$slug".hashCode()) % 450_000)
            itemKeyCache[numId] = "ak:$slug"
            out.add(
                Movie(
                    id = numId,
                    type = "serie",
                    title = title,
                    description = "Tersedia via Animekompi Sub Indo.",
                    image = poster,
                    cover = poster,
                    genres = inferGenres(title),
                    status = "Animekompi Sub Indo",
                    hasPlayableStream = true,
                    streamHealth = "active"
                )
            )
        }
        return out
    }

    suspend fun getSeasons(numericId: Int): List<Season> = withContext(Dispatchers.IO) {
        val key = itemKeyCache[numericId] ?: return@withContext emptyList()
        if (key.startsWith("dh_ep:")) {
            val pageUrl = key.removePrefix("dh_ep:")
            return@withContext runCatching {
                var html = executeDirectGet(pageUrl)
                if (!html.contains("class=\"eplister\"", ignoreCase = true)) {
                    val seriesUrl = Regex("""<div[^>]*class="[^"]*\b(?:nvsc|allc)\b[^"]*"[^>]*>\s*<a[^>]+href="(https://donghive\.vip/[^"?#]+/)"[^>]*>""", RegexOption.IGNORE_CASE)
                        .find(html)?.groupValues?.getOrNull(1)
                    if (!seriesUrl.isNullOrBlank()) {
                        runCatching { executeDirectGet(seriesUrl) }.getOrNull()?.let { seriesHtml ->
                            if (seriesHtml.contains("class=\"eplister\"", ignoreCase = true)) {
                                html = seriesHtml
                            }
                        }
                    }
                }
                val poster = Regex("""og:image"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()

                val parsedEps = mutableListOf<Pair<Double, Episode>>()
                val seenUrls = HashSet<String>()

                val eplisterBlock = Regex("""<div[^>]*class="eplister"[^>]*>[\s\S]*?<ul>([\s\S]*?)</ul>""", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()

                if (eplisterBlock.isNotBlank()) {
                    val liRegex = Regex("""<li[^>]*>([\s\S]*?)</li>""", RegexOption.IGNORE_CASE)
                    for (li in liRegex.findAll(eplisterBlock)) {
                        val block = li.groupValues[1]
                        val epUrl = Regex("""href="(https://donghive\.vip/[^"]+)"""", RegexOption.IGNORE_CASE)
                            .find(block)?.groupValues?.getOrNull(1)?.trim() ?: continue
                        val normUrl = epUrl.trimEnd('/')
                        if (!seenUrls.add(normUrl)) continue
                        val numRaw = Regex("""<div[^>]*class="epl-num"[^>]*>([^<]+)</div>""", RegexOption.IGNORE_CASE)
                            .find(block)?.groupValues?.getOrNull(1)?.trim()
                            ?: Regex("""episode[-/](\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                                .find(epUrl)?.groupValues?.getOrNull(1)
                            ?: ""
                        val epNumVal = numRaw.toDoubleOrNull() ?: (parsedEps.size + 1).toDouble()
                        val epLabel = if (numRaw.isNotBlank()) "Episode $numRaw" else "Episode ${parsedEps.size + 1}"
                        val epId = ID_MIN + 500_000 + (abs("dh_ep:$normUrl".hashCode()) % 450_000)
                        epKeyCache[epId] = "dh_ep:$epUrl"
                        parsedEps.add(epNumVal to Episode(id = epId, title = epLabel, image = poster, sources = emptyList()))
                    }
                }

                if (parsedEps.isEmpty()) {
                    val slugPrefix = pageUrl.removePrefix("$DONGHIVE_BASE/").substringBefore("-episode-").trimEnd('/')
                    val epLinks = Regex("""href="(https://donghive\.vip/[^"]*episode[^"]*)"[^>]*>""", RegexOption.IGNORE_CASE)
                        .findAll(html).map { it.groupValues[1].trim() }
                        .filter { url -> slugPrefix.length < 3 || url.contains(slugPrefix, ignoreCase = true) }
                        .distinctBy { it.trimEnd('/') }
                        .toList()
                    val targetUrls = if (epLinks.isNotEmpty()) epLinks else listOf(pageUrl)
                    for ((idx, epUrl) in targetUrls.withIndex()) {
                        val normUrl = epUrl.trimEnd('/')
                        if (!seenUrls.add(normUrl)) continue
                        val numRaw = Regex("""episode[-/](\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                            .find(epUrl)?.groupValues?.getOrNull(1).orEmpty()
                        val epNumVal = numRaw.toDoubleOrNull() ?: (idx + 1).toDouble()
                        val epLabel = if (numRaw.isNotBlank()) "Episode $numRaw" else "Episode ${idx + 1}"
                        val epId = ID_MIN + 500_000 + (abs("dh_ep:$normUrl".hashCode()) % 450_000)
                        epKeyCache[epId] = "dh_ep:$epUrl"
                        parsedEps.add(epNumVal to Episode(id = epId, title = epLabel, image = poster, sources = emptyList()))
                    }
                }

                val sorted = parsedEps
                    .distinctBy { it.second.id }
                    .sortedWith(compareBy<Pair<Double, Episode>> { it.first }.thenBy { it.second.id })
                    .map { it.second }
                if (sorted.isEmpty()) return@runCatching emptyList()
                val firstResolved = withTimeoutOrNull(4_000L) { resolveEpisode(sorted.first().id) }.orEmpty()
                val updated = sorted.mapIndexed { idx, ep ->
                    if (idx == 0 && firstResolved.isNotEmpty()) ep.copy(sources = firstResolved) else ep
                }
                listOf(Season(1, "Episode (Donghub Sub Indo)", updated))
            }.getOrDefault(emptyList())
        }

        if (key.startsWith("ak:")) {
            val slug = key.removePrefix("ak:")
            return@withContext runCatching {
                val raw = executeRequestFast("$SANKA_BASE/animekompi/detail/$slug")
                val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
                val poster = data.optString("image", data.optString("poster", "")).trim()
                val eps = data.optJSONArray("episodes") ?: data.optJSONArray("episodeList") ?: JSONArray()
                val rawEps = mutableListOf<Pair<Double, Episode>>()
                for (i in 0 until eps.length()) {
                    val e = eps.optJSONObject(i) ?: continue
                    val epSlug = e.optString("slug", "").trim().ifBlank { continue }
                    val epId = ID_MIN + 500_000 + (abs("ak:$epSlug".hashCode()) % 450_000)
                    epKeyCache[epId] = "ak_ep:$epSlug"
                    val title = e.optString("title", "Episode ${i + 1}").trim()
                    val sortKey = Regex("""(?:episode|eps?\.?)\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                        .find(title)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        ?: Regex("""episode[-/](\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                            .find(epSlug)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        ?: (eps.length() - i).toDouble()
                    rawEps.add(
                        sortKey to Episode(
                            id = epId,
                            title = title,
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
                val firstResolved = withTimeoutOrNull(4_000L) { resolveEpisode(sorted.first().id) }.orEmpty()
                val updated = sorted.mapIndexed { idx, ep ->
                    if (idx == 0 && firstResolved.isNotEmpty()) ep.copy(sources = firstResolved) else ep
                }
                listOf(Season(1, "Episode (Animekompi Sub Indo)", updated))
            }.getOrDefault(emptyList())
        }
        emptyList()
    }

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        if (epKeyCache.containsKey(numericId)) return@withContext resolveEpisode(numericId)
        val key = itemKeyCache[numericId] ?: return@withContext emptyList()
        val found = when {
            key.startsWith("dh_ep:") -> {
                val pageUrl = key.removePrefix("dh_ep:")
                val direct = resolveDonghivePage(pageUrl)
                if (direct.isNotEmpty()) direct else {
                    val html = runCatching { executeDirectGet(pageUrl) }.getOrNull().orEmpty()
                    val firstEp = Regex("""href="(https://donghive\.vip/[^"]*episode[^"]*)"[^>]*>""", RegexOption.IGNORE_CASE)
                        .find(html)?.groupValues?.getOrNull(1).orEmpty()
                    if (firstEp.isNotBlank()) resolveDonghivePage(firstEp) else emptyList()
                }
            }
            key.startsWith("ak:") -> {
                val slug = key.removePrefix("ak:")
                runCatching {
                    val raw = executeRequestFast("$SANKA_BASE/animekompi/detail/$slug")
                    val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
                    val eps = data.optJSONArray("episodes") ?: data.optJSONArray("episodeList") ?: return@runCatching emptyList()
                    val epSlug = eps.optJSONObject(0)?.optString("slug", "")?.trim().orEmpty()
                    if (epSlug.isBlank()) emptyList() else resolveAnimekompiEpisode(epSlug)
                }.getOrDefault(emptyList())
            }
            else -> emptyList()
        }
        if (found.isNotEmpty()) sourcesCache[numericId] = found
        found
    }

    private suspend fun resolveEpisode(epId: Int): List<Source> {
        sourcesCache[epId]?.takeIf { it.isNotEmpty() }?.let { return it }
        val key = epKeyCache[epId] ?: return emptyList()
        val found = when {
            key.startsWith("dh_ep:") -> resolveDonghivePage(key.removePrefix("dh_ep:"))
            key.startsWith("ak_ep:") -> resolveAnimekompiEpisode(key.removePrefix("ak_ep:"))
            else -> emptyList()
        }
        if (found.isNotEmpty()) sourcesCache[epId] = found
        return found
    }

    private suspend fun resolveDonghivePage(pageUrl: String): List<Source> = runCatching {
        val html = executeDirectGet(pageUrl)
        val okIds = Regex("""ok\.ru/videoembed/(\d+)""", RegexOption.IGNORE_CASE)
            .findAll(html).map { it.groupValues[1] }.distinct().take(2).toList()
        val dmIds = Regex("""dailymotion\.com/(?:embed/video/|player/[^"'\s]+\?video=)([a-z0-9]+)""", RegexOption.IGNORE_CASE)
            .findAll(html).map { it.groupValues[1] }.distinct().take(2).toList()

        coroutineScope {
            val okJobs = okIds.map { id ->
                async { withTimeoutOrNull(2_600L) { runCatching { resolveOkRuEmbed("https://ok.ru/videoembed/$id") }.getOrDefault(emptyList()) } ?: emptyList() }
            }
            val dmJobs = dmIds.map { id ->
                async { withTimeoutOrNull(2_600L) { listOfNotNull(runCatching { resolveDailymotionHls(id) }.getOrNull()) } ?: emptyList() }
            }
            (okJobs + dmJobs).awaitAll().flatten()
                .distinctBy { it.url }
                .filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                .mapIndexed { idx, s -> s.copy(id = idx + 1) }
        }
    }.getOrDefault(emptyList())

    private suspend fun resolveAnimekompiEpisode(epSlug: String): List<Source> = runCatching {
        val raw = executeRequestFast("$SANKA_BASE/animekompi/episode/$epSlug")
        val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
        val mirrors = data.optJSONArray("mirrors") ?: JSONArray()
        val mirrorUrls = buildList {
            for (i in 0 until mirrors.length()) {
                val u = mirrors.optJSONObject(i)?.optString("url", "")?.trim().orEmpty()
                if (u.isNotBlank()) add(u)
            }
        }.take(4)

        coroutineScope {
            mirrorUrls.map { u ->
                async {
                    withTimeoutOrNull(2_600L) {
                        val out = mutableListOf<Source>()
                        val okId = Regex("""[?&]ok=(\d+)""").find(u)?.groupValues?.getOrNull(1)
                            ?: Regex("""ok\.ru/videoembed/(\d+)""").find(u)?.groupValues?.getOrNull(1)
                        if (!okId.isNullOrBlank()) {
                            out.addAll(resolveOkRuEmbed("https://ok.ru/videoembed/$okId"))
                        }
                        val dmId = Regex("""dailymotion\.com/(?:embed/video/|player/[^"'\s]+\?video=)([a-z0-9]+)""", RegexOption.IGNORE_CASE)
                            .find(u)?.groupValues?.getOrNull(1)
                            ?: Regex("""[?&]url=(k[a-zA-Z0-9]+)""").find(u)?.groupValues?.getOrNull(1)
                        if (!dmId.isNullOrBlank() && out.isEmpty()) {
                            resolveDailymotionHls(dmId)?.let { out.add(it) }
                        }
                        out
                    } ?: emptyList()
                }
            }.awaitAll().flatten()
                .distinctBy { it.url }
                .filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                .mapIndexed { idx, s -> s.copy(id = idx + 1) }
        }
    }.getOrDefault(emptyList())

    private fun resolveDailymotionHls(videoId: String): Source? = runCatching {
        val req = Request.Builder()
            .url("https://www.dailymotion.com/player/metadata/video/$videoId")
            .header("User-Agent", "Mozilla/5.0")
            .header("Referer", "https://www.dailymotion.com/")
            .build()
        val hls = fastClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@runCatching null
            val json = JSONObject(res.body?.string().orEmpty())
            json.optJSONObject("qualities")?.optJSONArray("auto")?.optJSONObject(0)?.optString("url").orEmpty()
        }
        if (hls.startsWith("https://")) Source(1, "Donghub HLS", "hls", hls) else null
    }.getOrNull()

    private fun resolveOkRuEmbed(embedUrl: String): List<Source> = runCatching {
        val req = Request.Builder()
            .url(embedUrl)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/124.0.0.0 Safari/537.36")
            .build()
        val html = fastClient.newCall(req).execute().use { if (it.isSuccessful) it.body?.string().orEmpty() else "" }
            .replace("\\u0026", "&").replace("\\u003d", "=").replace("\\/", "/").replace("&amp;", "&")
        val out = mutableListOf<Source>()
        Regex("""https://[^"'\s\\]*vkuser\.net/\?[^"'\s\\]+type=3[^"'\s\\]*""").find(html)?.value?.let {
            out.add(Source(out.size + 1, "OK.ru HLS", "hls", it))
        }
        Regex("""https://[^"'\s\\]*vkuser\.net/\?[^"'\s\\]+type=[124][^"'\s\\]*""").find(html)?.value?.let {
            out.add(Source(out.size + 1, "OK.ru MP4", "mp4", it))
        }
        out
    }.getOrDefault(emptyList())

    private fun executeDirectGet(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/130.0.0.0 Safari/537.36")
            .build()
        fastClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw RuntimeException("HTTP ${res.code}")
            return res.body?.string().orEmpty()
        }
    }

    private fun decodeHtmlEntities(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&#8217;", "'")
        .replace("&#039;", "'")
        .replace("&quot;", "\"")
        .replace("&#8211;", "-")

    private fun inferGenres(title: String, isDonghive: Boolean = false): List<Genre> {
        val lower = title.lowercase()
        val isToku = lower.contains("kamen rider") || lower.contains("ultraman") ||
            lower.contains("super sentai") || lower.contains("garo") || lower.contains("godzilla")
        return when {
            isToku -> listOf(Genre(102, "Tokusatsu"))
            isDonghive || com.himeeve.app.utils.StreamingContentFilter.isDonghuaTitle(title) -> listOf(Genre(104, "Donghua"))
            else -> listOf(Genre(101, "Anime"))
        }
    }
}
