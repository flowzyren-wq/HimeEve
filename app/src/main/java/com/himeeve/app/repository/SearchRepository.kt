package com.himeeve.app.repository

import com.himeeve.app.models.Poster
import com.himeeve.app.models.SearchResult
import com.himeeve.app.network.HimeEveHttpClient
import com.himeeve.app.providers.ProviderManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.withContext

/**
 * 100% playable-only modular search across all verified non-Archive backends via [ProviderManager]:
 * Curated Flagship Catalog, Blender Open Movies, Library of Congress National Screening Room,
 * Wikimedia Commons, iptv-org Live TV, Backend Catalog, VidPrime, Aniraku, Samehadaku, Donghua,
 * Nimegami/Winbu, Pluto VOD, Dailymotion, PeerTube Federated, and configured custom JSON plugins.
 */
class SearchRepository : BaseRepository() {

    fun getCachedSearch(query: String): SearchResult? {
        val clean = query.trim().lowercase()
        if (clean.length < 2) return null
        return searchCache.get(clean)
    }

    fun searchStreaming(query: String): Flow<SearchResult> = flow {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            emit(SearchResult(emptyList()))
            return@flow
        }
        val key = trimmed.lowercase()
        searchCache.get(key)?.let { cached ->
            emit(cached)
            return@flow
        }
        var latest = SearchResult(emptyList())
        ProviderManager.searchStreaming(trimmed).collect { movies ->
            val posters = movies
                .filter { com.himeeve.app.utils.StreamingContentFilter.isValidStreamingMovie(it) }
                .map { it.toPoster() }
            latest = SearchResult(posters = posters)
            emit(latest)
        }
        if (latest.posters.isNotEmpty()) {
            searchCache.put(key, latest)
        }
    }

    suspend fun search(query: String): SearchResult = withContext(Dispatchers.IO) {
        try {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext SearchResult(emptyList())
            getCachedSearch(trimmed)?.let { return@withContext it }
            searchStreaming(trimmed).lastOrNull() ?: SearchResult(emptyList())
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

    companion object {
        private val searchCache = HimeEveHttpClient.TtlCache<String, SearchResult>(
            maxEntries = 32,
            ttlMs = 3L * 60L * 1000L
        )

        fun clearSearchCache() = searchCache.clear()
    }
}
