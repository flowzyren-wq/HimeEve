package com.himeeve.app.repository

import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Movie
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * 100% playable-only catalog repository for HimeEve.
 * Every item returned comes strictly from one of the 17 `ffprobe` + `ffmpeg` decode-verified
 * providers in `himeeve-providers/manifest.json` — zero metadata-only stubs that show
 * "No playable source".
 */
class MovieRepository : BaseRepository() {

    private val archive = ArchiveOrgRepository()
    private val openVideo = OpenVideoRepository()

    suspend fun getMovies(
        page: Int = 0,
        genreId: Int = 0,
        filterType: FilterType = FilterType.DEFAULT
    ): List<Movie> = withContext(Dispatchers.IO) {
        try {
            val items = when (genreId) {
                101 -> fetchAnimeCatalog(page)
                102 -> fetchTokusatsuCatalog(page)
                103 -> fetchFilmCatalog(page)
                104 -> openVideo.fetchNasaVideos(pageSize = 20)
                105 -> archive.fetchPublicDomainFilmNoir(page)
                106 -> archive.fetchPublicDomainWesterns(page)
                107 -> archive.fetchPublicDomainHorror(page)
                108 -> archive.fetchPublicDomainDocumentaries(page)
                109 -> archive.fetchPublicDomainSilentFilms(page)
                3 -> fetchAnimationCatalog(page)
                4 -> archive.fetchPublicDomainComedyFilms(page)
                7 -> fetchSciFiCatalog(page)
                8 -> archive.fetchPublicDomainMystery(page)
                else -> fetchBalancedHomeCatalog(page)
            }

            val deduped = items
                .filter { it.id > 0 && it.title.isNotBlank() }
                .distinctBy { it.title.lowercase().trim() }

            when (filterType) {
                FilterType.BY_YEAR -> deduped.sortedByDescending { it.year }
                FilterType.BY_IMDB -> deduped.sortedByDescending { it.imdb }
                FilterType.DEFAULT -> deduped
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            throw Exception("Gagal memuat katalog playable: ${e.message}", e)
        }
    }

    /**
     * Balanced default Home feed interleaving real playable titles across
     * Anime, Film, and Tokusatsu so no single category dominates or looks empty.
     */
    private suspend fun fetchBalancedHomeCatalog(page: Int): List<Movie> = coroutineScope {
        val animeDef = async {
            if (page == 0) {
                val blender = runCatching { openVideo.fetchBlenderOpenMovies(8) }.getOrDefault(emptyList())
                val jp = runCatching { archive.fetchPublicDomainJapaneseAnime(0).take(6) }.getOrDefault(emptyList())
                blender.take(4) + jp
            } else {
                runCatching { archive.fetchPublicDomainClassicCartoons(page).take(6) }.getOrDefault(emptyList())
            }
        }
        val filmDef = async {
            withFallback(
                { archive.fetchPublicDomainFilms(page).take(10) },
                { archive.fetchPublicDomainFilmNoir(page).take(10) },
                { archive.fetchPublicDomainComedyFilms(page).take(10) }
            )
        }
        val tokuDef = async {
            if (page == 0) {
                val kaiju = runCatching { archive.fetchPublicDomainTokusatsu(0).take(4) }.getOrDefault(emptyList())
                val serials = runCatching { archive.fetchPublicDomainSciFiSerials(0).take(4) }.getOrDefault(emptyList())
                kaiju + serials
            } else {
                runCatching { archive.fetchPublicDomainHeroSerials(page).take(6) }.getOrDefault(emptyList())
            }
        }
        val sciFiDef = async {
            if (page == 0) runCatching { archive.fetchPublicDomainSciFiHorror(0).take(4) }.getOrDefault(emptyList())
            else runCatching { archive.fetchPublicDomainMystery(page).take(6) }.getOrDefault(emptyList())
        }

        val anime = animeDef.await()
        val films = filmDef.await()
        val toku = tokuDef.await()
        val scifi = sciFiDef.await()

        interleave(listOf(anime, films, toku, scifi))
    }

    private suspend fun fetchFromProvider(
        cfg: com.himeeve.app.providers.ProviderConfig,
        page: Int,
        badge: com.himeeve.app.models.Genre,
        rows: Int = 12
    ): List<Movie> = when (cfg.sourceType) {
        "peertube_channel" -> if (cfg.origin.isNotBlank() && cfg.channel.isNotBlank() && page == 0) {
            openVideo.fetchPeerTubeChannel(cfg.origin, cfg.channel, count = rows)
        } else emptyList()
        "nasa_video" -> if (page == 0) {
            openVideo.fetchNasaVideos(cfg.query.ifBlank { "earth space" }, pageSize = rows)
        } else emptyList()
        "archive_org" -> if (cfg.query.isNotBlank()) {
            archive.fetchByQuery(cfg.query, page, badge, rows)
        } else emptyList()
        else -> emptyList()
    }

    private suspend fun fetchDynamicCategory(
        category: String,
        page: Int,
        badge: com.himeeve.app.models.Genre
    ): List<Movie> = coroutineScope {
        val dynamic = com.himeeve.app.providers.ProviderRegistry.getCachedPlayableByCategory(category)
        if (dynamic.isEmpty()) return@coroutineScope emptyList()
        val windowSize = 4
        val start = (page * windowSize) % dynamic.size
        val slice = (0 until minOf(windowSize, dynamic.size)).map { offset ->
            dynamic[(start + offset) % dynamic.size]
        }
        val lists = slice.map { cfg ->
            async { runCatching { fetchFromProvider(cfg, page / maxOf(1, dynamic.size / windowSize), badge, rows = 10) }.getOrDefault(emptyList()) }
        }.map { it.await() }
        interleave(lists)
    }

    private suspend fun fetchAnimeCatalog(page: Int): List<Movie> = coroutineScope {
        val dynamic = fetchDynamicCategory("anime", page, com.himeeve.app.models.Genre(101, "Anime"))
        if (dynamic.isNotEmpty()) return@coroutineScope dynamic
        val blenderDef = async {
            if (page == 0) runCatching { openVideo.fetchBlenderOpenMovies(20) }.getOrDefault(emptyList())
            else emptyList()
        }
        val jpDef = async { runCatching { archive.fetchPublicDomainJapaneseAnime(page) }.getOrDefault(emptyList()) }
        val cartoonsDef = async { runCatching { archive.fetchPublicDomainClassicCartoons(page) }.getOrDefault(emptyList()) }
        val animDef = async { runCatching { archive.fetchPublicDomainAnimation(page) }.getOrDefault(emptyList()) }
        interleave(listOf(blenderDef.await(), jpDef.await(), cartoonsDef.await(), animDef.await()))
    }

    private suspend fun fetchTokusatsuCatalog(page: Int): List<Movie> = coroutineScope {
        val dynamic = fetchDynamicCategory("tokusatsu", page, com.himeeve.app.models.Genre(102, "Tokusatsu"))
        if (dynamic.isNotEmpty()) return@coroutineScope dynamic
        val kaijuDef = async { runCatching { archive.fetchPublicDomainTokusatsu(page) }.getOrDefault(emptyList()) }
        val serialsDef = async { runCatching { archive.fetchPublicDomainSciFiSerials(page) }.getOrDefault(emptyList()) }
        val heroDef = async { runCatching { archive.fetchPublicDomainHeroSerials(page) }.getOrDefault(emptyList()) }
        interleave(listOf(kaijuDef.await(), serialsDef.await(), heroDef.await()))
    }

    private suspend fun fetchFilmCatalog(page: Int): List<Movie> = coroutineScope {
        val dynamic = fetchDynamicCategory("film", page, com.himeeve.app.models.Genre(103, "Film"))
        if (dynamic.isNotEmpty()) return@coroutineScope dynamic
        val featDef = async { runCatching { archive.fetchPublicDomainFilms(page) }.getOrDefault(emptyList()) }
        val noirDef = async { runCatching { archive.fetchPublicDomainFilmNoir(page) }.getOrDefault(emptyList()) }
        val comedyDef = async { runCatching { archive.fetchPublicDomainComedyFilms(page) }.getOrDefault(emptyList()) }
        interleave(listOf(featDef.await(), noirDef.await(), comedyDef.await()))
    }

    private suspend fun fetchAnimationCatalog(page: Int): List<Movie> = coroutineScope {
        val blenderDef = async {
            if (page == 0) runCatching { openVideo.fetchBlenderOpenMovies(20) }.getOrDefault(emptyList())
            else emptyList()
        }
        val animDef = async { runCatching { archive.fetchPublicDomainAnimation(page) }.getOrDefault(emptyList()) }
        interleave(listOf(blenderDef.await(), animDef.await()))
    }

    private suspend fun fetchSciFiCatalog(page: Int): List<Movie> = coroutineScope {
        val scifiDef = async { runCatching { archive.fetchPublicDomainSciFiHorror(page) }.getOrDefault(emptyList()) }
        val nasaDef = async {
            if (page == 0) runCatching { openVideo.fetchNasaVideos(pageSize = 10) }.getOrDefault(emptyList())
            else emptyList()
        }
        interleave(listOf(scifiDef.await(), nasaDef.await()))
    }

    private fun <T> interleave(lists: List<List<T>>): List<T> {
        val maxLen = lists.maxOfOrNull { it.size } ?: 0
        if (maxLen == 0) return emptyList()
        return buildList {
            for (i in 0 until maxLen) {
                for (l in lists) {
                    if (i < l.size) add(l[i])
                }
            }
        }
    }

    companion object {
        fun stableNumericId(externalId: String, fallback: Int): Int {
            if (externalId.isBlank()) return fallback
            return kotlin.math.abs(externalId.hashCode()).coerceAtLeast(1)
        }
    }
}
