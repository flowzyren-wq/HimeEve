package com.himeeve.app.providers

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.net.URI
import kotlin.math.abs

sealed class ParsedProviderInput {
    data class RemoteManifestUrl(val url: String) : ParsedProviderInput()
    data class Entries(val configs: List<ProviderConfig>) : ParsedProviderInput()
    data class Invalid(val reason: String) : ParsedProviderInput()
}

/**
 * Pure-Kotlin helper to normalize GitHub blob URLs and parse HTTPS JSON provider URLs/objects.
 * Strictly enforces HTTPS and excludes `archive.org`. Compatible with Gson 2.8.x.
 */
object ProviderPasteParser {
    private val gson = Gson()
    private val listType = TypeToken.getParameterized(List::class.java, ProviderConfig::class.java).type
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
            return ParsedProviderInput.Invalid("URL atau JSON provider kosong.")
        }
        if (input.contains("archive.org", ignoreCase = true) ||
            input.contains("\"archive_org\"", ignoreCase = true)
        ) {
            return ParsedProviderInput.Invalid("Sumber archive.org diblokir sesuai aturan HimeEve.")
        }

        val cat = defaultCategory.lowercase().takeIf { it in setOf("anime", "donghua", "film", "tokusatsu") } ?: "film"
        val cleanName = customDisplayName.trim()

        if (input.startsWith("[")) {
            val parsed = runCatching {
                gson.fromJson<List<ProviderConfig>>(input, listType)
            }.getOrElse {
                return ParsedProviderInput.Invalid("Format array JSON tidak valid: ${it.message ?: "error"}")
            }
            val normalized = parsed.mapNotNull { normalizeEntry(it, cat) }
            if (normalized.isEmpty()) {
                return ParsedProviderInput.Invalid("Tidak ada provider valid di array JSON.")
            }
            return ParsedProviderInput.Entries(normalized)
        }

        if (input.startsWith("{")) {
            val parsed = runCatching {
                gson.fromJson(input, ProviderConfig::class.java)
            }.getOrElse {
                return ParsedProviderInput.Invalid("Format objek JSON tidak valid: ${it.message ?: "error"}")
            }
            val normalized = normalizeEntry(parsed, cat)
                ?: return ParsedProviderInput.Invalid("Objek JSON butuh baseUrl HTTPS valid.")
            return ParsedProviderInput.Entries(listOf(normalized))
        }

        val normalizedUrl = normalizeGitHubRawUrl(input)
        if (!normalizedUrl.startsWith("https://", ignoreCase = true)) {
            return ParsedProviderInput.Invalid("Gunakan URL HTTPS atau JSON provider.")
        }

        if (normalizedUrl.substringBefore('?').endsWith("/manifest.json", ignoreCase = true) ||
            normalizedUrl.substringBefore('?').endsWith("manifest.json", ignoreCase = true)
        ) {
            return ParsedProviderInput.RemoteManifestUrl(normalizedUrl)
        }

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
                    source = "backend_managed",
                    baseUrl = normalizedUrl,
                    disabled = false,
                    supportsSearch = true,
                    supportsEpisodes = true,
                    supportsStream = true,
                    role = "playable_stream",
                    sourceType = "custom_json"
                )
            )
        )
    }

    private fun normalizeEntry(raw: ProviderConfig?, defaultCategory: String): ProviderConfig? {
        if (raw == null) return null
        val sourceType = (raw.sourceType as String?).orEmpty().trim().ifBlank { "custom_json" }
        val baseUrl = normalizeGitHubRawUrl((raw.baseUrl as String?).orEmpty().trim())
        if (sourceType == "archive_org" || baseUrl.contains("archive.org", ignoreCase = true)) {
            return null
        }
        if (!baseUrl.startsWith("https://", ignoreCase = true)) return null
        val effectiveType = (raw.type as String?).orEmpty().trim().lowercase()
            .takeIf { it in setOf("anime", "donghua", "film", "tokusatsu", "global") }
            ?: defaultCategory
        val effectiveRole = (raw.role as String?).orEmpty().trim().ifBlank { "playable_stream" }
        val effectiveValue = (raw.value as String?).orEmpty().trim().ifBlank {
            "user_${abs("$sourceType:$baseUrl".hashCode()) % 1_000_000}"
        }
        val effectiveName = (raw.displayName as String?).orEmpty().trim().ifBlank { effectiveValue }

        return ProviderConfig(
            displayName = effectiveName,
            value = effectiveValue,
            version = (raw.version as String?).orEmpty().ifBlank { "1.0.0" },
            icon = (raw.icon as String?).orEmpty(),
            type = effectiveType,
            priority = raw.priority.takeIf { it > 0 } ?: 15,
            source = (raw.source as String?).orEmpty().ifBlank { "backend_managed" },
            baseUrl = baseUrl,
            disabled = false,
            supportsSearch = true,
            supportsEpisodes = effectiveRole == "playable_stream",
            supportsStream = effectiveRole == "playable_stream",
            role = effectiveRole,
            sourceType = sourceType,
            query = (raw.query as String?).orEmpty(),
            origin = (raw.origin as String?).orEmpty(),
            channel = (raw.channel as String?).orEmpty(),
            notes = (raw.notes as String?).orEmpty()
        )
    }
}
