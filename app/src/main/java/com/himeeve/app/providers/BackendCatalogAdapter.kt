package com.himeeve.app.providers

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import com.himeeve.app.repository.SeasonsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Unified backend catalog adapter querying HimeEve's Cloudflare Worker
 * (`/api/catalog`), guaranteeing instant, verified playable items across Anime,
 * Film, and Tokusatsu even before individual `custom_json` manifests finish syncing.
 */
object BackendCatalogAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "backend_catalog"

    private const val ID_MIN = 18_000_000
    private const val ID_MAX = 18_999_999
    private const val BASE = "https://himeeve.kasha.my.id/api/catalog"

    private val streamCache = ConcurrentHashMap<Int, List<Source>>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        fetchByCategory(category = category.ifBlank { "all" }, limitPerProvider = 10)

    suspend fun fetchByCategory(
        category: String = "all",
        limitPerProvider: Int = 10
    ): List<Movie> = withContext(Dispatchers.IO) {
        val cat = URLEncoder.encode(category.lowercase(), StandardCharsets.UTF_8.toString())
        fetchFromEndpoint("$BASE?category=$cat&limit=$limitPerProvider")
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String, category: String = "all"): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val encQ = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString()).replace("+", "%20")
        val cat = URLEncoder.encode(category.lowercase(), StandardCharsets.UTF_8.toString())
        fetchFromEndpoint("$BASE?category=$cat&q=$encQ&limit=15")
    }

    override suspend fun resolveSources(numericId: Int): List<Source> =
        streamCache[numericId].orEmpty()

    private val BLOCKED_PROVIDERS = setOf(
        "locscreeningroom",
        "locanimation",
        "curatedanime",
        "curatedfilm",
        "wikimediapdfilms",
        "wikimediasilentfilms",
        "blenderopenmovies",
        "blenderstudiochannel"
    )

    private val BLOCKED_STREAM_HOSTS = listOf(
        "archive.org",
        "video.blender.org",
        "upload.wikimedia.org",
        "loc.gov",
        "exode.me",
        "virtual-girls-are"
    )

    private suspend fun fetchFromEndpoint(url: String): List<Movie> = runCatching {
        val raw = executeRequest(url)
        val arr = JSONObject(raw).optJSONArray("items") ?: return@runCatching emptyList()
        val out = mutableListOf<Movie>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val providerVal = obj.optString("provider", "himeeve")
            if (providerVal.lowercase() in BLOCKED_PROVIDERS) continue
            val streamUrl = obj.optString("streamUrl", "").trim()
            if (!SeasonsRepository.isDirectPlayableVideoUrl(streamUrl)) continue
            val lowerStream = streamUrl.lowercase()
            if (BLOCKED_STREAM_HOSTS.any { lowerStream.contains(it) }) continue
            val title = obj.optString("title", obj.optString("name", "")).trim().ifBlank { continue }
            val descText = obj.optString("description", "").trim()
            if (!com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(title, descText)) continue
            val itemCat = obj.optString("category", "film").lowercase()
            if (itemCat == "film") {
                val lowerTitle = title.lowercase()
                if (lowerTitle.contains("trailer") || lowerTitle.contains("teaser") ||
                    lowerTitle.contains("promo") || lowerTitle.contains("preview")
                ) {
                    continue
                }
            }
            if (itemCat == "tokusatsu" && (title.contains("Fuuto Tantei", ignoreCase = true) || title.contains("Miku", ignoreCase = true))) {
                continue
            }
            val numericId = ID_MIN + (abs("$providerVal:$title:$streamUrl".hashCode()) % 900_000)
            val streamType = obj.optString("streamType", if (streamUrl.contains(".m3u8")) "m3u8" else "mp4")
            val quality = obj.optString("quality", streamType.uppercase()).ifBlank { "HD" }
            val sources = listOf(Source(id = 1, quality = quality, type = streamType, url = streamUrl))
            streamCache[numericId] = sources

            val badge = when {
                itemCat == "tokusatsu" -> Genre(102, "Tokusatsu")
                itemCat == "donghua" || com.himeeve.app.utils.StreamingContentFilter.isDonghuaTitle(title, "", descText) -> Genre(104, "Donghua")
                itemCat == "anime" -> Genre(101, "Anime")
                else -> Genre(103, "Film")
            }
            val parsedGenres = mutableListOf(badge)
            val extraGenres = obj.optJSONArray("genres")
            if (extraGenres != null) {
                for (gi in 0 until extraGenres.length()) {
                    val label = extraGenres.optString(gi, "").trim()
                    if (label.isNotBlank() && parsedGenres.none { it.title.equals(label, ignoreCase = true) }) {
                        val gid = 500 + (abs(label.lowercase().hashCode()) % 400)
                        parsedGenres.add(Genre(gid, label))
                    }
                }
            }
            val coverRaw = obj.optString("cover", obj.optString("background", "")).trim()
            val poster = obj.optString("image", obj.optString("poster", "")).trim().ifBlank { coverRaw }
            val cover = coverRaw.ifBlank { poster }
            val rawType = obj.optString("type", "movie").lowercase()
            val mappedType = if (rawType == "serie" || rawType == "series") "serie" else "movie"

            out.add(
                Movie(
                    id = numericId,
                    type = mappedType,
                    title = title,
                    description = obj.optString("description", "").trim(),
                    year = obj.optInt("year", 0),
                    imdb = obj.optDouble("imdb", 0.0).let { if (it.isNaN() || it >= 10.0) 0.0 else it },
                    duration = obj.optString("duration", "").takeIf { it.isNotBlank() },
                    image = poster,
                    cover = cover.ifBlank { poster },
                    genres = parsedGenres,
                    sources = sources,
                    status = obj.optString("providerName", ""),
                    hasPlayableStream = true,
                    streamHealth = "active"
                )
            )
        }
        out
    }.getOrDefault(emptyList())
}
