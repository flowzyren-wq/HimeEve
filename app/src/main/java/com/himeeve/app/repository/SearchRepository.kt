package com.himeeve.app.repository

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Poster
import com.himeeve.app.models.SearchResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class SearchRepository : BaseRepository() {

    suspend fun search(query: String): SearchResult = withContext(Dispatchers.IO) {
        try {
            val trimmed = query.trim()
            val q = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.toString()).replace("+", "%20")
            coroutineScope {
                val openMoviesDeferred = async { runCatching { searchOpenMovies(trimmed) }.getOrDefault(emptyList()) }
                val moviesDeferred = async { runCatching { searchCinemeta(q, "movie") }.getOrDefault(emptyList()) }
                val seriesDeferred = async { runCatching { searchCinemeta(q, "series") }.getOrDefault(emptyList()) }
                val animeDeferred = async { runCatching { searchAniList(trimmed) }.getOrDefault(emptyList()) }
                val tvDeferred = async { runCatching { searchTvMaze(q) }.getOrDefault(emptyList()) }
                val combined = (
                    openMoviesDeferred.await() +
                        moviesDeferred.await() +
                        seriesDeferred.await() +
                        animeDeferred.await() +
                        tvDeferred.await()
                    ).distinctBy { "${it.type}:${it.title.lowercase()}" }
                SearchResult(posters = combined)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            throw Exception("Search failed: ${e.message}", e)
        }
    }

    private suspend fun searchOpenMovies(query: String): List<Poster> {
        val needle = query.lowercase()
        if (needle.length < 2) return emptyList()
        return OpenVideoRepository().fetchOpenMovies()
            .filter { movie ->
                movie.title.lowercase().contains(needle) ||
                    movie.description.lowercase().contains(needle) ||
                    needle == "open" || needle == "gratis"
            }
            .map { movie ->
                Poster(
                    id = movie.id,
                    title = movie.title,
                    type = movie.type,
                    description = movie.description,
                    year = movie.year,
                    imdb = movie.imdb,
                    rating = movie.rating,
                    duration = movie.duration,
                    image = movie.image,
                    cover = movie.cover,
                    genres = movie.genres,
                    sources = movie.sources
                )
            }
    }

    private suspend fun searchCinemeta(encodedQuery: String, type: String): List<Poster> {
        val raw = executeRequest("$CINEMETA_BASE/catalog/$type/top/search=$encodedQuery.json")
        val metas = JSONObject(raw).optJSONArray("metas") ?: return emptyList()
        val list = mutableListOf<Poster>()
        for (i in 0 until metas.length().coerceAtMost(12)) {
            val m = metas.optJSONObject(i) ?: continue
            val imdbId = m.optString("id")
            val numericId = MovieRepository.stableNumericId(imdbId, i + 1)
            if (type == "series") {
                SeasonsRepository.registerImdbId(numericId, imdbId)
            }
            list.add(
                Poster(
                    id = numericId,
                    title = m.optString("name", "Untitled"),
                    type = if (type == "series") "serie" else "movie",
                    description = m.optString("description", ""),
                    year = m.optString("releaseInfo").take(4).toIntOrNull() ?: 0,
                    imdb = m.optString("imdbRating").toDoubleOrNull() ?: 0.0,
                    image = m.optString("poster", ""),
                    cover = m.optString("background", m.optString("poster", ""))
                )
            )
        }
        return list
    }

    private suspend fun searchAniList(query: String): List<Poster> {
        val body = JSONObject().put(
            "query",
            """query(${'$'}s:String){Page(perPage:10){media(type:ANIME,search:${'$'}s,sort:SEARCH_MATCH,isAdult:false){id title{english romaji} description(asHtml:false) coverImage{large} bannerImage averageScore seasonYear format}}}"""
        ).put("variables", JSONObject().put("s", query)).toString()
        val raw = postJson(ANILIST_GRAPHQL, body)
        val media = JSONObject(raw).optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("media")
            ?: return emptyList()
        val list = mutableListOf<Poster>()
        for (i in 0 until media.length()) {
            val m = media.optJSONObject(i) ?: continue
            val t = m.optJSONObject("title")
            val c = m.optJSONObject("coverImage")
            list.add(
                Poster(
                    id = 2_000_000 + m.optInt("id"),
                    title = t?.optString("english")?.ifBlank { null } ?: t?.optString("romaji", "Untitled") ?: "Untitled",
                    type = if (m.optString("format") == "MOVIE") "movie" else "serie",
                    description = m.optString("description", "").replace(Regex("<[^>]+>"), "").trim(),
                    year = m.optInt("seasonYear", 0),
                    imdb = m.optDouble("averageScore", 0.0) / 10.0,
                    image = c?.optString("large", "").orEmpty(),
                    cover = m.optString("bannerImage", c?.optString("large", "").orEmpty()),
                    genres = listOf(Genre(101, "Anime"))
                )
            )
        }
        return list
    }

    private suspend fun searchTvMaze(encodedQuery: String): List<Poster> {
        val raw = executeRequest("$TVMAZE_BASE/search/shows?q=$encodedQuery")
        val arr = JSONArray(raw)
        val list = mutableListOf<Poster>()
        for (i in 0 until arr.length().coerceAtMost(8)) {
            val show = arr.optJSONObject(i)?.optJSONObject("show") ?: continue
            val img = show.optJSONObject("image")
            val name = show.optString("name", "Untitled")
            val isToku = name.contains("Kamen Rider", true) ||
                name.contains("Ultraman", true) ||
                name.contains("Sentai", true) ||
                name.contains("Garo", true)
            list.add(
                Poster(
                    id = 3_000_000 + show.optInt("id"),
                    title = name,
                    type = "serie",
                    description = show.optString("summary", "").replace(Regex("<[^>]+>"), "").trim(),
                    year = show.optString("premiered").take(4).toIntOrNull() ?: 0,
                    imdb = show.optJSONObject("rating")?.optDouble("average", 0.0) ?: 0.0,
                    image = img?.optString("original")?.ifBlank { null } ?: img?.optString("medium", "").orEmpty(),
                    cover = img?.optString("original", "").orEmpty(),
                    genres = if (isToku) listOf(Genre(102, "Tokusatsu")) else emptyList()
                )
            )
        }
        return list
    }
}
