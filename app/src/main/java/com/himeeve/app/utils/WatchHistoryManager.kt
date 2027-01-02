package com.himeeve.app.utils

import android.content.Context
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent multi-item Watch History manager for HimeEve.
 *
 * Tracks both movies and episodic series (`seasonNumber`, `episodeNumber`, `episodeTitle`),
 * storing playback checkpoint position (`positionMs`), `durationMs`, and `updatedAtMs`
 * so Home ("Lanjutkan Menonton") and Profile ("Riwayat Tontonan") render accurate
 * thumbnails, compact episode badges (`S1:E3` / `E1` / `%`), progress bars, and auto-resume.
 */
data class WatchHistoryEntry(
    val key: String,          // "${type}_${id}"
    val id: Int,
    val type: String,         // "movie" or "serie"
    val title: String,
    val posterUrl: String,
    val coverUrl: String,
    val category: String,
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val episodeTitle: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val compactBadgeLabel: String
        get() = when {
            type == "serie" && seasonNumber > 0 && episodeNumber > 0 -> "S$seasonNumber:E$episodeNumber"
            type == "serie" && episodeNumber > 0 -> "E$episodeNumber"
            durationMs > 0L && positionMs > 0L -> "${(progressFraction * 100).toInt().coerceIn(1, 100)}%"
            else -> "Ditonton"
        }

    fun toMovie(): Movie {
        val catGenre = when (category.lowercase()) {
            "anime" -> Genre(101, "Anime")
            "tokusatsu" -> Genre(102, "Tokusatsu")
            else -> Genre(103, "Film")
        }
        return Movie(
            id = id,
            type = type,
            title = title,
            image = posterUrl,
            cover = coverUrl.ifBlank { posterUrl },
            genres = listOf(catGenre),
            hasPlayableStream = true
        )
    }
}

object WatchHistoryManager {
    private const val PREF_NAME = "himeeve_watch_history_v1"
    private const val KEY_HISTORY = "watch_history_entries"
    private const val MAX_ENTRIES = 100
    private val lock = Any()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun historyKey(id: Int, type: String): String = "${type}_$id"

