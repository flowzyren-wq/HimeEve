package com.himeeve.app.providers

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.net.URI
import kotlin.math.abs

/**
 * Result of parsing a single user-pasted provider snippet or URL.
 *
 * Keeps adding/swapping providers effortless ("paste and done") while enforcing:
 * - HTTPS-only URLs
 * - Strict exclusion of `archive.org`
 * - Gson 2.8.x compatibility (typed `fromJson`, no `JsonParser.parseString`)
 */
sealed class ParsedProviderInput {
    data class RemoteManifestUrl(val url: String) : ParsedProviderInput()
    data class Entries(val configs: List<ProviderConfig>) : ParsedProviderInput()
    data class Invalid(val reason: String) : ParsedProviderInput()
}

object ProviderPasteParser {
    private val gson = Gson()
    private val listType = TypeToken.getParameterized(List::class.java, ProviderConfig::class.java).type
    private val ytChannelUrlRegex = Regex(
        "^https://(?:www\\.|m\\.)?youtube\\.com/(?:channel/(UC[A-Za-z0-9_-]{16,})|feeds/videos\\.xml\\?channel_id=(UC[A-Za-z0-9_-]{16,}))",
        RegexOption.IGNORE_CASE
    )
    private val bareYtChannelRegex = Regex("^UC[A-Za-z0-9_-]{18,}$")
    private val githubBlobRegex = Regex(
        "^https://github\\.com/([^/]+)/([^/]+)/blob/([^/]+)/(.+)$",
        RegexOption.IGNORE_CASE
    )

