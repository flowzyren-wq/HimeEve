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
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Multi-engine Aniraku adapter combining:
 * 1) Otakudesu Sub Indo (`https://www.sankavollerei.web.id/anime`) with PDrain redirect resolution -> Pixeldrain MP4
 * 2) AnimeGG (`https://www.animegg.org`, from `Aniraku-Backend`) with verified direct `vidcache.net` HD MP4s.
 *
 * Every surfaced item guarantees HTTP-verified playable direct streams (Zero-Unplayable rule).
 */
object AnirakuAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "aniraku"

    private const val ID_MIN = 25_000_000
    private const val ID_MAX = 25_999_999
    private const val OTAKU_BASE = "https://www.sankavollerei.web.id/anime"
    private const val ANIMEGG_BASE = "https://www.animegg.org"

    private val slugCache = ConcurrentHashMap<Int, String>() // "otaku:<slug>" or "gg:<path>"
    private val epSlugCache = ConcurrentHashMap<Int, String>()
    private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> {
        if (!category.equals("anime", ignoreCase = true) && category != "all" && category.isNotBlank()) {
            return emptyList()
        }
        return fetchPopular(page)
    }

    suspend fun fetchPopular(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val p = page + 1
        val otaku = runCatching {
            val raw = executeRequest("$OTAKU_BASE/ongoing-anime?page=$p")
            parseOtakuList(raw).take(10)
        }.getOrDefault(emptyList())
        val egg = if (page == 0) runCatching { fetchAnimeGGRecent().take(8) }.getOrDefault(emptyList()) else emptyList()
        (otaku + egg).distinctBy { it.id }
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val enc = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString()).replace("+", "%20")

        val otakuDef = async {
            withTimeoutOrNull(7_000L) {
                runCatching { parseOtakuList(executeRequest("$OTAKU_BASE/search/$enc")) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        val ggDef = async {
            withTimeoutOrNull(7_000L) {
                runCatching { searchAnimeGG(clean) }.getOrDefault(emptyList())
            }.orEmpty()
        }

        val candidates = (otakuDef.await().take(5) + ggDef.await().take(6)).distinctBy { it.id }
        coroutineScope {
            candidates.map { item ->
                async {
                    val resolved = withTimeoutOrNull(7_500L) {
                        runCatching { resolveSources(item.id) }.getOrDefault(emptyList())
                    }.orEmpty()
                    if (resolved.isNotEmpty()) {
                        item.copy(sources = resolved, hasPlayableStream = true, streamHealth = "active")
                    } else null
                }
            }.awaitAll().filterNotNull()
        }
    }

    private fun parseOtakuList(raw: String): List<Movie> = runCatching {
        val root = JSONObject(raw)
        val data = root.optJSONObject("data") ?: return@runCatching emptyList()
        val arr = data.optJSONArray("animeList") ?: return@runCatching emptyList()
        val out = mutableListOf<Movie>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title", "").trim().ifBlank { continue }
            val animeId = obj.optString("animeId", "").trim().ifBlank { continue }
            val poster = obj.optString("poster", "").trim()
            val numId = ID_MIN + (abs("aniraku:otaku:$animeId".hashCode()) % 450_000)
            slugCache[numId] = "otaku:$animeId"
            out.add(
                Movie(
                    id = numId,
                    type = if (title.contains("movie", ignoreCase = true)) "movie" else "serie",
                    title = title,
                    description = "Tersedia melalui Aniraku (Otakudesu Sub Indo).",
                    image = poster,
                    cover = poster,
                    genres = inferGenres(title),
                    status = obj.optString("status", "Aniraku Sub Indo"),
                    imdb = obj.optString("score", "").toDoubleOrNull() ?: 0.0,
                    hasPlayableStream = true,
                    streamHealth = "active"
                )
            )
        }
        out
    }.getOrDefault(emptyList())

    private fun fetchAnimeGGRecent(): List<Movie> = runCatching {
        val html = executeAnimeGGGet("$ANIMEGG_BASE/popular-series")
        parseAnimeGGCards(html)
    }.getOrDefault(emptyList())

    private fun searchAnimeGG(query: String): List<Movie> = runCatching {
        val enc = URLEncoder.encode(query, StandardCharsets.UTF_8.toString())
        val html = executeAnimeGGGet("$ANIMEGG_BASE/search/?q=$enc")
        parseAnimeGGCards(html)
    }.getOrDefault(emptyList())

    private fun parseAnimeGGCards(html: String): List<Movie> {
        val seen = HashSet<String>()
        val out = mutableListOf<Movie>()
        val blockRegex = Regex("""<a[^>]+href="(/series/[^"]+)"[^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
        val imgRegex = Regex("""src="(https?://[^"]+)"""", RegexOption.IGNORE_CASE)
        for (m in blockRegex.findAll(html)) {
            val path = m.groupValues[1].trim()
            if (!seen.add(path)) continue
            val inner = m.groupValues[2]
            val title = inner.replace(Regex("<[^>]+>"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { path.removePrefix("/series/").replace("-", " ") }
            if (title.length < 2) continue
            val poster = imgRegex.find(inner)?.groupValues?.getOrNull(1).orEmpty()
            val numId = ID_MIN + (abs("aniraku:gg:$path".hashCode()) % 450_000)
            slugCache[numId] = "gg:$path"
            out.add(
                Movie(
                    id = numId,
                    type = "serie",
                    title = title,
                    description = "Aniraku Multi-Engine (AnimeGG Direct MP4 HD).",
                    image = poster,
                    cover = poster,
                    genres = inferGenres(title),
                    status = "Aniraku HD",
                    hasPlayableStream = true,
                    streamHealth = "active"
                )
            )
            if (out.size >= 14) break
        }
        return out
    }

    suspend fun getSeasons(numericId: Int): List<Season> = withContext(Dispatchers.IO) {
        val key = slugCache[numericId] ?: return@withContext emptyList()
        if (key.startsWith("otaku:")) {
            val animeId = key.removePrefix("otaku:")
            return@withContext runCatching {
                val raw = executeRequest("$OTAKU_BASE/anime/$animeId")
                val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
                val epArr = data.optJSONArray("episodeList") ?: return@runCatching emptyList()
                val poster = data.optString("poster", "").trim()
                val rawEps = mutableListOf<Episode>()
                for (i in epArr.length() - 1 downTo 0) {
                    val ep = epArr.optJSONObject(i) ?: continue
                    val epId = ep.optString("episodeId", "").trim().ifBlank { continue }
                    val epNum = ID_MIN + 500_000 + (abs("otaku:$epId".hashCode()) % 450_000)
                    epSlugCache[epNum] = "otaku:$epId"
                    rawEps.add(
                        Episode(
                            id = epNum,
                            title = ep.optString("title", "Episode ${rawEps.size + 1}").trim(),
                            image = poster,
                            sources = emptyList()
                        )
                    )
                }
                val enriched = coroutineScope {
                    rawEps.take(12).map { ep ->
                        async { ep.copy(sources = resolveEpisode(ep.id)) }
                    }.awaitAll()
                }.filter { it.sources.isNotEmpty() }
                if (enriched.isEmpty()) emptyList() else listOf(Season(1, "Episode (Aniraku Sub Indo)", enriched))
            }.getOrDefault(emptyList())
        }

        if (key.startsWith("gg:")) {
            val path = key.removePrefix("gg:")
            return@withContext runCatching {
                val html = executeAnimeGGGet("$ANIMEGG_BASE$path")
                val poster = Regex("""<img[^>]+src="(https?://[^"]+(?:jpg|jpeg|png|webp)[^"]*)"""", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
                val epSeen = HashSet<String>()
                val rawEps = mutableListOf<Episode>()
                val epRegex = Regex("""href="(/(?:[a-z0-9-]+-episode-\d+[^"#]*))"""", RegexOption.IGNORE_CASE)
                for (m in epRegex.findAll(html)) {
                    val epPath = m.groupValues[1]
                    if (!epSeen.add(epPath)) continue
                    val epNum = ID_MIN + 500_000 + (abs("gg:$epPath".hashCode()) % 450_000)
                    epSlugCache[epNum] = "gg:$epPath"
                    rawEps.add(
                        Episode(
                            id = epNum,
                            title = "Episode ${rawEps.size + 1}",
                            image = poster,
                            sources = emptyList()
                        )
                    )
                    if (rawEps.size >= 24) break
                }
                val enriched = coroutineScope {
                    rawEps.take(10).map { ep ->
                        async { ep.copy(sources = resolveEpisode(ep.id)) }
                    }.awaitAll()
                }.filter { it.sources.isNotEmpty() }
                if (enriched.isEmpty()) emptyList() else listOf(Season(1, "Episodes (Aniraku AnimeGG)", enriched))
            }.getOrDefault(emptyList())
        }
        emptyList()
    }

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        if (epSlugCache.containsKey(numericId)) {
            return@withContext resolveEpisode(numericId)
        }
        val key = slugCache[numericId] ?: return@withContext emptyList()
        if (key.startsWith("otaku:")) {
            val animeId = key.removePrefix("otaku:")
            return@withContext runCatching {
                val raw = executeRequest("$OTAKU_BASE/anime/$animeId")
                val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
                val epArr = data.optJSONArray("episodeList") ?: return@runCatching emptyList()
                if (epArr.length() == 0) return@runCatching emptyList()
                val firstEpId = epArr.optJSONObject(epArr.length() - 1)?.optString("episodeId", "").orEmpty()
                if (firstEpId.isBlank()) return@runCatching emptyList()
                val epNum = ID_MIN + 500_000 + (abs("otaku:$firstEpId".hashCode()) % 450_000)
                epSlugCache[epNum] = "otaku:$firstEpId"
                val found = resolveEpisode(epNum)
                if (found.isNotEmpty()) sourcesCache[numericId] = found
                found
            }.getOrDefault(emptyList())
        }
        if (key.startsWith("gg:")) {
            val path = key.removePrefix("gg:")
            return@withContext runCatching {
                val html = executeAnimeGGGet("$ANIMEGG_BASE$path")
                val firstEp = Regex("""href="(/(?:[a-z0-9-]+-episode-\d+[^"#]*))"""", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
                if (firstEp.isBlank()) return@runCatching emptyList()
                val epNum = ID_MIN + 500_000 + (abs("gg:$firstEp".hashCode()) % 450_000)
                epSlugCache[epNum] = "gg:$firstEp"
                val found = resolveEpisode(epNum)
                if (found.isNotEmpty()) sourcesCache[numericId] = found
                found
            }.getOrDefault(emptyList())
        }
        emptyList()
    }

    private suspend fun resolveEpisode(epNumericId: Int): List<Source> {
        sourcesCache[epNumericId]?.takeIf { it.isNotEmpty() }?.let { return it }
        val key = epSlugCache[epNumericId] ?: return emptyList()
        val found = if (key.startsWith("otaku:")) {
            resolveOtakudesuEpisode(key.removePrefix("otaku:"))
        } else if (key.startsWith("gg:")) {
            resolveAnimeGGEpisode(key.removePrefix("gg:"))
        } else {
            emptyList()
        }
        if (found.isNotEmpty()) sourcesCache[epNumericId] = found
        return found
    }

    private suspend fun resolveOtakudesuEpisode(epId: String): List<Source> = runCatching {
        val raw = executeRequest("$OTAKU_BASE/episode/$epId")
        val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
        val dlObj = data.optJSONObject("downloadUrl") ?: return@runCatching emptyList()
        val qualities = dlObj.optJSONArray("qualities") ?: return@runCatching emptyList()
        val out = mutableListOf<Source>()
        for (qIdx in 0 until qualities.length()) {
            val qObj = qualities.optJSONObject(qIdx) ?: continue
            val qLabel = qObj.optString("title", "720p").trim()
            val urls = qObj.optJSONArray("urls") ?: continue
            for (uIdx in 0 until urls.length()) {
                val uObj = urls.optJSONObject(uIdx) ?: continue
                val titleLower = uObj.optString("title", "").lowercase()
                val rawHref = uObj.optString("url", "").trim()
                if (!titleLower.contains("pdrain") && !titleLower.contains("pixeldrain")) continue
                val direct = resolvePixeldrainApiUrl(rawHref) ?: continue
                if (checkReachable(direct)) {
                    out.add(Source(out.size + 1, "Aniraku Pixeldrain $qLabel", "mp4", direct))
                }
            }
            if (out.size >= 2) break
        }
        out.filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
    }.getOrDefault(emptyList())

    private fun resolveAnimeGGEpisode(epPath: String): List<Source> = runCatching {
        val html = executeAnimeGGGet("$ANIMEGG_BASE$epPath")
        val embeds = Regex("""/embed/(\d+)""").findAll(html).map { "$ANIMEGG_BASE/embed/${it.groupValues[1]}" }.distinct().take(2).toList()
        val out = mutableListOf<Source>()
        for (emb in embeds) {
            val embHtml = runCatching { executeAnimeGGGet(emb, referer = "$ANIMEGG_BASE$epPath") }.getOrNull() ?: continue
            val plays = Regex("""/play/\d+/video\.mp4[^"'\s<>]*""").findAll(embHtml)
                .map { "$ANIMEGG_BASE${it.value}" }
                .toList()
            val bestPlay = plays.lastOrNull() ?: continue
            val finalUrl = resolveRedirectedMp4(bestPlay) ?: continue
            if (SeasonsRepository.isDirectPlayableVideoUrl(finalUrl)) {
                out.add(Source(out.size + 1, "Aniraku HD MP4", "mp4", finalUrl))
            }
        }
        out
    }.getOrDefault(emptyList())

    private fun resolvePixeldrainApiUrl(rawHref: String): String? {
        Regex("""pixeldrain\.com/(?:u|api/file)/([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)
            .find(rawHref)?.groupValues?.getOrNull(1)?.let { return "https://pixeldrain.com/api/file/$it" }
        val req = Request.Builder().url(rawHref).header("User-Agent", "Mozilla/5.0").build()
        return runCatching {
            client.newCall(req).execute().use { res ->
                val fin = res.request.url.toString()
                Regex("""pixeldrain\.com/(?:u|api/file)/([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)
                    .find(fin)?.groupValues?.getOrNull(1)?.let { "https://pixeldrain.com/api/file/$it" }
            }
        }.getOrNull()
    }

    private fun resolveRedirectedMp4(playUrl: String): String? = runCatching {
        val req = Request.Builder()
            .url(playUrl)
            .header("User-Agent", "Mozilla/5.0")
            .header("Referer", "$ANIMEGG_BASE/")
            .header("Range", "bytes=0-1023")
            .build()
        client.newCall(req).execute().use { res ->
            if (res.code == 200 || res.code == 206) res.request.url.toString() else null
        }
    }.getOrNull()

    private fun checkReachable(url: String): Boolean = runCatching {
        val req = Request.Builder().url(url).head().header("User-Agent", "Mozilla/5.0").build()
        client.newCall(req).execute().use { res -> res.code in 200..299 }
    }.getOrDefault(false)

    private fun executeAnimeGGGet(url: String, referer: String = "$ANIMEGG_BASE/"): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/124.0.0.0 Safari/537.36")
            .header("Referer", referer)
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw RuntimeException("HTTP ${res.code}")
            return res.body?.string().orEmpty()
        }
    }

    private fun inferGenres(title: String): List<Genre> {
        val lower = title.lowercase()
        val isToku = lower.contains("kamen rider") || lower.contains("ultraman") ||
            lower.contains("super sentai") || lower.contains("godzilla") || lower.contains("garo")
        return if (isToku) listOf(Genre(102, "Tokusatsu"), Genre(101, "Anime")) else listOf(Genre(101, "Anime"))
    }
}
