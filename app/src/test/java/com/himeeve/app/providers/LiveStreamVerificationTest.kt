package com.himeeve.app.providers

import com.himeeve.app.HimeEveApplication
import com.himeeve.app.downloads.HimeEveDownloadManager
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.network.HimeEveHttpClient
import com.himeeve.app.repository.SeasonsRepository
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * Live Stream & Provider Verification Engine (`./gradlew verifyLiveStreams`).
 *
 * Exercises real end-to-end resolution across Anime, Film, and Tokusatsu providers:
 * catalog -> detail/episodes -> final stream URL -> ExoPlayer-parity HTTP GET Range probe.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = HimeEveApplication::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class LiveStreamVerificationTest {

    private data class ProbeResult(
        val provider: String,
        val category: String,
        val title: String,
        val resolveMs: Long,
        val probeMs: Long,
        val httpCode: Int,
        val contentType: String,
        val playable: Boolean,
        val reason: String
    )

    private fun isLiveMode(): Boolean =
        System.getProperty("verifyLiveStreams", "false").equals("true", ignoreCase = true)

    private fun probeStreamExoPlayerParity(source: Source): Triple<Int, String, Long> {
        val rawUrl = source.url.trim()
        val cookie = if (rawUrl.contains("vcookie=", ignoreCase = true)) {
            val encoded = rawUrl.substringAfter("vcookie=", "").substringBefore("&")
            runCatching { java.net.URLDecoder.decode(encoded, "UTF-8") }.getOrDefault("")
        } else ""
        val cleanUrl = rawUrl.substringBefore("vcookie=").trimEnd('?', '&')
        val headers = HimeEveDownloadManager.streamHeadersForUrl(
            url = cleanUrl,
            cookieHeader = cookie
        )
        val reqBuilder = Request.Builder()
            .url(cleanUrl)
            .get()
            .header("Range", "bytes=0-1024")
        headers.forEach { (k, v) -> reqBuilder.header(k, v) }

        val t0 = System.currentTimeMillis()
        return runCatching {
            HimeEveHttpClient.playerClient.newCall(reqBuilder.build()).execute().use { res ->
                val elapsed = System.currentTimeMillis() - t0
                val ct = res.header("Content-Type").orEmpty()
                val snippet = res.body?.string()?.take(512).orEmpty()
                val isCfChallenge = snippet.contains("Just a moment", ignoreCase = true) ||
                    snippet.contains("cf-browser-verification", ignoreCase = true)
                val isHtml = ct.contains("text/html", ignoreCase = true) && !snippet.contains("#EXTM3U")
                val code = if (isCfChallenge || isHtml) 403 else res.code
                Triple(code, ct, elapsed)
            }
        }.getOrElse { err ->
            Triple(0, err.message ?: "error", System.currentTimeMillis() - t0)
        }
    }

    private suspend fun verifyProviderSample(
        name: String,
        category: String,
        fetchCandidates: suspend () -> List<Movie>,
        resolveForItem: suspend (Movie) -> List<Source>
    ): ProbeResult {
        val t0 = System.currentTimeMillis()
        var fetchErr: String? = null
        val items = withTimeoutOrNull(12_000L) {
            runCatching { fetchCandidates() }
                .onFailure { fetchErr = "${it.javaClass.simpleName}: ${it.message}" }
                .getOrDefault(emptyList())
        }.orEmpty()
        if (items.isEmpty()) {
            val reason = fetchErr ?: "Catalog empty"
            return ProbeResult(name, category, "-", System.currentTimeMillis() - t0, 0, 0, "-", false, reason)
        }

        for (candidate in items.take(3)) {
            val sources = withTimeoutOrNull(10_000L) {
                runCatching { resolveForItem(candidate) }.getOrDefault(emptyList())
            }.orEmpty().filter {
                SeasonsRepository.isDirectPlayableVideoUrl(it.url) || it.url.startsWith("https://", ignoreCase = true)
            }
            val resolveMs = System.currentTimeMillis() - t0
            if (sources.isEmpty()) continue

            for (src in sources.take(2)) {
                val (code, ct, probeMs) = probeStreamExoPlayerParity(src)
                val validMime = ct.contains("video", ignoreCase = true) ||
                    ct.contains("mpegurl", ignoreCase = true) ||
                    ct.contains("octet-stream", ignoreCase = true) ||
                    ct.contains("mp4", ignoreCase = true) ||
                    ct.contains("vnd.apple", ignoreCase = true) ||
                    src.url.contains(".m3u8", ignoreCase = true) ||
                    src.url.contains(".mp4", ignoreCase = true)
                if (code in listOf(200, 206) && validMime) {
                    return ProbeResult(name, category, candidate.title, resolveMs, probeMs, code, ct.substringBefore(';'), true, "OK")
                }
            }
        }
        return ProbeResult(name, category, items.first().title, System.currentTimeMillis() - t0, 0, 0, "-", false, "No reachable 200/206 stream in top 3 items")
    }

    @Test
    fun verifyActiveProvidersEndToEnd() = runBlocking {
        assumeTrue("Run via ./gradlew verifyLiveStreams", isLiveMode())

        val results = mutableListOf<ProbeResult>()

        results += verifyProviderSample(
            name = "BackendCatalog",
            category = "All",
            fetchCandidates = { BackendCatalogAdapter.fetchByCategory("all", 6) },
            resolveForItem = { it.sources.ifEmpty { BackendCatalogAdapter.resolveSources(it.id) } }
        )

        results += verifyProviderSample(
            name = "SamehadakuAdapter",
            category = "Anime",
            fetchCandidates = { SamehadakuAdapter.fetchPopular(0) },
            resolveForItem = { SamehadakuAdapter.resolveSources(it.id) }
        )

        results += verifyProviderSample(
            name = "AnirakuAdapter",
            category = "Anime",
            fetchCandidates = { AnirakuAdapter.fetchPopular(0) },
            resolveForItem = { AnirakuAdapter.resolveSources(it.id) }
        )

        results += verifyProviderSample(
            name = "AnoboyAdapter",
            category = "Anime",
            fetchCandidates = { AnoboyAdapter.fetchHome(0) },
            resolveForItem = { AnoboyAdapter.resolveSources(it.id) }
        )

        results += verifyProviderSample(
            name = "DonghuaAdapter",
            category = "Anime/Donghua",
            fetchCandidates = { DonghuaAdapter.fetchHome(0) },
            resolveForItem = { DonghuaAdapter.resolveSources(it.id) }
        )

        results += verifyProviderSample(
            name = "DonghubAnimekompiAdapter",
            category = "Anime/Donghua",
            fetchCandidates = { DonghubAnimekompiAdapter.fetchHome(0) },
            resolveForItem = { DonghubAnimekompiAdapter.resolveSources(it.id) }
        )

        results += verifyProviderSample(
            name = "NimegamiWinbuAdapter",
            category = "Film/Anime",
            fetchCandidates = { NimegamiWinbuAdapter.fetchWinbuFilms(0) },
            resolveForItem = { NimegamiWinbuAdapter.resolveSources(it.id) }
        )

        results += verifyProviderSample(
            name = "PlutoVodAdapter",
            category = "Film/Toku",
            fetchCandidates = { PlutoVodAdapter.fetchMovies(0) },
            resolveForItem = { PlutoVodAdapter.resolveSources(it.id) }
        )

        results += verifyProviderSample(
            name = "VidPrimeAdapter",
            category = "Film/Anime/Toku",
            fetchCandidates = {
                VidPrimeAdapter.fetchCatalog(
                    ProviderConfig("VidPrime", "vidprime", "film", "vidprime"), 0, "film"
                )
            },
            resolveForItem = { VidPrimeAdapter.resolveSources(it.id) }
        )

        results += verifyProviderSample(
            name = "CuratedCatalogAdapter",
            category = "All",
            fetchCandidates = {
                CuratedCatalogAdapter.fetchCatalog(
                    ProviderConfig("Curated", "curated", "all", "curated_catalog"), 0, "all"
                )
            },
            resolveForItem = { it.sources.ifEmpty { CuratedCatalogAdapter.resolveSources(it.id) } }
        )

        results += verifyProviderSample(
            name = "DailymotionAdapter",
            category = "Film/Anime/Toku",
            fetchCandidates = { DailymotionAdapter.search("Kamen Rider") },
            resolveForItem = { it.sources.ifEmpty { DailymotionAdapter.resolveSources(it.id) } }
        )

        results += verifyProviderSample(
            name = "PeerTubeFederated",
            category = "Film/Anime",
            fetchCandidates = { PeerTubeFederatedAdapter.search("Blender") },
            resolveForItem = { it.sources.ifEmpty { PeerTubeFederatedAdapter.resolveSources(it.id) } }
        )

        println("=== LIVE PROVIDER STREAM VERIFICATION REPORT ===")
        results.forEach { r ->
            val timeToPlay = r.resolveMs + r.probeMs
            println(
                String.format(
                    Locale.US,
                    "[%s] %-24s | %-15s | HTTP=%d (%s) | resolve=%dms probe=%dms timeToPlay=%dms | %s (%s)",
                    if (r.playable) "PASS" else "FAIL",
                    r.provider, r.category, r.httpCode, r.contentType, r.resolveMs, r.probeMs, timeToPlay, r.title.take(32), r.reason
                )
            )
        }

        val passed = results.count { it.playable }
        println("=== SUMMARY: $passed / ${results.size} providers verified playable ===")
        assertTrue("Expected at least 5 live providers to pass end-to-end stream probe, got $passed", passed >= 5)
    }

    @Test
    fun verifyPopularSearchChipsReturnPlayableResults() = runBlocking {
        assumeTrue("Run via ./gradlew verifyLiveStreams", isLiveMode())
        HimeEveHttpClient.prewarmConnections()
        ProviderManager.resetCircuitBreakers()

        val chips = listOf("Kimi no Na wa", "One Piece", "Kamen Rider", "Ultraman", "Naruto", "Godzilla")
        val report = mutableListOf<String>()
        val ttfrValues = mutableListOf<Long>()
        var failures = 0

        for (chip in chips) {
            val t0 = System.currentTimeMillis()
            var ttfrMs = -1L
            var latestHits: List<Movie> = emptyList()
            withTimeoutOrNull(5_000L) {
                ProviderManager.searchStreaming(chip).collect { batch ->
                    latestHits = batch
                    if (ttfrMs < 0L && batch.any { it.hasPlayableStream && it.sources.isNotEmpty() }) {
                        ttfrMs = System.currentTimeMillis() - t0
                    }
                }
            }
            val elapsed = System.currentTimeMillis() - t0
            val playableHits = latestHits.filter { it.hasPlayableStream && it.sources.isNotEmpty() }
            if (playableHits.isEmpty()) failures++
            if (ttfrMs >= 0L) ttfrValues += ttfrMs
            report += String.format(
                Locale.US,
                "[%s] Chip='%s' -> total=%d, playable=%d, TTFR=%dms, totalTime=%dms",
                if (playableHits.isNotEmpty()) "PASS" else "FAIL",
                chip, latestHits.size, playableHits.size, ttfrMs, elapsed
            )
        }

        println("=== POPULAR SEARCH CHIPS REPORT (STREAMING TTFR) ===")
        report.forEach(::println)
        val avgTtfr = if (ttfrValues.isNotEmpty()) ttfrValues.average().toLong() else -1L
        println("=== AVERAGE TTFR: ${avgTtfr}ms (target < 1000ms) ===")
        assertTrue("Some popular search chips returned 0 playable results:\n${report.joinToString("\n")}", failures == 0)
        assertTrue("Expected average TTFR < 1000ms, got ${avgTtfr}ms", avgTtfr in 0..1000)
    }

    @Test
    fun circuitBreakerOpensAfterTwoFailuresAndResetsOnSuccess() {
        ProviderManager.resetCircuitBreakers()
        val key = "test_flaky_provider"
        assertTrue(!ProviderManager.isCircuitOpen(key))
        ProviderManager.recordProviderFailure(key)
        assertTrue(!ProviderManager.isCircuitOpen(key))
        ProviderManager.recordProviderFailure(key)
        assertTrue(ProviderManager.isCircuitOpen(key))
        ProviderManager.recordProviderSuccess(key)
        assertTrue(!ProviderManager.isCircuitOpen(key))
        ProviderManager.resetCircuitBreakers()
    }
}