    fun normalizeGitHubRawUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        val match = githubBlobRegex.matchEntire(trimmed) ?: return trimmed
        val (owner, repo, branch, path) = match.destructured
        return "https://raw.githubusercontent.com/$owner/$repo/$branch/$path"
    }

    fun parse(
        rawInput: String,
        defaultCategory: String = "film",
        customDisplayName: String = ""
    ): ParsedProviderInput {
        val input = rawInput.trim()
        if (input.isBlank()) {
            return ParsedProviderInput.Invalid("Tempel URL atau JSON provider terlebih dahulu.")
        }
        if (input.contains("archive.org", ignoreCase = true) ||
            input.contains("\"archive_org\"", ignoreCase = true)
        ) {
            return ParsedProviderInput.Invalid("Sumber archive.org diblokir sesuai aturan HimeEve.")
        }

        val cat = defaultCategory.lowercase().takeIf { it in setOf("anime", "film", "tokusatsu") } ?: "film"
        val cleanName = customDisplayName.trim()

        // 1. Raw JSON array of ProviderConfig objects
        if (input.startsWith("[")) {
            val parsed = runCatching {
                gson.fromJson<List<ProviderConfig>>(input, listType)
            }.getOrElse {
                return ParsedProviderInput.Invalid("Format array JSON tidak valid: ${it.message ?: "error"}")
            }
            val normalized = parsed.mapNotNull { normalizeEntry(it, cat) }
            if (normalized.isEmpty()) {
                return ParsedProviderInput.Invalid("Tidak ada provider valid di array JSON (butuh HTTPS & non-archive.org).")
            }
            return ParsedProviderInput.Entries(normalized)
        }

        // 2. Raw JSON single ProviderConfig object
        if (input.startsWith("{")) {
            val parsed = runCatching {
                gson.fromJson(input, ProviderConfig::class.java)
            }.getOrElse {
                return ParsedProviderInput.Invalid("Format objek JSON tidak valid: ${it.message ?: "error"}")
            }
            val normalized = normalizeEntry(parsed, cat)
                ?: return ParsedProviderInput.Invalid("Objek JSON butuh baseUrl/channel valid (HTTPS & non-archive.org).")
            return ParsedProviderInput.Entries(listOf(normalized))
        }

        // 3. Bare YouTube UC... channel ID
        if (bareYtChannelRegex.matches(input)) {
            return ParsedProviderInput.Entries(listOf(buildYouTubeEntry(input, cat, cleanName)))
        }

        // 4. URL formats
        val normalizedUrl = normalizeGitHubRawUrl(input)
        if (!normalizedUrl.startsWith("https://", ignoreCase = true)) {
            return ParsedProviderInput.Invalid("Gunakan URL HTTPS, ID channel YouTube (UC...), atau JSON provider.")
        }

        // 4a. YouTube channel / RSS URL
        ytChannelUrlRegex.find(normalizedUrl)?.let { match ->
            val cid = match.groupValues[1].ifBlank { match.groupValues[2] }
            if (cid.startsWith("UC")) {
                return ParsedProviderInput.Entries(listOf(buildYouTubeEntry(cid, cat, cleanName)))
            }
        }

        // 4b. Remote manifest.json URL (syncs full provider list)
        if (normalizedUrl.substringBefore('?').endsWith("/manifest.json", ignoreCase = true) ||
            normalizedUrl.substringBefore('?').endsWith("manifest.json", ignoreCase = true)
        ) {
            return ParsedProviderInput.RemoteManifestUrl(normalizedUrl)
        }

        // 4c. External custom_json catalog URL
        val host = runCatching { URI(normalizedUrl).host.orEmpty() }.getOrDefault("")
            .removePrefix("www.")
            .ifBlank { "kustom" }
        val display = cleanName.ifBlank { "Kustom · $host" }
        val slug = "custom_${abs(normalizedUrl.hashCode()) % 1_000_000}"
        return ParsedProviderInput.Entries(
            listOf(
                ProviderConfig(
                    displayName = display,
                    value = slug,
                    version = "1.0.0",
                    type = cat,
                    priority = 15,
                    source = "user_paste",
                    baseUrl = normalizedUrl,
                    disabled = false,
                    supportsSearch = true,
                    supportsEpisodes = true,
                    supportsStream = true,
                    role = "playable_stream",
                    sourceType = "custom_json",
                    notes = "Ditambahkan langsung lewat menu Kelola Provider."
                )
            )
        )
    }

    private fun buildYouTubeEntry(channelId: String, category: String, customName: String): ProviderConfig {
        val shortId = channelId.takeLast(6)
        val display = customName.ifBlank { "YouTube Resmi · $shortId" }
        return ProviderConfig(
            displayName = display,
            value = "ytUser_$shortId",
            version = "1.0.0",
            type = category,
            priority = 12,
            source = "user_paste",
            baseUrl = "https://www.youtube.com/feeds/videos.xml?channel_id=$channelId",
            channel = channelId,
            disabled = false,
            supportsSearch = true,
            supportsEpisodes = false,
            supportsStream = false,
            role = "official_youtube",
            sourceType = "youtube_rss",
            notes = "Feed YouTube RSS resmi; ditambahkan lewat menu Kelola Provider."
        )
    }

    private fun normalizeEntry(raw: ProviderConfig?, defaultCategory: String): ProviderConfig? {
        if (raw == null) return null
        val sourceType = (raw.sourceType as String?).orEmpty().trim()
        val channel = (raw.channel as String?).orEmpty().trim()
        val baseUrlRaw = (raw.baseUrl as String?).orEmpty().trim()
        val baseUrl = normalizeGitHubRawUrl(baseUrlRaw)

        if (sourceType == "archive_org" || baseUrl.contains("archive.org", ignoreCase = true)) {
            return null
        }
        val effectiveType = (raw.type as String?).orEmpty().trim().lowercase()
            .takeIf { it in setOf("anime", "film", "tokusatsu", "global") }
            ?: defaultCategory

        val effectiveSourceType = when {
            sourceType.isNotBlank() -> sourceType
            channel.startsWith("UC") -> "youtube_rss"
            baseUrl.startsWith("https://", ignoreCase = true) -> "custom_json"
            else -> return null
        }
        val effectiveBaseUrl = when {
            baseUrl.startsWith("https://", ignoreCase = true) -> baseUrl
            effectiveSourceType == "youtube_rss" && channel.startsWith("UC") ->
                "https://www.youtube.com/feeds/videos.xml?channel_id=$channel"
            else -> return null
        }
        val effectiveRole = (raw.role as String?).orEmpty().trim().ifBlank {
            if (effectiveSourceType == "youtube_rss") "official_youtube" else "playable_stream"
        }
        val effectiveValue = (raw.value as String?).orEmpty().trim().ifBlank {
            "user_${abs("$effectiveSourceType:$effectiveBaseUrl:$channel".hashCode()) % 1_000_000}"
        }
        val effectiveName = (raw.displayName as String?).orEmpty().trim().ifBlank { effectiveValue }

        return ProviderConfig(
            displayName = effectiveName,
            value = effectiveValue,
            version = (raw.version as String?).orEmpty().ifBlank { "1.0.0" },
            icon = (raw.icon as String?).orEmpty(),
            type = effectiveType,
            priority = raw.priority.takeIf { it > 0 } ?: 20,
            source = (raw.source as String?).orEmpty().ifBlank { "user_paste" },
            baseUrl = effectiveBaseUrl,
            disabled = false,
            supportsSearch = true,
            supportsEpisodes = effectiveRole == "playable_stream",
            supportsStream = effectiveRole == "playable_stream",
            role = effectiveRole,
            sourceType = effectiveSourceType,
            query = (raw.query as String?).orEmpty(),
            origin = (raw.origin as String?).orEmpty(),
            channel = channel,
            notes = (raw.notes as String?).orEmpty()
        )
    }
}
