package com.himeeve.app.providers

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import com.himeeve.app.repository.SeasonsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Modular adapter for **iptv-org** (`https://iptv-org.github.io/api/`) — free-to-air live
 * television streams (`movies`, `animation`, and regional `ID` channels) over direct HTTPS `.m3u8`.
 *
 * Strictly zero Archive.org dependency; clearly tagged as Live TV (`LIVE`) so users know
 * these are continuous free-to-air broadcasts rather than VOD movies.
 */
object IptvOrgAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "iptv_org"

    private const val ID_MIN = 13_000_000
    private const val ID_MAX = 13_999_999
    private const val CHANNELS_URL = "https://iptv-org.github.io/api/channels.json"
    private const val STREAMS_URL = "https://iptv-org.github.io/api/streams.json"
    private const val CACHE_TTL_MS = 6L * 60 * 60 * 1000

    private val streamCache = ConcurrentHashMap<Int, List<Source>>()

    @Volatile
    private var cachedLiveItems: List<Triple<String, String, Movie>> = emptyList() // (country, category, Movie)
    @Volatile
    private var lastFetchMs: Long = 0L

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    private suspend fun ensureLoaded(): List<Triple<String, String, Movie>> = withContext(Dispatchers.IO) {
        if (cachedLiveItems.isNotEmpty() && System.currentTimeMillis() - lastFetchMs < CACHE_TTL_MS) {
            return@withContext cachedLiveItems
        }
        runCatching {
            val chRaw = executeRequest(CHANNELS_URL)
            val stRaw = executeRequest(STREAMS_URL)
            val chArr = JSONArray(chRaw)
            val channelMeta = HashMap<String, Triple<String, String, String>>(4096) // id -> (name, country, cat)
            val logoMap = HashMap<String, String>(4096)

            for (i in 0 until chArr.length()) {
                val c = chArr.optJSONObject(i) ?: continue
                val id = c.optString("id", "").ifBlank { continue }
                val country = c.optString("country", "").uppercase()
                val cats = c.optJSONArray("categories")
                var isMovies = false
                var isAnim = false
                if (cats != null) {
                    for (j in 0 until cats.length()) {
                        when (cats.optString(j).lowercase()) {
                            "movies" -> isMovies = true
                            "animation" -> isAnim = true
                        }
                    }
                }
                if (!isMovies && !isAnim && country != "ID") continue
                val mappedCat = when {
                    isAnim -> "anime"
                    isMovies -> "film"
                    else -> "film"
                }
                channelMeta[id] = Triple(c.optString("name", id), country, mappedCat)
                c.optString("logo", "").takeIf { it.startsWith("https://") }?.let { logoMap[id] = it }
            }

            val stArr = JSONArray(stRaw)
            val out = mutableListOf<Triple<String, String, Movie>>()
            val seenIds = mutableSetOf<String>()
            for (i in 0 until stArr.length()) {
                val s = stArr.optJSONObject(i) ?: continue
                val chId = s.optString("channel", "")
                val meta = channelMeta[chId] ?: continue
                if (!seenIds.add(chId)) continue
                val url = s.optString("url", "").trim()
                if (!url.startsWith("https://") || !SeasonsRepository.isDirectPlayableVideoUrl(url)) continue
                val (name, country, cat) = meta
                val numericId = ID_MIN + (abs(chId.hashCode()) % 900_000)
                val quality = s.optString("quality", "").ifBlank { "Live HLS" }
                val sources = listOf(Source(id = 1, quality = "$quality · LIVE", type = "m3u8", url = url))
                streamCache[numericId] = sources
                val badge = if (cat == "anime") Genre(101, "Anime") else Genre(103, "Film")
                val logo = logoMap[chId].orEmpty()
                val movie = Movie(
                    id = numericId,
                    type = "movie",
                    title = "$name (LIVE)",
                    description = "Siaran TV publik free-to-air ($country) dari direktori terbuka iptv-org.",
                    year = 0,
                    duration = "LIVE",
                    image = logo,
                    cover = logo,
                    genres = listOf(badge, Genre(110, "Live TV")),
                    sources = sources
                )
                out.add(Triple(country, cat, movie))
                if (out.size >= 180) break
            }
            cachedLiveItems = out
            lastFetchMs = System.currentTimeMillis()
            out
        }.getOrDefault(cachedLiveItems)
    }

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> {
        val all = ensureLoaded()
        val wantCountry = config.origin.uppercase()
        val filtered = all.filter { (country, cat, _) ->
            val catOk = category.isBlank() || category == "all" || cat.equals(category, ignoreCase = true)
            val countryOk = wantCountry.isBlank() || country == wantCountry
            catOk && countryOk
        }.map { it.third }
        val pageSize = 20
        val from = page * pageSize
        return if (from >= filtered.size) emptyList() else filtered.subList(from, minOf(from + pageSize, filtered.size))
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        return ensureLoaded()
            .map { it.third }
            .filter { it.title.lowercase().contains(q) }
            .take(12)
    }

    override suspend fun resolveSources(numericId: Int): List<Source> =
        streamCache[numericId].orEmpty()
}
