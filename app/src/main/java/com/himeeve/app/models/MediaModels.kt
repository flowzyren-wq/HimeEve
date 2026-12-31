package com.himeeve.app.models

import androidx.compose.runtime.Immutable

enum class FilterType {
    DEFAULT,
    BY_YEAR,
    BY_IMDB
}

enum class ContentType {
    MOVIES,
    SERIES
}

enum class MediaCategory(val genreId: Int, val catalogKey: String, val label: String) {
    ALL(0, "all", "Semua"),
    ANIME(101, "anime", "Anime"),
    DONGHUA(104, "donghua", "Donghua"),
    FILM(103, "film", "Film"),
    TOKUSATSU(102, "tokusatsu", "Tokusatsu")
}

@Immutable
data class Genre(
    val id: Int,
    val title: String
)

@Immutable
data class Source(
    val id: Int,
    val quality: String,
    val type: String,
    val url: String
)

@Immutable
data class Country(
    val id: Int,
    val title: String,
    val image: String
)

@Immutable
data class Movie(
    val id: Int,
    val type: String = "movie",
    val title: String,
    val description: String = "",
    val year: Int = 0,
    val imdb: Double = 0.0,
    val rating: Double = 0.0,
    val duration: String? = null,
    val image: String = "",
    val cover: String = "",
    val genres: List<Genre> = emptyList(),
    val sources: List<Source> = emptyList(),
    val country: List<Country> = emptyList(),
    val originalTitle: String = "",
    val status: String = "",
    val episodeCount: Int = 0,
    val hasPlayableStream: Boolean = true,
    val streamHealth: String = "active",
    val releaseDate: String = "",
    val releaseTimestampMs: Long = 0L
)

@Immutable
data class Series(
    val id: Int,
    val type: String = "serie",
    val title: String,
    val description: String = "",
    val year: Int = 0,
    val imdb: Double = 0.0,
    val rating: Double = 0.0,
    val duration: String? = null,
    val image: String = "",
    val cover: String = "",
    val genres: List<Genre> = emptyList(),
    val country: List<Country> = emptyList(),
    val originalTitle: String = "",
    val status: String = "",
    val episodeCount: Int = 0,
    val hasPlayableStream: Boolean = true,
    val streamHealth: String = "active"
) {
    fun toMovie(): Movie {
        return Movie(
            id = id,
            type = type,
            title = title,
            description = description,
            year = year,
            imdb = imdb,
            rating = rating,
            duration = duration,
            image = image,
            cover = cover,
            genres = genres,
            sources = emptyList(),
            country = country,
            originalTitle = originalTitle,
            status = status,
            episodeCount = episodeCount,
            hasPlayableStream = hasPlayableStream,
            streamHealth = streamHealth
        )
    }
}

@Immutable
data class Season(
    val id: Int,
    val title: String,
    val episodes: List<Episode> = emptyList()
)

@Immutable
data class Episode(
    val id: Int,
    val title: String,
    val description: String = "",
    val duration: String? = null,
    val image: String = "",
    val sources: List<Source> = emptyList()
)

@Immutable
data class Poster(
    val id: Int,
    val title: String,
    val type: String,
    val description: String = "",
    val year: Int = 0,
    val imdb: Double = 0.0,
    val rating: Double = 0.0,
    val duration: String? = null,
    val image: String = "",
    val cover: String = "",
    val genres: List<Genre> = emptyList(),
    val sources: List<Source> = emptyList(),
    val country: List<Country> = emptyList(),
    val originalTitle: String = "",
    val status: String = "",
    val episodeCount: Int = 0,
    val hasPlayableStream: Boolean = true,
    val streamHealth: String = "active"
) {
    fun toMovie(): Movie {
        return Movie(
            id = id,
            type = type,
            title = title,
            description = description,
            year = year,
            imdb = imdb,
            rating = rating,
            duration = duration,
            image = image,
            cover = cover,
            genres = genres,
            sources = sources,
            country = country,
            originalTitle = originalTitle,
            status = status,
            episodeCount = episodeCount,
            hasPlayableStream = hasPlayableStream,
            streamHealth = streamHealth
        )
    }

    fun isMovie(): Boolean = type == "movie"
    fun isSeries(): Boolean = type == "serie"
}

@Immutable
data class SearchResult(
    val posters: List<Poster> = emptyList()
)


fun isAllowedImdbScore(score: Double): Boolean = score.isFinite() && score < 10.0

