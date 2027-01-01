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
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Playable Anoboy adapter (`https://www.sankavollerei.web.id/anime/anoboy`)
 * providing Indonesian-subbed Anime with episode lists and verified playable
 * Pixeldrain (`200 OK` HEAD check) / Blogger direct MP4 streams.
 */
object AnoboyAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "anoboy_api"

    private const val ID_MIN = 17_000_000
    private const val ID_MAX = 17_999_999
    private const val BASE = "https://www.sankavollerei.web.id/anime/anoboy"

    private val slugCache = ConcurrentHashMap<Int, String>()
    private val episodeSlugCache = ConcurrentHashMap<Int, String>()
    private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()
    private val searchCache = com.himeeve.app.network.HimeEveHttpClient.TtlCache<String, List<Movie>>(24, 180_000L)

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> {
        if (!category.equals("anime", ignoreCase = true) && category != "all" && category.isNotBlank()) {
            return emptyList()
        }
        return fetchHome(page)
    }

    suspend fun fetchHome(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val url = if (page <= 0) "$BASE/home" else "$BASE/home?page=${page + 1}"
        fetchList(url)
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val cacheKey = clean.lowercase()
        searchCache.get(cacheKey)?.let { return@withContext it }

        val enc = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString()).replace("+", "%20")
        val rawList = kotlinx.coroutines.withTimeoutOrNull(3_000L) {
            fetchList("$BASE/search/$enc")
        }.orEmpty()
        val verified = coroutineScope {
            rawList.take(5).map { candidate ->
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

    suspend fun getSeasons(numericId: Int): List<Season> = withContext(Dispatchers.IO) {
        val slug = slugCache[numericId] ?: return@withContext emptyList()
        runCatching {
            val raw = executeRequestFast("$BASE/anime/$slug")
            val detail = JSONObject(raw).optJSONObject("detail") ?: return@runCatching emptyList()
            val poster = detail.optString("poster", "").trim()
            val epArr = detail.optJSONArray("episode_list") ?: return@runCatching emptyList()

            val episodes = mutableListOf<Episode>()
            for (i in 0 until epArr.length()) {
                val ep = epArr.optJSONObject(i) ?: continue
                val epSlug = ep.optString("slug", "").trim().ifBlank { continue }
                val epNum = ep.optString("episode", "${i + 1}").trim()
                val epTitle = ep.optString("title", "Episode $epNum")
                    .replace(Regex("(Selesai|Tamat|Ongoing)$", RegexOption.IGNORE_CASE), "")
                    .trim()
                val epId = ID_MIN + 500_000 + (abs(epSlug.hashCode()) % 450_000)
                episodeSlugCache[epId] = epSlug
                episodes.add(
                    Episode(
                        id = epId,
                        title = epTitle.ifBlank { "Episode $epNum" },
                        image = poster,
                        sources = emptyList()
                    )
                )
            }

            // Sort ascending by extracted episode number if available
            val ordered = episodes
                .distinctBy { it.id }
                .sortedWith(
                    compareBy<Episode> { ep ->
                        Regex("""(?:episode|eps?\.?)\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                            .find(ep.title)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                            ?: Regex("""\b(\d+(?:\.\d+)?)\b""").find(ep.title)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                            ?: Double.MAX_VALUE
                    }.thenBy { it.id }
                )
            if (ordered.isEmpty()) return@runCatching emptyList()
            val firstResolved = kotlinx.coroutines.withTimeoutOrNull(4_000L) {
                resolveEpisodeSources(ordered.first().id)
            }.orEmpty()
            val updated = ordered.mapIndexed { idx, ep ->
                if (idx == 0 && firstResolved.isNotEmpty()) ep.copy(sources = firstResolved) else ep
            }
            listOf(Season(id = 1, title = "Episode (Anoboy Sub Indo)", episodes = updated))
        }.getOrDefault(emptyList())
    }

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        if (episodeSlugCache.containsKey(numericId)) {
            return@withContext resolveEpisodeSources(numericId)
        }
        val slug = slugCache[numericId] ?: return@withContext emptyList()
        if (slug.contains("-episode-", ignoreCase = true)) {
            val s = fetchEpisodeStreamsBySlug(slug)
            if (s.isNotEmpty()) sourcesCache[numericId] = s
            return@withContext s
        }
        runCatching {
            val raw = executeRequestFast("$BASE/anime/$slug")
            val detail = JSONObject(raw).optJSONObject("detail") ?: return@runCatching emptyList()
            val epArr = detail.optJSONArray("episode_list") ?: return@runCatching emptyList()
            val firstEpSlug = epArr.optJSONObject(0)?.optString("slug", "")?.trim().orEmpty()
            if (firstEpSlug.isBlank()) return@runCatching emptyList()
            val s = fetchEpisodeStreamsBySlug(firstEpSlug)
            if (s.isNotEmpty()) sourcesCache[numericId] = s
            s
        }.getOrDefault(emptyList())
    }

    suspend fun resolveEpisodeSources(epNumericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[epNumericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        val epSlug = episodeSlugCache[epNumericId] ?: return@withContext emptyList()
        val s = fetchEpisodeStreamsBySlug(epSlug)
        if (s.isNotEmpty()) sourcesCache[epNumericId] = s
        s
    }

    private fun unescapeBloggerHtml(raw: String): String = raw
        .replace("\\u003d", "=", ignoreCase = true)
        .replace("\\u0026", "&", ignoreCase = true)
        .replace("\\u002f", "/", ignoreCase = true)
        .replace("\\u0025", "%", ignoreCase = true)
        .replace("\\/", "/")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")

    private suspend fun fetchEpisodeStreamsBySlug(epSlug: String): List<Source> = runCatching {
        val raw = executeRequestFast("$BASE/episode/$epSlug")
        val root = JSONObject(raw)

        val pdrainCandidates = mutableListOf<Pair<String, String>>()
        val downloads = root.optJSONArray("downloads")
        if (downloads != null) {
            for (di in 0 until downloads.length()) {
                val dlObj = downloads.optJSONObject(di) ?: continue
                val quality = dlObj.optString("quality", "720p").trim()
                val links = dlObj.optJSONArray("links") ?: continue
                for (li in 0 until links.length()) {
                    val linkObj = links.optJSONObject(li) ?: continue
                    val href = linkObj.optString("url", "").trim()
                    val m = Regex("pixeldrain\\.com/u/([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE).find(href)
                    if (m != null) {
                        val direct = "https://pixeldrain.com/api/file/${m.groupValues[1]}"
                        if (SeasonsRepository.isDirectPlayableVideoUrl(direct) &&
                            pdrainCandidates.none { it.second == direct }
                        ) {
                            pdrainCandidates.add(quality to direct)
                        }
                    }
                }
            }
        }

        val bloggerEmbeds = mutableListOf<String>()
        val streams = root.optJSONArray("streams")
        if (streams != null) {
            for (si in 0 until streams.length()) {
                val embedUrl = streams.optJSONObject(si)?.optString("url", "")?.trim().orEmpty()
                if (embedUrl.contains("blogger.com/video.g", ignoreCase = true)) {
                    bloggerEmbeds.add(embedUrl)
                }
            }
        }

        val verified = kotlinx.coroutines.withTimeoutOrNull(3_500L) {
            coroutineScope {
                val pJobs = pdrainCandidates.take(3).mapIndexed { idx, (quality, direct) ->
                    async {
                        if (isReachableHead(direct)) {
                            Source(idx + 1, "Pixeldrain $quality", "mp4", direct)
                        } else null
                    }
                }
                val bJobs = bloggerEmbeds.take(2).mapIndexed { idx, embedUrl ->
                    async {
                        runCatching {
                            val html = unescapeBloggerHtml(executeRequestFast(embedUrl))
                            val gv = Regex("https://[a-z0-9-]+\\.googlevideo\\.com/videoplayback[^\"'<>\\s\\\\]+", RegexOption.IGNORE_CASE)
                                .findAll(html)
                                .map { it.value }
                                .firstOrNull { url ->
                                    SeasonsRepository.isDirectPlayableVideoUrl(url) && isReachableHead(url)
                                }
                            gv?.let { Source(10 + idx, "Anoboy MP4", "mp4", it) }
                        }.getOrNull()
                    }
                }
                (pJobs + bJobs).awaitAll().filterNotNull()
            }
        }.orEmpty()

        verified.distinctBy { it.url }.mapIndexed { idx, s -> s.copy(id = idx + 1) }
    }.getOrDefault(emptyList())

    private fun isReachableHead(url: String): Boolean = runCatching {
        val req = Request.Builder().url(url).head().build()
        fastClient.newCall(req).execute().use { it.code in 200..399 }
    }.getOrDefault(false)

    private fun isTokusatsuTitle(title: String): Boolean =
        Regex("\\b(kamen rider|ultraman|super sentai|sentai|garo|metal hero|godzilla|kaiju)\\b", RegexOption.IGNORE_CASE)
            .containsMatchIn(title)

    private suspend fun fetchList(url: String): List<Movie> = runCatching {
        val raw = executeRequestFast(url)
        val arr = JSONObject(raw).optJSONArray("anime_list") ?: return@runCatching emptyList()
        val out = mutableListOf<Movie>()
        val seenTitles = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val rawTitle = obj.optString("title", "").trim().ifBlank { continue }
            val cleanTitle = rawTitle
                .replace(Regex("(Selesai|Tamat|Ongoing)$", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+Episode\\s+\\d+.*$", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { rawTitle }
            val slug = obj.optString("slug", "").trim().ifBlank { continue }
            // Normalize series slug so DetailsScreen loads full series episode list
            val seriesSlug = slug.replace(Regex("-episode-\\d+.*$", RegexOption.IGNORE_CASE), "")
            if (!seenTitles.add(cleanTitle.lowercase())) continue

            val poster = obj.optString("poster", "").trim()
            val numericId = ID_MIN + (abs(seriesSlug.hashCode()) % 490_000)
            slugCache[numericId] = seriesSlug
            val genres = buildList {
                when {
                    isTokusatsuTitle(cleanTitle) -> add(Genre(102, "Tokusatsu"))
                    com.himeeve.app.utils.StreamingContentFilter.isDonghuaTitle(cleanTitle) -> add(Genre(104, "Donghua"))
                    else -> add(Genre(101, "Anime"))
                }
                add(Genre(501, "Sub Indo"))
            }

            val relRaw = obj.optString("released_on", obj.optString("release_date", obj.optString("updated_at", ""))).trim()
            val parsedRel = com.himeeve.app.utils.ReleaseDateParser.parse(relRaw)
            val isOngoingHome = url.contains("/home", true) && !rawTitle.contains("Selesai", true)
            val effectiveTs = parsedRel.timestampMs.takeIf { it > 0L }
                ?: if (isOngoingHome) (System.currentTimeMillis() - (i * 6L * 3_600_000L)) else 0L
            val isoDate = if (parsedRel.isoDate.isNotBlank()) parsedRel.isoDate else com.himeeve.app.utils.ReleaseDateParser.formatIsoDate(effectiveTs)

            out.add(
                Movie(
                    id = numericId,
                    type = "serie",
                    title = cleanTitle,
                    description = "$cleanTitle — Subtitle Indonesia via Anoboy.",
                    year = isoDate.take(4).toIntOrNull() ?: 0,
                    image = poster,
                    cover = poster,
                    genres = genres,
                    sources = emptyList(),
                    status = if (rawTitle.contains("Selesai", true)) "Tamat" else "Ongoing",
                    hasPlayableStream = true,
                    streamHealth = "active",
                    releaseDate = isoDate,
                    releaseTimestampMs = effectiveTs
                )
            )
        }
        out
    }.getOrDefault(emptyList())
}
