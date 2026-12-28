package com.himeeve.app.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

data class SubtitleTrack(
    val id: String,
    val language: String,
    val url: String,
    val source: String
)

/**
 * Modular subtitle provider contract for HimeEve.
 * Plug in additional subtitle backends (e.g., SubDL, Wyzie Subs, Jimaku with user API key)
 * without touching the ExoPlayer screen.
 */
interface SubtitleProvider {
    val name: String
    suspend fun fetchSubtitles(imdbId: String, type: String = "movie", season: Int = 1, episode: Int = 1): List<SubtitleTrack>
}

/**
 * Keyless live-verified OpenSubtitles v3 endpoint (`https://opensubtitles-v3.strem.io`).
 * Verified returning 184 tracks for movies (`tt0063350`, incl. `ind`) and 297 tracks for
 * series (`tt0903747:1:1`, incl. `ind`).
 */
object OpenSubtitlesV3Provider : BaseRepository(), SubtitleProvider {
    override val name: String = "OpenSubtitles v3"

    override suspend fun fetchSubtitles(
        imdbId: String,
        type: String,
        season: Int,
        episode: Int
    ): List<SubtitleTrack> = withContext(Dispatchers.IO) {
        val cleanId = imdbId.trim()
        if (!cleanId.startsWith("tt")) return@withContext emptyList()
        val path = if (type.equals("serie", ignoreCase = true) || type.equals("series", ignoreCase = true)) {
            "series/$cleanId:$season:$episode.json"
        } else {
            "movie/$cleanId.json"
        }
        runCatching {
            val raw = executeRequest("https://opensubtitles-v3.strem.io/subtitles/$path")
            val arr = JSONObject(raw).optJSONArray("subtitles") ?: return@runCatching emptyList()
            val tracks = mutableListOf<SubtitleTrack>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url", "").trim()
                if (!url.startsWith("https://")) continue
                val lang = obj.optString("lang", "und").lowercase()
                tracks.add(
                    SubtitleTrack(
                        id = obj.optString("id", "${cleanId}_$i"),
                        language = lang,
                        url = url,
                        source = name
                    )
                )
            }
            tracks.sortedBy { langRank(it.language) }
        }.getOrDefault(emptyList())
    }

    private fun langRank(lang: String): Int = when (lang) {
        "ind", "id" -> 0 // Prioritaskan Bahasa Indonesia
        "msa", "may", "ms" -> 1
        "eng", "en" -> 2
        "jpn", "ja" -> 3
        else -> 10
    }
}

object SubtitleRepository : BaseRepository() {
    private val providers: List<SubtitleProvider> = listOf(OpenSubtitlesV3Provider)
    private val cache = ConcurrentHashMap<String, List<SubtitleTrack>>()
    private val imdbCache = ConcurrentHashMap<String, String>()

    suspend fun getSubtitles(
        imdbId: String,
        type: String = "movie",
        season: Int = 1,
        episode: Int = 1
    ): List<SubtitleTrack> {
        val key = "$imdbId:$type:$season:$episode"
        cache[key]?.let { return it }
        val collected = providers.flatMap { provider ->
            runCatching { provider.fetchSubtitles(imdbId, type, season, episode) }.getOrDefault(emptyList())
        }.distinctBy { it.url }
        if (collected.isNotEmpty()) cache[key] = collected
        return collected
    }

    suspend fun findSubtitlesByTitle(
        rawTitle: String,
        type: String = "movie",
        season: Int = 1,
        episode: Int = 1
    ): List<SubtitleTrack> = withContext(Dispatchers.IO) {
        val clean = rawTitle
            .replace(Regex("\\s*\\([^)]*\\)\\s*"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (clean.length < 2) return@withContext emptyList()
        val cacheKey = "${clean.lowercase()}:$type"
        val imdbId = imdbCache[cacheKey] ?: resolveImdbId(clean, type).also { resolved ->
            if (resolved.startsWith("tt")) imdbCache[cacheKey] = resolved
        }
        if (!imdbId.startsWith("tt")) return@withContext emptyList()
        getSubtitles(imdbId, type, season, episode)
    }

    private suspend fun resolveImdbId(title: String, type: String): String = runCatching {
        val cat = if (type.equals("serie", true) || type.equals("series", true)) "series" else "movie"
        val encoded = java.net.URLEncoder.encode(title, "UTF-8")
        val raw = executeRequest("https://v3-cinemeta.strem.io/catalog/$cat/top/search=$encoded.json")
        val metas = JSONObject(raw).optJSONArray("metas") ?: return@runCatching ""
        val first = metas.optJSONObject(0) ?: return@runCatching ""
        first.optString("id", "").takeIf { it.startsWith("tt") }.orEmpty()
    }.getOrDefault("")
}
