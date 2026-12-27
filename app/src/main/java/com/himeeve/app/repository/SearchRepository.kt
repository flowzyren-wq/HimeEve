package com.himeeve.app.repository

import com.himeeve.app.models.Poster
import com.himeeve.app.models.SearchResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * 100% playable-only search across verified video providers:
 * - Archive.org playable collections (Anime, Film, Tokusatsu/Kaiju, Sci-Fi Serials)
 * - Blender Open Movies channel (adaptive HLS `.m3u8`)
 * - NASA Video Library API (direct HTTPS MP4)
 *
 * Every result returned can open directly to a real stream.
 */
class SearchRepository : BaseRepository() {

    private val archive = ArchiveOrgRepository()
    private val openVideo = OpenVideoRepository()

    suspend fun search(query: String): SearchResult = withContext(Dispatchers.IO) {
        try {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext SearchResult(emptyList())
            coroutineScope {
                val blenderDeferred = async {
                    runCatching { searchBlenderMovies(trimmed) }.getOrDefault(emptyList())
                }
                val archiveDeferred = async {
                    runCatching {
                        archive.searchPlayable(trimmed).map { it.toPoster() }
                    }.getOrDefault(emptyList())
                }
                val nasaDeferred = async {
                    runCatching {
                        openVideo.fetchNasaVideos(trimmed, pageSize = 8).map { it.toPoster() }
                    }.getOrDefault(emptyList())
                }
                val combined = (
                    blenderDeferred.await() +
                        archiveDeferred.await() +
                        nasaDeferred.await()
                    ).distinctBy { it.title.lowercase().trim() }
                SearchResult(posters = combined)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            throw Exception("Pencarian gagal: ${e.message}", e)
        }
    }

    private suspend fun searchBlenderMovies(query: String): List<Poster> {
        val needle = query.lowercase()
        return openVideo.fetchBlenderOpenMovies(20)
            .filter { movie ->
                movie.title.lowercase().contains(needle) ||
                    movie.description.lowercase().contains(needle) ||
                    needle == "blender" || needle == "anime" || needle == "animasi"
            }
            .map { it.toPoster() }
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
        sources = sources
    )
}
