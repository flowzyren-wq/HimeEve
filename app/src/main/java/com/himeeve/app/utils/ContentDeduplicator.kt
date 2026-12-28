package com.himeeve.app.utils

import com.himeeve.app.models.Movie
import com.himeeve.app.repository.SeasonsRepository

/**
 * Cross-provider deduplication and strict availability gate utilities.
 *
 * Ensures:
 * - Duplicate titles returned from multiple providers merge cleanly, keeping the copy with
 *   a verified direct video source, official portrait poster, and richer metadata.
 * - No metadata-only item ever surfaces as playable.
 */
object ContentDeduplicator {

    fun canonicalKey(title: String, year: Int = 0): String {
        val normTitle = title.lowercase()
            .replace(Regex("\\(\\s*(18|19|20)\\d{2}\\s*\\)"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
        val yearBucket = if (year in 1890..2100) year.toString() else "0"
        return "$normTitle::$yearBucket"
    }

    fun hasPlayableSource(movie: Movie): Boolean =
        movie.sources.orEmpty().any { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }

    fun deduplicate(items: List<Movie>): List<Movie> {
        val winners = LinkedHashMap<String, Movie>()
        for (candidate in items) {
            if (candidate.title.isBlank()) continue
            val key = canonicalKey(candidate.title, candidate.year)
            val existing = winners[key]
            if (existing == null || score(candidate) > score(existing)) {
                winners[key] = candidate
            }
        }
        return winners.values.toList()
    }

    private fun score(movie: Movie): Int {
        var s = 0
        if (hasPlayableSource(movie)) s += 100
        if (!PosterArtworkResolver.isLowQualityVideoThumbnail(movie.image)) s += 40
        if (movie.imdb > 0.0) s += 10
        if (movie.description.length > 30) s += 5
        if (!movie.duration.isNullOrBlank()) s += 5
        return s
    }
}
