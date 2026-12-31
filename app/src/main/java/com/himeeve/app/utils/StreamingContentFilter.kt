package com.himeeve.app.utils

import com.himeeve.app.models.Movie
import com.himeeve.app.repository.SeasonsRepository

/**
 * Strict domain filter preventing non-streaming junk (AI/tech reviews, tutorials,
 * gaming gameplay, podcasts, music albums, NASA clips, reaction videos) from entering
 * HimeEve's Anime, Film, and Tokusatsu catalog or search results.
 */
object StreamingContentFilter {

    private val BLOCKED_TITLE_REGEX = Regex(
        pattern = listOf(
            "kimi\\s*ai",
            "kimi\\s*k\\d",
            "k3\\.1\\s*pro",
            "chatgpt",
            "openai",
            "claude\\s*(ai|3|4|sonnet|opus)",
            "gemini\\s*(pro|ultra|flash|ai)",
            "\\bllm\\b",
            "benchmark",
            "smartwatch",
            "ring\\s*air",
            "unboxing",
            "toy\\s*review",
            "henshin\\s*belt",
            "\\bdx\\b",
            "nintendo\\s*64",
            "game\\s*boy",
            "gameplay",
            "walkthrough",
            "roblox",
            "minecraft",
            "pen\\s*&\\s*paper",
            "\\bfanfic\\b",
            "full\\s*album",
            "\\bsoundtrack\\b",
            "\\bamv\\b",
            "\\bost\\b",
            "l'analyse",
            "evolution\\s+of",
            "countdown\\s+timer",
            "blender\\s+and\\s+unreal",
            "character\\s+creation\\s+workflow",
            "\\btutorial\\b",
            "\\bpodcast\\b",
            "\\bwebinar\\b",
            "\\breaction\\b",
            "\\bvlog\\b",
            "\\bshorts\\b",
            "\\btiktok\\b",
            "alur\\s+cerita",
            "\\bnasa\\b",
            "voyager:\\s*",
            "\\bspacex\\b",
            "\\barchive\\.org\\b",
            "\\bsintel\\b",
            "\\bcharge\\b",
            "\\bsingularity\\b",
            "tears\\s+of\\s+steel",
            "why\\s+godot",
            "stylized\\s+speed\\s+lines",
            "blender\\s+studio",
            "geometry\\s+nodes",
            "big\\s+buck\\s+bunny",
            "elephants\\s+dream",
            "cosmos\\s+laundromat",
            "sprite\\s+fright",
            "coffee\\s+run",
            "unsur\\s+indonesia",
            "lightning\\s+talks",
            "suzanne\\s+awards",
            "bobby\\s+bumps",
            "american\\s+scrapbook",
            "\\bmanchukuo\\b",
            "miku\\s+kaiju",
            "\\b\\d+\\s+to\\s+\\d+\\b",
            "eighty\\s+thousand",
            "eighties\\s+hustle",
            "eighties\\s+superstar",
            "vietsub",
            "tokuvn\\.com",
            "tập\\s*\\d+",
            "kamen\\s+rider\\s+kamen\\s+rider",
            "\\bbrtv\\b",
            "\\biptv\\b",
            "\\bcgtn\\b",
            "\\bcctv[-\\s]*\\d+",
            "siaran\\s+tv",
            "live\\s+tv\\s+channel",
            "news\\s+channel"
        ).joinToString("|"),
        option = RegexOption.IGNORE_CASE
    )

    private val DONGHUA_TITLE_REGEX = Regex(
        pattern = listOf(
            "soul\\s*land",
            "douluo\\s*dalu",
            "battle\\s+through\\s+the\\s+heavens",
            "\\bbtth\\b",
            "perfect\\s*world",
            "swallowed\\s*star",
            "renegade\\s*immortal",
            "throne\\s*of\\s*seal",
            "martial\\s*universe",
            "wu\\s+dong\\s+qian\\s+kun",
            "jade\\s*dynasty",
            "a\\s+record\\s+of\\s+a\\s+mortal",
            "shrouding\\s+the\\s+heavens",
            "tales\\s+of\\s+demons",
            "\\bdonghua\\b",
            "stellar\\s+transformation",
            "big\\s+brother",
            "apotheosis",
            "warriors\\s+brisk\\s+in\\s+snow"
        ).joinToString("|"),
        option = RegexOption.IGNORE_CASE
    )

    private val BLOCKED_HOST_TOKENS = listOf(
        "archive.org",
        "video.blender.org",
        "commons.wikimedia.org",
        "loc.gov",
        "exode.me",
        "virtual-girls-are",
        "iptv-org.github.io"
    )

    fun isDonghua(movie: Movie): Boolean {
        if (com.himeeve.app.providers.DonghubAnimekompiAdapter.ownsId(movie.id) ||
            com.himeeve.app.providers.DonghuaAdapter.ownsId(movie.id)
        ) {
            return true
        }
        if (movie.genres.any {
                it.id == 104 ||
                    it.title.equals("Donghua", ignoreCase = true) ||
                    it.title.equals("Chinese", ignoreCase = true) ||
                    it.title.equals("CN", ignoreCase = true)
            }
        ) {
            return true
        }
        if (movie.status.contains("donghua", ignoreCase = true) ||
            movie.description.contains("donghua", ignoreCase = true)
        ) {
            return true
        }
        return DONGHUA_TITLE_REGEX.containsMatchIn(movie.title)
    }

    fun isValidStreamingEntry(title: String, description: String = ""): Boolean {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2) return false
        if (BLOCKED_TITLE_REGEX.containsMatchIn(cleanTitle)) return false
        if (description.isNotBlank() && (
                description.contains("archive.org", ignoreCase = true) ||
                    description.contains("blender", ignoreCase = true) ||
                    description.contains("godot", ignoreCase = true) ||
                    description.contains("iptv-org", ignoreCase = true) ||
                    description.contains("siaran tv publik", ignoreCase = true)
                )
        ) return false
        if (cleanTitle.equals("Spring", ignoreCase = true) && description.isBlank()) return false
        return true
    }

    fun isValidStreamingMovie(movie: Movie): Boolean {
        if (com.himeeve.app.providers.IptvOrgAdapter.ownsId(movie.id)) return false
        if (!isValidStreamingEntry(movie.title, movie.description)) return false
        if (!movie.hasPlayableStream) return false
        if (movie.streamHealth.equals("unavailable", ignoreCase = true) ||
            movie.streamHealth.equals("dead", ignoreCase = true)
        ) return false
        val urls = movie.sources.orEmpty().map { it.url.lowercase() }
        if (urls.any { u -> BLOCKED_HOST_TOKENS.any { u.contains(it) } }) return false
        if (movie.sources.orEmpty().any { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }) {
            return true
        }
        return movie.sources.isNullOrEmpty() &&
            com.himeeve.app.providers.ProviderManager.ownsId(movie.id) &&
            !com.himeeve.app.providers.ProviderManager.isMarkedUnavailable(movie.id)
    }
}
