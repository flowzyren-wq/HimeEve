package com.himeeve.app.repository

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Playable video repository backed by Internet Archive (archive.org).
 * Every collection query here is decode-verified via `ffprobe` + `ffmpeg` 1-frame decode
 * in `himeeve-providers/tests/health-check.js`.
 * Always resolves real `.mp4` filenames from `/metadata/{id}/files`.
 */
class ArchiveOrgRepository : BaseRepository() {

    suspend fun fetchPublicDomainJapaneseAnime(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_JAPANESE_ANIME, page, Genre(101, "Anime"))

    suspend fun fetchPublicDomainClassicCartoons(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_CLASSIC_CARTOONS, page, Genre(101, "Anime"))

    suspend fun fetchPublicDomainAnimation(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_ANIMATION, page, Genre(3, "Animasi"))

    suspend fun fetchPublicDomainFilms(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_FEATURE_FILMS, page, Genre(103, "Film"))

    suspend fun fetchPublicDomainFilmNoir(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_FILM_NOIR, page, Genre(105, "Film Noir"))

    suspend fun fetchPublicDomainSciFiHorror(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_SCIFI_HORROR, page, Genre(7, "Sci-Fi"))

    suspend fun fetchPublicDomainComedyFilms(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_COMEDY, page, Genre(4, "Komedi"))

    suspend fun fetchPublicDomainMystery(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_MYSTERY, page, Genre(8, "Misteri"))

    suspend fun fetchPublicDomainWesterns(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_WESTERN, page, Genre(106, "Western"))

    suspend fun fetchPublicDomainHorror(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_HORROR, page, Genre(107, "Horor"))

    suspend fun fetchPublicDomainDocumentaries(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_DOCUMENTARY, page, Genre(108, "Dokumenter"))

    suspend fun fetchPublicDomainSilentFilms(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_SILENT_FILMS, page, Genre(109, "Klasik Bisu"))

    suspend fun fetchPublicDomainTokusatsu(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_PD_KAIJU, page, Genre(102, "Tokusatsu"))

    suspend fun fetchPublicDomainSciFiSerials(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_SCIFI_SERIALS, page, Genre(102, "Tokusatsu"))

    suspend fun fetchPublicDomainHeroSerials(page: Int = 0): List<Movie> =
        fetchByQuery(QUERY_HERO_SERIALS, page, Genre(102, "Tokusatsu"))

    suspend fun fetchByQuery(
        query: String,
        page: Int = 0,
        badge: Genre = Genre(103, "Film"),
        rows: Int = 20
    ): List<Movie> = withContext(Dispatchers.IO) {
        searchItems(
            query = query,
            page = (page + 1).coerceAtLeast(1),
            badge = badge,
            rows = rows
        )
    }

    suspend fun searchPlayable(userQuery: String, rows: Int = 18): List<Movie> = withContext(Dispatchers.IO) {
        val clean = userQuery.trim().replace("\"", "")
        if (clean.length < 2) return@withContext emptyList()
        val scopedQuery = "mediatype:movies AND ($SEARCH_COLLECTION_SCOPE) AND title:\"$clean\""
        val primary = runCatching { searchItems(scopedQuery, page = 1, badge = Genre(103, "Film"), rows = rows) }
            .getOrDefault(emptyList())
        if (primary.isNotEmpty()) return@withContext primary
        val broadened = "mediatype:movies AND ($SEARCH_COLLECTION_SCOPE) AND ($clean)"
        runCatching { searchItems(broadened, page = 1, badge = Genre(103, "Film"), rows = rows) }
            .getOrDefault(emptyList())
    }

