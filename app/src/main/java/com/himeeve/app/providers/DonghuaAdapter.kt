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
 * Playable Donghua / Anichin adapter (`https://www.sankavollerei.web.id/anime/donghua`)
 * extracting direct `ok.ru` HLS (`.m3u8`) and 1080p/720p MP4 streams from `vkuser.net`.
 */
object DonghuaAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "donghua"

    private const val ID_MIN = 20_000_000
    private const val ID_MAX = 20_999_999
    private const val BASE = "https://www.sankavollerei.web.id/anime/donghua"

    private val seriesSlugCache = ConcurrentHashMap<Int, String>()
    private val epSlugCache = ConcurrentHashMap<Int, String>()
    private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> {
        if (!category.equals("anime", ignoreCase = true) && category != "all" && category.isNotBlank()) {
            return emptyList()
        }
        return fetchHome(page)
    }

    suspend fun fetchHome(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val url = if (page <= 0) "$BASE/home" else "$BASE/ongoing/${page + 1}"
        runCatching {
            val raw = executeRequest(url)
            val root = JSONObject(raw)
            val arr = root.optJSONArray("latest_release")
                ?: root.optJSONArray("ongoing_donghua")
                ?: root.optJSONArray("completed_donghua")
                ?: root.optJSONArray("data")
                ?: JSONArray()
            mapItems(arr).take(14)
        }.getOrDefault(emptyList())
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val enc = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString()).replace("+", "%20")
        val raw = runCatching { executeRequest("$BASE/search/$enc") }.getOrNull() ?: return@withContext emptyList()
        val arr = runCatching { JSONObject(raw).optJSONArray("data") }.getOrNull() ?: return@withContext emptyList()
        val candidates = mapItems(arr).take(8)
        coroutineScope {
            candidates.map { item ->
                async {
                    val found = withTimeoutOrNull(7_000L) {
                        runCatching { resolveSources(item.id) }.getOrDefault(emptyList())
                    }.orEmpty()
                    if (found.isNotEmpty()) {
                        item.copy(sources = found, hasPlayableStream = true, streamHealth = "active")
                    } else null
                }
            }.awaitAll().filterNotNull()
        }
    }

    private fun mapItems(arr: JSONArray): List<Movie> {
        val seen = HashSet<String>()
        val out = mutableListOf<Movie>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val rawSlug = obj.optString("slug", "").trim()
                .replace(Regex("-episode-\\d+.*$", RegexOption.IGNORE_CASE), "")
                .replace(Regex("-subtitle-indonesia.*$", RegexOption.IGNORE_CASE), "")
                .trimEnd('/')
            if (rawSlug.isBlank() || !seen.add(rawSlug)) continue
            val title = obj.optString("title", "Donghua")
                .replace(Regex("\\s*Episode\\s+\\d+.*$", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*Subtitle Indonesia.*$", RegexOption.IGNORE_CASE), "")
                .trim()
            val poster = obj.optString("poster", "").trim()
            val numId = ID_MIN + (abs("donghua:$rawSlug".hashCode()) % 450_000)
            seriesSlugCache[numId] = rawSlug
            out.add(
                Movie(
                    id = numId,
                    type = "serie",
                    title = title,
                    description = "Donghua Sub Indo (Anichin).",
                    image = poster,
                    cover = poster,
                    genres = listOf(Genre(101, "Anime"), Genre(4, "Donghua")),
                    status = "Donghua Sub Indo",
                    hasPlayableStream = true,
                    streamHealth = "active"
                )
            )
        }
        return out
    }

    suspend fun getSeasons(numericId: Int): List<Season> = withContext(Dispatchers.IO) {
        val slug = seriesSlugCache[numericId] ?: return@withContext emptyList()
        runCatching {
            val raw = executeRequest("$BASE/detail/$slug")
            val root = JSONObject(raw)
            val poster = root.optString("poster", "").trim()
            val epArr = root.optJSONArray("episodes_list") ?: return@runCatching emptyList()
            val rawEps = mutableListOf<Episode>()
            for (i in epArr.length() - 1 downTo 0) {
                val ep = epArr.optJSONObject(i) ?: continue
                val epSlug = ep.optString("slug", "").trim().trimStart('/').ifBlank { continue }
                val epNum = ID_MIN + 500_000 + (abs("donghua:$epSlug".hashCode()) % 450_000)
                epSlugCache[epNum] = epSlug
                rawEps.add(
                    Episode(
                        id = epNum,
                        title = ep.optString("episode", "Episode ${rawEps.size + 1}").trim(),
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
            if (enriched.isEmpty()) emptyList() else listOf(Season(1, "Episodes (Donghua)", enriched))
        }.getOrDefault(emptyList())
    }

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        if (epSlugCache.containsKey(numericId)) return@withContext resolveEpisode(numericId)
        val slug = seriesSlugCache[numericId] ?: return@withContext emptyList()
        runCatching {
            val raw = executeRequest("$BASE/detail/$slug")
            val epArr = JSONObject(raw).optJSONArray("episodes_list") ?: return@runCatching emptyList()
            if (epArr.length() == 0) return@runCatching emptyList()
            val firstEp = epArr.optJSONObject(epArr.length() - 1)?.optString("slug", "").orEmpty().trimStart('/')
            if (firstEp.isBlank()) return@runCatching emptyList()
            val epNum = ID_MIN + 500_000 + (abs("donghua:$firstEp".hashCode()) % 450_000)
            epSlugCache[epNum] = firstEp
            val resolved = resolveEpisode(epNum)
            if (resolved.isNotEmpty()) sourcesCache[numericId] = resolved
            resolved
        }.getOrDefault(emptyList())
    }

    private suspend fun resolveEpisode(epNumericId: Int): List<Source> {
        sourcesCache[epNumericId]?.takeIf { it.isNotEmpty() }?.let { return it }
        val epSlug = epSlugCache[epNumericId] ?: return emptyList()
        val found = runCatching {
            val raw = executeRequest("$BASE/episode/$epSlug")
            val root = JSONObject(raw)
            val streaming = root.optJSONObject("streaming") ?: return@runCatching emptyList()
            val embeds = mutableListOf<String>()
            streaming.optJSONObject("main_url")?.optString("url", "")?.takeIf { it.isNotBlank() }?.let { embeds.add(it) }
            val servers = streaming.optJSONArray("servers")
            if (servers != null) {
                for (i in 0 until servers.length()) {
                    servers.optJSONObject(i)?.optString("url", "")?.takeIf { it.isNotBlank() }?.let { embeds.add(it) }
                }
            }
            val out = mutableListOf<Source>()
            for (embed in embeds.distinct()) {
                if (!embed.contains("ok.ru", ignoreCase = true)) continue
                val html = runCatching { fetchOkEmbed(embed) }.getOrNull() ?: continue
                val decoded = html.replace("&quot;", "\"")
                    .replace("&amp;", "&")
                    .replace("\\/", "/")
                    .replace("\\u0026", "&")
                val hls = Regex(""""hlsManifestUrl"\s*:\s*"(https://[^"]+vkuser\.net[^"]+)"""")
                    .find(decoded)?.groupValues?.getOrNull(1)
                if (!hls.isNullOrBlank() && SeasonsRepository.isDirectPlayableVideoUrl(hls)) {
                    out.add(Source(out.size + 1, "Donghua OK.ru HLS", "m3u8", hls))
                }
                val mp4Regex = Regex(""""name"\s*:\s*"(full|hd|sd)"[^}]*"url"\s*:\s*"(https://[^"]+vkuser\.net[^"]+)"""")
                for (m in mp4Regex.findAll(decoded)) {
                    val url = m.groupValues[2]
                    val label = when (m.groupValues[1]) {
                        "full" -> "1080p MP4"
                        "hd" -> "720p MP4"
                        else -> "480p MP4"
                    }
                    if (SeasonsRepository.isDirectPlayableVideoUrl(url)) {
                        out.add(Source(out.size + 1, "Donghua $label", "mp4", url))
                    }
                }
                if (out.isNotEmpty()) break
            }
            out
        }.getOrDefault(emptyList())
        if (found.isNotEmpty()) sourcesCache[epNumericId] = found
        return found
    }

    private fun fetchOkEmbed(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36")
            .header("Referer", "https://anichin.moe/")
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw RuntimeException("OK.ru HTTP ${res.code}")
            return res.body?.string().orEmpty()
        }
    }
}
