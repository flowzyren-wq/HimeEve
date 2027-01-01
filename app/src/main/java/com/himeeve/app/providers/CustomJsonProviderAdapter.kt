package com.himeeve.app.providers

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import com.himeeve.app.repository.SeasonsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Pluggable modular adapter for user-supplied external JSON catalogs (`sourceType = "custom_json"`).
 *
 * Developers or community maintainers can add a new provider remotely in
 * `himeeve-providers/manifest.json` returning:
 * ```json
 * {
 *   "items": [
 *     {
 *       "title": "Judul Film",
 *       "year": 2024,
 *       "category": "film",
 *       "image": "https://.../poster.jpg",
 *       "cover": "https://.../backdrop.jpg",
 *       "description": "Sinopsis...",
 *       "streamUrl": "https://.../video.m3u8",
 *       "streamType": "m3u8",
 *       "quality": "1080p HLS",
 *       "genres": ["Aksi", "Sci-Fi"]
 *     }
 *   ]
 * }
 * ```
 * Zero APK rebuild required.
 */
object CustomJsonProviderAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "custom_json"

    private const val ID_MIN = 12_000_000
    private const val ID_MAX = 12_999_999
    private val streamCache = ConcurrentHashMap<Int, List<Source>>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        withContext(Dispatchers.IO) {
            if (page > 0 || !config.baseUrl.startsWith("https://")) return@withContext emptyList()
            runCatching {
                val raw = executeRequest(config.baseUrl)
                val items: JSONArray = when {
                    raw.trimStart().startsWith("[") -> JSONArray(raw)
                    else -> JSONObject(raw).optJSONArray("items")
                        ?: JSONObject(raw).optJSONArray("metas")
                        ?: return@runCatching emptyList()
                }
                val out = mutableListOf<Movie>()
                for (i in 0 until items.length()) {
                    val obj = items.optJSONObject(i) ?: continue
                    val streamUrl = obj.optString("streamUrl", "").trim()
                    if (!SeasonsRepository.isDirectPlayableVideoUrl(streamUrl)) continue
                    val title = obj.optString("title", obj.optString("name", "")).trim().ifBlank { continue }
                    val descText = obj.optString("description", "").trim()
                    if (!com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(title, descText)) continue
                    val itemCat = obj.optString("category", config.type).lowercase()
                    if (category.isNotBlank() && category != "all" && !itemCat.equals(category, ignoreCase = true)) continue
                    val numericId = ID_MIN + (abs("${config.value}:$title:$streamUrl".hashCode()) % 900_000)
                    val streamType = obj.optString("streamType", if (streamUrl.contains(".m3u8")) "m3u8" else "mp4")
                    val quality = obj.optString("quality", streamType.uppercase())
                    val sources = listOf(Source(id = 1, quality = quality, type = streamType, url = streamUrl))
                    streamCache[numericId] = sources
                    val poster = obj.optString("image", obj.optString("poster", "")).trim()
                    val cover = obj.optString("cover", obj.optString("background", poster)).trim()
                    val badge = when (itemCat) {
                        "anime" -> Genre(101, "Anime")
                        "donghua" -> Genre(104, "Donghua")
                        "tokusatsu" -> Genre(102, "Tokusatsu")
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
                    out.add(
                        Movie(
                            id = numericId,
                            type = obj.optString("type", "movie"),
                            title = title,
                            description = obj.optString("description", "").trim(),
                            year = obj.optInt("year", 0),
                            imdb = obj.optDouble("imdb", 0.0).let { if (it.isNaN()) 0.0 else it },
                            duration = obj.optString("duration", "").takeIf { it.isNotBlank() },
                            image = poster,
                            cover = cover.ifBlank { poster },
                            genres = parsedGenres,
                            sources = sources
                        )
                    )
                }
                out
            }.getOrDefault(emptyList())
        }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> =
        withContext(Dispatchers.IO) {
            val q = query.trim().lowercase()
            if (q.length < 2) return@withContext emptyList()
            fetchCatalog(config, page = 0, category = "all").filter {
                it.title.lowercase().contains(q) || it.description.lowercase().contains(q)
            }
        }

    override suspend fun resolveSources(numericId: Int): List<Source> =
        streamCache[numericId].orEmpty()
}
