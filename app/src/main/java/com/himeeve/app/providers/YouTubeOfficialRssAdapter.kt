package com.himeeve.app.providers

import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.repository.BaseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Official keyless YouTube Atom/RSS feed adapter (`sourceType = "youtube_rss"`).
 *
 * Reads ONLY official YouTube public RSS feeds (`https://www.youtube.com/feeds/videos.xml?channel_id=...`)
 * configured in `himeeve-providers/manifest.json` (`config.channel = "UC..."`).
 *
 * Videos are opened via the official YouTube URL (`https://www.youtube.com/watch?v=...`)
 * inside the YouTube app or browser — respecting YouTube ToS, ads, and creator rights.
 * NO stream extraction, NO ad-stripping, NO archive.org.
 */
object YouTubeOfficialRssAdapter : BaseRepository(), ProviderAdapter {

    override val sourceType: String = "youtube_rss"

    private const val ID_MIN = 14_000_000
    private const val ID_MAX = 14_999_999
    private const val CACHE_TTL_MS = 15L * 60 * 1000 // 15 menit

    private data class CachedFeed(val fetchedAtMs: Long, val items: List<Movie>)

    private val feedCache = ConcurrentHashMap<String, CachedFeed>()
    private val sourceCache = ConcurrentHashMap<Int, List<Source>>()

    private val ENTRY_REGEX = Regex("<entry>([\\s\\S]*?)</entry>")
    private val VIDEO_ID_REGEX = Regex("<yt:videoId>([^<]+)</yt:videoId>")
    private val TITLE_REGEX = Regex("<title>([\\s\\S]*?)</title>")
    private val THUMB_REGEX = Regex("<media:thumbnail[^>]*url=\"([^\"]+)\"")
    private val DESC_REGEX = Regex("<media:description>([\\s\\S]*?)</media:description>")
    private val PUBLISHED_REGEX = Regex("<published>(\\d{4})-[^<]+</published>")
    private val YT_WATCH_REGEX = Regex("^https://(?:www\\.|m\\.)?(?:youtube\\.com/watch\\?v=|youtu\\.be/)[A-Za-z0-9_-]{6,}")

    override fun ownsId(numericId: Int): Boolean = numericId in ID_MIN..ID_MAX

    fun isYouTubeWatchUrl(url: String?): Boolean =
        !url.isNullOrBlank() && YT_WATCH_REGEX.containsMatchIn(url.trim())

    override suspend fun fetchCatalog(
        config: ProviderConfig,
        page: Int,
        category: String
    ): List<Movie> = withContext(Dispatchers.IO) {
        if (page > 0) return@withContext emptyList()
        val channelId = config.channel.trim()
        if (!channelId.startsWith("UC") || channelId.length < 16) return@withContext emptyList()
        val targetCat = config.type.lowercase()
        if (category.isNotBlank() && category != "all" && !targetCat.equals(category, ignoreCase = true)) {
            return@withContext emptyList()
        }

        val now = System.currentTimeMillis()
        feedCache[channelId]?.takeIf { now - it.fetchedAtMs < CACHE_TTL_MS }?.let { cached ->
            return@withContext cached.items
        }

        runCatching {
            val rssUrl = "https://www.youtube.com/feeds/videos.xml?channel_id=$channelId"
            val xml = executeRequest(rssUrl)
            val parsed = parseFeedXml(xml, config)
            if (parsed.isNotEmpty()) {
                feedCache[channelId] = CachedFeed(now, parsed)
            }
            parsed
        }.getOrDefault(emptyList())
    }

    override suspend fun search(config: ProviderConfig, query: String): List<Movie> =
        withContext(Dispatchers.IO) {
            val needle = query.trim().lowercase()
            if (needle.length < 2) return@withContext emptyList()
            fetchCatalog(config, page = 0, category = "all").filter {
                it.title.lowercase().contains(needle) ||
                    it.description.lowercase().contains(needle) ||
                    config.displayName.lowercase().contains(needle)
            }
        }

    override suspend fun resolveSources(numericId: Int): List<Source> =
        sourceCache[numericId].orEmpty()

    /**
     * Pure-Kotlin Atom XML parser (safe in pure JVM unit tests without Android XML/JSON stubs).
     */
    internal fun parseFeedXml(xml: String, config: ProviderConfig): List<Movie> {
        val cat = config.type.lowercase()
        val badge = when (cat) {
            "anime" -> Genre(101, "Anime")
            "tokusatsu" -> Genre(102, "Tokusatsu")
            else -> Genre(103, "Film")
        }
        val officialBadge = Genre(111, "YouTube Resmi")
        val out = mutableListOf<Movie>()

        for (match in ENTRY_REGEX.findAll(xml)) {
            val block = match.groupValues[1]
            val videoId = VIDEO_ID_REGEX.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            if (videoId.isBlank()) continue
            val title = decodeXmlEntities(TITLE_REGEX.find(block)?.groupValues?.get(1).orEmpty()).trim()
            if (title.isBlank()) continue

            val thumbRaw = THUMB_REGEX.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            val poster = if (thumbRaw.startsWith("https://")) {
                thumbRaw
            } else {
                "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            }
            val descRaw = decodeXmlEntities(DESC_REGEX.find(block)?.groupValues?.get(1).orEmpty()).trim()
            val description = buildString {
                append("Rilis resmi dari ${config.displayName} (YouTube). ")
                if (descRaw.isNotBlank()) append(descRaw.take(360))
            }.trim()
            val year = PUBLISHED_REGEX.find(block)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val watchUrl = "https://www.youtube.com/watch?v=$videoId"
            val numericId = ID_MIN + (abs("yt:${config.channel}:$videoId".hashCode()) % 900_000)

            val source = Source(
                id = 1,
                quality = "Resmi YouTube · ${config.displayName}",
                type = "youtube",
                url = watchUrl
            )
            sourceCache[numericId] = listOf(source)

            out.add(
                Movie(
                    id = numericId,
                    type = "movie",
                    title = title,
                    description = description,
                    year = year,
                    imdb = 0.0,
                    image = poster,
                    cover = poster,
                    genres = listOf(badge, officialBadge),
                    sources = listOf(source)
                )
            )
        }
        return out
    }

    private fun decodeXmlEntities(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
}
