package com.himeeve.app.repository

import com.himeeve.app.models.Poster
import com.himeeve.app.models.SearchResult
import com.himeeve.app.providers.ProviderManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 100% playable-only modular search across all verified non-Archive backends via [ProviderManager]:
 * Curated Flagship Catalog, Blender Open Movies, Library of Congress National Screening Room,
 * Wikimedia Commons, iptv-org Live TV, Jikan, Cinemeta, TVMaze, and any configured custom JSON plugins.
 */
class SearchRepository : BaseRepository() {

    suspend fun search(query: String): SearchResult = withContext(Dispatchers.IO) {
        try {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext SearchResult(emptyList())
            val posters = ProviderManager.searchAll(trimmed)
                .filter { com.himeeve.app.utils.StreamingContentFilter.isValidStreamingMovie(it) }
                .map { it.toPoster() }
            SearchResult(posters = posters)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            throw Exception("Pencarian gagal: ${e.message}", e)
        }
    }

    private fun com.himeeve.app.models.Movie.toPoster(): Poster = Poster(
        id = id,
        title = title,
        type = type,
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
