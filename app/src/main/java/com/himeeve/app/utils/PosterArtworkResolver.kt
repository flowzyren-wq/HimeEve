package com.himeeve.app.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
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
    private const val UA = "HimeEve/1.3 (https://github.com/flowzyren-wq/HimeEve)"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private val cache = ConcurrentHashMap<String, ResolvedArtwork>()
    private val missCache = ConcurrentHashMap<String, Boolean>()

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
     * Order: AniList -> Jikan (MAL) -> Kitsu (anime), TVMaze -> AniList -> Jikan (tokusatsu/series),
     * Cinemeta -> AniList -> Jikan -> Wikipedia (films).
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
        if (missCache.containsKey(key)) return@withContext null

        val cat = category.lowercase()
        var resolved: ResolvedArtwork? = null
        for (variant in variants) {
            resolved = when {
                cat.contains("anime") || cat.contains("animasi") ->
                    resolveFromAniList(variant, year)
                        ?: resolveFromJikan(variant, year)
                        ?: resolveFromKitsu(variant, year)
                        ?: resolveFromCinemeta(variant, year)
                cat.contains("tokusatsu") || type == "serie" ->
                    resolveFromTvMaze(variant, year)
                        ?: resolveFromCinemeta(variant, year)
                        ?: resolveFromAniList(variant, year)
                        ?: resolveFromJikan(variant, year)
                else ->
                    resolveFromCinemeta(variant, year)
                        ?: resolveFromAniList(variant, year)
                        ?: resolveFromJikan(variant, year)
                        ?: resolveFromTvMaze(variant, year)
            }
            if (resolved != null) break
        }
        if (resolved == null) {
            resolved = resolveFromWikipedia(variants.first())
        }

        if (resolved != null && !isLowQualityVideoThumbnail(resolved.posterUrl)) {
            cache[key] = resolved
            resolved
        } else {
            missCache[key] = true
            null
        }
    }

    fun extractTitleVariants(raw: String): List<String> {
        val variants = LinkedHashSet<String>()
        val parenMatches = Regex("\\(([^)]+)\\)").findAll(raw).map { it.groupValues[1] }.toList()
        val mainClean = cleanSearchTitle(raw)
        if (mainClean.length >= 2) variants.add(mainClean)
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
        return variants.toList()
    }

    fun cleanSearchTitle(raw: String): String {
        return raw
            .replace(Regex("\\(\\s*(18|19|20)\\d{2}\\s*\\)"), "")
            .replace(Regex("\\([^)]*(?:Your Name|Sub Indo|Subtitle|Full Movie|Dub|HD)[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[.*?\\]"), "")
            .replace(Regex("\\b(HD|4K|1080p|720p|480p|Public Domain|Restored|Full Movie|fullmovie|Sub Indo|Subtitle Indonesia|Remastered|OVA|Live|Episode\\s*\\d+|Ep\\.?\\s*\\d+|Tập\\s*\\d+[-–]\\d+)\\b", RegexOption.IGNORE_CASE), "")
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