fun Movie.isAllowedCatalogueItem(): Boolean =
    isAllowedImdbScore(imdb) &&
        hasPlayableStream &&
        com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(title, description)

fun Series.isAllowedCatalogueItem(): Boolean =
    isAllowedImdbScore(imdb) &&
        hasPlayableStream &&
        com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(title, description)

fun Poster.isAllowedCatalogueItem(): Boolean =
    isAllowedImdbScore(imdb) &&
        hasPlayableStream &&
        com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(title, description)

private const val NEW_BADGE_WINDOW_MS = 14L * 24L * 60L * 60L * 1000L
private const val ANIME_TOKU_RILIS_BARU_WINDOW_MS = 21L * 24L * 60L * 60L * 1000L
private const val FILM_RILIS_BARU_WINDOW_MS = 92L * 24L * 60L * 60L * 1000L
private val HISTORICAL_YEAR_IN_TITLE_REGEX = Regex("\\b(19\\d\\d|200\\d|201\\d|202[0-4])\\b")

fun parseReleaseDateMs(raw: String, nowMs: Long = System.currentTimeMillis()): Long =
    com.himeeve.app.utils.ReleaseDateParser.parseToEpochMs(raw, nowMs)

fun Movie.effectiveReleaseTimestampMs(nowMs: Long = System.currentTimeMillis()): Long {
    if (releaseTimestampMs > 0L) return releaseTimestampMs
    @Suppress("USELESS_ELVIS")
    val safeDate = (releaseDate as String?).orEmpty()
    if (safeDate.isNotBlank()) return parseReleaseDateMs(safeDate, nowMs)
    return 0L
}

private fun Movie.isCompletedHistoricalTitle(): Boolean {
    @Suppress("USELESS_ELVIS")
    val safeTitle = (title as String?).orEmpty()
    @Suppress("USELESS_ELVIS")
    val safeStatus = (status as String?).orEmpty()
    if (HISTORICAL_YEAR_IN_TITLE_REGEX.containsMatchIn(safeTitle)) return true
    val explicitlyOldCompleted = year in 1900..2024 && (
        safeStatus.contains("Completed", ignoreCase = true) ||
            safeStatus.contains("Tamat", ignoreCase = true) ||
            safeStatus.contains("Selesai", ignoreCase = true) ||
            !safeStatus.contains("Episode", ignoreCase = true) && !safeStatus.contains("Ongoing", ignoreCase = true)
        )
    return explicitlyOldCompleted
}

private fun Movie.isAnimeOrTokusatsuCategory(): Boolean {
    @Suppress("USELESS_ELVIS")
    val safeGenres = genres ?: emptyList()
    @Suppress("USELESS_ELVIS")
    val safeTitle = (title as String?).orEmpty()
    return safeGenres.any {
        it.id == 101 || it.id == 102 ||
            it.title.equals("Anime", true) ||
            it.title.equals("Animasi", true) ||
            it.title.equals("Tokusatsu", true) ||
            it.title.equals("Donghua", true)
    } || Regex("\\b(kamen rider|ultraman|super sentai|sentai|garo|zeztz|gavv|gozyuger)\\b", RegexOption.IGNORE_CASE)
        .containsMatchIn(safeTitle)
}

/**
 * Badge `NEW` strictly locked to items posted/updated within the last 7-14 days (`<= 14 days`),
 * never attached to 2024 or older static catalog titles.
 */
fun Movie.isStrictNewRelease(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (isCompletedHistoricalTitle()) return false
    val ts = effectiveReleaseTimestampMs(nowMs)
    if (ts <= 0L) return false
    val age = nowMs - ts
    return age in -86_400_000L..NEW_BADGE_WINDOW_MS
}

/**
 * Hard filter for the "Rilis Baru" category & rail:
 * - Zero 2024 or older static items allowed.
 * - Anime & Tokusatsu: posted/updated within <= 21 days (1 day - 2 weeks, max 21 days).
 * - Film: released within <= 92 days (1 - 3 months).
 */
fun Movie.isEligibleForRilisBaru(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (isCompletedHistoricalTitle()) return false
    val ts = effectiveReleaseTimestampMs(nowMs)
    if (ts <= 0L) return false
    val age = nowMs - ts
    return if (isAnimeOrTokusatsuCategory()) {
        age in -86_400_000L..ANIME_TOKU_RILIS_BARU_WINDOW_MS
    } else {
        if (year in 1900..2025) return false
        age in -86_400_000L..FILM_RILIS_BARU_WINDOW_MS
    }
}
