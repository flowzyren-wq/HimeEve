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
 * Legal public-domain repository backed by Internet Archive (archive.org).
 * Always resolves real `.mp4` filenames from `/metadata/{id}/files` — never
 * guesses filenames from the item identifier.
 */
class ArchiveOrgRepository : BaseRepository() {

    suspend fun fetchPublicDomainFilms(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val query = "mediatype:movies AND collection:feature_films AND downloads:[50000 TO *]"
        searchItems(
            query = query,
            page = (page + 1).coerceAtLeast(1),
            badge = Genre(103, "Gratis · MP4")
        )
    }

    suspend fun fetchPublicDomainTokusatsu(): List<Movie> = withContext(Dispatchers.IO) {
        val query = "mediatype:movies AND (title:gamera OR title:godzilla) AND collection:feature_films"
        searchItems(
            query = query,
            page = 1,
            badge = Genre(102, "Tokusatsu")
        )
    }

    suspend fun fetchPublicDomainAnimation(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val query = "mediatype:movies AND (collection:classic_cartoons OR creator:\"Blender Foundation\") AND downloads:[1000 TO *]"
        searchItems(
            query = query,
            page = (page + 1).coerceAtLeast(1),
            badge = Genre(3, "Animation")
        )
    }

    suspend fun fetchPublicDomainSciFiHorror(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val query = "mediatype:movies AND collection:SciFi_Horror AND downloads:[5000 TO *]"
        searchItems(
            query = query,
            page = (page + 1).coerceAtLeast(1),
            badge = Genre(7, "Sci-Fi")
        )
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

    private suspend fun searchItems(query: String, page: Int, badge: Genre): List<Movie> {
        val encodedQ = URLEncoder.encode(query, StandardCharsets.UTF_8.toString()).replace("+", "%20")
        val url = "https://archive.org/advancedsearch.php?q=$encodedQ" +
            "&fl[]=identifier&fl[]=title&fl[]=year&fl[]=description&rows=20&page=$page&output=json"
        val raw = executeRequest(url)
        val docs = JSONObject(raw).optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
        val list = mutableListOf<Movie>()
        for (i in 0 until docs.length()) {
            val d = docs.optJSONObject(i) ?: continue
            val identifier = d.optString("identifier", "").trim()
            if (identifier.isBlank()) continue
            val numericId = registerIdentifier(identifier)
            val rawTitle = d.opt("title")?.toString()?.ifBlank { identifier } ?: identifier
            val rawDesc = d.opt("description")?.toString()
                ?.replace(Regex("<[^>]+>"), "")
                ?.trim()
                .orEmpty()
            val year = d.opt("year")?.toString()?.take(4)?.toIntOrNull() ?: 0
            val poster = "https://archive.org/services/img/${encodePathSegment(identifier)}"
            list.add(
                Movie(
                    id = numericId,
                    type = "movie",
                    title = rawTitle,
                    description = rawDesc,
                    year = year,
                    image = poster,
                    cover = poster,
                    genres = listOf(badge, Genre(103, "Gratis · MP4")).distinctBy { it.id }
                )
            )
        }
        return list
    }

    companion object {
        const val ID_BASE = 5_000_000
        const val ID_MAX = 8_999_999
        private val identifierCache = ConcurrentHashMap<Int, String>()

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
