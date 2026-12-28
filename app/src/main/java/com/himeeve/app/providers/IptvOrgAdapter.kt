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
import kotlin.math.abs

/**
 * Modular adapter serving **only `ffprobe`-verified LIVE channels** from
 * `himeeve-providers/verified-live-channels.json` (sourced from `iptv-org.github.io/api`).
 *
 * Dead/DNS-failing channels are filtered out in CI/verification so users never tap a broken
 * broadcast. Syncs remotely every 6 hours with a bundled offline asset fallback.
 */
object IptvOrgAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "iptv_org"

    private const val ID_MIN = 13_000_000
    private const val ID_MAX = 13_999_999
    private const val ASSET_FILE = "verified_live_channels.json"
    private const val PREFS_NAME = "himeeve_live_channels"
    private const val KEY_JSON = "cached_json"
    private const val KEY_SYNC_MS = "last_sync_ms"
    private const val SYNC_INTERVAL_MS = 6L * 60 * 60 * 1000

    const val DEFAULT_REMOTE_LIVE_URL =
        "https://raw.githubusercontent.com/flowzyren-wq/himeeve-providers/main/verified-live-channels.json"

    private data class LivePayload(
        @SerializedName("channels") val channels: List<LiveChannelItem>? = null
    )

    private data class LiveChannelItem(
        @SerializedName("id") val id: String? = null,
        @SerializedName("name") val name: String? = null,
        @SerializedName("country") val country: String? = null,
        @SerializedName("category") val category: String? = "film",
        @SerializedName("group") val group: String? = null,
        @SerializedName("logo") val logo: String? = null,
        @SerializedName("url") val url: String? = null,
        @SerializedName("resolution") val resolution: String? = null
    )

    private val gson = Gson()
    private val streamCache = ConcurrentHashMap<Int, List<Source>>()

    @Volatile
    private var cachedLiveItems: List<Triple<String, String, Movie>> = emptyList()

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    fun warmFromLocal(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_JSON, null)
            ?: runCatching { context.assets.open(ASSET_FILE).bufferedReader().use { it.readText() } }.getOrNull()
            ?: return 0
        val parsed = parseJson(raw)
        if (parsed.isNotEmpty()) cachedLiveItems = parsed
        return parsed.size
    }

    suspend fun syncRemoteIfStale(context: Context, force: Boolean = false): Int = withContext(Dispatchers.IO) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_SYNC_MS, 0L)
        if (!force && cachedLiveItems.isNotEmpty() && System.currentTimeMillis() - last < SYNC_INTERVAL_MS) {
            return@withContext cachedLiveItems.size
        }
        val raw = runCatching { executeRequest(DEFAULT_REMOTE_LIVE_URL) }.getOrNull()
            ?: return@withContext cachedLiveItems.size
        val parsed = parseJson(raw)
        if (parsed.isNotEmpty()) {
            cachedLiveItems = parsed
            prefs.edit().putString(KEY_JSON, raw).putLong(KEY_SYNC_MS, System.currentTimeMillis()).apply()
        }
        cachedLiveItems.size
    }

    private suspend fun ensureLoaded(): List<Triple<String, String, Movie>> = withContext(Dispatchers.IO) {
        if (cachedLiveItems.isNotEmpty()) return@withContext cachedLiveItems
        runCatching { executeRequest(DEFAULT_REMOTE_LIVE_URL) }.getOrNull()?.let { raw ->
            val parsed = parseJson(raw)
            if (parsed.isNotEmpty()) cachedLiveItems = parsed
        }
        cachedLiveItems
    }

    internal fun parseJson(raw: String): List<Triple<String, String, Movie>> = runCatching {
        val payload = gson.fromJson(raw, LivePayload::class.java) ?: return@runCatching emptyList()
        val list = payload.channels ?: return@runCatching emptyList()
        val out = mutableListOf<Triple<String, String, Movie>>()
        for (item in list) {
            val chId = item.id?.trim().orEmpty().ifBlank { continue }
            val url = item.url?.trim().orEmpty()
            if (!url.startsWith("https://") || !SeasonsRepository.isDirectPlayableVideoUrl(url)) continue
            val name = item.name?.trim().orEmpty().ifBlank { chId }
            val country = item.country?.uppercase().orEmpty()
            val cat = item.category?.lowercase().orEmpty().ifBlank { "film" }
            val numericId = ID_MIN + (abs(chId.hashCode()) % 900_000)
            val resLabel = item.resolution?.takeIf { it.isNotBlank() && it != "0x0" } ?: "Live HLS"
            val sources = listOf(Source(id = 1, quality = "$resLabel · LIVE", type = "m3u8", url = url))
            streamCache[numericId] = sources
            val badge = if (cat == "anime") Genre(101, "Anime") else Genre(103, "Film")
            val logo = item.logo?.takeIf { it.startsWith("https://") }.orEmpty()
            val movie = Movie(
                id = numericId,
                type = "movie",
                title = "$name (LIVE)",
                description = "Siaran TV publik terverifikasi ($country) dari direktori terbuka iptv-org.",
                year = 0,
                duration = "LIVE",
                image = logo,
                cover = logo,
                genres = listOf(badge, Genre(110, "Live TV")),
                sources = sources
            )
            out.add(Triple(country, cat, movie))
        }
        out
    }.getOrDefault(emptyList())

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
