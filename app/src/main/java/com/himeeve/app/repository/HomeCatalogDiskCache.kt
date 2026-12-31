package com.himeeve.app.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.himeeve.app.models.Movie
import java.util.concurrent.ConcurrentHashMap

data class CachedCatalogSnapshot(
    val items: List<Movie>,
    val updatedAtMs: Long
)

/**
 * Persistent local disk + memory Stale-While-Revalidate (SWR) cache for Home and category catalogs.
 *
 * Allows cold launches and category/tab switches to render posters and metadata immediately (<20 ms)
 * from the last verified snapshot while fresh provider catalogs revalidate silently in the background.
 */
object HomeCatalogDiskCache {
    private const val PREFS_NAME = "himeeve_catalog_swr_v2"
    private const val MAX_ITEMS_PER_BUCKET = 40
    private const val DEFAULT_FRESH_TTL_MS = 5L * 60 * 1000L
    private const val MAX_DISK_STALE_MS = 24L * 60 * 60 * 1000L

    private val gson = Gson()
    private val listType = TypeToken.getParameterized(List::class.java, Movie::class.java).type
    private val memoryCache = ConcurrentHashMap<String, CachedCatalogSnapshot>()

    fun key(contentType: String, genreId: Int, filterType: String): String =
        "${contentType}_${genreId}_$filterType"

    fun load(context: Context?, key: String): CachedCatalogSnapshot? {
        memoryCache[key]?.let { return it }
        val ctx = context?.applicationContext ?: return null
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ts = prefs.getLong("${key}_ts", 0L)
        if (ts <= 0L || (System.currentTimeMillis() - ts) > MAX_DISK_STALE_MS) return null
        val raw = prefs.getString("${key}_json", null) ?: return null
        @Suppress("USELESS_ELVIS")
        val parsed = runCatching {
            gson.fromJson<List<Movie>>(raw, listType)
        }.getOrNull()?.mapNotNull { m ->
            if (m.id <= 0 || (m.title as String?).isNullOrBlank()) return@mapNotNull null
            m.copy(
                type = (m.type as String?).orEmpty().ifBlank { "movie" },
                description = (m.description as String?).orEmpty(),
                image = (m.image as String?).orEmpty(),
                cover = (m.cover as String?).orEmpty(),
                genres = m.genres ?: emptyList(),
                sources = m.sources ?: emptyList(),
                country = m.country ?: emptyList(),
                originalTitle = (m.originalTitle as String?).orEmpty(),
                status = (m.status as String?).orEmpty(),
                streamHealth = (m.streamHealth as String?).orEmpty().ifBlank { "active" },
                releaseDate = (m.releaseDate as String?).orEmpty()
            )
        }.orEmpty()
        if (parsed.isEmpty()) return null
        val snap = CachedCatalogSnapshot(items = parsed, updatedAtMs = ts)
        memoryCache[key] = snap
        return snap
    }

    fun save(context: Context?, key: String, items: List<Movie>) {
        if (items.isEmpty()) return
        val trimmed = items.take(MAX_ITEMS_PER_BUCKET)
        val now = System.currentTimeMillis()
        val snap = CachedCatalogSnapshot(items = trimmed, updatedAtMs = now)
        memoryCache[key] = snap
        val ctx = context?.applicationContext ?: return
        runCatching {
            val encoded = gson.toJson(trimmed)
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString("${key}_json", encoded)
                .putLong("${key}_ts", now)
                .apply()
        }
    }

    const val RILIS_BARU_FRESH_TTL_MS = 12L * 60 * 1000L

    fun isStale(snapshot: CachedCatalogSnapshot, freshTtlMs: Long = DEFAULT_FRESH_TTL_MS): Boolean =
        (System.currentTimeMillis() - snapshot.updatedAtMs) >= freshTtlMs

    fun isRilisBaruStale(snapshot: CachedCatalogSnapshot): Boolean =
        isStale(snapshot, freshTtlMs = RILIS_BARU_FRESH_TTL_MS)

    fun clear(context: Context?) {
        memoryCache.clear()
        val ctx = context?.applicationContext ?: return
        runCatching {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        }
    }
}
