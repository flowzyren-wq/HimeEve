package com.himeeve.app.providers

import com.himeeve.app.models.Episode
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Season
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import com.himeeve.app.repository.SeasonsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Dual-source Indonesian Anime, Film & Tokusatsu adapter:
 * 1) Nimegami (`sankavollerei.web.id/anime/nimegami` -> `direct-stor.berkasdrive.com` verified MP4)
 * 2) Winbu (`sankavollerei.web.id/anime/winbu` + `winbu.org/wp-admin/admin-ajax.php` Blogspot + Pixeldrain)
 *
 * Strictly enforces pre-verified streams on search and detail resolution.
 */
object NimegamiWinbuAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "nimegami_winbu"

    private const val ID_MIN = 21_000_000
    private const val ID_MAX = 21_999_999
    private const val SANKA_BASE = "https://www.sankavollerei.web.id/anime"

    // Value format: "ng:<slug>" | "wb_anime:<id>" | "wb_film:<id>"
    private val itemKeyCache = ConcurrentHashMap<Int, String>()
    // Value format: "ng_url:<berkasUrl>" | "wb_ep:<epId>"
    private val epKeyCache = ConcurrentHashMap<Int, String>()
    private val sourcesCache = ConcurrentHashMap<Int, List<Source>>()
    private val searchCache = com.himeeve.app.network.HimeEveHttpClient.TtlCache<String, List<Movie>>(24, 180_000L)

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    override suspend fun fetchCatalog(config: ProviderConfig, page: Int, category: String): List<Movie> =
        withContext(Dispatchers.IO) {
            when (category.lowercase()) {
                "film" -> fetchWinbuFilms(page)
                "tokusatsu" -> fetchNimegamiTokusatsu()
                "anime" -> fetchNimegamiHome() + fetchWinbuAnime(page)
                else -> fetchWinbuFilms(page) + fetchNimegamiHome()
            }.distinctBy { it.id }
        }

    suspend fun fetchWinbuFilms(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        val p = page + 1
        val rawList = runCatching {
            val raw = executeRequestFast("$SANKA_BASE/winbu/film?page=$p")
            val arr = JSONObject(raw).optJSONArray("data") ?: JSONArray()
            mapWinbuList(arr, defaultType = "movie", isFilm = true).take(8)
        }.getOrDefault(emptyList())
        filterPlayable(rawList)
    }

    suspend fun fetchWinbuAnime(page: Int = 0): List<Movie> = withContext(Dispatchers.IO) {
        if (page > 0) return@withContext emptyList()
        val rawList = runCatching {
            val raw = executeRequestFast("$SANKA_BASE/winbu/home")
            val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
            val arr = data.optJSONArray("latest_anime") ?: JSONArray()
            mapWinbuList(arr, defaultType = "serie", isFilm = false).take(8)
        }.getOrDefault(emptyList())
        filterPlayable(rawList)
    }

    suspend fun fetchNimegamiHome(): List<Movie> = withContext(Dispatchers.IO) {
        val rawList = runCatching {
            val raw = executeRequestFast("$SANKA_BASE/nimegami/home")
            val arr = JSONObject(raw).optJSONArray("anime_list") ?: JSONArray()
            mapNimegamiList(arr, isTokuForce = false).take(8)
        }.getOrDefault(emptyList())
        filterPlayable(rawList)
    }

    suspend fun fetchNimegamiTokusatsu(): List<Movie> = withContext(Dispatchers.IO) {
        val rawList = coroutineScope {
            listOf("ultraman", "kamen rider", "godzilla").map { q ->
                async {
                    runCatching {
                        val enc = URLEncoder.encode(q, StandardCharsets.UTF_8.toString()).replace("+", "%20")
                        val raw = executeRequestFast("$SANKA_BASE/nimegami/search/$enc")
                        val arr = JSONObject(raw).optJSONArray("anime_list") ?: JSONArray()
                        mapNimegamiList(arr, isTokuForce = true)
                    }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten().distinctBy { it.id }
        }
        filterPlayable(rawList.take(8))
    }

    private suspend fun filterPlayable(candidates: List<Movie>): List<Movie> = coroutineScope {
        candidates.map { item ->
            async {
                val resolved = withTimeoutOrNull(4_500L) {
                    runCatching { resolveSources(item.id) }.getOrDefault(emptyList())
                }.orEmpty()
                if (resolved.isNotEmpty()) {
                    item.copy(sources = resolved, hasPlayableStream = true, streamHealth = "active")
                } else null
            }
        }.awaitAll().filterNotNull()
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> = search(query)

    suspend fun search(query: String): List<Movie> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val cacheKey = clean.lowercase()
        searchCache.get(cacheKey)?.let { return@withContext it }

        val lower = clean.lowercase()
        val queries = linkedSetOf(clean)
        if (lower.contains("kimi no nawa") || lower.contains("your name")) {
            queries.add("kimi no na wa")
        } else if (lower.contains("kimi no na wa")) {
            queries.add("kimi no nawa")
        }
        val enc = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString()).replace("+", "%20")

        val nimeDef = async {
            coroutineScope {
                queries.map { q ->
                    async {
                        withTimeoutOrNull(3_000L) {
                            val qEnc = URLEncoder.encode(q, StandardCharsets.UTF_8.toString()).replace("+", "%20")
                            runCatching {
                                val raw = executeRequestFast("$SANKA_BASE/nimegami/search/$qEnc")
                                mapNimegamiList(JSONObject(raw).optJSONArray("anime_list") ?: JSONArray(), false)
                            }.getOrDefault(emptyList())
                        }.orEmpty()
                    }
                }.awaitAll().flatten().distinctBy { it.id }
            }
        }
        val winbuDef = async {
            withTimeoutOrNull(3_000L) {
                runCatching {
                    val raw = executeRequestFast("$SANKA_BASE/winbu/search?q=$enc")
                    val arr = JSONObject(raw).optJSONArray("results") ?: JSONArray()
                    mapWinbuList(arr, defaultType = "serie", isFilm = false)
                }.getOrDefault(emptyList())
            }.orEmpty()
        }

        val candidates = (nimeDef.await().take(4) + winbuDef.await().take(4)).distinctBy { it.id }.take(5)
        val verified = coroutineScope {
            candidates.map { item ->
                async {
                    val resolved = withTimeoutOrNull(2_800L) {
                        runCatching { resolveSources(item.id) }.getOrDefault(emptyList())
                    }.orEmpty()
                    if (resolved.isNotEmpty()) {
                        item.copy(sources = resolved, hasPlayableStream = true, streamHealth = "active")
                    } else null
                }
            }.awaitAll().filterNotNull()
        }
        if (verified.isNotEmpty()) searchCache.put(cacheKey, verified)
        verified
    }

    private fun mapNimegamiList(arr: JSONArray, isTokuForce: Boolean): List<Movie> {
        val out = mutableListOf<Movie>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val slug = obj.optString("slug", "").trim().trimStart('/').ifBlank { continue }
            val rawTitle = obj.optString("title", slug).trim()
            val title = rawTitle.replace("-", " ").replace(Regex("\\bsub indo\\b", RegexOption.IGNORE_CASE), "").replace(Regex("\\s+"), " ").trim()
            val poster = obj.optString("poster", "").trim()
            val numId = ID_MIN + (abs("ng:$slug".hashCode()) % 450_000)
            itemKeyCache[numId] = "ng:$slug"
            val isToku = isTokuForce || isTokusatsuTitle(title)
            out.add(
                Movie(
                    id = numId,
                    type = if (title.contains("movie", ignoreCase = true) || title.contains("film", ignoreCase = true)) "movie" else "serie",
                    title = title,
                    description = "Nimegami Sub Indo (Direct Berkasdrive MP4).",
                    image = poster,
                    cover = poster,
                    genres = when {
                        isToku -> listOf(Genre(102, "Tokusatsu"))
                        com.himeeve.app.utils.StreamingContentFilter.isDonghuaTitle(title) -> listOf(Genre(104, "Donghua"))
                        else -> listOf(Genre(101, "Anime"))
                    },
                    status = "Nimegami Sub Indo",
                    hasPlayableStream = true,
                    streamHealth = "active"
                )
            )
        }
        return out
    }

    private fun mapWinbuList(arr: JSONArray, defaultType: String, isFilm: Boolean): List<Movie> {
        val out = mutableListOf<Movie>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val wid = obj.optString("id", "").trim().ifBlank { continue }
            val title = obj.optString("title", "").trim().ifBlank { continue }
            val rawType = obj.optString("type", "").lowercase()
            val filmEntry = isFilm || rawType == "film" || rawType == "movie"
            val kind = if (filmEntry) "wb_film" else "wb_anime"
            val numId = ID_MIN + (abs("$kind:$wid".hashCode()) % 450_000)
            itemKeyCache[numId] = "$kind:$wid"
            val poster = obj.optString("image", "").trim()
            val genres = when {
                isTokusatsuTitle(title) -> listOf(Genre(102, "Tokusatsu"))
                com.himeeve.app.utils.StreamingContentFilter.isDonghuaTitle(title) -> listOf(Genre(104, "Donghua"))
                filmEntry -> listOf(Genre(103, "Film"))
                else -> listOf(Genre(101, "Anime"))
            }
            out.add(
                Movie(
                    id = numId,
                    type = if (filmEntry) "movie" else defaultType,
                    title = title,
                    description = "Winbu Sub Indo.",
                    image = poster,
                    cover = poster,
                    genres = genres,
                    status = "Winbu Sub Indo",
                    hasPlayableStream = true,
                    streamHealth = "active"
                )
            )
        }
        return out
    }

    suspend fun getSeasons(numericId: Int): List<Season> = withContext(Dispatchers.IO) {
        val key = itemKeyCache[numericId] ?: return@withContext emptyList()
        if (key.startsWith("ng:")) {
            val slug = key.removePrefix("ng:")
            return@withContext runCatching {
                val raw = executeRequestFast("$SANKA_BASE/nimegami/detail/$slug")
                val root = JSONObject(raw)
                val poster = root.optJSONObject("detail")?.optString("poster", "").orEmpty()
                val sbe = root.optJSONObject("streams_by_episode") ?: return@runCatching emptyList()
                val rawEps = mutableListOf<Pair<Double, Episode>>()
                val keys = sbe.keys()
                while (keys.hasNext()) {
                    val label = keys.next()
                    if (label.contains("batch", ignoreCase = true)) continue
                    val arr = sbe.optJSONArray(label) ?: continue
                    var targetUrl = ""
                    var bestScore = -1
                    for (j in 0 until arr.length()) {
                        val srv = arr.optJSONObject(j) ?: continue
                        val sName = srv.optString("name", "")
                        val sRes = srv.optString("resolution", "")
                        val sUrl = srv.optString("url", "")
                        if (!sUrl.startsWith("http")) continue
                        val resScore = when {
                            sRes.contains("720") -> 30
                            sRes.contains("480") -> 20
                            else -> 10
                        }
                        val hostScore = when {
                            sName.contains("berkasdrive", ignoreCase = true) -> 5
                            sUrl.contains("pixeldrain.com", ignoreCase = true) -> 4
                            else -> 0
                        }
                        if (hostScore > 0 && resScore + hostScore > bestScore) {
                            bestScore = resScore + hostScore
                            targetUrl = sUrl
                        }
                    }
                    if (targetUrl.isBlank() && arr.length() > 0) {
                        targetUrl = arr.optJSONObject(0)?.optString("url", "").orEmpty()
                    }
                    if (!targetUrl.startsWith("http")) continue
                    val epNum = ID_MIN + 500_000 + (abs("ng_ep:$slug:$label".hashCode()) % 450_000)
                    epKeyCache[epNum] = "ng_url:$targetUrl"
                    val sortKey = Regex("""(?:episode|eps?\.?)\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                        .find(label)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        ?: Regex("""\b(\d+(?:\.\d+)?)\b""").find(label)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        ?: Double.MAX_VALUE
                    rawEps.add(sortKey to Episode(id = epNum, title = label, image = poster, sources = emptyList()))
                }
                if (rawEps.isEmpty()) return@runCatching emptyList()
                val sorted = rawEps
                    .distinctBy { it.second.id }
                    .sortedWith(compareBy<Pair<Double, Episode>> { it.first }.thenBy { it.second.id })
                    .map { it.second }
                val firstResolved = withTimeoutOrNull(4_000L) { resolveEpisode(sorted.first().id) }.orEmpty()
                val updated = sorted.mapIndexed { idx, ep ->
                    if (idx == 0 && firstResolved.isNotEmpty()) ep.copy(sources = firstResolved) else ep
                }
                listOf(Season(1, "Episodes (Nimegami)", updated))
            }.getOrDefault(emptyList())
        }

        if (key.startsWith("wb_anime:")) {
            val wid = key.removePrefix("wb_anime:")
            return@withContext runCatching {
                val raw = executeRequestFast("$SANKA_BASE/winbu/anime/$wid")
                val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
                val poster = data.optString("image", "")
                val epArr = data.optJSONArray("episodes") ?: return@runCatching emptyList()
                val rawEps = mutableListOf<Pair<Double, Episode>>()
                for (i in epArr.length() - 1 downTo 0) {
                    val ep = epArr.optJSONObject(i) ?: continue
                    val eid = ep.optString("id", ep.optString("slug", "")).trim().ifBlank { continue }
                    val epNum = ID_MIN + 500_000 + (abs("wb_ep:$eid".hashCode()) % 450_000)
                    epKeyCache[epNum] = "wb_ep:$eid"
                    val title = ep.optString("title", "Episode ${rawEps.size + 1}").trim()
                    val sortKey = Regex("""(?:episode|eps?\.?)\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                        .find(title)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        ?: (rawEps.size + 1).toDouble()
                    rawEps.add(sortKey to Episode(id = epNum, title = title, image = poster, sources = emptyList()))
                }
                if (rawEps.isEmpty()) return@runCatching emptyList()
                val sorted = rawEps
                    .distinctBy { it.second.id }
                    .sortedWith(compareBy<Pair<Double, Episode>> { it.first }.thenBy { it.second.id })
                    .map { it.second }
                val firstResolved = withTimeoutOrNull(4_000L) { resolveEpisode(sorted.first().id) }.orEmpty()
                val updated = sorted.mapIndexed { idx, ep ->
                    if (idx == 0 && firstResolved.isNotEmpty()) ep.copy(sources = firstResolved) else ep
                }
                listOf(Season(1, "Episodes (Winbu)", updated))
            }.getOrDefault(emptyList())
        }
        emptyList()
    }

    override suspend fun resolveSources(numericId: Int): List<Source> = withContext(Dispatchers.IO) {
        sourcesCache[numericId]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        if (epKeyCache.containsKey(numericId)) return@withContext resolveEpisode(numericId)
        val key = itemKeyCache[numericId] ?: return@withContext emptyList()
        val found = when {
            key.startsWith("ng:") -> resolveNimegamiFirst(key.removePrefix("ng:"))
            key.startsWith("wb_film:") -> resolveWinbuFilm(key.removePrefix("wb_film:"))
            key.startsWith("wb_anime:") -> resolveWinbuAnimeFirst(key.removePrefix("wb_anime:"))
            else -> emptyList()
        }
        if (found.isNotEmpty()) sourcesCache[numericId] = found
        found
    }

    private suspend fun resolveNimegamiFirst(slug: String): List<Source> = runCatching {
        val raw = executeRequestFast("$SANKA_BASE/nimegami/detail/$slug")
        val sbe = JSONObject(raw).optJSONObject("streams_by_episode") ?: return@runCatching emptyList()
        val keys = sbe.keys()
        val cands = mutableListOf<Pair<Int, String>>()
        while (keys.hasNext()) {
            val label = keys.next()
            if (label.contains("batch", ignoreCase = true)) continue
            val arr = sbe.optJSONArray(label) ?: continue
            for (j in 0 until arr.length()) {
                val srv = arr.optJSONObject(j) ?: continue
                val url = srv.optString("url", "")
                val res = srv.optString("resolution", "")
                val score = when {
                    res.contains("720") -> 30
                    res.contains("480") -> 20
                    else -> 10
                } + when {
                    url.contains("nimegami.id") && url.contains("/streaming/") && !url.contains("/batch/") -> 5
                    url.contains("pixeldrain.com", ignoreCase = true) -> 4
                    else -> -100
                }
                if (score > 0) cands.add(score to url)
            }
            if (cands.isNotEmpty()) break
        }
        coroutineScope {
            cands.sortedByDescending { it.first }.take(2).map { (_, url) ->
                async { withTimeoutOrNull(2_600L) { resolveNimegamiStreamPage(url) }.orEmpty() }
            }.awaitAll().flatten().distinctBy { it.url }.mapIndexed { idx, s -> s.copy(id = idx + 1) }
        }
    }.getOrDefault(emptyList())

    private suspend fun resolveWinbuFilm(wid: String): List<Source> = runCatching {
        val raw = executeRequestFast("$SANKA_BASE/winbu/film/$wid")
        val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
        extractWinbuPayloadSources(data)
    }.getOrDefault(emptyList())

    private suspend fun resolveWinbuAnimeFirst(wid: String): List<Source> = runCatching {
        val raw = executeRequestFast("$SANKA_BASE/winbu/anime/$wid")
        val data = JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList()
        val eps = data.optJSONArray("episodes") ?: return@runCatching emptyList()
        if (eps.length() == 0) return@runCatching emptyList()
        val firstEp = eps.optJSONObject(eps.length() - 1)?.optString("id", "").orEmpty()
        if (firstEp.isBlank()) return@runCatching emptyList()
        val epRaw = executeRequestFast("$SANKA_BASE/winbu/episode/$firstEp")
        extractWinbuPayloadSources(JSONObject(epRaw).optJSONObject("data") ?: return@runCatching emptyList())
    }.getOrDefault(emptyList())

    private suspend fun resolveEpisode(epNumericId: Int): List<Source> {
        sourcesCache[epNumericId]?.takeIf { it.isNotEmpty() }?.let { return it }
        val key = epKeyCache[epNumericId] ?: return emptyList()
        val found = when {
            key.startsWith("ng_url:") -> resolveNimegamiStreamPage(key.removePrefix("ng_url:"))
            key.startsWith("wb_ep:") -> runCatching {
                val raw = executeRequestFast("$SANKA_BASE/winbu/episode/${key.removePrefix("wb_ep:")}")
                extractWinbuPayloadSources(JSONObject(raw).optJSONObject("data") ?: return@runCatching emptyList())
            }.getOrDefault(emptyList())
            else -> emptyList()
        }
        if (found.isNotEmpty()) sourcesCache[epNumericId] = found
        return found
    }

    private suspend fun resolveNimegamiStreamPage(streamPageUrl: String): List<Source> = runCatching {
        if (streamPageUrl.contains("pixeldrain.com", ignoreCase = true)) {
            val id = Regex("""pixeldrain\.com/(?:u|api/file)/([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)
                .find(streamPageUrl)?.groupValues?.getOrNull(1)
            if (!id.isNullOrBlank()) {
                val apiUrl = "https://pixeldrain.com/api/file/$id"
                if (checkHead200(apiUrl)) {
                    return@runCatching listOf(Source(1, "Nimegami Pixeldrain", "mp4", apiUrl))
                }
            }
            return@runCatching emptyList()
        }
        val req = Request.Builder().url(streamPageUrl)
            .header("User-Agent", "Mozilla/5.0")
            .header("Referer", "https://nimegami.id/")
            .build()
        val html = fastClient.newCall(req).execute().use { res -> if (res.isSuccessful) res.body?.string().orEmpty() else "" }
        val matches = Regex("""https?://direct-stor\.berkasdrive\.com[^\s"'<>\\]+\.mp4[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
            .findAll(html).map { it.value }.distinct().take(3).toList()
        coroutineScope {
            matches.mapIndexed { idx, mp4 ->
                async {
                    withTimeoutOrNull(2_200L) {
                        if (SeasonsRepository.isDirectPlayableVideoUrl(mp4) && checkHead200(mp4, referer = "https://nimegami.id/")) {
                            val q = when {
                                mp4.contains("1080p") -> "1080p"
                                mp4.contains("720p") -> "720p"
                                else -> "480p"
                            }
                            Source(idx + 1, "Berkasdrive $q", "mp4", mp4)
                        } else null
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }.getOrDefault(emptyList())

    private suspend fun extractWinbuPayloadSources(data: JSONObject): List<Source> {
        val pdrainCandidates = mutableListOf<Pair<String, String>>()
        val dlArr = data.optJSONArray("downloads")
        if (dlArr != null) {
            for (i in 0 until dlArr.length()) {
                val group = dlArr.optJSONObject(i) ?: continue
                val resLabel = group.optString("resolution", "720p").trim()
                val links = group.optJSONArray("links") ?: continue
                for (j in 0 until links.length()) {
                    val lk = links.optJSONObject(j) ?: continue
                    val srvName = lk.optString("server", "").lowercase()
                    val href = lk.optString("url", "").trim()
                    if (srvName.contains("pixeldrain") || href.contains("pixeldrain.com")) {
                        val id = Regex("""pixeldrain\.com/(?:u|api/file)/([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)
                            .find(href)?.groupValues?.getOrNull(1)
                        if (!id.isNullOrBlank()) {
                            val apiUrl = "https://pixeldrain.com/api/file/$id"
                            if (pdrainCandidates.none { it.second == apiUrl }) {
                                pdrainCandidates.add(resLabel to apiUrl)
                            }
                        }
                    }
                }
            }
        }
        val verifiedPdrain = coroutineScope {
            pdrainCandidates.take(3).mapIndexed { idx, (resLabel, apiUrl) ->
                async {
                    withTimeoutOrNull(2_200L) {
                        if (checkHead200(apiUrl)) Source(idx + 1, "Winbu Pixeldrain $resLabel", "mp4", apiUrl) else null
                    }
                }
            }.awaitAll().filterNotNull()
        }
        if (verifiedPdrain.isNotEmpty()) return verifiedPdrain

        // Fallback: Winbu AJAX Blogger embed -> googlevideo
        val streamOptions = data.optJSONObject("stream_options")
        val blogPostTargets = mutableListOf<Triple<String, String, String>>()
        if (streamOptions != null) {
            val optKeys = streamOptions.keys()
            while (optKeys.hasNext()) {
                val k = optKeys.next()
                val arr = streamOptions.optJSONArray(k) ?: continue
                for (i in 0 until arr.length()) {
                    val opt = arr.optJSONObject(i) ?: continue
                    if (opt.optString("server", "").contains("blogspot", ignoreCase = true)) {
                        blogPostTargets.add(Triple(opt.optString("post"), opt.optString("nume"), opt.optString("type", "schtml")))
                    }
                }
            }
        }
        val streamsArr = data.optJSONArray("streams")
        if (streamsArr != null) {
            for (i in 0 until streamsArr.length()) {
                val opt = streamsArr.optJSONObject(i) ?: continue
                if (opt.optString("server", "").contains("blogspot", ignoreCase = true)) {
                    val dt = opt.optJSONObject("data") ?: continue
                    blogPostTargets.add(Triple(dt.optString("post"), dt.optString("nume"), dt.optString("type", "schtml")))
                }
            }
        }
        return coroutineScope {
            blogPostTargets.take(2).mapIndexed { idx, (post, nume, stype) ->
                async {
                    withTimeoutOrNull(2_500L) {
                        if (post.isBlank() || nume.isBlank()) return@withTimeoutOrNull null
                        val gv = resolveWinbuBlogspot(post, nume, stype) ?: return@withTimeoutOrNull null
                        if (SeasonsRepository.isDirectPlayableVideoUrl(gv) && checkHead200(gv)) {
                            Source(idx + 1, "Winbu Stream", "mp4", gv)
                        } else null
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    private fun resolveWinbuBlogspot(post: String, nume: String, stype: String): String? = runCatching {
        val body = FormBody.Builder()
            .add("action", "player_ajax")
            .add("post", post)
            .add("nume", nume)
            .add("type", stype)
            .build()
        val req = Request.Builder()
            .url("https://winbu.org/wp-admin/admin-ajax.php")
            .post(body)
            .header("User-Agent", "Mozilla/5.0")
            .header("Referer", "https://winbu.org/")
            .build()
        val ajaxHtml = fastClient.newCall(req).execute().use { res -> if (res.isSuccessful) res.body?.string().orEmpty() else "" }
        val iframeUrl = Regex("""src="(https://www\.blogger\.com/video\.g\?[^"]+)"""", RegexOption.IGNORE_CASE)
            .find(ajaxHtml)?.groupValues?.getOrNull(1)?.replace("&amp;", "&") ?: return@runCatching null
        val bReq = Request.Builder().url(iframeUrl).header("User-Agent", "Mozilla/5.0").build()
        val bHtml = fastClient.newCall(bReq).execute().use { res -> if (res.isSuccessful) res.body?.string().orEmpty() else "" }
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("\\u0026", "&")
            .replace("\\u003d", "=")
            .replace("\\/", "/")
        Regex("""https://[^"'\s\\]*googlevideo\.com/videoplayback[^"'\s\\]*""")
            .find(bHtml)?.value
    }.getOrNull()

    private fun checkHead200(url: String, referer: String? = null): Boolean = runCatching {
        val b = Request.Builder().url(url).head().header("User-Agent", "Mozilla/5.0")
        if (!referer.isNullOrBlank()) b.header("Referer", referer)
        fastClient.newCall(b.build()).execute().use { res -> res.code in 200..299 }
    }.getOrDefault(false)

    private fun isTokusatsuTitle(title: String): Boolean {
        val t = title.lowercase()
        return t.contains("kamen rider") || t.contains("ultraman") ||
            t.contains("super sentai") || t.contains("godzilla") ||
            t.contains("metal hero") || t.contains("garo") || t.contains("fuuto tantei")
    }
}
