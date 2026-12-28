package com.himeeve.app.repository

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Verified legal, direct-playable open-video sources backed by real APIs:
 * - Blender Open Movies channel (`https://video.blender.org/api/v1/video-channels/blender_open_movies/videos`)
 *   — 20+ HD/4K CC-licensed animated movies via adaptive HLS `.m3u8` (teasers < 120s filtered out)
 * - NASA Video Library API (`https://images-api.nasa.gov/search`) — 1,800+ HD MP4 reels
 *
 * Every resolved URL is validated with [SeasonsRepository.isDirectPlayableVideoUrl] and HTTPS only.
 */
class OpenVideoRepository : BaseRepository() {

    suspend fun fetchBlenderOpenMovies(count: Int = 20): List<Movie> =
        fetchPeerTubeChannel("https://video.blender.org", "blender_open_movies", count)

    suspend fun fetchPeerTubeChannel(
        origin: String,
        channel: String,
        count: Int = 20
    ): List<Movie> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOrigin = origin.trimEnd('/')
            if (!cleanOrigin.startsWith("https://", ignoreCase = true)) return@runCatching emptyList()
            val encodedChannel = URLEncoder.encode(channel.trim(), StandardCharsets.UTF_8.toString()).replace("+", "%20")
            val raw = executeRequest("$cleanOrigin/api/v1/video-channels/$encodedChannel/videos?count=$count&sort=-views")
            val arr = JSONObject(raw).optJSONArray("data") ?: return@runCatching emptyList()
            val list = mutableListOf<Movie>()
            for (i in 0 until arr.length()) {
                val v = arr.optJSONObject(i) ?: continue
                val durationSec = v.optInt("duration", 0)
                if (durationSec in 1..119 && channel == "blender_open_movies") continue // skip short teasers
                val uuid = v.optString("uuid", "").ifBlank { continue }
                val title = v.optString("name", "Open Video").trim()
                val desc = v.optString("description", "").trim()
                val thumbPath = v.optString("thumbnailPath", "")
                val thumb = if (thumbPath.startsWith("/")) "$cleanOrigin$thumbPath" else thumbPath
                val year = v.optString("publishedAt").take(4).toIntOrNull() ?: 0
                val numericId = BLENDER_ID_BASE + (abs("$cleanOrigin:$uuid".hashCode()) % 450_000)
                peertubeCache[numericId] = cleanOrigin to uuid
                val durationLabel = if (durationSec >= 60) "${durationSec / 60} min" else null
                list.add(
                    Movie(
                        id = numericId,
                        type = "movie",
                        title = title,
                        description = desc,
                        year = year,
                        duration = durationLabel,
                        image = "",
                        cover = thumb,
                        genres = listOf(Genre(101, "Anime"), Genre(3, "Animasi"))
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    suspend fun fetchNasaVideos(query: String = "earth space", pageSize: Int = 16): List<Movie> =
        withContext(Dispatchers.IO) {
            runCatching {
                val q = URLEncoder.encode(query.trim().ifBlank { "earth space" }, StandardCharsets.UTF_8.toString())
                    .replace("+", "%20")
                val raw = executeRequest("https://images-api.nasa.gov/search?q=$q&media_type=video&page_size=$pageSize")
                val items = JSONObject(raw).optJSONObject("collection")?.optJSONArray("items")
                    ?: return@runCatching emptyList()
                val list = mutableListOf<Movie>()
                for (i in 0 until items.length()) {
                    val it = items.optJSONObject(i) ?: continue
                    val data = it.optJSONArray("data")?.optJSONObject(0) ?: continue
                    val nasaId = data.optString("nasa_id", "").ifBlank { continue }
                    val title = data.optString("title", "NASA Video").trim()
                    val desc = data.optString("description", "").trim()
                    val year = data.optString("date_created").take(4).toIntOrNull() ?: 0
                    val thumb = it.optJSONArray("links")?.optJSONObject(0)?.optString("href").orEmpty()
                        .replace("http://", "https://", ignoreCase = true)
                        .replace(" ", "%20")
                    val assetHref = it.optString("href", "")
                        .replace("http://", "https://", ignoreCase = true)
                        .replace(" ", "%20")
                    val numericId = NASA_ID_BASE + (abs(nasaId.hashCode()) % 400_000)
                    if (assetHref.startsWith("https://")) {
                        nasaAssetCache[numericId] = assetHref
                    }
                    list.add(
                        Movie(
                            id = numericId,
                            type = "movie",
                            title = title,
                            description = desc,
                            year = year,
                            image = thumb,
                            cover = thumb,
                            genres = listOf(Genre(104, "Sains & NASA"), Genre(7, "Sci-Fi"))
                        )
                    )
                }
                list
            }.getOrDefault(emptyList())
        }

    suspend fun fetchAllOpenCatalog(): List<Movie> = withContext(Dispatchers.IO) {
        val blender = fetchBlenderOpenMovies()
        val nasa = fetchNasaVideos()
        (blender + nasa).distinctBy { it.id }
    }

    suspend fun resolvePlayableSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.let { return@withContext it }
        nasaAssetCache[numericId]?.let { assetUrl ->
            return@withContext resolveNasaAsset(assetUrl)
        }
        peertubeCache[numericId]?.let { (origin, uuid) ->
            return@withContext resolvePeerTubeSources(origin, uuid)
        }
        emptyList()
    }

    private suspend fun resolveNasaAsset(assetUrl: String): List<Source> = runCatching {
        val raw = executeRequest(assetUrl)
        val arr = JSONArray(raw)
        val urls = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val u = arr.optString(i, "")
                .replace("http://", "https://", ignoreCase = true)
                .replace(" ", "%20")
            if (u.endsWith(".mp4", ignoreCase = true) && SeasonsRepository.isDirectPlayableVideoUrl(u)) {
                urls.add(u)
            }
        }
        val preferred = urls.sortedBy { u ->
            when {
                u.contains("~medium") -> 0
                u.contains("~mobile") -> 1
                u.contains("~orig") -> 2
                else -> 3
            }
        }
        preferred.take(3).mapIndexed { idx, url ->
            val label = when {
                url.contains("~medium") -> "HD MP4"
                url.contains("~mobile") -> "SD MP4"
                url.contains("~orig") -> "Original MP4"
                else -> "MP4"
            }
            Source(id = idx + 1, quality = label, type = "mp4", url = url)
        }
    }.getOrDefault(emptyList())

    private suspend fun resolvePeerTubeSources(origin: String, uuid: String): List<Source> = runCatching {
        val encoded = URLEncoder.encode(uuid, StandardCharsets.UTF_8.toString()).replace("+", "%20")
        val raw = executeRequest("$origin/api/v1/videos/$encoded")
        val obj = JSONObject(raw)
        val sources = mutableListOf<Source>()
        val playlists = obj.optJSONArray("streamingPlaylists")
        if (playlists != null) {
            for (i in 0 until playlists.length()) {
                val pl = playlists.optJSONObject(i) ?: continue
                val url = pl.optString("playlistUrl", "")
                if (SeasonsRepository.isDirectPlayableVideoUrl(url)) {
                    sources.add(Source(id = sources.size + 1, quality = "HLS Adaptif", type = "m3u8", url = url))
                }
                val files = pl.optJSONArray("files")
                if (files != null && sources.size < 3) {
                    for (j in 0 until files.length()) {
                        val f = files.optJSONObject(j) ?: continue
                        val fileUrl = f.optString("fileUrl", "").ifBlank { f.optString("fileDownloadUrl", "") }
                        val res = f.optJSONObject("resolution")?.optString("label", "MP4") ?: "MP4"
                        if (SeasonsRepository.isDirectPlayableVideoUrl(fileUrl)) {
                            sources.add(Source(id = sources.size + 1, quality = "$res MP4", type = "mp4", url = fileUrl))
                        }
                    }
                }
            }
        }
        val directFiles = obj.optJSONArray("files")
        if (directFiles != null && sources.isEmpty()) {
            for (j in 0 until directFiles.length()) {
                val f = directFiles.optJSONObject(j) ?: continue
                val fileUrl = f.optString("fileUrl", "").ifBlank { f.optString("fileDownloadUrl", "") }
                val res = f.optJSONObject("resolution")?.optString("label", "MP4") ?: "MP4"
                if (SeasonsRepository.isDirectPlayableVideoUrl(fileUrl)) {
                    sources.add(Source(id = sources.size + 1, quality = "$res MP4", type = "mp4", url = fileUrl))
                }
            }
        }
        sources.distinctBy { it.url }.take(3)
    }.getOrDefault(emptyList())

    companion object {
        const val OPEN_ID_BASE = 9_000_000
        const val OPEN_ID_MAX = 9_999_999
        private const val NASA_ID_BASE = 9_100_000
        private const val BLENDER_ID_BASE = 9_500_000

        private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()
        private val nasaAssetCache = ConcurrentHashMap<Int, String>()
        private val peertubeCache = ConcurrentHashMap<Int, Pair<String, String>>()

        fun isOpenVideoId(id: Int): Boolean = id in OPEN_ID_BASE..OPEN_ID_MAX
    }
}
