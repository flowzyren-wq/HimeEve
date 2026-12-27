package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.abs

class MovieRepository : BaseRepository() {

    suspend fun getMovies(
        page: Int = 0,
        genreId: Int = 0,
        filterType: FilterType = FilterType.DEFAULT
    ): List<Movie> = withContext(Dispatchers.IO) {
        try {
            val skip = (page.coerceAtLeast(0)) * 20
            when (genreId) {
                104 -> OpenVideoRepository().fetchAllOpenCatalog()
                103 -> {
                    val open = if (page == 0) runCatching { OpenVideoRepository().fetchOpenMovies() }.getOrDefault(emptyList()) else emptyList()
                    val films = runCatching { ArchiveOrgRepository().fetchPublicDomainFilms(page) }.getOrDefault(emptyList())
                    val scifi = if (page == 0) runCatching { ArchiveOrgRepository().fetchPublicDomainSciFiHorror(page) }.getOrDefault(emptyList()) else emptyList()
                    (open + films + scifi).distinctBy { it.title.lowercase() }
                }
                101 -> {
                    val playableAnim = if (page == 0) runCatching { ArchiveOrgRepository().fetchPublicDomainAnimation(page) }.getOrDefault(emptyList()) else emptyList()
                    val anilist = runCatching { fetchAniListMovies(page + 1) }.getOrDefault(emptyList())
                    (playableAnim + anilist).distinctBy { it.title.lowercase() }
                }
                102 -> {
                    val playableToku = runCatching { ArchiveOrgRepository().fetchPublicDomainTokusatsu() }.getOrDefault(emptyList())
                    val tvMazeToku = runCatching { fetchTokusatsuAsMovies() }.getOrDefault(emptyList())
                    (playableToku + tvMazeToku).distinctBy { it.title.lowercase() }
                }
                else -> {
                    val genreName = GenreRepository.titleForId(genreId)
                    val catalogPath = when {
                        genreName != null -> "movie/top/genre=$genreName"
                        filterType == FilterType.BY_YEAR -> "movie/year"
                        else -> "movie/top"
                    }
                    val playableFirst = if (genreName == null && filterType == FilterType.DEFAULT) {
                        val open = if (page == 0) runCatching { OpenVideoRepository().fetchOpenMovies() }.getOrDefault(emptyList()) else emptyList()
                        val archive = runCatching { ArchiveOrgRepository().fetchPublicDomainFilms(page) }.getOrDefault(emptyList())
                        val nasa = if (page == 0) runCatching { OpenVideoRepository().fetchNasaVideos().take(4) }.getOrDefault(emptyList()) else emptyList()
                        open + nasa + archive
                    } else {
                        emptyList()
                    }
                    val catalog = runCatching {
                        withFallback(
                            { fetchCinemetaMovies(catalogPath, skip) },
                            { fetchAniListMovies(page + 1) }
                        )
                    }.getOrDefault(emptyList())
                    val combined = (playableFirst + catalog).distinctBy { it.title.lowercase() }
                    if (combined.isEmpty()) error("Failed to load movies")
                    combined
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            throw Exception("Error fetching movies: ${e.message}", e)
        }
    }

    private suspend fun fetchCinemetaMovies(catalogPath: String, skip: Int): List<Movie> {
        val url = if (catalogPath.contains("genre=")) {
            "$CINEMETA_BASE/catalog/$catalogPath.json"
        } else {
            "$CINEMETA_BASE/catalog/$catalogPath/skip=$skip.json"
        }
        val json = executeRequest(url)
        val metas = JSONObject(json).optJSONArray("metas") ?: return emptyList()
        val list = mutableListOf<Movie>()
        for (i in 0 until metas.length()) {
            val m = metas.optJSONObject(i) ?: continue
            val imdbId = m.optString("id")
            val genresArr = m.optJSONArray("genres")
            val genres = buildList {
                if (genresArr != null) {
                    for (g in 0 until genresArr.length()) {
                        add(Genre(id = abs(genresArr.optString(g).hashCode()) % 90 + 1, title = genresArr.optString(g)))
                    }
                }
            }
            list.add(
                Movie(
                    id = stableNumericId(imdbId, i + 1),
                    type = "movie",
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

    private suspend fun fetchAniListMovies(page: Int): List<Movie> {
        val body = JSONObject().put(
            "query",
            """query(${'$'}p:Int){Page(page:${'$'}p,perPage:20){media(type:ANIME,sort:TRENDING_DESC,isAdult:false){id title{english romaji} description(asHtml:false) coverImage{extraLarge large} bannerImage averageScore seasonYear genres}}}"""
        ).put("variables", JSONObject().put("p", page.coerceAtLeast(1))).toString()
        val raw = postJson(ANILIST_GRAPHQL, body)
        val media = JSONObject(raw).optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("media")
            ?: return emptyList()
        val list = mutableListOf<Movie>()
        for (i in 0 until media.length()) {
            val m = media.optJSONObject(i) ?: continue
            val titleObj = m.optJSONObject("title")
            val coverObj = m.optJSONObject("coverImage")
            val genresArr = m.optJSONArray("genres")
            val genres = buildList {
                add(Genre(101, "Anime"))
                if (genresArr != null) {
                    for (g in 0 until genresArr.length().coerceAtMost(3)) {
                        val name = genresArr.optString(g)
                        add(Genre(id = abs(name.hashCode()) % 90 + 1, title = name))
                    }
                }
            }
            list.add(
                Movie(
                    id = 2_000_000 + m.optInt("id"),
                    type = "movie",
                    title = titleObj?.optString("english")?.ifBlank { null }
                        ?: titleObj?.optString("romaji", "Untitled") ?: "Untitled",
                    description = m.optString("description", "").replace(Regex("<[^>]+>"), "").trim(),
                    year = m.optInt("seasonYear", 0),
                    imdb = m.optDouble("averageScore", 0.0) / 10.0,
                    image = coverObj?.optString("extraLarge")?.ifBlank { null }
                        ?: coverObj?.optString("large", "").orEmpty(),
                    cover = m.optString("bannerImage", coverObj?.optString("extraLarge", "").orEmpty()),
                    genres = genres
                )
            )
        }
        return list
    }

    private suspend fun fetchTokusatsuAsMovies(): List<Movie> {
        val raw = executeRequest("$TVMAZE_BASE/search/shows?q=kamen%20rider")
        val arr = org.json.JSONArray(raw)
        val list = mutableListOf<Movie>()
        for (i in 0 until arr.length()) {
            val show = arr.optJSONObject(i)?.optJSONObject("show") ?: continue
            val img = show.optJSONObject("image")
            list.add(
                Movie(
                    id = 3_000_000 + show.optInt("id"),
                    type = "serie",
                    title = show.optString("name", "Untitled"),
                    description = show.optString("summary", "").replace(Regex("<[^>]+>"), "").trim(),
                    year = show.optString("premiered").take(4).toIntOrNull() ?: 0,
                    imdb = show.optJSONObject("rating")?.optDouble("average", 0.0) ?: 0.0,
                    image = img?.optString("original")?.ifBlank { null } ?: img?.optString("medium", "").orEmpty(),
                    cover = img?.optString("original", "").orEmpty(),
                    genres = listOf(Genre(102, "Tokusatsu"))
                )
            )
        }
        return list
    }

    companion object {
        internal fun stableNumericId(rawId: String, fallback: Int): Int {
            val digits = rawId.filter { it.isDigit() }
            return digits.takeLast(7).toIntOrNull()?.takeIf { it > 0 } ?: fallback
        }
    }
}
