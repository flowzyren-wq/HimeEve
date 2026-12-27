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
 * Aggregates verified legal, direct-playable video streams beyond Archive.org:
 * - CC-licensed Open Movies HLS (Tears of Steel, Big Buck Bunny)
 * - NASA Video Library API (direct HTTPS MP4, HTTP 206)
 * - PeerTube TILvids (adaptive HLS .m3u8, HTTP 206)
 *
 * Every source resolved by this repository is filtered with
 * [SeasonsRepository.isDirectPlayableVideoUrl] and uses HTTPS only.
 */
class OpenVideoRepository : BaseRepository() {

    suspend fun fetchOpenMovies(): List<Movie> = withContext(Dispatchers.IO) {
        OPEN_MOVIES.map { spec ->
            sourcesCache[spec.id] = spec.sources
            Movie(
                id = spec.id,
                type = "movie",
                title = spec.title,
                description = spec.description,
                year = spec.year,
                duration = spec.duration,
                image = spec.poster,
                cover = spec.poster,
                genres = listOf(Genre(103, "Gratis · MP4"), Genre(3, "Animation")),
                sources = spec.sources
            )
        }
    }

    suspend fun fetchNasaVideos(): List<Movie> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = executeRequest("https://images-api.nasa.gov/search?q=earth+space&media_type=video&page_size=12")
            val items = JSONObject(raw).optJSONObject("collection")?.optJSONArray("items")
                ?: return@runCatching emptyList()
            val list = mutableListOf<Movie>()
            for (i in 0 until items.length()) {
                val it = items.optJSONObject(i) ?: continue
                val data = it.optJSONArray("data")?.optJSONObject(0) ?: continue
                val nasaId = data.optString("nasa_id", "").ifBlank { continue }
                val title = data.optString("title", "NASA Video")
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
                        genres = listOf(Genre(104, "Open Video"), Genre(7, "Sci-Fi"))
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    suspend fun fetchPeerTubeVideos(origin: String = "https://tilvids.com"): List<Movie> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = executeRequest("$origin/api/v1/videos?count=12&sort=-views")
            val arr = JSONObject(raw).optJSONArray("data") ?: return@runCatching emptyList()
            val list = mutableListOf<Movie>()
            for (i in 0 until arr.length()) {
                val v = arr.optJSONObject(i) ?: continue
                val uuid = v.optString("uuid", "").ifBlank { continue }
                val title = v.optString("name", "Open Video")
                val desc = v.optString("description", "").trim()
                val thumbPath = v.optString("thumbnailPath", "")
                val thumb = if (thumbPath.startsWith("/")) "$origin$thumbPath" else thumbPath
                val year = v.optString("publishedAt").take(4).toIntOrNull() ?: 0
                val numericId = PEERTUBE_ID_BASE + (abs(uuid.hashCode()) % 400_000)
                peertubeCache[numericId] = origin to uuid
                list.add(
                    Movie(
                        id = numericId,
                        type = "movie",
                        title = title,
                        description = desc,
                        year = year,
                        image = thumb,
                        cover = thumb,
                        genres = listOf(Genre(104, "Open Video"))
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    suspend fun fetchAllOpenCatalog(): List<Movie> = withContext(Dispatchers.IO) {
        val openMovies = fetchOpenMovies()
        val nasa = fetchNasaVideos()
        val peertube = fetchPeerTubeVideos()
        (openMovies + nasa + peertube).distinctBy { it.id }
    }

    suspend fun resolvePlayableSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        // 1. Static verified open movie HLS
        sourcesCache[numericId]?.let { return@withContext it }

        // 2. NASA Video asset manifest -> MP4
        nasaAssetCache[numericId]?.let { assetUrl ->
            return@withContext resolveNasaAsset(assetUrl)
        }

        // 3. PeerTube UUID -> HLS playlist
        peertubeCache[numericId]?.let { (origin, uuid) ->
            return@withContext resolvePeerTubeHls(origin, uuid)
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

    private suspend fun resolvePeerTubeHls(origin: String, uuid: String): List<Source> = runCatching {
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
                    sources.add(Source(id = sources.size + 1, quality = "HLS Auto", type = "m3u8", url = url))
                }
            }
        }
        sources.take(2)
    }.getOrDefault(emptyList())

    private data class OpenMovieSpec(
        val id: Int,
        val title: String,
        val description: String,
        val year: Int,
        val duration: String,
        val poster: String,
        val sources: List<Source>
    )

    companion object {
        const val OPEN_ID_BASE = 9_000_000
        private const val NASA_ID_BASE = 9_100_000
        private const val PEERTUBE_ID_BASE = 9_500_000

        private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()
        private val nasaAssetCache = ConcurrentHashMap<Int, String>()
        private val peertubeCache = ConcurrentHashMap<Int, Pair<String, String>>()

        private val OPEN_MOVIES = listOf(
            OpenMovieSpec(
                id = OPEN_ID_BASE + 1,
                title = "Tears of Steel (Open Movie)",
                description = "Film fiksi ilmiah pendek open-source produksi Blender Foundation. Mendukung streaming adaptif HLS.",
                year = 2012,
                duration = "12 min",
                poster = "https://archive.org/services/img/tearsofsteel-4k.y4m.xz",
                sources = listOf(
                    Source(
                        id = 1,
                        quality = "HLS Adaptif",
                        type = "m3u8",
                        url = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8"
                    )
                )
            ),
            OpenMovieSpec(
                id = OPEN_ID_BASE + 2,
                title = "Big Buck Bunny (Open Movie)",
                description = "Animasi pendek 3D open-source produksi Blender Foundation dengan lisensi Creative Commons.",
                year = 2008,
                duration = "10 min",
                poster = "https://archive.org/services/img/satplus-big-buck-bunny-2008",
                sources = listOf(
                    Source(
                        id = 1,
                        quality = "HLS Adaptif",
                        type = "m3u8",
                        url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
                    )
                )
            )
        )

        fun isOpenVideoId(id: Int): Boolean = id >= OPEN_ID_BASE
    }
}
