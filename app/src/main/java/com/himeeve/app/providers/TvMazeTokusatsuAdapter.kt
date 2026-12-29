package com.himeeve.app.providers

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Public TVMaze Tokusatsu adapter covering Kamen Rider, Super Sentai, Ultraman,
 * Garo, Metal Hero, Power Rangers, and Godzilla/Kaiju series with official posters and metadata.
 *
 * Items are marked `hasPlayableStream = false` unless matched with an active playable source.
 */
object TvMazeTokusatsuAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "tvmaze_tokusatsu"

    private const val ID_MIN = 15_000_000
    private const val ID_MAX = 15_999_999
    private const val BASE = "https://api.tvmaze.com"

    private val TOKU_QUERIES = listOf(
        "kamen rider",
        "super sentai",
        "ultraman",
        "garo",
        "power rangers",
        "godzilla",
        "metal hero"
    )

    private val metadataCache = ConcurrentHashMap<Int, Movie>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    fun getCachedById(numericId: Int): Movie? = metadataCache[numericId]

    override suspend fun resolveSources(numericId: Int): List<Source> = emptyList()

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        fetchTokusatsuCatalog(page)

    suspend fun fetchTokusatsuCatalog(page: Int = 0): List<Movie> = coroutineScope {
        val slice = when (page) {
            0 -> TOKU_QUERIES.take(4)
            1 -> TOKU_QUERIES.drop(4)
            else -> return@coroutineScope emptyList()
        }
        val lists = slice.map { q ->
            async { search(q) }
        }.map { it.await() }
        lists.flatten().distinctBy { it.id }
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        runCatching {
            val enc = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString()).replace("+", "%20")
            val raw = executeRequest("$BASE/search/shows?q=$enc")
            val arr = JSONArray(raw)
            val out = mutableListOf<Movie>()
            for (i in 0 until arr.length().coerceAtMost(15)) {
                val show = arr.optJSONObject(i)?.optJSONObject("show") ?: continue
                val showId = show.optInt("id", 0)
                if (showId <= 0) continue
                val name = show.optString("name", "").trim().ifBlank { continue }
                val imgObj = show.optJSONObject("image")
                val poster = imgObj?.optString("original", "")
                    ?.ifBlank { imgObj.optString("medium", "") }
                    .orEmpty()
                    .replace("http://", "https://")
                val summary = show.optString("summary", "")
                    .replace(Regex("<[^>]+>"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                val year = show.optString("premiered", "").take(4).toIntOrNull() ?: 0
                val rating = show.optJSONObject("rating")?.optDouble("average", 0.0)
                    ?.let { if (it.isNaN() || it >= 10.0) 0.0 else it } ?: 0.0
                val rawStatus = show.optString("status", "").trim()
                val status = when {
                    rawStatus.equals("Running", ignoreCase = true) -> "Ongoing"
                    rawStatus.equals("Ended", ignoreCase = true) -> "Selesai"
                    else -> rawStatus
                }
                val runtime = show.optInt("averageRuntime", show.optInt("runtime", 0))
                val duration = if (runtime > 0) "${runtime}m/ep" else null
                val genres = mutableListOf(Genre(102, "Tokusatsu"))
                val gArr = show.optJSONArray("genres")
                if (gArr != null) {
                    for (gi in 0 until gArr.length()) {
                        val gName = gArr.optString(gi, "").trim()
                        if (gName.isNotBlank() && genres.none { it.title.equals(gName, ignoreCase = true) }) {
                            val gid = 500 + (abs(gName.lowercase().hashCode()) % 400)
                            genres.add(Genre(gid, gName))
                        }
                    }
                }
                val numericId = ID_MIN + (showId % 900_000)
                val movie = Movie(
                    id = numericId,
                    type = "serie",
                    title = name,
                    description = summary,
                    year = year,
                    imdb = rating,
                    rating = rating,
                    duration = duration,
                    image = poster,
                    cover = poster,
                    genres = genres,
                    sources = emptyList(),
                    status = status,
                    hasPlayableStream = false,
                    streamHealth = "unavailable"
                )
                metadataCache[numericId] = movie
                out.add(movie)
            }
            out
        }.getOrDefault(emptyList())
    }
}
