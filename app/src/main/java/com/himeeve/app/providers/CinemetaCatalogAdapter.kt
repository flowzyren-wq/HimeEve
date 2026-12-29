package com.himeeve.app.providers

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Public Cinemeta + StreamX catalog adapter providing trending, popular, and searchable
 * movies and series with official IMDb posters, backdrops, ratings, and synopses.
 *
 * Items are marked `hasPlayableStream = false` unless matched with an active playable source.
 */
object CinemetaCatalogAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "cinemeta_catalog"

    private const val ID_MIN = 14_000_000
    private const val ID_MAX = 14_999_999
    private const val CINEMETA_BASE = "https://v3-cinemeta.strem.io"
    private const val STREAMX_BASE = "https://api.streamx.qzz.io"

    private val metadataCache = ConcurrentHashMap<Int, Movie>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    fun getCachedById(numericId: Int): Movie? = metadataCache[numericId]

    override suspend fun resolveSources(numericId: Int): List<Source> = emptyList()

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        if (category.equals("series", ignoreCase = true)) fetchTopSeries(page) else fetchTopMovies(page)

    suspend fun fetchTopMovies(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val skip = page * 20
        val primary = fetchMetas("$CINEMETA_BASE/catalog/movie/top/skip=$skip.json", "movie")
        if (primary.isNotEmpty()) return@withContext primary
        fetchMetas("$STREAMX_BASE/catalog/movie/top", "movie")
    }

    suspend fun fetchTopSeries(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val skip = page * 20
        val primary = fetchMetas("$CINEMETA_BASE/catalog/series/top/skip=$skip.json", "serie")
        if (primary.isNotEmpty()) return@withContext primary
        fetchMetas("$STREAMX_BASE/catalog/series/top", "serie")
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String): List<Movie> = coroutineScope {
        val clean = query.trim()
        if (clean.length < 2) return@coroutineScope emptyList()
        val enc = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString()).replace("+", "%20")
        val moviesDef = async { fetchMetas("$CINEMETA_BASE/catalog/movie/top/search=$enc.json", "movie") }
        val seriesDef = async { fetchMetas("$CINEMETA_BASE/catalog/series/top/search=$enc.json", "serie") }
        (moviesDef.await() + seriesDef.await()).distinctBy { "${it.type}_${it.id}" }
    }

    private suspend fun fetchMetas(url: String, defaultType: String): List<Movie> = runCatching {
        val raw = executeRequest(url)
        val metas = JSONObject(raw).optJSONArray("metas") ?: return@runCatching emptyList()
        val out = mutableListOf<Movie>()
        for (i in 0 until metas.length().coerceAtMost(30)) {
            val obj = metas.optJSONObject(i) ?: continue
            val imdbId = obj.optString("id", "").trim().ifBlank { continue }
            val title = obj.optString("name", obj.optString("title", "")).trim().ifBlank { continue }
            val year = Regex("(19|20)\\d{2}").find(obj.optString("releaseInfo", ""))?.value?.toIntOrNull()
                ?: obj.optInt("year", 0)
            val imdb = obj.optString("imdbRating", "0").toDoubleOrNull()
                ?.let { if (it.isFinite() && it < 10.0) it else 0.0 } ?: 0.0
            val rawPoster = obj.optString("poster", "").trim()
            val poster = if (rawPoster.startsWith("https://")) rawPoster
                else if (imdbId.startsWith("tt")) "https://images.metahub.space/poster/medium/$imdbId/img"
                else ""
            val cover = obj.optString("background", "").trim().ifBlank {
                if (imdbId.startsWith("tt")) "https://images.metahub.space/background/medium/$imdbId/img" else poster
            }
            val genres = mutableListOf(Genre(103, "Film"))
            val gArr = obj.optJSONArray("genres")
            if (gArr != null) {
                for (gi in 0 until gArr.length()) {
                    val gName = gArr.optString(gi, "").trim()
                    if (gName.isNotBlank() && genres.none { it.title.equals(gName, ignoreCase = true) }) {
                        val gid = 500 + (abs(gName.lowercase().hashCode()) % 400)
                        genres.add(Genre(gid, gName))
                    }
                }
            }
            val numericId = ID_MIN + (abs(imdbId.hashCode()) % 900_000)
            val movie = Movie(
                id = numericId,
                type = defaultType,
                title = title,
                description = obj.optString("description", "").trim(),
                year = year,
                imdb = imdb,
                rating = imdb,
                duration = obj.optString("runtime", "").trim().takeIf { it.isNotBlank() },
                image = poster,
                cover = cover,
                genres = genres,
                sources = emptyList(),
                status = "Rilis",
                hasPlayableStream = false,
                streamHealth = "unavailable"
            )
            metadataCache[numericId] = movie
            out.add(movie)
        }
        out
    }.getOrDefault(emptyList())
}
