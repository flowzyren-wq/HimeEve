package com.himeeve.app.providers

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import com.himeeve.app.repository.SeasonsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Playable Dailymotion Full-Length Stream Adapter across Tokusatsu, Indonesian/Asian Film, and Anime.
 * Resolves verified `vod*.dmcdn.net` `.m3u8` HLS streams + 720p artwork, filtering out short clips.
 */
object DailymotionAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "dailymotion"

    private const val ID_MIN = 23_000_000
    private const val ID_MAX = 23_999_999
    private const val API = "https://api.dailymotion.com/videos"

    private val videoIdCache = ConcurrentHashMap<Int, String>()
    private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> {
        val cat = category.lowercase()
        val q = config.query.trim().ifBlank {
            when (cat) {
                "tokusatsu" -> "kamen rider full episode"
                "donghua" -> "donghua sub indo full"
                "anime" -> "anime full episode sub indo"
                else -> "film indonesia full movie"
            }
        }
        val minMin = if (cat == "film") 40 else 12
        return fetchQuery(q, category = cat.ifBlank { "film" }, minMinutes = minMin, page = page, limit = 10)
    }

    suspend fun fetchRecentTokusatsu(forceRefresh: Boolean = false): List<Movie> = coroutineScope {
        val afterSec = (System.currentTimeMillis() / 1000L) - (21L * 86_400L)
        listOf("\"kamen rider\"", "\"ultraman\"", "\"super sentai\"", "\"garo\"").map { q ->
            async {
                fetchQuery(
                    query = q,
                    category = "tokusatsu",
                    minMinutes = 12,
                    page = 0,
                    limit = 8,
                    extraParams = "&sort=recent&created_after=$afterSec",
                    strictTokusatsuTitle = true
                )
            }
        }.awaitAll().flatten().distinctBy { it.id }
    }

    suspend fun fetchTokusatsuCatalog(page: Int = 0): List<Movie> = coroutineScope {
        val queries = when (page) {
            0 -> listOf("kamen rider full episode", "ultraman full episode", "super sentai full episode")
            1 -> listOf("metal hero gavan episode", "garo full episode", "godzilla full movie")
            2 -> listOf("kamen rider geats", "kamen rider build", "power rangers full episode")
            3 -> listOf("ultraman tiga episode", "ultraman zero movie", "kamen rider black")
            else -> return@coroutineScope emptyList()
        }
        queries.map { q ->
            async { fetchQuery(q, category = "tokusatsu", minMinutes = 12, page = 0, limit = 6, strictTokusatsuTitle = true) }
        }.awaitAll().flatten().distinctBy { it.id }
    }

    suspend fun fetchFilmCatalog(page: Int = 0): List<Movie> = coroutineScope {
        val queries = when (page) {
            0 -> listOf("film indonesia full movie", "full movie sub indonesia")
            1 -> listOf("film horor indonesia full", "film laga indonesia full movie")
            2 -> listOf("asian action full movie", "korean action full movie")
            3 -> listOf("animated full movie", "sci fi full movie")
            else -> return@coroutineScope emptyList()
        }
        queries.map { q ->
            async { fetchQuery(q, category = "film", minMinutes = 40, page = 0, limit = 6) }
        }.awaitAll().flatten().distinctBy { it.id }
    }

    suspend fun fetchAnimeCatalog(page: Int = 0): List<Movie> = coroutineScope {
        val queries = when (page) {
            0 -> listOf("anime sub indo full episode", "anime movie sub indo")
            1 -> listOf("anime action full episode", "anime fantasy sub indo")
            else -> return@coroutineScope emptyList()
        }
        queries.map { q ->
            async { fetchQuery(q, category = "anime", minMinutes = 14, page = 0, limit = 6) }
        }.awaitAll().flatten().distinctBy { it.id }
    }

    suspend fun fetchDonghuaCatalog(page: Int = 0): List<Movie> = coroutineScope {
        val queries = when (page) {
            0 -> listOf("donghua sub indo full", "battle through the heavens sub indo")
            1 -> listOf("soul land sub indo", "perfect world donghua sub indo")
            else -> return@coroutineScope emptyList()
        }
        queries.map { q ->
            async { fetchQuery(q, category = "donghua", minMinutes = 12, page = 0, limit = 6) }
        }.awaitAll().flatten().distinctBy { it.id }
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        if (!isTokusatsu(clean)) return@withContext emptyList()
        fetchQuery(clean, category = "tokusatsu", minMinutes = 12, page = 0, limit = 8, strictTokusatsuTitle = true)
    }

    private suspend fun fetchQuery(
        query: String,
        category: String,
        minMinutes: Int,
        page: Int,
        limit: Int,
        extraParams: String = "",
        strictTokusatsuTitle: Boolean = false
    ): List<Movie> = withContext(Dispatchers.IO) {
        val enc = URLEncoder.encode(query, StandardCharsets.UTF_8.toString()).replace("+", "%20")
        val url = "$API?search=$enc&longer_than=$minMinutes&flags=no_live&fields=id,title,duration,thumbnail_720_url,created_time$extraParams&page=${page + 1}&limit=$limit"
        val raw = runCatching { executeRequest(url) }.getOrNull() ?: return@withContext emptyList()
        val arr = runCatching { JSONObject(raw).optJSONArray("list") }.getOrNull() ?: return@withContext emptyList()

        val candidates = mutableListOf<Triple<String, String, Movie>>()
        for (i in 0 until arr.length()) {
            val v = arr.optJSONObject(i) ?: continue
            val vid = v.optString("id", "").trim().ifBlank { continue }
            val title = v.optString("title", "").trim().ifBlank { continue }
            if (isNoisyTitle(title)) continue
            if (strictTokusatsuTitle && !isTokusatsu(title)) continue
            val thumb = v.optString("thumbnail_720_url", "").trim()
            val durMin = v.optInt("duration", 0) / 60
            val createdSec = v.optLong("created_time", 0L)
            val createdMs = if (createdSec > 0L) createdSec * 1000L else 0L
            val isoDate = com.himeeve.app.utils.ReleaseDateParser.formatIsoDate(createdMs)
            val releaseYear = isoDate.take(4).toIntOrNull() ?: 0
            val numId = ID_MIN + (abs("dm:$vid".hashCode()) % 900_000)
            videoIdCache[numId] = vid
            val cat = when {
                isTokusatsu(title) -> "tokusatsu"
                com.himeeve.app.utils.StreamingContentFilter.isDonghuaTitle(title) -> "donghua"
                else -> category
            }
            val genre = when (cat) {
                "tokusatsu" -> Genre(102, "Tokusatsu")
                "donghua" -> Genre(104, "Donghua")
                "anime" -> Genre(101, "Anime")
                else -> Genre(103, "Film")
            }
            candidates.add(
                Triple(
                    vid,
                    title,
                    Movie(
                        id = numId,
                        type = "movie",
                        title = title,
                        year = releaseYear,
                        duration = if (durMin > 0) "$durMin min" else null,
                        image = thumb,
                        cover = thumb,
                        genres = listOf(genre),
                        status = "Dailymotion HLS",
                        hasPlayableStream = true,
                        streamHealth = "active",
                        releaseDate = isoDate,
                        releaseTimestampMs = createdMs
                    )
                )
            )
        }

        coroutineScope {
            candidates.map { (vid, _, baseMovie) ->
                async {
                    withTimeoutOrNull(2_800L) { resolveMetadataAndStream(vid, baseMovie) }
                }
            }.awaitAll().filterNotNull()
        }
    }

    private suspend fun resolveMetadataAndStream(vid: String, baseMovie: Movie): Movie? = runCatching {
        val metaReq = okhttp3.Request.Builder()
            .url("https://www.dailymotion.com/player/metadata/video/$vid")
            .header("User-Agent", "Mozilla/5.0")
            .header("Referer", "https://www.dailymotion.com/")
            .build()
        val raw = fastClient.newCall(metaReq).execute().use { res ->
            if (!res.isSuccessful) return@runCatching null
            res.body?.string().orEmpty()
        }
        val j = JSONObject(raw)
        if (j.optBoolean("protected_delivery", false) || j.has("error")) return@runCatching null
        val resolvedTitle = j.optString("title", baseMovie.title).ifBlank { baseMovie.title }
        val desc = j.optString("description", "").replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
        if (!com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(resolvedTitle, desc)) return@runCatching null
        val autoArr = j.optJSONObject("qualities")?.optJSONArray("auto") ?: return@runCatching null
        val out = mutableListOf<Source>()
        for (i in 0 until autoArr.length()) {
            val m3u = autoArr.optJSONObject(i)?.optString("url", "").orEmpty().trim()
            if (SeasonsRepository.isDirectPlayableVideoUrl(m3u)) {
                out.add(Source(out.size + 1, "Dailymotion HD HLS", "m3u8", m3u))
            }
        }
        if (out.isEmpty()) return@runCatching null
        sourcesCache[baseMovie.id] = out
        val posters = j.optJSONObject("posters")
        val rawThumb = baseMovie.image.ifBlank {
            posters?.optString("720", posters.optString("480", "")).orEmpty()
        }
        val cachedPoster = com.himeeve.app.utils.PosterArtworkResolver.getCached(resolvedTitle, 0)?.posterUrl
        val poster = cachedPoster?.takeIf { it.isNotBlank() } ?: rawThumb
        baseMovie.copy(
            title = resolvedTitle,
            description = desc.ifBlank { baseMovie.description },
            image = poster,
            cover = rawThumb.ifBlank { poster },
            sources = out,
            hasPlayableStream = true,
            streamHealth = "active"
        )
    }.getOrNull()

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        val vid = videoIdCache[numericId] ?: return@withContext emptyList()
        val dummy = Movie(id = numericId, title = "Dailymotion Video")
        resolveMetadataAndStream(vid, dummy)?.sources.orEmpty()
    }

    private fun isNoisyTitle(text: String): Boolean {
        if (!com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(text)) return true
        val t = text.lowercase()
        return listOf(
            "trailer", "teaser", "promo", "relaxing vibe", "ceo", "billionaire",
            "alpha king", "ai drama", "lycan", "werewolf", "heiress",
            "ghost show", "stage show", "hero show", "live show",
            "figma", "unboxing", "toy review", "alur cerita"
        ).any { t.contains(it) }
    }

    private fun isTokusatsu(text: String): Boolean {
        val t = text.lowercase()
        return t.contains("kamen rider") || t.contains("super sentai") || t.contains("ultraman") ||
            t.contains("metal hero") || t.contains("gavan") || t.contains("sharivan") ||
            t.contains("shaider") || t.contains("garo") || t.contains("godzilla") ||
            t.contains("power rangers") || t.contains("tokusatsu")
    }
}
