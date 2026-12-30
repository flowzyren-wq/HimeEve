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
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Federated PeerTube catalog via SepiaSearch (`sepiasearch.org`) resolved directly against each
 * origin PeerTube instance (`/api/v1/videos/{uuid}`), providing working HLS/MP4 streams and
 * non-proxied origin thumbnails across Tokusatsu, Full Movies, and Anime.
 */
object PeerTubeFederatedAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "peertube_federated"

    private const val ID_MIN = 24_000_000
    private const val ID_MAX = 24_999_999
    private const val SEPIA_API = "https://sepiasearch.org/api/v1/search/videos"

    private val apiUrlCache = ConcurrentHashMap<Int, String>()
    private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> {
        val cat = category.lowercase()
        val q = config.query.trim().ifBlank {
            when (cat) {
                "tokusatsu" -> "kamen rider"
                "anime" -> "anime"
                else -> "full movie"
            }
        }
        val minSec = if (cat == "film") 1800 else 600
        return fetchQuery(q, category = cat.ifBlank { "film" }, minDurationSec = minSec, page = page, count = 8)
    }

    suspend fun fetchTokusatsuCatalog(page: Int = 0): List<Movie> = coroutineScope {
        val queries = when (page) {
            0 -> listOf("kamen rider", "super sentai")
            1 -> listOf("ultraman", "garo")
            2 -> listOf("godzilla", "metal hero")
            else -> return@coroutineScope emptyList()
        }
        queries.map { q ->
            async { fetchQuery(q, category = "tokusatsu", minDurationSec = 480, page = 0, count = 8) }
        }.awaitAll().flatten().distinctBy { it.id }
    }

    suspend fun fetchFilmCatalog(page: Int = 0): List<Movie> = coroutineScope {
        val queries = when (page) {
            0 -> listOf("full movie", "film indonesia")
            1 -> listOf("feature film", "action full movie")
            2 -> listOf("horror movie", "animated film")
            else -> return@coroutineScope emptyList()
        }
        queries.map { q ->
            async { fetchQuery(q, category = "film", minDurationSec = 2400, page = 0, count = 8) }
        }.awaitAll().flatten().distinctBy { it.id }
    }

    suspend fun fetchAnimeCatalog(page: Int = 0): List<Movie> =
        if (page > 1) emptyList() else fetchQuery("anime", category = "anime", minDurationSec = 600, page = page, count = 10)

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val lower = clean.lowercase()
        val cat = when {
            lower.contains("kamen") || lower.contains("sentai") || lower.contains("ultraman") || lower.contains("garo") || lower.contains("godzilla") -> "tokusatsu"
            lower.contains("anime") || lower.contains("kimi no") || lower.contains("daikirai") -> "anime"
            else -> "film"
        }
        val minSec = if (cat == "film") 1200 else 600
        fetchQuery(clean, category = cat, minDurationSec = minSec, page = 0, count = 8)
    }

    private suspend fun fetchQuery(
        query: String,
        category: String,
        minDurationSec: Int,
        page: Int,
        count: Int
    ): List<Movie> = withContext(Dispatchers.IO) {
        val enc = URLEncoder.encode(query, StandardCharsets.UTF_8.toString()).replace("+", "%20")
        val start = page * count
        val raw = runCatching {
            executeRequest("$SEPIA_API?search=$enc&durationMin=$minDurationSec&count=$count&start=$start")
        }.getOrNull() ?: return@withContext emptyList()
        val dataArr = runCatching { JSONObject(raw).optJSONArray("data") }.getOrNull() ?: return@withContext emptyList()

        val candidates = mutableListOf<Triple<String, String, Movie>>()
        val qTokens = query.lowercase().split(Regex("\\s+")).filter { it.length >= 3 }
        for (i in 0 until dataArr.length()) {
            val v = dataArr.optJSONObject(i) ?: continue
            val uuid = v.optString("uuid", "").trim().ifBlank { continue }
            val host = v.optJSONObject("account")?.optString("host", "").orEmpty().trim()
                .ifBlank { runCatching { URI(v.optString("url")).host }.getOrNull().orEmpty() }
            if (host.isBlank()) continue
            val apiUrl = "https://$host/api/v1/videos/$uuid"
            val title = v.optString("name", "").trim().ifBlank { continue }
            val desc = v.optString("description", "").trim()
            if (!com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(title, desc)) continue
            val hay = "$title $desc".lowercase()
            if (category.equals("tokusatsu", ignoreCase = true) && qTokens.size > 1 && !qTokens.all { hay.contains(it) }) {
                continue
            }
            val numId = ID_MIN + (abs("pt:$uuid".hashCode()) % 900_000)
            apiUrlCache[numId] = apiUrl
            val genre = when (category.lowercase()) {
                "tokusatsu" -> Genre(102, "Tokusatsu")
                "anime" -> Genre(101, "Anime")
                else -> Genre(103, "Film")
            }
            val durMin = v.optInt("duration", 0) / 60
            candidates.add(
                Triple(
                    host,
                    apiUrl,
                    Movie(
                        id = numId,
                        type = "movie",
                        title = title,
                        duration = if (durMin > 0) "$durMin min" else null,
                        description = desc,
                        genres = listOf(genre),
                        status = "PeerTube HD",
                        hasPlayableStream = true,
                        streamHealth = "active"
                    )
                )
            )
        }

        coroutineScope {
            candidates.map { (host, apiUrl, baseMovie) ->
                async {
                    withTimeoutOrNull(6_000L) { resolveOriginVideo(host, apiUrl, baseMovie) }
                }
            }.awaitAll().filterNotNull()
        }
    }

    private suspend fun resolveOriginVideo(host: String, apiUrl: String, baseMovie: Movie): Movie? = runCatching {
        val raw = executeRequest(apiUrl)
        val vj = JSONObject(raw)
        val resolvedTitle = vj.optString("name", baseMovie.title).ifBlank { baseMovie.title }
        val desc = vj.optString("description", baseMovie.description).trim()
        if (!com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(resolvedTitle, desc)) return@runCatching null
        val streams = mutableListOf<Source>()
        val playlists = vj.optJSONArray("streamingPlaylists")
        if (playlists != null) {
            for (i in 0 until playlists.length()) {
                val pl = playlists.optJSONObject(i) ?: continue
                val plUrl = pl.optString("playlistUrl", "").trim()
                if (SeasonsRepository.isDirectPlayableVideoUrl(plUrl)) {
                    streams.add(Source(streams.size + 1, "PeerTube HLS", "m3u8", plUrl))
                }
                val plFiles = pl.optJSONArray("files")
                if (plFiles != null) {
                    for (j in 0 until plFiles.length()) {
                        val fUrl = plFiles.optJSONObject(j)?.optString("fileUrl", "").orEmpty().trim()
                        val label = plFiles.optJSONObject(j)?.optJSONObject("resolution")?.optString("label", "720p").orEmpty()
                        if (SeasonsRepository.isDirectPlayableVideoUrl(fUrl)) {
                            streams.add(Source(streams.size + 1, "PeerTube $label MP4", "mp4", fUrl))
                        }
                    }
                }
            }
        }
        val files = vj.optJSONArray("files")
        if (files != null) {
            for (j in 0 until files.length()) {
                val fUrl = files.optJSONObject(j)?.optString("fileUrl", "").orEmpty().trim()
                val label = files.optJSONObject(j)?.optJSONObject("resolution")?.optString("label", "720p").orEmpty()
                if (SeasonsRepository.isDirectPlayableVideoUrl(fUrl)) {
                    streams.add(Source(streams.size + 1, "PeerTube $label MP4", "mp4", fUrl))
                }
            }
        }
        if (streams.isEmpty()) return@runCatching null
        sourcesCache[baseMovie.id] = streams
        val thumbPath = vj.optString("thumbnailPath", vj.optString("previewPath", "")).trim()
        val rawThumb = if (thumbPath.startsWith("/")) "https://$host$thumbPath" else thumbPath
        val catLabel = baseMovie.genres.firstOrNull()?.title.orEmpty()
        val official = if (com.himeeve.app.utils.PosterArtworkResolver.isLowQualityVideoThumbnail(rawThumb)) {
            com.himeeve.app.utils.PosterArtworkResolver.resolveOfficialPoster(
                title = resolvedTitle,
                category = catLabel,
                type = baseMovie.type
            )
        } else null
        val poster = official?.posterUrl?.takeIf { it.isNotBlank() } ?: rawThumb
        baseMovie.copy(
            title = resolvedTitle,
            description = desc,
            image = poster,
            cover = rawThumb.ifBlank { poster },
            sources = streams,
            hasPlayableStream = true,
            streamHealth = "active"
        )
    }.getOrNull()

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        val apiUrl = apiUrlCache[numericId] ?: return@withContext emptyList()
        val host = runCatching { URI(apiUrl).host }.getOrNull().orEmpty()
        if (host.isBlank()) return@withContext emptyList()
        resolveOriginVideo(host, apiUrl, Movie(id = numericId, title = "PeerTube Video"))?.sources.orEmpty()
    }
}
