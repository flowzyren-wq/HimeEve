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
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Modular adapter for the **Library of Congress National Screening Room**
 * (`https://www.loc.gov/collections/national-screening-room/?fo=json`).
 *
 * Exposes verified official films and documentaries with direct H.264 MP4 streams
 * hosted on `tile.loc.gov` (items without an accessible MP4 are excluded before display).
 */
object LocScreeningRoomAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "loc_screening_room"

    private const val ID_MIN = 10_000_000
    private const val ID_MAX = 10_999_999
    private val itemUrlCache = ConcurrentHashMap<Int, String>()
    private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        fetchByQuery(config.query, page = page + 1, category = category, count = 12)

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> =
        fetchByQuery(query, page = 1, category = "film", count = 8)

    private suspend fun fetchByQuery(
        query: String,
        page: Int,
        category: String,
        count: Int
    ): List<Movie> = withContext(Dispatchers.IO) {
        runCatching {
            val qParam = if (query.isNotBlank()) "&q=${encode(query.trim())}" else ""
            val url = "https://www.loc.gov/collections/national-screening-room/?fo=json&c=$count&sp=${page.coerceAtLeast(1)}$qParam"
            val raw = executeRequest(url)
            val results = JSONObject(raw).optJSONArray("results") ?: return@runCatching emptyList()
            val badge = when (category.lowercase()) {
                "anime" -> Genre(101, "Anime")
                "tokusatsu" -> Genre(102, "Tokusatsu")
                else -> Genre(103, "Film")
            }
            val drafts = mutableListOf<Movie>()
            for (i in 0 until results.length()) {
                val r = results.optJSONObject(i) ?: continue
                val title = r.optString("title", "").trim().ifBlank { continue }
                val itemUrl = r.optString("url", "").trim()
                if (!itemUrl.startsWith("https://www.loc.gov/item/")) continue
                val numericId = ID_MIN + (abs(itemUrl.hashCode()) % 900_000)
                itemUrlCache[numericId] = itemUrl
                val year = Regex("\\b(18|19|20)\\d{2}\\b").find(r.optString("date", ""))?.value?.toIntOrNull() ?: 0
                val desc = r.optJSONArray("description")?.optString(0, "").orEmpty()
                    .replace(Regex("<[^>]+>"), "").trim()
                val rawImg = r.optJSONArray("image_url")?.optString(0, "").orEmpty()
                val usableImg = rawImg.takeIf { it.startsWith("https://") && !it.endsWith(".gif", ignoreCase = true) }.orEmpty()
                drafts.add(
                    Movie(
                        id = numericId,
                        type = "movie",
                        title = title,
                        description = desc,
                        year = year,
                        image = usableImg,
                        cover = usableImg,
                        genres = listOf(badge, Genre(108, "Dokumenter")),
                        hasPlayableStream = false
                    )
                )
            }

            // Resolve MP4s in parallel and strictly keep only verified playable items.
            coroutineScope {
                drafts.take(8).map { candidate ->
                    async {
                        val mp4s = resolveSources(candidate.id)
                        if (mp4s.isNotEmpty()) {
                            candidate.copy(sources = mp4s, hasPlayableStream = true, streamHealth = "active")
                        } else null
                    }
                }.awaitAll().filterNotNull()
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        val itemUrl = itemUrlCache[numericId] ?: return@withContext emptyList()
        runCatching {
            val jsonUrl = if (itemUrl.contains("?")) "$itemUrl&fo=json" else "${itemUrl.trimEnd('/')}/?fo=json"
            val raw = executeRequest(jsonUrl)
            val urls = linkedSetOf<String>()
            collectMp4Urls(JSONObject(raw), urls)
            val resolved = urls
                .filter { SeasonsRepository.isDirectPlayableVideoUrl(it) }
                .take(3)
                .mapIndexed { idx, mp4 ->
                    Source(id = idx + 1, quality = "LOC HD MP4", type = "mp4", url = mp4)
                }
            if (resolved.isNotEmpty()) sourcesCache[numericId] = resolved
            resolved
        }.getOrDefault(emptyList())
    }

    private fun collectMp4Urls(node: Any?, out: MutableSet<String>) {
        if (out.size >= 4 || node == null) return
        when (node) {
            is JSONObject -> {
                val u = node.optString("url", "")
                if (u.startsWith("https://") && u.endsWith(".mp4", ignoreCase = true)) {
                    out.add(u)
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    collectMp4Urls(node.opt(keys.next()), out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectMp4Urls(node.opt(i), out)
                }
            }
        }
    }

    private fun encode(v: String): String =
        URLEncoder.encode(v, StandardCharsets.UTF_8.toString()).replace("+", "%20")
}
