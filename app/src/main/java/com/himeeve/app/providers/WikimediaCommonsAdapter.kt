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
 * Modular adapter for **Wikimedia Commons** public-domain cinema (`video/webm`).
 * ExoPlayer natively decodes VP8/VP9/AV1 WebM streams over HTTPS.
 */
object WikimediaCommonsAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "wikimedia_commons"

    private const val ID_MIN = 11_000_000
    private const val ID_MAX = 11_999_999
    private val streamCache = ConcurrentHashMap<Int, List<Source>>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        withContext(Dispatchers.IO) {
            if (page > 0) return@withContext emptyList()
            val catTitle = config.query.ifBlank { "Category:Videos_of_films_in_the_public_domain" }
            runCatching {
                val url = "https://commons.wikimedia.org/w/api.php?action=query&generator=categorymembers" +
                    "&gcmtitle=${encode(catTitle)}&gcmtype=file&gcmlimit=25&prop=imageinfo&iiprop=url|mime|size|dimensions&format=json"
                val raw = executeRequest(url)
                val pages = JSONObject(raw).optJSONObject("query")?.optJSONObject("pages")
                    ?: return@runCatching emptyList()
                val badge = when (category.lowercase()) {
                    "anime" -> Genre(101, "Anime")
                    "tokusatsu" -> Genre(102, "Tokusatsu")
                    else -> Genre(103, "Film")
                }
                val out = mutableListOf<Movie>()
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val p = pages.optJSONObject(keys.next()) ?: continue
                    val info = p.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val mime = info.optString("mime", "")
                    if (!mime.startsWith("video/", ignoreCase = true)) continue
                    val videoUrl = info.optString("url", "").substringBefore("?")
                    if (!SeasonsRepository.isDirectPlayableVideoUrl(videoUrl)) continue
                    val rawTitle = p.optString("title", "")
                        .removePrefix("File:")
                        .substringBeforeLast(".")
                        .replace("_", " ")
                        .trim()
                    if (rawTitle.length < 2) continue
                    val year = Regex("\\b(18|19|20)\\d{2}\\b").find(rawTitle)?.value?.toIntOrNull() ?: 0
                    val cleanTitle = rawTitle.replace(Regex("\\s*\\(\\s*(18|19|20)\\d{2}[^)]*\\)"), "").trim()
                    val h = info.optInt("height", 0)
                    val quality = if (h > 0) "${h}p WebM" else "WebM"
                    val numericId = ID_MIN + (abs(videoUrl.hashCode()) % 900_000)
                    val sources = listOf(Source(id = 1, quality = quality, type = "webm", url = videoUrl))
                    streamCache[numericId] = sources
                    out.add(
                        Movie(
                            id = numericId,
                            type = "movie",
                            title = cleanTitle.ifBlank { rawTitle },
                            description = "Film domain publik dari Wikimedia Commons.",
                            year = year,
                            // Leave image blank so HimeEvePoster fetches the real portrait poster instead of a video frame.
                            image = "",
                            cover = "",
                            genres = listOf(badge),
                            sources = sources
                        )
                    )
                }
                out
            }.getOrDefault(emptyList())
        }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.length < 2) return@withContext emptyList()
            fetchCatalog(config, page = 0, category = config.type).filter {
                it.title.lowercase().contains(q.lowercase())
            }
        }

    override suspend fun resolveSources(numericId: Int): List<Source> =
        streamCache[numericId].orEmpty()

    private fun encode(v: String): String =
        URLEncoder.encode(v, StandardCharsets.UTF_8.toString()).replace("+", "%20")
}