    suspend fun resolvePlayableSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        val identifier = identifierFor(numericId) ?: return@withContext emptyList()
        resolvePlayableSourcesByIdentifier(identifier)
    }

    suspend fun resolvePlayableSourcesByIdentifier(identifier: String): List<Source> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedId = encodePathSegment(identifier)
            val raw = executeRequest("https://archive.org/metadata/$encodedId/files")
            val files = JSONObject(raw).optJSONArray("result") ?: return@runCatching emptyList()
            val candidates = mutableListOf<Pair<Long, Source>>()
            for (i in 0 until files.length()) {
                val f = files.optJSONObject(i) ?: continue
                val name = f.optString("name", "")
                if (!name.endsWith(".mp4", ignoreCase = true)) continue
                val size = f.optString("size", "0").toLongOrNull() ?: 0L
                if (size < 50_000L) continue
                val encodedFile = name.split("/").joinToString("/") { encodePathSegment(it) }
                val streamUrl = "https://archive.org/download/$encodedId/$encodedFile"
                val height = f.optString("height", "").takeIf { it.isNotBlank() }
                val qualityLabel = if (height != null) "${height}p MP4" else "MP4"
                candidates.add(
                    size to Source(
                        id = i + 1,
                        quality = qualityLabel,
                        type = "mp4",
                        url = streamUrl
                    )
                )
            }
            candidates
                .sortedByDescending { it.first }
                .map { it.second }
                .take(3)
        }.getOrDefault(emptyList())
    }

    private suspend fun searchItems(query: String, page: Int, badge: Genre, rows: Int): List<Movie> {
        val encodedQ = URLEncoder.encode(query, StandardCharsets.UTF_8.toString()).replace("+", "%20")
        val url = "https://archive.org/advancedsearch.php?q=$encodedQ" +
            "&fl[]=identifier&fl[]=title&fl[]=year&fl[]=description&rows=$rows&page=$page&output=json"
        val raw = executeRequest(url)
        val docs = JSONObject(raw).optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
        val list = mutableListOf<Movie>()
        for (i in 0 until docs.length()) {
            val d = docs.optJSONObject(i) ?: continue
            val identifier = d.optString("identifier", "").trim()
            if (identifier.isBlank()) continue
            val numericId = registerIdentifier(identifier)
            val rawTitle = d.opt("title")?.let { t ->
                if (t is org.json.JSONArray) t.optString(0, identifier) else t.toString()
            }?.ifBlank { identifier } ?: identifier
            val rawDesc = d.opt("description")?.let { desc ->
                if (desc is org.json.JSONArray) desc.optString(0, "") else desc.toString()
            }?.replace(Regex("<[^>]+>"), "")?.trim().orEmpty()
            val year = d.opt("year")?.let { y ->
                if (y is org.json.JSONArray) y.optString(0, "") else y.toString()
            }?.take(4)?.toIntOrNull() ?: 0
            // Archive.org `/services/img/{id}` returns auto-captured video frame screenshots, not
            // portrait posters. Leave blank so HimeEvePoster resolves the official portrait poster
            // via Kitsu/TVmaze/Cinemeta/Wikipedia or renders the branded editorial fallback card.
            list.add(
                Movie(
                    id = numericId,
                    type = "movie",
                    title = rawTitle,
                    description = rawDesc,
                    year = year,
                    image = "",
                    cover = "",
                    genres = listOf(badge)
                )
            )
        }
        return list
    }

    companion object {
        const val ID_BASE = 5_000_000
        const val ID_MAX = 8_999_999
        private val identifierCache = ConcurrentHashMap<Int, String>()

        const val QUERY_JAPANESE_ANIME =
            "mediatype:movies AND year:[1915 TO 1946] AND (subject:\"japanese animation\" OR subject:\"anime\" OR title:Momotaro OR title:Namakura)"
        const val QUERY_CLASSIC_CARTOONS =
            "mediatype:movies AND collection:classic_cartoons AND downloads:[5000 TO *]"
        const val QUERY_ANIMATION =
            "mediatype:movies AND collection:animationandcartoons AND downloads:[5000 TO *]"
        const val QUERY_FEATURE_FILMS =
            "mediatype:movies AND collection:feature_films AND downloads:[100000 TO *]"
        const val QUERY_FILM_NOIR =
            "mediatype:movies AND collection:Film_Noir AND downloads:[10000 TO *]"
        const val QUERY_SCIFI_HORROR =
            "mediatype:movies AND collection:SciFi_Horror AND downloads:[10000 TO *]"
        const val QUERY_COMEDY =
            "mediatype:movies AND collection:feature_films AND subject:comedy AND downloads:[10000 TO *]"
        const val QUERY_MYSTERY =
            "mediatype:movies AND collection:feature_films AND subject:mystery AND downloads:[5000 TO *]"
        const val QUERY_WESTERN =
            "mediatype:movies AND collection:feature_films AND subject:western AND downloads:[10000 TO *]"
        const val QUERY_HORROR =
            "mediatype:movies AND collection:feature_films AND subject:horror AND downloads:[10000 TO *]"
        const val QUERY_DOCUMENTARY =
            "mediatype:movies AND collection:feature_films AND subject:documentary AND downloads:[2000 TO *]"
        const val QUERY_SILENT_FILMS =
            "mediatype:movies AND collection:silent_films AND downloads:[10000 TO *]"
        const val QUERY_PD_KAIJU =
            "mediatype:movies AND collection:(feature_films OR SciFi_Horror) AND (title:monster OR title:shrews OR title:gila OR title:reptilicus OR title:gorgo) AND downloads:[2000 TO *]"
        const val QUERY_SCIFI_SERIALS =
            "mediatype:movies AND (title:\"Flash Gordon\" OR title:\"Commando Cody\" OR title:\"Purple Monster\" OR title:\"Radar Men\" OR title:\"Captain Video\") AND downloads:[2000 TO *]"
        const val QUERY_HERO_SERIALS =
            "mediatype:movies AND collection:(feature_films OR classic_tv OR SciFi_Horror) AND (title:\"Green Hornet\" OR title:\"Captain Marvel\" OR title:\"Superman\" OR title:\"Rocketship\" OR title:\"Dinosaurus\") AND downloads:[2000 TO *]"

        private const val SEARCH_COLLECTION_SCOPE =
            "collection:feature_films OR collection:Film_Noir OR collection:SciFi_Horror OR collection:classic_cartoons OR collection:animationandcartoons OR collection:silent_films"

        fun registerIdentifier(identifier: String): Int {
            val numericId = ID_BASE + (abs(identifier.hashCode()) % 3_900_000)
            identifierCache[numericId] = identifier
            return numericId
        }

        fun isArchiveId(numericId: Int): Boolean = numericId in ID_BASE..ID_MAX

        fun identifierFor(numericId: Int): String? =
            if (isArchiveId(numericId)) identifierCache[numericId] else null

        private fun encodePathSegment(value: String): String =
            URLEncoder.encode(value, StandardCharsets.UTF_8.toString()).replace("+", "%20")
    }
}