    fun getAll(context: Context): List<WatchHistoryEntry> = synchronized(lock) {
        val raw = runCatching { prefs(context).getString(KEY_HISTORY, null) }.getOrNull() ?: return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optInt("id", 0)
                val type = obj.optString("type", "")
                val title = obj.optString("title", "").trim()
                if (id <= 0 || title.isBlank() || type !in setOf("movie", "serie") ||
                    !StreamingContentFilter.isValidStreamingEntry(title)
                ) continue
                add(
                    WatchHistoryEntry(
                        key = obj.optString("key", historyKey(id, type)),
                        id = id,
                        type = type,
                        title = title,
                        posterUrl = obj.optString("posterUrl", ""),
                        coverUrl = obj.optString("coverUrl", ""),
                        category = obj.optString("category", "film"),
                        seasonNumber = obj.optInt("seasonNumber", 0).coerceAtLeast(0),
                        episodeNumber = obj.optInt("episodeNumber", 0).coerceAtLeast(0),
                        episodeTitle = obj.optString("episodeTitle", ""),
                        positionMs = obj.optLong("positionMs", 0L).coerceAtLeast(0L),
                        durationMs = obj.optLong("durationMs", 0L).coerceAtLeast(0L),
                        updatedAtMs = obj.optLong("updatedAtMs", 0L).coerceAtLeast(0L)
                    )
                )
            }
        }.sortedByDescending { it.updatedAtMs }
    }

    fun getEntry(context: Context, id: Int, type: String): WatchHistoryEntry? =
        getAll(context).firstOrNull { it.id == id && it.type == type }

    fun getResumePositionMs(
        context: Context,
        id: Int,
        type: String,
        seasonNumber: Int = 0,
        episodeNumber: Int = 0
    ): Long {
        val entry = getEntry(context, id, type) ?: return 0L
        if (type == "serie" && (entry.seasonNumber != seasonNumber || entry.episodeNumber != episodeNumber)) {
            return 0L
        }
        if (entry.durationMs > 0L && entry.progressFraction >= 0.95f) return 0L
        return entry.positionMs.coerceAtLeast(0L)
    }

    fun recordPlayback(
        context: Context,
        id: Int,
        type: String,
        title: String,
        posterUrl: String = "",
        coverUrl: String = "",
        category: String = "film",
        seasonNumber: Int = 0,
        episodeNumber: Int = 0,
        episodeTitle: String = "",
        positionMs: Long,
        durationMs: Long,
        capturedAtMs: Long = System.currentTimeMillis()
    ): WatchHistoryEntry? = synchronized(lock) {
        if (id <= 0 || title.isBlank() || title == "Title unavailable" || type !in setOf("movie", "serie") ||
            !StreamingContentFilter.isValidStreamingEntry(title)
        ) {
            return@synchronized null
        }
        val key = historyKey(id, type)
        val current = getAll(context).associateBy { it.key }.toMutableMap()
        val prev = current[key]
        if (prev != null && capturedAtMs < prev.updatedAtMs) {
            return@synchronized prev
        }
        val safeDuration = if (durationMs > 0L) durationMs else (prev?.takeIf {
            it.seasonNumber == seasonNumber && it.episodeNumber == episodeNumber
        }?.durationMs ?: 0L)
        val safePosition = if (safeDuration > 0L) positionMs.coerceIn(0L, safeDuration) else positionMs.coerceAtLeast(0L)

        val updated = WatchHistoryEntry(
            key = key,
            id = id,
            type = type,
            title = title.trim(),
            posterUrl = posterUrl.ifBlank { prev?.posterUrl.orEmpty() },
            coverUrl = coverUrl.ifBlank { posterUrl.ifBlank { prev?.coverUrl.orEmpty() } },
            category = category.ifBlank { prev?.category ?: "film" },
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            episodeTitle = episodeTitle,
            positionMs = safePosition,
            durationMs = safeDuration,
            updatedAtMs = capturedAtMs
        )
        current[key] = updated
        writeAll(context, current.values.sortedByDescending { it.updatedAtMs }.take(MAX_ENTRIES))
        updated
    }

    fun removeEntry(context: Context, id: Int, type: String) = synchronized(lock) {
        val key = historyKey(id, type)
        val remaining = getAll(context).filterNot { it.key == key }
        writeAll(context, remaining)
    }

    fun clearAll(context: Context) = synchronized(lock) {
        runCatching { prefs(context).edit().remove(KEY_HISTORY).apply() }
    }

    fun replaceAll(context: Context, entries: List<WatchHistoryEntry>) = synchronized(lock) {
        val cleaned = entries
            .filter {
                it.id > 0 && it.title.isNotBlank() && it.type in setOf("movie", "serie") &&
                    StreamingContentFilter.isValidStreamingEntry(it.title)
            }
            .distinctBy { it.key }
            .sortedByDescending { it.updatedAtMs }
            .take(MAX_ENTRIES)
        writeAll(context, cleaned)
    }

    private fun writeAll(context: Context, entries: List<WatchHistoryEntry>) {
        val json = JSONArray().apply {
            entries.forEach { e ->
                put(JSONObject().apply {
                    put("key", e.key)
                    put("id", e.id)
                    put("type", e.type)
                    put("title", e.title)
                    put("posterUrl", e.posterUrl)
                    put("coverUrl", e.coverUrl)
                    put("category", e.category)
                    put("seasonNumber", e.seasonNumber)
                    put("episodeNumber", e.episodeNumber)
                    put("episodeTitle", e.episodeTitle)
                    put("positionMs", e.positionMs)
                    put("durationMs", e.durationMs)
                    put("updatedAtMs", e.updatedAtMs)
                })
            }
        }.toString()
        runCatching { prefs(context).edit().putString(KEY_HISTORY, json).apply() }
    }
}
