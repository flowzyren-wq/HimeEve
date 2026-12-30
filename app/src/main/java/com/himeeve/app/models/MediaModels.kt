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

private const val NEW_RELEASE_WINDOW_MS = 21L * 24L * 60L * 60L * 1000L

fun parseReleaseDateMs(raw: String): Long {
    val clean = raw.trim().take(10)
    if (!clean.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return 0L
    return runCatching {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        sdf.parse(clean)?.time ?: 0L
    }.getOrDefault(0L)
}

fun Movie.isStrictNewRelease(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (releaseTimestampMs > 0L) {
        val age = nowMs - releaseTimestampMs
        return age in -86_400_000L..NEW_RELEASE_WINDOW_MS
    }
    @Suppress("USELESS_ELVIS")
    val safeDate = (releaseDate as String?).orEmpty()
    if (safeDate.isNotBlank()) {
        val parsed = parseReleaseDateMs(safeDate)
        if (parsed > 0L) {
            val age = nowMs - parsed
            return age in -86_400_000L..NEW_RELEASE_WINDOW_MS
        }
    }
    @Suppress("USELESS_ELVIS")
    val safeStatus = (status as String?).orEmpty()
    return safeStatus.startsWith("NEW ·", ignoreCase = true) ||
        safeStatus.equals("NEW", ignoreCase = true) ||
        safeStatus.startsWith("Rilis Baru", ignoreCase = true)
}
