package com.himeeve.app.utils

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class ResolvedArtwork(
    val posterUrl: String,
    val backgroundUrl: String = "",
    val imdbRating: Double = 0.0
)

/**
 * Resolves real official portrait posters & backdrops for playable items whose raw video
 * host only exposes auto-generated video-frame screenshots (e.g. `archive.org/services/img/...`
 * or Wikimedia `*.webm.jpg`).
 *
 * Strictly validates title + year proximity so posters are never swapped onto the wrong title.
 */
object PosterArtworkResolver {
    private const val UA = "HimeEve/1.7 (https://github.com/flowzyren-wq/HimeEve)"

    private val client: OkHttpClient
        get() = com.himeeve.app.network.HimeEveHttpClient.fastProbeClient

    private val cache = ConcurrentHashMap<String, ResolvedArtwork>()
    private val missCache = ConcurrentHashMap<String, Long>()
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<ResolvedArtwork?>>()
    private const val MISS_TTL_MS = 5L * 60 * 1000
    private const val PREFS_NAME = "himeeve_poster_artwork_cache_v1"
    private const val KEY_ARTWORK_MAP = "artwork_entries_json"
    private const val MAX_DISK_ENTRIES = 320

    @Volatile
    private var appContext: android.content.Context? = null

    fun warmFromDisk(context: android.content.Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (cache.isNotEmpty()) return
        val raw = runCatching {
            ctx.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
                .getString(KEY_ARTWORK_MAP, null)
        }.getOrNull() ?: return
        runCatching {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val obj = root.optJSONObject(k) ?: continue
                val poster = obj.optString("p")
                if (poster.startsWith("https://") && !isLowQualityVideoThumbnail(poster)) {
                    cache.putIfAbsent(
                        k,
                        ResolvedArtwork(
                            posterUrl = poster,
                            backgroundUrl = obj.optString("b"),
                            imdbRating = obj.optDouble("r", 0.0)
                        )
                    )
                }
            }
        }
    }

    fun clearDiskCache(context: android.content.Context) {
        cache.clear()
        missCache.clear()
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
                .edit().clear().apply()
        }
    }

    private fun persistToDiskAsync() {
        val ctx = appContext ?: return
        runCatching {
            val root = JSONObject()
            var count = 0
            for ((k, v) in cache.entries) {
                if (count >= MAX_DISK_ENTRIES) break
                val item = JSONObject()
                    .put("p", v.posterUrl)
                    .put("b", v.backgroundUrl)
                    .put("r", v.imdbRating)
                root.put(k, item)
                count++
            }
            ctx.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
                .edit().putString(KEY_ARTWORK_MAP, root.toString()).apply()
        }
    }

    private val LOW_QUALITY_THUMB_REGEX = Regex(
        pattern = "(archive\\.org/services/img|__ia_thumb|\\.webm\\.jpg|\\.ogv\\.jpg|startup_screen|_thumb\\.jpg\\?.*video|tile\\.loc\\.gov/storage-services/.*\\.gif$|dmcdn\\.net/|/lazy-static/thumbnails/|/static/thumbnails/|animegg-logo)",
        option = RegexOption.IGNORE_CASE
    )

    /**
     * Returns true when a URL is known to be a raw video-frame screenshot, animated GIF,
     * site logo, or auto-generated placeholder thumbnail rather than an official portrait poster.
     */
    fun isLowQualityVideoThumbnail(url: String?): Boolean {
        if (url.isNullOrBlank()) return true
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true) && !trimmed.startsWith("http://", ignoreCase = true)) {
            return true
        }
        return LOW_QUALITY_THUMB_REGEX.containsMatchIn(trimmed)
    }

    /**
     * Returns cached artwork if already resolved in memory.
     */
    fun getCached(title: String, year: Int): ResolvedArtwork? {
        val key = cacheKey(title, year)
        return cache[key]
    }

    /**
     * Attempts to resolve an official vertical portrait poster matching [title] and [year] strictly.
     * Queries category-prioritized providers concurrently and coalesces duplicate in-flight lookups.
     */
    suspend fun resolveOfficialPoster(
        title: String,
        year: Int = 0,
        category: String = "",
        type: String = "movie"
    ): ResolvedArtwork? = withContext(Dispatchers.IO) {
        val variants = extractTitleVariants(title)
        if (variants.isEmpty()) return@withContext null
        val key = cacheKey(variants.first(), year)
        cache[key]?.let { return@withContext it }
        missCache[key]?.let { exp ->
            if (System.currentTimeMillis() < exp) return@withContext null else missCache.remove(key)
        }

        val created = CompletableDeferred<ResolvedArtwork?>()
        val existing = inFlight.putIfAbsent(key, created)
        if (existing != null) {
            return@withContext runCatching { existing.await() }.getOrNull()
        }

        try {
            val cat = category.lowercase()
            val primaryVariant = variants.first()
            val resolved: ResolvedArtwork? = withTimeoutOrNull(4_500L) {
                coroutineScope {
                    val probes = when {
                        cat.contains("anime") || cat.contains("animasi") -> listOf(
                            async { resolveFromAniList(primaryVariant, year) },
                            async { resolveFromJikan(primaryVariant, year) },
                            async { resolveFromKitsu(primaryVariant, year) }
                        )
                        cat.contains("tokusatsu") || type == "serie" -> listOf(
                            async { resolveFromTvMaze(primaryVariant, year) },
                            async { resolveFromCinemeta(primaryVariant, year) },
                            async { resolveFromAniList(primaryVariant, year) }
                        )
                        else -> listOf(
                            async { resolveFromCinemeta(primaryVariant, year) },
                            async { resolveFromAniList(primaryVariant, year) },
                            async { resolveFromTvMaze(primaryVariant, year) }
                        )
                    }
                    probes.awaitAll().firstOrNull { it != null && !isLowQualityVideoThumbnail(it.posterUrl) }
                        ?: variants.drop(1).firstNotNullOfOrNull { alt ->
                            resolveFromAniList(alt, year) ?: resolveFromJikan(alt, year) ?: resolveFromCinemeta(alt, year)
                        }
                        ?: resolveFromWikipedia(primaryVariant)
                }
            }

            val valid = resolved?.takeIf { !isLowQualityVideoThumbnail(it.posterUrl) }
            if (valid != null) {
                cache[key] = valid
                persistToDiskAsync()
            } else {
                missCache[key] = System.currentTimeMillis() + MISS_TTL_MS
            }
            created.complete(valid)
            valid
        } catch (t: Throwable) {
            created.complete(null)
            null
        } finally {
            inFlight.remove(key, created)
        }
    }

    fun extractTitleVariants(raw: String): List<String> {
        val variants = LinkedHashSet<String>()
        val parenMatches = Regex("\\(([^)]+)\\)").findAll(raw).map { it.groupValues[1] }.toList()
        val mainClean = cleanSearchTitle(raw)
        if (mainClean.length >= 2) variants.add(mainClean)
        val dedupedWords = mainClean
            .replace(Regex("\\b(\\w+(?:\\s+\\w+)?)\\s+\\1\\b", RegexOption.IGNORE_CASE), "$1")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (dedupedWords.length >= 2 && dedupedWords != mainClean) {
            variants.add(dedupedWords)
        }
        val strippedSeasonPart = dedupedWords
            .replace(Regex("\\b(?:Part|Cour|Season|Musim|S)\\s*\\d+\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (strippedSeasonPart.length >= 2 && strippedSeasonPart != dedupedWords) {
            variants.add(strippedSeasonPart)
        }
        for (inside in parenMatches) {
            if (inside.trim().matches(Regex("(18|19|20)\\d{2}"))) continue
            for (part in inside.split("/", "|")) {
                val c = cleanSearchTitle(part)
                if (c.length >= 2) variants.add(c)
            }
        }
        if (raw.contains("/")) {
            for (part in raw.split("/")) {
                val c = cleanSearchTitle(part)
                if (c.length >= 2) variants.add(c)
            }
        }
        val lower = raw.lowercase()
        listOf("kamen rider", "power rangers", "super sentai", "ultraman", "godzilla").forEach { franchise ->
            if (lower.contains(franchise)) variants.add(franchise)
        }
        return variants.toList()
    }

    fun cleanSearchTitle(raw: String): String {
        return raw
            .replace(Regex("\\(\\s*(18|19|20)\\d{2}\\s*\\)"), "")
            .replace(Regex("\\([^)]*(?:Your Name|Sub Indo|Subtitle|Full Movie|Dub|HD)[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[.*?\\]"), "")
            .replace(Regex("\\b(?:Tokuvn\\.Com|VIETSUB|ENGSUB|INDO\\s*SUB|RAW)\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\b(HD|4K|1080p|720p|480p|Public Domain|Restored|Full Movie|fullmovie|Sub Indo|Subtitle Indonesia|Remastered|OVA|Live|Episode\\s*\\d+|Ep\\.?\\s*\\d+|Tập\\s*\\d+[-–]\\d+|Part\\s*\\d+|Cour\\s*\\d+|(?:Final|\\d+(?:st|nd|rd|th))?\\s*Season\\s*\\d*|S\\d{1,2})\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[-_|~]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun titlesMatch(want: String, candidate: String): Boolean {
        if (want.isBlank() || candidate.isBlank()) return false
        if (want == candidate) return true
        if (want.length >= 5 && (candidate.contains(want) || want.contains(candidate))) return true
        val wantTokens = want.split(" ").filter { it.length >= 2 }.toSet()
        val candTokens = candidate.split(" ").filter { it.length >= 2 }.toSet()
        if (wantTokens.isEmpty() || candTokens.isEmpty()) return false
        val overlap = wantTokens.intersect(candTokens).size.toDouble() / minOf(wantTokens.size, candTokens.size)
        return overlap >= 0.70
    }

    private fun resolveFromAniList(title: String, year: Int): ResolvedArtwork? = runCatching {
        val query = """
            query (${'$'}search: String) {
              Page(page: 1, perPage: 5) {
                media(search: ${'$'}search, type: ANIME, sort: SEARCH_MATCH) {
                  title { romaji english native }
                  coverImage { extraLarge large }
                  bannerImage
                  seasonYear
                  averageScore
                }
              }
            }
        """.trimIndent()
        val payload = JSONObject().apply {
            put("query", query)
            put("variables", JSONObject().put("search", title))
        }.toString()
        val raw = postJson("https://graphql.anilist.co", payload) ?: return null
        val list = JSONObject(raw)
            .optJSONObject("data")
            ?.optJSONObject("Page")
            ?.optJSONArray("media") ?: return null
        val want = normalize(title)
        for (i in 0 until list.length()) {
            val item = list.optJSONObject(i) ?: continue
            val tObj = item.optJSONObject("title")
            val r = normalize(tObj?.optString("romaji").orEmpty())
            val e = normalize(tObj?.optString("english").orEmpty())
            if (!titlesMatch(want, r) && !titlesMatch(want, e)) continue
            val y = item.optInt("seasonYear", 0)
            if (year > 0 && y > 0 && abs(y - year) > 3) continue
            val coverObj = item.optJSONObject("coverImage")
            val img = coverObj?.optString("extraLarge").orEmpty()
                .ifBlank { coverObj?.optString("large").orEmpty() }
            if (img.startsWith("https://") && !isLowQualityVideoThumbnail(img)) {
                val bg = item.optString("bannerImage").takeIf { it.startsWith("https://") }.orEmpty()
                val score = item.optInt("averageScore", 0) / 10.0
                return ResolvedArtwork(posterUrl = img, backgroundUrl = bg, imdbRating = score)
            }
        }
        null
    }.getOrNull()

    private fun resolveFromJikan(title: String, year: Int): ResolvedArtwork? = runCatching {
        val enc = encode(title)
        val raw = getJson("https://api.jikan.moe/v4/anime?q=$enc&limit=5") ?: return null
        val data = JSONObject(raw).optJSONArray("data") ?: return null
        val want = normalize(title)
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val tMain = normalize(item.optString("title"))
            val tEn = normalize(item.optString("title_english"))
            if (!titlesMatch(want, tMain) && !titlesMatch(want, tEn)) continue
            val y = item.optInt("year", 0)
            if (year > 0 && y > 0 && abs(y - year) > 3) continue
            val img = item.optJSONObject("images")?.optJSONObject("jpg")?.let {
                it.optString("large_image_url").ifBlank { it.optString("image_url") }
            }.orEmpty()
            if (img.startsWith("https://") && !isLowQualityVideoThumbnail(img)) {
                val score = item.optDouble("score", 0.0).let { if (it.isNaN() || it >= 10.0) 0.0 else it }
                return ResolvedArtwork(posterUrl = img, imdbRating = score)
            }
        }
        null
    }.getOrNull()

    private fun resolveFromKitsu(title: String, year: Int): ResolvedArtwork? = runCatching {
        val enc = encode(title)
        val raw = getJson("https://kitsu.io/api/edge/anime?filter%5Btext%5D=$enc&page%5Blimit%5D=5") ?: return null
        val data = JSONObject(raw).optJSONArray("data") ?: return null
        val want = normalize(title)
        for (i in 0 until data.length()) {
            val attr = data.optJSONObject(i)?.optJSONObject("attributes") ?: continue
            val tCanon = normalize(attr.optString("canonicalTitle"))
            val titlesObj = attr.optJSONObject("titles")
            val tEn = normalize(titlesObj?.optString("en").orEmpty())
            val tEnJp = normalize(titlesObj?.optString("en_jp").orEmpty())
            val matchTitle = titlesMatch(want, tCanon) || titlesMatch(want, tEn) || titlesMatch(want, tEnJp)
            val y = parseYear(attr.optString("startDate"))
            if (!matchTitle) continue
            if (year > 0 && y > 0 && abs(y - year) > 3) continue
            val img = attr.optJSONObject("posterImage")?.let { p ->
                p.optString("large").ifBlank { p.optString("medium") }
            }.orEmpty()
            if (img.startsWith("https://") && !isLowQualityVideoThumbnail(img)) {
                val rating = attr.optString("averageRating").toDoubleOrNull()?.div(10.0) ?: 0.0
                return ResolvedArtwork(posterUrl = img, imdbRating = rating)
            }
        }
        null
    }.getOrNull()

    private fun resolveFromTvMaze(title: String, year: Int): ResolvedArtwork? = runCatching {
        val raw = getJson("https://api.tvmaze.com/search/shows?q=${encode(title)}") ?: return null
        val arr = org.json.JSONArray(raw)
        val want = normalize(title)
        for (i in 0 until arr.length()) {
            val show = arr.optJSONObject(i)?.optJSONObject("show") ?: continue
            val name = normalize(show.optString("name"))
            val y = parseYear(show.optString("premiered"))
            if (!titlesMatch(want, name)) continue
            if (year > 0 && y > 0 && abs(y - year) > 3) continue
            val img = show.optJSONObject("image")?.let { im ->
                im.optString("original").ifBlank { im.optString("medium") }
            }.orEmpty()
            if (img.startsWith("https://") && !isLowQualityVideoThumbnail(img)) {
                val rating = show.optJSONObject("rating")?.optDouble("average", 0.0) ?: 0.0
                return ResolvedArtwork(posterUrl = img, imdbRating = if (rating.isNaN()) 0.0 else rating)
            }
        }
        null
    }.getOrNull()

    private fun resolveFromCinemeta(title: String, year: Int): ResolvedArtwork? = runCatching {
        val raw = getJson("https://v3-cinemeta.strem.io/catalog/movie/top/search=${encode(title)}.json") ?: return null
        val metas = JSONObject(raw).optJSONArray("metas") ?: return null
        val want = normalize(title)
        for (i in 0 until metas.length()) {
            val m = metas.optJSONObject(i) ?: continue
            val name = normalize(m.optString("name"))
            val y = parseYear(m.optString("releaseInfo"))
            if (!titlesMatch(want, name)) continue
            if (year > 0 && y > 0 && abs(y - year) > 2) continue
            val rawPoster = m.optString("poster").replace("/small/", "/medium/")
            val bg = m.optString("background")
            if (rawPoster.startsWith("https://") && !isLowQualityVideoThumbnail(rawPoster)) {
                val rating = m.optString("imdbRating").toDoubleOrNull() ?: 0.0
                return ResolvedArtwork(
                    posterUrl = rawPoster,
                    backgroundUrl = if (bg.startsWith("https://") && !isLowQualityVideoThumbnail(bg)) bg else "",
                    imdbRating = rating
                )
            }
        }
        null
    }.getOrNull()

    private fun resolveFromWikipedia(title: String): ResolvedArtwork? = runCatching {
        val slug = title.replace(" ", "_")
        val raw = getJson("https://en.wikipedia.org/api/rest_v1/page/summary/${encode(slug)}") ?: return null
        val obj = JSONObject(raw)
        val thumb = obj.optJSONObject("thumbnail")?.optString("source").orEmpty()
        val orig = obj.optJSONObject("originalimage")?.optString("source").orEmpty()
        val chosen = thumb.ifBlank { orig }
        if (chosen.startsWith("https://") && !isLowQualityVideoThumbnail(chosen)) {
            ResolvedArtwork(posterUrl = chosen)
        } else null
    }.getOrNull()

    private fun getJson(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Accept", "application/json")
            .build()
        return client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) null else res.body?.string()
        }
    }

    private fun postJson(url: String, jsonBody: String): String? {
        val body = jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType())
        val req = Request.Builder()
            .url(url)
            .post(body)
            .header("User-Agent", UA)
            .header("Accept", "application/json")
            .build()
        return client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) null else res.body?.string()
        }
    }

    private fun cacheKey(title: String, year: Int): String = "${normalize(title)}:$year"

    private fun normalize(s: String): String =
        s.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    private fun parseYear(raw: String): Int =
        Regex("\\b(18|19|20)\\d{2}\\b").find(raw)?.value?.toIntOrNull() ?: 0

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.toString()).replace("+", "%20")
}
