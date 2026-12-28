package com.himeeve.app.providers

import android.content.Context
import com.google.gson.JsonParser
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import com.himeeve.app.repository.SeasonsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads HimeEve's flagship curated playable catalog (`curated-catalog.json`) from remote
 * GitHub (synced automatically with zero rebuild) with a bundled asset fallback.
 *
 * Every item has:
 * - Official portrait poster artwork (never auto-generated video screenshots)
 * - Verified direct MP4/HLS/WebM stream tested with `ffprobe + ffmpeg` 1-frame decode
 * - Accurate title, year, synopsis, genres, and optional IMDb rating
 */
object CuratedCatalogAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "curated_catalog"

    private const val ID_MIN = 900_000
    private const val ID_MAX = 999_999
    private const val ASSET_FILE = "curated_catalog.json"
    private const val PREFS_NAME = "himeeve_curated_catalog"
    private const val KEY_JSON = "cached_json"
    private const val KEY_SYNC_MS = "last_sync_ms"
    private const val SYNC_INTERVAL_MS = 6L * 60 * 60 * 1000

    const val DEFAULT_REMOTE_CATALOG_URL =
        "https://raw.githubusercontent.com/flowzyren-wq/himeeve-providers/main/curated-catalog.json"

    @Volatile
    private var cachedItems: List<Movie> = emptyList()
    private val itemCategories = ConcurrentHashMap<Int, String>()
    private val itemSources = ConcurrentHashMap<Int, List<Source>>()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    fun warmFromLocal(context: Context): List<Movie> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_JSON, null)
            ?: runCatching {
                context.assets.open(ASSET_FILE).bufferedReader().use { it.readText() }
            }.getOrNull()
            ?: return emptyList()
        val parsed = parseCatalogJson(raw)
        if (parsed.isNotEmpty()) cachedItems = parsed
        return parsed
    }

    suspend fun syncRemoteIfStale(context: Context, force: Boolean = false): Int = withContext(Dispatchers.IO) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_SYNC_MS, 0L)
        if (!force && cachedItems.isNotEmpty() && System.currentTimeMillis() - last < SYNC_INTERVAL_MS) {
            return@withContext cachedItems.size
        }
        val raw = runCatching { executeRequest(DEFAULT_REMOTE_CATALOG_URL) }.getOrNull()
            ?: return@withContext cachedItems.size
        val parsed = parseCatalogJson(raw)
        if (parsed.isNotEmpty()) {
            cachedItems = parsed
            prefs.edit()
                .putString(KEY_JSON, raw)
                .putLong(KEY_SYNC_MS, System.currentTimeMillis())
                .apply()
        }
        cachedItems.size
    }

    fun getAllCached(): List<Movie> = cachedItems

    fun getByCategory(category: String): List<Movie> = cachedItems.filter { movie ->
        itemCategories[movie.id].equals(category, ignoreCase = true)
    }

    fun getBalancedHome(): List<Movie> {
        val anime = getByCategory("anime")
        val film = getByCategory("film")
        val toku = getByCategory("tokusatsu")
        val maxLen = maxOf(anime.size, film.size, toku.size)
        return buildList {
            for (i in 0 until maxLen) {
                if (i < anime.size) add(anime[i])
                if (i < film.size) add(film[i])
                if (i < toku.size) add(toku[i])
            }
        }
    }

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        withContext(Dispatchers.IO) {
            if (cachedItems.isEmpty() && config.baseUrl.startsWith("https://")) {
                runCatching { executeRequest(config.baseUrl) }.getOrNull()?.let { raw ->
                    val parsed = parseCatalogJson(raw)
                    if (parsed.isNotEmpty()) cachedItems = parsed
                }
            }
            val list = if (category.isBlank() || category == "all") getBalancedHome() else getByCategory(category)
            val pageSize = 24
            val from = page * pageSize
            if (from >= list.size) emptyList() else list.subList(from, minOf(from + pageSize, list.size))
        }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> =
        withContext(Dispatchers.IO) {
            val q = query.trim().lowercase()
            if (q.length < 2) return@withContext emptyList()
            cachedItems.filter { movie ->
                movie.title.lowercase().contains(q) ||
                    movie.description.lowercase().contains(q) ||
                    movie.genres.any { it.title.lowercase().contains(q) } ||
                    (itemCategories[movie.id]?.lowercase()?.contains(q) == true)
            }
        }

    override suspend fun resolveSources(numericId: Int): List<Source> =
        itemSources[numericId].orEmpty()

    internal fun parseCatalogJson(raw: String): List<Movie> = runCatching {
        val root = JsonParser.parseString(raw).asJsonObject
        val arr = root.getAsJsonArray("items") ?: return@runCatching emptyList()
        val out = mutableListOf<Movie>()
        for (el in arr) {
            if (!el.isJsonObject) continue
            val obj = el.asJsonObject
            val id = obj.get("id")?.takeIf { !it.isJsonNull }?.asInt ?: 0
            val streamUrl = obj.get("streamUrl")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            if (id !in ID_MIN..ID_MAX || !SeasonsRepository.isDirectPlayableVideoUrl(streamUrl)) continue
            val title = obj.get("title")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty().ifBlank { continue }
            val cat = obj.get("category")?.takeIf { !it.isJsonNull }?.asString?.lowercase() ?: "film"
            val quality = obj.get("quality")?.takeIf { !it.isJsonNull }?.asString.orEmpty().ifBlank { "MP4" }
            val streamType = obj.get("streamType")?.takeIf { !it.isJsonNull }?.asString.orEmpty().ifBlank { "mp4" }
            val sources = listOf(Source(id = 1, quality = quality, type = streamType, url = streamUrl))
            itemCategories[id] = cat
            itemSources[id] = sources
            val genreArr = obj.getAsJsonArray("genres")
            val genres = mutableListOf<Genre>()
            if (genreArr != null) {
                for (g in genreArr) {
                    val gName = g?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                    if (gName.isNotBlank()) genres.add(Genre(genreIdFor(gName), gName))
                }
            }
            if (genres.isEmpty()) genres.add(Genre(genreIdFor(cat), cat.replaceFirstChar { it.uppercase() }))
            val image = obj.get("image")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val cover = obj.get("cover")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty().ifBlank { image }
            val imdb = obj.get("imdb")?.takeIf { !it.isJsonNull }?.asDouble?.takeIf { !it.isNaN() } ?: 0.0
            out.add(
                Movie(
                    id = id,
                    type = obj.get("type")?.takeIf { !it.isJsonNull }?.asString.orEmpty().ifBlank { "movie" },
                    title = title,
                    description = obj.get("description")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty(),
                    year = obj.get("year")?.takeIf { !it.isJsonNull }?.asInt ?: 0,
                    imdb = imdb,
                    duration = obj.get("duration")?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotBlank() },
                    image = image,
                    cover = cover,
                    genres = genres,
                    sources = sources
                )
            )
        }
        out
    }.getOrDefault(emptyList())

    private fun genreIdFor(name: String): Int = when (name.lowercase()) {
        "anime", "klasik jepang" -> 101
        "tokusatsu", "kaiju", "monster", "hero" -> 102
        "film", "klasik" -> 103
        "sains & nasa" -> 104
        "film noir", "kriminal" -> 105
        "western" -> 106
        "horor" -> 107
        "dokumenter", "sejarah" -> 108
        "klasik bisu" -> 109
        "animasi" -> 3
        "komedi" -> 4
        "drama" -> 5
        "romantis" -> 6
        "sci-fi" -> 7
        "misteri" -> 8
        "thriller" -> 9
        "aksi", "petualangan" -> 10
        "fantasi" -> 11
        "musikal" -> 12
        else -> 103
    }
}
