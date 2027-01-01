package com.himeeve.app.repository

import com.himeeve.app.models.Episode
import com.himeeve.app.models.Season
import com.himeeve.app.models.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class SeasonsRepository : BaseRepository() {

    suspend fun getSeasons(seriesId: Int, fallbackTitle: String = ""): List<Season> = try {
        getSeasonsStrict(seriesId, fallbackTitle)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        emptyList()
    }

    suspend fun getSeasonsStrict(seriesId: Int, fallbackTitle: String = ""): List<Season> {
        require(seriesId > 0) { "Invalid series id" }
        return withContext(Dispatchers.IO) {
            val primary = fetchSeasonsById(seriesId)
            if (primary.isNotEmpty()) return@withContext normalizeSeasons(primary)

            val cleanTitle = fallbackTitle.trim()
            if (cleanTitle.length >= 2) {
                val recovered = recoverSeasonsByTitle(seriesId, cleanTitle)
                if (recovered.isNotEmpty()) return@withContext normalizeSeasons(recovered)
            }
            emptyList()
        }
    }

    private fun normalizeSeasons(seasons: List<Season>): List<Season> =
        seasons.mapNotNull { season ->
            val deduped = season.episodes
                .distinctBy { it.id }
                .sortedWith(compareBy<Episode> { extractEpisodeSortKey(it.title) }.thenBy { it.id })
            if (deduped.isEmpty()) null else season.copy(episodes = deduped)
        }

    private fun extractEpisodeSortKey(title: String): Double {
        val explicit = Regex("""(?:episode|eps?\.?)\s*#?\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
            .find(title)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        if (explicit != null) return explicit
        val leading = Regex("""^\s*(\d+(?:\.\d+)?)\b""").find(title)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        if (leading != null) return leading
        return Double.MAX_VALUE
    }

    private fun isStrictTitleMatch(requestedTitle: String, candidateTitle: String): Boolean {
        fun normalize(s: String): String = s.lowercase()
            .replace(Regex("""\b(sub\s*indo|subtitle\s*indonesia|episode\s*\d+|eps?\s*\d+)\b"""), " ")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        fun extractSeasonNum(s: String): Int? =
            Regex("""(?:season|s)\s*(\d+)""", RegexOption.IGNORE_CASE).find(s)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: Regex("""\b(\d+)(?:nd|rd|th)\s+season\b""", RegexOption.IGNORE_CASE).find(s)?.groupValues?.getOrNull(1)?.toIntOrNull()

        val reqNorm = normalize(requestedTitle)
        val candNorm = normalize(candidateTitle)
        if (reqNorm.isBlank() || candNorm.isBlank()) return false
        if (reqNorm == candNorm) return true

        val reqSeason = extractSeasonNum(requestedTitle)
        val candSeason = extractSeasonNum(candidateTitle)
        if (reqSeason != null && candSeason != null && reqSeason != candSeason) return false

        val spinOffMarkers = listOf("movie", "film", "ova", "ona", "special", "live action", "recap")
        for (marker in spinOffMarkers) {
            val reqHas = reqNorm.contains(marker)
            val candHas = candNorm.contains(marker)
            if (candHas && !reqHas) return false
        }

        val reqTokens = reqNorm.split(" ").filter { it.length >= 2 }.toSet()
        val candTokens = candNorm.split(" ").filter { it.length >= 2 }.toSet()
        if (reqTokens.isEmpty() || candTokens.isEmpty()) return false
        val overlap = reqTokens.intersect(candTokens).size
        val ratio = overlap.toDouble() / reqTokens.size.toDouble()
        return ratio >= 0.75
    }

    private suspend fun fetchSeasonsById(seriesId: Int): List<Season> = when {
        com.himeeve.app.providers.SamehadakuAdapter.ownsId(seriesId) ->
            com.himeeve.app.providers.SamehadakuAdapter.getSeasons(seriesId)
        com.himeeve.app.providers.AnoboyAdapter.ownsId(seriesId) ->
            com.himeeve.app.providers.AnoboyAdapter.getSeasons(seriesId)
        com.himeeve.app.providers.VidPrimeAdapter.ownsId(seriesId) ->
            com.himeeve.app.providers.VidPrimeAdapter.getSeasons(seriesId)
        com.himeeve.app.providers.AnirakuAdapter.ownsId(seriesId) ->
            com.himeeve.app.providers.AnirakuAdapter.getSeasons(seriesId)
        com.himeeve.app.providers.DonghuaAdapter.ownsId(seriesId) ->
            com.himeeve.app.providers.DonghuaAdapter.getSeasons(seriesId)
        com.himeeve.app.providers.NimegamiWinbuAdapter.ownsId(seriesId) ->
            com.himeeve.app.providers.NimegamiWinbuAdapter.getSeasons(seriesId)
        com.himeeve.app.providers.PlutoVodAdapter.ownsId(seriesId) ->
            com.himeeve.app.providers.PlutoVodAdapter.getSeasons(seriesId)
        com.himeeve.app.providers.DonghubAnimekompiAdapter.ownsId(seriesId) ->
            com.himeeve.app.providers.DonghubAnimekompiAdapter.getSeasons(seriesId)
        com.himeeve.app.providers.OploverzAdapter.ownsId(seriesId) ->
            com.himeeve.app.providers.OploverzAdapter.getSeasons(seriesId)
        seriesId >= 3_000_000 && seriesId < 4_000_000 -> fetchTvMazeSeasons(seriesId - 3_000_000)
        seriesId >= 2_000_000 && seriesId < 3_000_000 -> fetchAniListEpisodes(seriesId - 2_000_000)
        seriesId >= 4_000_000 -> fetchKitsuEpisodes(seriesId - 4_000_000)
        else -> imdbIdFor(seriesId)?.let { fetchCinemetaSeriesSeasons(it) } ?: emptyList()
    }

    private suspend fun recoverSeasonsByTitle(seriesId: Int, title: String): List<Season> {
        val candidates = com.himeeve.app.providers.ProviderManager.searchAll(title)
        val ordered = buildList {
            candidates.firstOrNull { it.id == seriesId }?.let { add(it) }
            addAll(
                candidates.filter {
                    it.id != seriesId && it.type == "serie" && isStrictTitleMatch(title, it.title)
                }
            )
        }
        for (match in ordered.take(4)) {
            val seasons = runCatching { fetchSeasonsById(match.id) }.getOrDefault(emptyList())
            if (seasons.isNotEmpty()) return seasons
        }
        return emptyList()
    }

    private suspend fun fetchTvMazeSeasons(showId: Int): List<Season> {
        val raw = executeRequest("$TVMAZE_BASE/shows/$showId/episodes")
        val arr = JSONArray(raw)
        val grouped = linkedMapOf<Int, MutableList<Episode>>()
        for (i in 0 until arr.length()) {
            val ep = arr.optJSONObject(i) ?: continue
            val sNum = ep.optInt("season", 1)
            val eNum = ep.optInt("number", i + 1)
            val list = grouped.getOrPut(sNum) { mutableListOf() }
            list.add(
                Episode(
                    id = ep.optInt("id", i + 1),
                    title = "Ep $eNum · ${ep.optString("name", "Episode $eNum")}",
                    description = ep.optString("summary", "").replace(Regex("<[^>]+>"), "").trim(),
                    duration = ep.optInt("runtime", 0).takeIf { it > 0 }?.let { "$it min" },
                    image = ep.optJSONObject("image")?.optString("medium", "").orEmpty(),
                    sources = ep.optString("url").takeIf { it.isNotBlank() }?.let {
                        listOf(Source(id = ep.optInt("id", i + 1), quality = "Info", type = "external", url = it))
                    }.orEmpty()
                )
            )
        }
        return grouped.map { (num, eps) -> Season(id = num, title = "Season $num", episodes = eps) }
    }

    private suspend fun fetchAniListEpisodes(mediaId: Int): List<Season> {
        val body = JSONObject().put(
            "query",
            """query(${'$'}id:Int){Media(id:${'$'}id,type:ANIME){episodes streamingEpisodes{title url thumbnail}}}"""
        ).put("variables", JSONObject().put("id", mediaId)).toString()
        val raw = postJson(ANILIST_GRAPHQL, body)
        val media = JSONObject(raw).optJSONObject("data")?.optJSONObject("Media") ?: return emptyList()
        val streamEps = media.optJSONArray("streamingEpisodes")
        val episodes = mutableListOf<Episode>()
        if (streamEps != null && streamEps.length() > 0) {
            for (i in 0 until streamEps.length()) {
                val ep = streamEps.optJSONObject(i) ?: continue
                val url = ep.optString("url", "")
                episodes.add(
                    Episode(
                        id = i + 1,
                        title = ep.optString("title", "Episode ${i + 1}"),
                        image = ep.optString("thumbnail", ""),
                        sources = if (url.isNotBlank()) listOf(Source(i + 1, "Official", "external", url)) else emptyList()
                    )
                )
            }
        } else {
            val count = media.optInt("episodes", 0).coerceAtMost(50)
            for (i in 1..count) {
                episodes.add(Episode(id = i, title = "Episode $i"))
            }
        }
        return if (episodes.isEmpty()) emptyList() else listOf(Season(id = 1, title = "Episodes", episodes = episodes))
    }

    private suspend fun fetchKitsuEpisodes(animeId: Int): List<Season> {
        val raw = executeRequest("$KITSU_BASE/anime/$animeId/episodes?page[limit]=20&sort=number") { url ->
            okhttp3.Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.api+json")
                .build()
        }
        val arr = JSONObject(raw).optJSONArray("data") ?: return emptyList()
        val episodes = mutableListOf<Episode>()
        for (i in 0 until arr.length()) {
            val it = arr.optJSONObject(i) ?: continue
            val attr = it.optJSONObject("attributes") ?: continue
            val num = attr.optInt("number", i + 1)
            episodes.add(
                Episode(
                    id = num,
                    title = "Ep $num · ${attr.optString("canonicalTitle", "Episode $num")}",
                    description = attr.optString("synopsis", ""),
                    image = attr.optJSONObject("thumbnail")?.optString("original", "").orEmpty()
                )
            )
        }
        return if (episodes.isEmpty()) emptyList() else listOf(Season(id = 1, title = "Episodes", episodes = episodes))
    }

    private suspend fun fetchCinemetaSeriesSeasons(imdbId: String): List<Season> {
        val raw = executeRequest("$CINEMETA_BASE/meta/series/$imdbId.json")
        val videos = JSONObject(raw).optJSONObject("meta")?.optJSONArray("videos") ?: return emptyList()
        val grouped = linkedMapOf<Int, MutableList<Episode>>()
        for (i in 0 until videos.length()) {
            val v = videos.optJSONObject(i) ?: continue
            val sNum = v.optInt("season", 1)
            val eNum = v.optInt("episode", v.optInt("number", i + 1))
            val list = grouped.getOrPut(sNum) { mutableListOf() }
            list.add(
                Episode(
                    id = i + 1,
                    title = "Ep $eNum · ${v.optString("name", v.optString("title", "Episode $eNum"))}",
                    description = v.optString("overview", ""),
                    image = v.optString("thumbnail", "")
                )
            )
        }
        return grouped.entries.sortedBy { it.key }.map { (num, eps) ->
            Season(id = num, title = if (num == 0) "Specials" else "Season $num", episodes = eps)
        }
    }

    companion object {
        private val DIRECT_VIDEO_REGEX = Regex("\\.(m3u8|mp4|mpd|webm)(\\?.*)?$", RegexOption.IGNORE_CASE)
        // Signed HLS playlists served by a CDN path that has no .m3u8 extension
        // (e.g. https://img1.hscow.com/hls/240845052/720/index_287.m3u8?...)
        private val SIGNED_HLS_REGEX = Regex("/hls/[^?#]+\\?.*(?:Expires|Signature|KeyName)=", RegexOption.IGNORE_CASE)
        // DASH MPD wrapper that carries the CDN cookie in a base64 blob.
        private val DASH_BLOB_REGEX = Regex("dash-mpd\\?blob=", RegexOption.IGNORE_CASE)
        private val PIXELDRAIN_FILE_REGEX = Regex("^https://pixeldrain\\.com/api/file/[a-zA-Z0-9]+", RegexOption.IGNORE_CASE)
        private val GOOGLEVIDEO_REGEX = Regex("^https://[^/]+\\.googlevideo\\.com/videoplayback", RegexOption.IGNORE_CASE)
        private val VKUSER_REGEX = Regex("^https://[^/]+\\.vkuser\\.net/", RegexOption.IGNORE_CASE)
        private val imdbIdCache = java.util.concurrent.ConcurrentHashMap<Int, String>()

        fun registerImdbId(numericId: Int, imdbId: String?) {
            if (numericId > 0 && !imdbId.isNullOrBlank() && imdbId.startsWith("tt")) {
                imdbIdCache[numericId] = imdbId
            }
        }

        fun imdbIdFor(numericId: Int): String? = imdbIdCache[numericId]

        /**
         * Returns true only for direct media stream URLs playable by ExoPlayer.
         * External web pages (TVMaze info, Crunchyroll links, etc.) return false.
         */
        fun isDirectPlayableVideoUrl(url: String?): Boolean {
            if (url.isNullOrBlank()) return false
            if (url.contains("archive.org", ignoreCase = true)) return false
            val isHttp = url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)
            if (!isHttp) return false
            return DIRECT_VIDEO_REGEX.containsMatchIn(url) ||
                SIGNED_HLS_REGEX.containsMatchIn(url) ||
                DASH_BLOB_REGEX.containsMatchIn(url) ||
                PIXELDRAIN_FILE_REGEX.containsMatchIn(url) ||
                GOOGLEVIDEO_REGEX.containsMatchIn(url) ||
                VKUSER_REGEX.containsMatchIn(url)
        }
    }
}
