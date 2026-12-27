package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Series
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

class SeriesRepository : BaseRepository() {

    suspend fun getSeries(
        page: Int = 0,
        genreId: Int = 0,
        filterType: FilterType = FilterType.DEFAULT
    ): List<Series> = withContext(Dispatchers.IO) {
        try {
            val skip = (page.coerceAtLeast(0)) * 20
            when (genreId) {
                101 -> withFallback(
                    { fetchAniListSeries(page + 1) },
                    { fetchKitsuSeries(skip) }
                )
                102 -> fetchTvMazeQuery("kamen rider", Genre(102, "Tokusatsu"))
                else -> withFallback(
                    { fetchCinemetaSeries(skip) },
                    { fetchTvMazePopular(page) }
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            throw Exception("Error fetching series: ${e.message}", e)
        }
    }

    private suspend fun fetchCinemetaSeries(skip: Int): List<Series> {
        val raw = executeRequest("$CINEMETA_BASE/catalog/series/top/skip=$skip.json")
        val metas = JSONObject(raw).optJSONArray("metas") ?: return emptyList()
        val list = mutableListOf<Series>()
        for (i in 0 until metas.length()) {
            val m = metas.optJSONObject(i) ?: continue
            val genresArr = m.optJSONArray("genres")
            val genres = buildList {
                if (genresArr != null) {
                    for (g in 0 until genresArr.length()) {
                        val name = genresArr.optString(g)
                        add(Genre(id = abs(name.hashCode()) % 90 + 1, title = name))
                    }
                }
            }
            val imdbId = m.optString("id")
            val numericId = MovieRepository.stableNumericId(imdbId, i + 1)
            SeasonsRepository.registerImdbId(numericId, imdbId)
            list.add(
                Series(
                    id = numericId,
                    type = "serie",
                    title = m.optString("name", "Untitled"),
                    description = m.optString("description", ""),
                    year = m.optString("releaseInfo").take(4).toIntOrNull() ?: 0,
                    imdb = m.optString("imdbRating").toDoubleOrNull() ?: 0.0,
                    image = m.optString("poster", ""),
                    cover = m.optString("background", m.optString("poster", "")),
                    genres = genres
                )
            )
        }
        return list
    }

    private suspend fun fetchAniListSeries(page: Int): List<Series> {
        val body = JSONObject().put(
            "query",
            """query(${'$'}p:Int){Page(page:${'$'}p,perPage:20){media(type:ANIME,sort:POPULARITY_DESC,isAdult:false){id title{english romaji} description(asHtml:false) coverImage{extraLarge large} bannerImage averageScore seasonYear}}}"""
        ).put("variables", JSONObject().put("p", page.coerceAtLeast(1))).toString()
        val raw = postJson(ANILIST_GRAPHQL, body)
        val media = JSONObject(raw).optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("media")
            ?: return emptyList()
        val list = mutableListOf<Series>()
        for (i in 0 until media.length()) {
            val m = media.optJSONObject(i) ?: continue
            val t = m.optJSONObject("title")
            val c = m.optJSONObject("coverImage")
            list.add(
                Series(
                    id = 2_000_000 + m.optInt("id"),
                    type = "serie",
                    title = t?.optString("english")?.ifBlank { null } ?: t?.optString("romaji", "Untitled") ?: "Untitled",
                    description = m.optString("description", "").replace(Regex("<[^>]+>"), "").trim(),
                    year = m.optInt("seasonYear", 0),
                    imdb = m.optDouble("averageScore", 0.0) / 10.0,
                    image = c?.optString("extraLarge")?.ifBlank { null } ?: c?.optString("large", "").orEmpty(),
                    cover = m.optString("bannerImage", c?.optString("extraLarge", "").orEmpty()),
                    genres = listOf(Genre(101, "Anime"))
                )
            )
        }
        return list
    }

    private suspend fun fetchKitsuSeries(offset: Int): List<Series> {
        val raw = executeRequest("$KITSU_BASE/anime?page[limit]=20&page[offset]=$offset&sort=popularityRank") { url ->
            okhttp3.Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.api+json")
                .build()
        }
        val arr = JSONObject(raw).optJSONArray("data") ?: return emptyList()
        val list = mutableListOf<Series>()
        for (i in 0 until arr.length()) {
            val it = arr.optJSONObject(i) ?: continue
            val attr = it.optJSONObject("attributes") ?: continue
            val titles = attr.optJSONObject("titles")
            val poster = attr.optJSONObject("posterImage")
            list.add(
                Series(
                    id = 4_000_000 + (it.optString("id").toIntOrNull() ?: i + 1),
                    type = "serie",
                    title = titles?.optString("en")?.ifBlank { null } ?: attr.optString("canonicalTitle", "Untitled"),
                    description = attr.optString("synopsis", ""),
                    imdb = (attr.optString("averageRating").toDoubleOrNull() ?: 0.0) / 10.0,
                    image = poster?.optString("large", poster.optString("medium", "")).orEmpty(),
                    cover = attr.optJSONObject("coverImage")?.optString("large", "").orEmpty(),
                    genres = listOf(Genre(101, "Anime"))
                )
            )
        }
        return list
    }

    private suspend fun fetchTvMazePopular(page: Int): List<Series> {
        val raw = executeRequest("$TVMAZE_BASE/shows?page=${page.coerceAtLeast(0)}")
        val arr = JSONArray(raw)
        val list = mutableListOf<Series>()
        for (i in 0 until arr.length().coerceAtMost(24)) {
            val show = arr.optJSONObject(i) ?: continue
            val img = show.optJSONObject("image")
            list.add(
                Series(
                    id = 3_000_000 + show.optInt("id"),
                    type = "serie",
                    title = show.optString("name", "Untitled"),
                    description = show.optString("summary", "").replace(Regex("<[^>]+>"), "").trim(),
                    year = show.optString("premiered").take(4).toIntOrNull() ?: 0,
                    imdb = show.optJSONObject("rating")?.optDouble("average", 0.0) ?: 0.0,
                    image = img?.optString("original")?.ifBlank { null } ?: img?.optString("medium", "").orEmpty(),
                    cover = img?.optString("original", "").orEmpty()
                )
            )
        }
        return list
    }

    private suspend fun fetchTvMazeQuery(query: String, badge: Genre): List<Series> {
        val raw = executeRequest("$TVMAZE_BASE/search/shows?q=${java.net.URLEncoder.encode(query, "UTF-8")}")
        val arr = JSONArray(raw)
        val list = mutableListOf<Series>()
        for (i in 0 until arr.length()) {
            val show = arr.optJSONObject(i)?.optJSONObject("show") ?: continue
            val img = show.optJSONObject("image")
            list.add(
                Series(
                    id = 3_000_000 + show.optInt("id"),
                    type = "serie",
                    title = show.optString("name", "Untitled"),
                    description = show.optString("summary", "").replace(Regex("<[^>]+>"), "").trim(),
                    year = show.optString("premiered").take(4).toIntOrNull() ?: 0,
                    imdb = show.optJSONObject("rating")?.optDouble("average", 0.0) ?: 0.0,
                    image = img?.optString("original")?.ifBlank { null } ?: img?.optString("medium", "").orEmpty(),
                    cover = img?.optString("original", "").orEmpty(),
                    genres = listOf(badge)
                )
            )
        }
        return list
    }
}
