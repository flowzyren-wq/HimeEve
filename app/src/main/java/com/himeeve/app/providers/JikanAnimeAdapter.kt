package com.himeeve.app.providers

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Multi-source Anime catalog & metadata adapter:
 * Primary: AniList GraphQL (`https://graphql.anilist.co`) — fast, reliable, full metadata & HD posters.
 * Fallbacks: Kitsu (`https://kitsu.io/api/edge/anime`) and Jikan (`https://api.jikan.moe/v4`).
 *
 * Items are marked `hasPlayableStream = false` unless matched with an active playable source.
 */
object JikanAnimeAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "jikan_anime"

    private const val ID_MIN = 28_000_000
    private const val ID_MAX = 28_999_999
    private const val ANILIST_URL = "https://graphql.anilist.co"
    private const val KITSU_BASE = "https://kitsu.io/api/edge"
    private const val JIKAN_BASE = "https://api.jikan.moe/v4"

    private val gqlClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val metadataCache = ConcurrentHashMap<Int, Movie>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    fun getCachedById(numericId: Int): Movie? = metadataCache[numericId]

    override suspend fun resolveSources(numericId: Int): List<Source> = emptyList()

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        fetchPopular(page)

    suspend fun fetchTrending(limit: Int = 15): List<Movie> = withContext(Dispatchers.IO) {
        fetchAniList(page = 1, perPage = limit, sort = "TRENDING_DESC", search = null)
            .ifEmpty { fetchKitsu("$KITSU_BASE/trending/anime?limit=$limit") }
            .ifEmpty { fetchJikan("$JIKAN_BASE/top/anime?filter=airing&limit=$limit") }
    }

    suspend fun fetchPopular(page: Int = 0, limit: Int = 20): List<Movie> = withContext(Dispatchers.IO) {
        val p = page + 1
        fetchAniList(page = p, perPage = limit, sort = "POPULARITY_DESC", search = null)
            .ifEmpty { fetchKitsu("$KITSU_BASE/anime?sort=-userCount&page%5Blimit%5D=$limit&page%5Boffset%5D=${page * limit}") }
            .ifEmpty { fetchJikan("$JIKAN_BASE/top/anime?filter=bypopularity&page=$p&limit=$limit") }
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    private val scheduleCache = com.himeeve.app.network.HimeEveHttpClient.TtlCache<String, List<Movie>>(
        maxEntries = 10,
        ttlMs = 30 * 60_000L
    )

    suspend fun fetchWeeklySchedule(day: String): List<Movie> = withContext(Dispatchers.IO) {
        val cleanDay = day.trim().lowercase().ifBlank { "monday" }
        scheduleCache.get(cleanDay)?.let { return@withContext it }
        val result = fetchJikan("$JIKAN_BASE/schedules?filter=$cleanDay&sfw=true&limit=14")
        if (result.isNotEmpty()) scheduleCache.put(cleanDay, result)
        result
    }

    suspend fun search(query: String, limit: Int = 20): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val enc = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString()).replace("+", "%20")
        fetchAniList(page = 1, perPage = limit, sort = "POPULARITY_DESC", search = clean)
            .ifEmpty { fetchKitsu("$KITSU_BASE/anime?filter%5Btext%5D=$enc&page%5Blimit%5D=$limit") }
            .ifEmpty { fetchJikan("$JIKAN_BASE/anime?q=$enc&sfw=true&order_by=popularity&limit=$limit") }
    }

    private fun fetchAniList(page: Int, perPage: Int, sort: String, search: String?): List<Movie> = runCatching {
        val searchArg = if (search.isNullOrBlank()) "" else ", search: \$search"
        val query = """
            query (${if (search.isNullOrBlank()) "" else "\$search: String, "}\$page: Int, \$perPage: Int) {
              Page(page: \$page, perPage: \$perPage) {
                media(type: ANIME, isAdult: false, sort: [$sort]$searchArg) {
                  id
                  format
                  status
                  episodes
                  duration
                  seasonYear
                  averageScore
                  description(asHtml: false)
                  genres
                  title { romaji english native }
                  coverImage { extraLarge large }
                  bannerImage
                }
              }
            }
        """.trimIndent()
        val vars = JSONObject().apply {
            put("page", page)
            put("perPage", perPage)
            if (!search.isNullOrBlank()) put("search", search)
        }
        val payload = JSONObject().apply {
            put("query", query)
            put("variables", vars)
        }.toString()
        val req = Request.Builder()
            .url(ANILIST_URL)
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "application/json")
            .build()
        val raw = gqlClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            resp.body?.string().orEmpty()
        }
        val media = JSONObject(raw)
            .optJSONObject("data")
            ?.optJSONObject("Page")
            ?.optJSONArray("media")
            ?: return@runCatching emptyList()

        val out = mutableListOf<Movie>()
        for (i in 0 until media.length()) {
            val m = media.optJSONObject(i) ?: continue
            val aniId = m.optInt("id", 0)
            if (aniId <= 0) continue
            val titleObj = m.optJSONObject("title")
            val title = titleObj?.optString("english", "")
                ?.ifBlank { titleObj.optString("romaji", "") }
                ?.ifBlank { titleObj.optString("native", "") }
                .orEmpty()
                .trim()
                .ifBlank { continue }
            val originalTitle = titleObj?.optString("native", "")
                ?.ifBlank { titleObj.optString("romaji", "") }
                .orEmpty()
                .trim()
            val coverObj = m.optJSONObject("coverImage")
            val poster = coverObj?.optString("extraLarge", "")
                ?.ifBlank { coverObj.optString("large", "") }
                .orEmpty()
                .trim()
            val cover = m.optString("bannerImage", "").trim().ifBlank { poster }
            val avgScore = m.optInt("averageScore", 0)
            val rating = if (avgScore > 0) (avgScore / 10.0).coerceAtMost(9.9) else 0.0
            val episodes = m.optInt("episodes", 0)
            val durMin = m.optInt("duration", 0)
            val duration = if (durMin > 0) "${durMin}m/ep" else null
            val year = m.optInt("seasonYear", 0)
            val rawStatus = m.optString("status", "")
            val status = when (rawStatus.uppercase()) {
                "RELEASING" -> "Ongoing"
                "FINISHED" -> "Selesai"
                "NOT_YET_RELEASED" -> "Segera Tayang"
                else -> rawStatus
            }
            val desc = m.optString("description", "")
                .replace(Regex("<[^>]+>"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            val genres = mutableListOf(Genre(101, "Anime"))
            val gArr = m.optJSONArray("genres")
            if (gArr != null) {
                for (gi in 0 until gArr.length()) {
                    val gName = gArr.optString(gi, "").trim()
                    if (gName.isNotBlank() && genres.none { it.title.equals(gName, ignoreCase = true) }) {
                        val gid = 500 + (abs(gName.lowercase().hashCode()) % 400)
                        genres.add(Genre(gid, gName))
                    }
                }
            }
            val numericId = ID_MIN + (aniId % 900_000)
            val format = m.optString("format", "")
            val typeStr = if (format.equals("MOVIE", ignoreCase = true)) "movie" else "serie"
            val movie = Movie(
                id = numericId,
                type = typeStr,
                title = title,
                description = desc,
                year = year,
                imdb = rating,
                rating = rating,
                duration = duration,
                image = poster,
                cover = cover,
                genres = genres,
                sources = emptyList(),
                originalTitle = originalTitle,
                status = status,
                episodeCount = episodes,
                hasPlayableStream = false,
                streamHealth = "unavailable"
            )
            metadataCache[numericId] = movie
            out.add(movie)
        }
        out
    }.getOrDefault(emptyList())

    private suspend fun fetchKitsu(url: String): List<Movie> = runCatching {
        val raw = executeRequest(url)
        val data = JSONObject(raw).optJSONArray("data") ?: return@runCatching emptyList()
        val out = mutableListOf<Movie>()
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val kitsuId = item.optString("id", "").toIntOrNull() ?: continue
            val attr = item.optJSONObject("attributes") ?: continue
            val titlesObj = attr.optJSONObject("titles")
            val title = titlesObj?.optString("en", "")
                ?.ifBlank { attr.optString("canonicalTitle", "") }
                .orEmpty()
                .trim()
                .ifBlank { continue }
            val originalTitle = titlesObj?.optString("ja_jp", attr.optString("canonicalTitle", "")).orEmpty().trim()
            val poster = attr.optJSONObject("posterImage")?.let {
                it.optString("large").ifBlank { it.optString("medium") }
            }.orEmpty().trim()
            val cover = attr.optJSONObject("coverImage")?.optString("large", "").orEmpty().trim().ifBlank { poster }
            val rating = attr.optString("averageRating").toDoubleOrNull()?.div(10.0)?.coerceAtMost(9.9) ?: 0.0
            val year = attr.optString("startDate", "").take(4).toIntOrNull() ?: 0
            val episodes = attr.optInt("episodeCount", 0)
            val epLen = attr.optInt("episodeLength", 0)
            val rawStatus = attr.optString("status", "")
            val status = when (rawStatus.lowercase()) {
                "current" -> "Ongoing"
                "finished" -> "Selesai"
                "upcoming" -> "Segera Tayang"
                else -> rawStatus
            }
            val numericId = ID_MIN + 450_000 + (kitsuId % 440_000)
            val movie = Movie(
                id = numericId,
                type = if (attr.optString("subtype").equals("movie", true)) "movie" else "serie",
                title = title,
                description = attr.optString("synopsis", "").trim(),
                year = year,
                imdb = rating,
                rating = rating,
                duration = if (epLen > 0) "${epLen}m/ep" else null,
                image = poster,
                cover = cover,
                genres = listOf(Genre(101, "Anime")),
                sources = emptyList(),
                originalTitle = originalTitle,
                status = status,
                episodeCount = episodes,
                hasPlayableStream = false,
                streamHealth = "unavailable"
            )
            metadataCache[numericId] = movie
            out.add(movie)
        }
        out
    }.getOrDefault(emptyList())

    private suspend fun fetchJikan(url: String): List<Movie> = runCatching {
        val raw = executeRequest(url)
        val data = JSONObject(raw).optJSONArray("data") ?: return@runCatching emptyList()
        val out = mutableListOf<Movie>()
        for (i in 0 until data.length()) {
            val obj = data.optJSONObject(i) ?: continue
            val malId = obj.optInt("mal_id", 0)
            if (malId <= 0) continue
            val title = obj.optString("title_english", "")
                .ifBlank { obj.optString("title", "") }
                .trim()
                .ifBlank { continue }
            val originalTitle = obj.optString("title_japanese", obj.optString("title", "")).trim()
            val images = obj.optJSONObject("images")
            val jpg = images?.optJSONObject("jpg") ?: images?.optJSONObject("webp")
            val poster = jpg?.optString("large_image_url", "")
                ?.ifBlank { jpg.optString("image_url", "") }
                .orEmpty()
                .trim()
            val score = obj.optDouble("score", 0.0).let { if (it.isNaN() || it >= 10.0) 0.0 else it }
            val year = obj.optInt("year", 0)
            val episodes = obj.optInt("episodes", 0)
            val numericId = ID_MIN + (malId % 440_000)
            val movie = Movie(
                id = numericId,
                type = if (obj.optString("type", "").equals("Movie", true)) "movie" else "serie",
                title = title,
                description = obj.optString("synopsis", "").trim(),
                year = year,
                imdb = score,
                rating = score,
                duration = obj.optString("duration", "").replace(" per ep", "/ep").trim().takeIf { it.isNotBlank() },
                image = poster,
                cover = poster,
                genres = listOf(Genre(101, "Anime")),
                sources = emptyList(),
                originalTitle = originalTitle,
                status = obj.optString("status", "").trim(),
                episodeCount = episodes,
                hasPlayableStream = false,
                streamHealth = "unavailable"
            )
            metadataCache[numericId] = movie
            out.add(movie)
        }
        out
    }.getOrDefault(emptyList())
}
