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
    val streamHealth: String = "active"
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

fun Movie.isAllowedCatalogueItem(): Boolean = isAllowedImdbScore(imdb) && hasPlayableStream
fun Series.isAllowedCatalogueItem(): Boolean = isAllowedImdbScore(imdb) && hasPlayableStream
fun Poster.isAllowedCatalogueItem(): Boolean = isAllowedImdbScore(imdb) && hasPlayableStream
