package com.himeeve.app.providers

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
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

    private data class CuratedCatalogPayload(
        @SerializedName("items") val items: List<CuratedCatalogItem>? = null
    )

    private data class CuratedCatalogItem(
        @SerializedName("id") val id: Int = 0,
        @SerializedName("type") val type: String? = "movie",
        @SerializedName("category") val category: String? = "film",
        @SerializedName("title") val title: String? = null,
        @SerializedName("description") val description: String? = null,
        @SerializedName("year") val year: Int = 0,
        @SerializedName("imdb") val imdb: Double = 0.0,
        @SerializedName("duration") val duration: String? = null,
        @SerializedName("image") val image: String? = null,
        @SerializedName("cover") val cover: String? = null,
        @SerializedName("genres") val genres: List<String>? = null,
        @SerializedName("streamUrl") val streamUrl: String? = null,
        @SerializedName("streamType") val streamType: String? = "mp4",
        @SerializedName("quality") val quality: String? = "MP4"
    )

    private val gson = Gson()

    internal fun parseCatalogJson(raw: String): List<Movie> = runCatching {
        val payload = gson.fromJson(raw, CuratedCatalogPayload::class.java) ?: return@runCatching emptyList()
        val arr = payload.items ?: return@runCatching emptyList()
        val out = mutableListOf<Movie>()
        for (obj in arr) {
            val id = obj.id
            val streamUrl = obj.streamUrl?.trim().orEmpty()
            if (id !in ID_MIN..ID_MAX || !SeasonsRepository.isDirectPlayableVideoUrl(streamUrl)) continue
            val title = obj.title?.trim().orEmpty().ifBlank { continue }
            val desc = obj.description?.trim().orEmpty()
            if (!com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(title, desc)) continue
            val cat = obj.category?.lowercase() ?: "film"
            val quality = obj.quality.orEmpty().ifBlank { "MP4" }
            val streamType = obj.streamType.orEmpty().ifBlank { "mp4" }
            val sources = listOf(Source(id = 1, quality = quality, type = streamType, url = streamUrl))
            itemCategories[id] = cat
            itemSources[id] = sources
            val genres = obj.genres
                .orEmpty()
                .mapNotNull { it.trim().takeIf(String::isNotBlank) }
                .map { Genre(genreIdFor(it), it) }
                .ifEmpty { listOf(Genre(genreIdFor(cat), cat.replaceFirstChar { it.uppercase() })) }
            val image = obj.image?.trim().orEmpty()
            val cover = obj.cover?.trim().orEmpty().ifBlank { image }
            val imdb = obj.imdb.takeIf { !it.isNaN() } ?: 0.0
            out.add(
                Movie(
                    id = id,
                    type = obj.type.orEmpty().ifBlank { "movie" },
                    title = title,
                    description = obj.description?.trim().orEmpty(),
                    year = obj.year,
                    imdb = imdb,
                    duration = obj.duration?.takeIf { it.isNotBlank() },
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
