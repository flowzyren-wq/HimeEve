package com.himeeve.app.utils

import android.content.Context
import coil.imageLoader
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import coil.size.Scale
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Poster
import com.himeeve.app.models.isAllowedCatalogueItem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * Proactive Coil poster preloader & canonical cache-key manager.
 *
 * Ensures [PosterPreloader] and [com.himeeve.app.ui.components.HimeEvePoster] share
 * identical MemoryCache & DiskCache keys + sizes so preloaded posters render on frame 0
 * without duplicate decoding, subcomposition delays, or lingering shimmers.
 */
object PosterPreloader {

    const val POSTER_WIDTH_PX = 420
    const val POSTER_HEIGHT_PX = 630
    const val BACKDROP_WIDTH_PX = 840
    const val BACKDROP_HEIGHT_PX = 520

    private const val RECENT_ENQUEUE_TTL_MS = 60_000L
    private const val MAX_RECENT_TRACKED = 320
    private val recentEnqueues = ConcurrentHashMap<String, Long>()

    fun isValidPosterUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true) &&
            !trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return false
        }
        return !PosterArtworkResolver.isLowQualityVideoThumbnail(trimmed)
    }

    fun memoryCacheKey(url: String, isBackdrop: Boolean = false): String {
        val clean = url.trim()
        return if (isBackdrop) "backdrop_v1:$clean" else "poster_v1:$clean"
    }

    private fun refererForUrl(url: String): String? {
        val l = url.lowercase()
        return when {
            l.contains("otakudesu") -> "https://otakudesu.cloud/"
            l.contains("anichin") -> "https://anichin.moe/"
            l.contains("samehadaku") -> "https://samehadaku.casa/"
            l.contains("oploverz") -> "https://oploverz.xin/"
            l.contains("winbu") -> "https://winbu.org/"
            l.contains("donghive") -> "https://donghive.vip/"
            l.contains("nimegami") -> "https://nimegami.id/"
            else -> null
        }
    }

    fun buildPosterRequest(
        context: Context,
        url: String,
        isBackdrop: Boolean = false,
        allowCrossfade: Boolean = true
    ): ImageRequest {
        val clean = url.trim()
        val targetW = if (isBackdrop) BACKDROP_WIDTH_PX else POSTER_WIDTH_PX
        val targetH = if (isBackdrop) BACKDROP_HEIGHT_PX else POSTER_HEIGHT_PX
        val ref = refererForUrl(clean)
        return ImageRequest.Builder(context)
            .data(clean)
            .addHeader("User-Agent", com.himeeve.app.network.HimeEveHttpClient.BROWSER_USER_AGENT)
            .apply {
                if (!ref.isNullOrBlank()) addHeader("Referer", ref)
            }
            .size(targetW, targetH)
            .precision(Precision.INEXACT)
            .scale(Scale.FILL)
            .diskCacheKey(clean)
            .memoryCacheKey(memoryCacheKey(clean, isBackdrop))
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .allowRgb565(!isBackdrop)
            .crossfade(if (allowCrossfade) 350 else 0)
            .build()
    }

    fun isCachedInMemory(
        context: Context,
        url: String,
        isBackdrop: Boolean = false
    ): Boolean {
        if (!isValidPosterUrl(url)) return false
        return runCatching {
            val key = MemoryCache.Key(memoryCacheKey(url, isBackdrop))
            context.imageLoader.memoryCache?.get(key) != null
        }.getOrDefault(false)
    }

    /**
     * Collects poster URLs ordered from above-the-fold Hero & Rilis Baru down through Home sections.
     */
    fun extractPriorityUrls(
        movies: List<Movie>,
        latestReleases: List<Movie> = emptyList(),
        fallbackCurated: List<Movie> = emptyList(),
        maxCount: Int = 20
    ): List<String> {
        val ordered = LinkedHashSet<String>()

        fun addItem(movie: Movie, includeDistinctCover: Boolean) {
            if (!movie.isAllowedCatalogueItem()) return
            val primary = movie.image.trim().ifBlank { movie.cover.trim() }
            if (isValidPosterUrl(primary)) ordered.add(primary)
            if (includeDistinctCover) {
                val cov = movie.cover.trim()
                if (cov.isNotBlank() && cov != primary && isValidPosterUrl(cov)) {
                    ordered.add(cov)
                }
            }
        }

        // 1. Hero picks first (up to 6 items)
        movies.take(6).forEach { addItem(it, includeDistinctCover = true) }
        // 2. Rilis Baru rail right under Quick Access (up to 10 items)
        latestReleases.take(10).forEach { addItem(it, includeDistinctCover = false) }
        // 3. Remaining balanced Home items (Top 10, Rekomendasi, Anime, Film, Tokusatsu)
        movies.drop(6).forEach {
            if (ordered.size >= maxCount) return@forEach
            addItem(it, includeDistinctCover = false)
        }
        // 4. Fallback curated items on fresh cold start
        fallbackCurated.forEach {
            if (ordered.size >= maxCount) return@forEach
            addItem(it, includeDistinctCover = false)
        }

        return ordered.take(maxCount)
    }

    /**
     * Enqueues priority posters concurrently and waits up to [timeoutMs] so visible Home cards
     * render already-decoded bitmaps from Coil MemoryCache on frame 1.
     *
     * Uses Coil `enqueue` + completion listeners rather than canceling jobs on timeout so any
     * slower network downloads continue completing into DiskCache/MemoryCache seamlessly.
     */
    suspend fun preloadPriorityAndWait(
        context: Context,
        urls: List<String>,
        maxItems: Int = 16,
        timeoutMs: Long = 1_350L
    ): Int = withContext(Dispatchers.IO) {
        val candidates = urls.asSequence()
            .map { it.trim() }
            .filter { isValidPosterUrl(it) }
            .distinct()
            .take(maxItems)
            .toList()
        if (candidates.isEmpty()) return@withContext 0

        val loader = context.imageLoader
        var cachedCount = 0
        val waiters = mutableListOf<CompletableDeferred<Boolean>>()

        for (url in candidates) {
            if (isCachedInMemory(context, url, isBackdrop = false)) {
                cachedCount++
                continue
            }
            val done = CompletableDeferred<Boolean>()
            waiters.add(done)
            val req = buildPosterRequest(context, url, isBackdrop = false, allowCrossfade = false)
                .newBuilder()
                .listener(
                    onSuccess = { _, _: SuccessResult -> done.complete(true) },
                    onError = { _, _: ErrorResult -> done.complete(false) },
                    onCancel = { done.complete(false) }
                )
                .build()
            recentEnqueues[memoryCacheKey(url, false)] = System.currentTimeMillis()
            loader.enqueue(req)
        }

        if (waiters.isEmpty()) return@withContext cachedCount

        withTimeoutOrNull(timeoutMs) {
            coroutineScope {
                waiters.map { d -> async { runCatching { d.await() }.getOrDefault(false) } }.awaitAll()
            }
        }
        val completedCount = waiters.count { it.isCompleted && runCatching { it.getCompleted() }.getOrDefault(false) }
        cachedCount + completedCount
    }

    /**
     * Silently warms remaining off-screen posters into Coil Disk + Memory cache in the background.
     */
    fun preloadBackground(
        context: Context?,
        items: List<Movie>,
        maxItems: Int = 48
    ) {
        val ctx = context?.applicationContext ?: return
        if (items.isEmpty()) return
        val urls = LinkedHashSet<String>()
        for (item in items) {
            if (!item.isAllowedCatalogueItem()) continue
            val primary = item.image.trim().ifBlank { item.cover.trim() }
            if (isValidPosterUrl(primary)) urls.add(primary)
            val cov = item.cover.trim()
            if (cov.isNotBlank() && cov != primary && isValidPosterUrl(cov)) {
                urls.add(cov)
            }
            if (urls.size >= maxItems) break
        }
        preloadUrlsBackground(ctx, urls.toList(), maxItems = maxItems)
    }

    fun preloadSearchResults(
        context: Context?,
        posters: List<Poster>,
        maxItems: Int = 24
    ) {
        val ctx = context?.applicationContext ?: return
        if (posters.isEmpty()) return
        val urls = posters.asSequence()
            .map { it.image.trim().ifBlank { it.cover.trim() } }
            .filter { isValidPosterUrl(it) }
            .distinct()
            .take(maxItems)
            .toList()
        preloadUrlsBackground(ctx, urls, maxItems = maxItems)
    }

    fun preloadUrlsBackground(
        context: Context?,
        urls: List<String>,
        maxItems: Int = 48
    ) {
        val ctx = context?.applicationContext ?: return
        if (urls.isEmpty()) return
        val now = System.currentTimeMillis()
        if (recentEnqueues.size > MAX_RECENT_TRACKED) {
            val it = recentEnqueues.entries.iterator()
            while (it.hasNext()) {
                val entry = it.next()
                if (now - entry.value > RECENT_ENQUEUE_TTL_MS) it.remove()
            }
            if (recentEnqueues.size > MAX_RECENT_TRACKED) recentEnqueues.clear()
        }

        val loader = runCatching { ctx.imageLoader }.getOrNull() ?: return
        var enqueued = 0
        for (raw in urls) {
            if (enqueued >= maxItems) break
            val url = raw.trim()
            if (!isValidPosterUrl(url)) continue
            val key = memoryCacheKey(url, isBackdrop = false)
            if (isCachedInMemory(ctx, url, isBackdrop = false)) continue
            val lastEnqueued = recentEnqueues[key]
            if (lastEnqueued != null && (now - lastEnqueued) < RECENT_ENQUEUE_TTL_MS) continue
            recentEnqueues[key] = now
            loader.enqueue(buildPosterRequest(ctx, url, isBackdrop = false, allowCrossfade = false))
            enqueued++
        }
    }

    internal fun clearRecentTrackingForTest() {
        recentEnqueues.clear()
    }
}
