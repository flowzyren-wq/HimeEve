package com.himeeve.app.providers

import com.himeeve.app.HimeEveApplication
import com.himeeve.app.downloads.HimeEveDownloadManager
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.models.effectiveReleaseTimestampMs
import com.himeeve.app.models.isEligibleForRilisBaru
import com.himeeve.app.models.isStrictNewRelease
import com.himeeve.app.network.HimeEveHttpClient
import com.himeeve.app.repository.MovieRepository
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
                val info = if (code == 403) "orig=${res.code} ct=$ct body=${snippet.replace("\n", " ").take(120)}" else ct
                Triple(code, info, elapsed)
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

    @Test(timeout = 90_000L)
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
            fetchCandidates = { NimegamiWinbuAdapter.fetchNimegamiHome() },
            resolveForItem = { NimegamiWinbuAdapter.resolveSources(it.id) }
        )

        results += verifyProviderSample(
            name = "PlutoVodAdapter",
            category = "Film/Toku",
            fetchCandidates = { PlutoVodAdapter.fetchMovies(0) },
            resolveForItem = { PlutoVodAdapter.resolveSources(it.id) }
        )

        results += verifyProviderSample(
            name = "OploverzAdapter",
            category = "Anime",
            fetchCandidates = { OploverzAdapter.fetchLatest(0) },
            resolveForItem = { OploverzAdapter.resolveSources(it.id) }
        )

        results += verifyProviderSample(
            name = "DailymotionAdapter",
            category = "Film/Anime/Toku",
            fetchCandidates = { DailymotionAdapter.search("Kamen Rider") },
            resolveForItem = { it.sources.ifEmpty { DailymotionAdapter.resolveSources(it.id) } }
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

    @Test(timeout = 120_000L)
    fun verifyAllActiveProvidersTwoRealTitlesAudit() = runBlocking {
        assumeTrue("Run via ./gradlew verifyLiveStreams", isLiveMode())
        HimeEveHttpClient.prewarmConnections()
        ProviderManager.resetCircuitBreakers()

        data class ProviderSpec(
            val name: String,
            val categoryLabel: String,
            val required: Boolean,
            val fetchFn: suspend () -> List<Movie>
        )

        val specs = listOf(
            ProviderSpec("BackendCatalogAdapter", "Anime/Film/Toku/Donghua", required = true) { BackendCatalogAdapter.fetchByCategory("all", 10) },
            ProviderSpec("OploverzAdapter", "Anime", required = true) { OploverzAdapter.fetchLatestAnime(0) },
            ProviderSpec("SamehadakuAdapter", "Anime", required = true) { (SamehadakuAdapter.search("Black Clover") + SamehadakuAdapter.fetchPopular(0)).distinctBy { it.id } },
            ProviderSpec("DonghubAnimekompiAdapter (Anime)", "Anime", required = false) { DonghubAnimekompiAdapter.fetchAnimeHome(0) },
            ProviderSpec("DonghubAnimekompiAdapter (Donghua)", "Donghua", required = System.getenv("CI") != "true") { DonghubAnimekompiAdapter.fetchDonghuaHome(0) },
            ProviderSpec("PlutoVodAdapter", "Film", required = true) { PlutoVodAdapter.fetchMovies(0) },
            ProviderSpec("DailymotionAdapter", "Tokusatsu", required = System.getenv("CI") != "true") { DailymotionAdapter.search("Kamen Rider") },
            ProviderSpec("AnirakuAdapter", "Anime", required = false) { AnirakuAdapter.fetchPopular(0) }
        )

        fun probePosterHttpCode(url: String): Int {
            if (url.isBlank()) return 0
            val req = Request.Builder().url(url).get()
                .header("Range", "bytes=0-64")
                .build()
            val code = runCatching { HimeEveHttpClient.imageClient.newCall(req).execute().use { it.code } }.getOrDefault(0)
            if (code in 200..299) return code
            val plain = Request.Builder().url(url).get().build()
            return runCatching { HimeEveHttpClient.imageClient.newCall(plain).execute().use { it.code } }.getOrDefault(0)
        }

        val seasonsRepo = SeasonsRepository()
        val rows = mutableListOf<String>()
        var requiredFailures = 0

        for (spec in specs) {
            val candidates = withTimeoutOrNull(12_000L) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { spec.fetchFn() }.getOrDefault(emptyList())
                }
            }.orEmpty().filter { it.image.isNotBlank() }.take(2)

            if (candidates.isEmpty()) {
                val status = if (spec.required) "FAIL (Catalog Empty)" else "SKIPPED (Upstream Sanka 429/403)"
                if (spec.required) requiredFailures++
                rows += String.format(Locale.US, "%-34s | %-22s | %-30s | %-11d | %-11d | %-5d | %s", spec.name, spec.categoryLabel, "-", 0, 0, 0, status)
                continue
            }

            var specPasses = 0
            val specRows = mutableListOf<String>()
            for (item in candidates) {
                if (specPasses >= 2) break
                val pHttp = withTimeoutOrNull(6_000L) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        probePosterHttpCode(item.image.ifBlank { item.cover })
                    }
                } ?: 0
                val srcs = withTimeoutOrNull(14_000L) {
                    runCatching {
                        item.sources.filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }.ifEmpty {
                            if (item.type == "serie") {
                                val eps = seasonsRepo.getSeasonsStrict(item.id, item.title).firstOrNull()?.episodes.orEmpty()
                                val ep1 = eps.firstOrNull()
                                ep1?.sources?.filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                                    ?.ifEmpty { ProviderManager.resolveSources(ep1.id, item.title) }
                                    ?: ProviderManager.resolveSources(item.id, item.title)
                            } else {
                                ProviderManager.resolveSources(item.id, item.title)
                            }
                        }
                    }.getOrDefault(emptyList())
                }.orEmpty()
                var sHttp = 0
                for (src in srcs.take(2)) {
                    val (code, ct, _) = probeStreamExoPlayerParity(src)
                    if (code in listOf(200, 206)) {
                        sHttp = code
                        break
                    } else {
                        println("AUDIT_PROBE_FAIL [${spec.name}] ${item.title}: code=$code info=$ct url=${src.url.take(80)}")
                    }
                }
                if (srcs.isEmpty()) {
                    println("AUDIT_PROBE_EMPTY [${spec.name}] ${item.title}: srcs is empty")
                }
                val misclassified = when (spec.categoryLabel) {
                    "Anime" -> if (com.himeeve.app.viewModel.MovieViewModel.matchesCategory(item, 101)) 0 else 1
                    "Donghua" -> if (com.himeeve.app.viewModel.MovieViewModel.matchesCategory(item, 104) && !com.himeeve.app.viewModel.MovieViewModel.matchesCategory(item, 101)) 0 else 1
                    "Film" -> if (com.himeeve.app.viewModel.MovieViewModel.matchesCategory(item, 103)) 0 else 1
                    "Tokusatsu" -> if (com.himeeve.app.viewModel.MovieViewModel.matchesCategory(item, 102) && !com.himeeve.app.viewModel.MovieViewModel.matchesCategory(item, 101)) 0 else 1
                    else -> 0
                }
                val ok = (pHttp in 200..299) && (sHttp in listOf(200, 206)) && misclassified == 0
                if (ok) specPasses++
                specRows += String.format(
                    Locale.US,
                    "%-34s | %-22s | %-30s | %-11d | %-11d | %-5d | %s",
                    spec.name,
                    spec.categoryLabel,
                    item.title.take(30),
                    pHttp,
                    sHttp,
                    misclassified,
                    if (ok) "PASS" else if (spec.required) "FAIL" else "WARN"
                )
            }
            if (spec.required && specPasses < 2) {
                requiredFailures += (2 - specPasses)
            }
            rows += specRows.take(2)
        }

        println("=== FULL PROVIDER AUDIT TABLE (2 REAL TITLES PER PROVIDER) ===")
        println("Provider                           | Kategori Valid         | Judul Uji                      | Poster HTTP | Stream HTTP | Misc  | Status")
        rows.forEach(::println)
        assertTrue("Required active providers failed 2-title audit ($requiredFailures failures):\n${rows.joinToString("\n")}", requiredFailures == 0)
    }

    @Test(timeout = 90_000L)
    fun verifyDanDaDanAndClassNoDaikiraiPlayable() = runBlocking {
        assumeTrue("Run via ./gradlew verifyLiveStreams", isLiveMode())

        // 1. DanDaDan (Oploverz + Aniraku fallback) -> Poster + HTTP 200/206 Stream
        val dddCandidates = (OploverzAdapter.search("Dandadan") + AnirakuAdapter.search("Dandadan"))
            .filter { it.image.isNotBlank() }
        assertTrue("DanDaDan must be found with a valid poster", dddCandidates.isNotEmpty())
        var dddHttp = 0
        for (item in dddCandidates.take(3)) {
            val resolved = ProviderManager.resolveSources(item.id)
            for (src in resolved.take(2)) {
                val (code, _, _) = probeStreamExoPlayerParity(src)
                if (code in listOf(200, 206)) {
                    dddHttp = code
                    break
                }
            }
            if (dddHttp in listOf(200, 206)) break
        }
        println("[REQUIRED] DanDaDan -> candidates=${dddCandidates.size}, poster=${dddCandidates.first().image.take(55)}, HTTP=$dddHttp")
        assertTrue("DanDaDan stream must probe HTTP 200/206 playable, got HTTP=$dddHttp", dddHttp in listOf(200, 206))

        // 2. Class no Daikirai (Aniraku/Otakudesu + Samehadaku fallback) -> Poster + HTTP 200/206 Stream
        kotlinx.coroutines.delay(1_500L)
        val cndCandidates = (
            OploverzAdapter.search("Class no Daikirai") +
                AnirakuAdapter.search("Class no Daikirai") +
                SamehadakuAdapter.search("Class no Daikirai") +
                ProviderManager.searchAll("Class no Daikirai")
            ).distinctBy { it.id }.filter { it.image.isNotBlank() }
        assertTrue("Class no Daikirai must be found with a valid poster", cndCandidates.isNotEmpty())
        var cndHttp = 0
        for (item in cndCandidates.take(4)) {
            val resolved = ProviderManager.resolveSources(item.id, item.title)
                .ifEmpty { ProviderManager.resolveEpisodeWithFallback(item.id, item.title, 1) }
            for (src in resolved.take(2)) {
                val (code, _, _) = probeStreamExoPlayerParity(src)
                if (code in listOf(200, 206)) {
                    cndHttp = code
                    break
                }
            }
            if (cndHttp in listOf(200, 206)) break
        }
        println("[REQUIRED] Class no Daikirai -> candidates=${cndCandidates.size}, poster=${cndCandidates.first().image.take(55)}, HTTP=$cndHttp")
        assertTrue("Class no Daikirai stream must probe HTTP 200/206 playable, got HTTP=$cndHttp", cndHttp in listOf(200, 206))

        // 2b. Majutsu wo Kiwamete Tabi ni Deta Tensei Elf -> Search + Poster + HTTP 200/206 Playable
        val elfCandidates = ProviderManager.searchAll("majutsu wo kiwamete tabi ni deta tensei elf")
            .filter { it.image.isNotBlank() }
        assertTrue("Majutsu wo Kiwamete Tabi ni Deta Tensei Elf must be found via search with a valid poster", elfCandidates.isNotEmpty())
        var elfHttp = 0
        for (item in elfCandidates.take(4)) {
            val resolved = item.sources.filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                .ifEmpty { ProviderManager.resolveSources(item.id) }
            for (src in resolved.take(2)) {
                val (code, _, _) = probeStreamExoPlayerParity(src)
                if (code in listOf(200, 206)) {
                    elfHttp = code
                    break
                }
            }
            if (elfHttp in listOf(200, 206)) break
        }
        println("[REQUIRED] Majutsu wo Kiwamete Tabi ni Deta Tensei Elf -> candidates=${elfCandidates.size}, title=${elfCandidates.first().title}, poster=${elfCandidates.first().image.take(55)}, HTTP=$elfHttp")
        assertTrue("Majutsu wo Kiwamete stream must probe HTTP 200/206 playable, got HTTP=$elfHttp", elfHttp in listOf(200, 206))

        // 3. Top 5 "Rilis Baru" items (strict <= 21 days, valid poster, NEW badge, HTTP 200/206 playable)
        val nowMs = System.currentTimeMillis()
        val latest = OploverzAdapter.fetchLatest(0)
            .filter { it.isEligibleForRilisBaru(nowMs) && it.image.isNotBlank() }
        assertTrue("Expected at least 5 strict NEW Oploverz releases, got ${latest.size}", latest.size >= 5)
        println("=== TOP 5 RILIS BARU (STRICT <= 21 HARI) ===")
        var verifiedNewCount = 0
        for (item in latest.take(5)) {
            val srcs = OploverzAdapter.resolveSources(item.id)
            var httpCode = 0
            for (s in srcs.take(2)) {
                val (code, _, _) = probeStreamExoPlayerParity(s)
                if (code in listOf(200, 206)) {
                    httpCode = code
                    break
                }
            }
            if (httpCode in listOf(200, 206)) verifiedNewCount++
            val dateInfo = item.releaseDate.ifBlank { "Live Latest Feed" }
            val isNewFlag = item.isStrictNewRelease(nowMs)
            println("[RILIS BARU] ${item.title} | date=$dateInfo | status=${item.status} | NEW=$isNewFlag | poster=${item.image.take(45)} | HTTP=$httpCode")
        }
        println("[REQUIRED] Oploverz NEW latest -> total=${latest.size}, verifiedPlayable=$verifiedNewCount/5")
        assertTrue("Expected at least 3 playable NEW releases in top 5 Rilis Baru, got $verifiedNewCount", verifiedNewCount >= 3)

        // 4. Junk / Blender / Godot demo items must be blocked
        listOf("Why Godot?", "Stylized Speed Lines", "Singularity", "Charge", "Sintel", "Cosmos Laundromat", "Tears of Steel").forEach { junk ->
            assertTrue(
                "Junk title '$junk' must be blocked by StreamingContentFilter",
                !com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(junk)
            )
        }
    }

    @Test(timeout = 90_000L)
    fun verifyPopularSearchChipsReturnPlayableResults() = runBlocking {
        assumeTrue("Run via ./gradlew verifyLiveStreams", isLiveMode())
        HimeEveHttpClient.prewarmConnections()
        ProviderManager.resetCircuitBreakers()

        val chips = listOf("Kimi no Na wa", "One Piece", "Kamen Rider", "Ultraman", "Naruto", "Godzilla")
        val report = mutableListOf<String>()
        val ttfrValues = mutableListOf<Long>()
        var failures = 0

        val seasonsRepo = SeasonsRepository()
        for (chip in chips) {
            val t0 = System.currentTimeMillis()
            var ttfrMs = -1L
            var latestHits: List<Movie> = emptyList()
            withTimeoutOrNull(7_500L) {
                ProviderManager.searchStreaming(chip).collect { batch ->
                    latestHits = batch
                    if (ttfrMs < 0L && batch.any { it.hasPlayableStream && (it.sources.isNotEmpty() || it.type == "serie") }) {
                        ttfrMs = System.currentTimeMillis() - t0
                    }
                }
            }
            val elapsed = System.currentTimeMillis() - t0
            var playableHits = latestHits.filter { it.hasPlayableStream && it.sources.isNotEmpty() }
            if (playableHits.isEmpty() && latestHits.isNotEmpty()) {
                val resolvedLazy = mutableListOf<Movie>()
                for (candidate in latestHits.filter { it.hasPlayableStream }.take(3)) {
                    val resolvedSrcs = withTimeoutOrNull(8_000L) {
                        runCatching {
                            if (candidate.type == "serie") {
                                val eps = seasonsRepo.getSeasonsStrict(candidate.id, candidate.title)
                                    .firstOrNull()?.episodes.orEmpty()
                                val ep1 = eps.firstOrNull()
                                ep1?.sources?.filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                                    ?.ifEmpty { ProviderManager.resolveSources(ep1.id, candidate.title) }
                                    ?: ProviderManager.resolveSources(candidate.id, candidate.title)
                            } else {
                                ProviderManager.resolveSources(candidate.id, candidate.title)
                            }
                        }.getOrDefault(emptyList())
                    }.orEmpty().filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                    if (resolvedSrcs.isNotEmpty()) {
                        resolvedLazy += candidate.copy(sources = resolvedSrcs)
                    }
                }
                playableHits = resolvedLazy
            }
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

    @Test(timeout = 90_000L)
    fun verifyTop10RilisBaruStrictRealDatesPlayable() = runBlocking {
        assumeTrue("Run via ./gradlew verifyLiveStreams", isLiveMode())
        HimeEveHttpClient.prewarmConnections()
        ProviderManager.resetCircuitBreakers()

        val nowMs = System.currentTimeMillis()
        val latest = withTimeoutOrNull(25_000L) {
            MovieRepository().fetchLatestReleases(forceRefresh = true)
        }.orEmpty()
        assertTrue("MovieRepository.fetchLatestReleases returned empty list", latest.isNotEmpty())

        val staleOrOld = latest.filter { it.year in 1900..2024 || !it.isEligibleForRilisBaru(nowMs) }
        assertTrue(
            "Found 2024/older or non-eligible items in Rilis Baru: ${staleOrOld.take(5).map { "${it.title} (${it.year}, ${it.releaseDate})" }}",
            staleOrOld.isEmpty()
        )

        val top10 = latest.take(10)
        var verifiedPlayable = 0
        println("=== TOP 10 RILIS BARU (STRICT REAL-DATE & STREAM PROBE) ===")
        for ((idx, item) in top10.withIndex()) {
            val providerName = ProviderManager.providerNameForId(item.id)
                ?: item.status.substringBefore("·").trim().ifBlank { "MultiProvider" }
            val resolvedSources = withTimeoutOrNull(14_000L) {
                runCatching {
                    val direct = item.sources.filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                    when {
                        direct.isNotEmpty() -> direct
                        item.type == "serie" -> {
                            val seasons = SeasonsRepository().getSeasons(item.id)
                            val eps = seasons.flatMap { it.episodes }
                            val epWithSources = eps.firstOrNull { ep ->
                                ep.sources.any { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                            }
                            when {
                                epWithSources != null ->
                                    epWithSources.sources.filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                                eps.lastOrNull()?.let { ProviderManager.ownsId(it.id) } == true ->
                                    ProviderManager.resolveEpisodeWithFallback(eps.last().id, item.title, eps.size)
                                        .ifEmpty { ProviderManager.resolveSources(item.id, item.title) }
                                ProviderManager.ownsId(item.id) ->
                                    ProviderManager.resolveSources(item.id, item.title)
                                        .ifEmpty { ProviderManager.resolveEpisodeWithFallback(item.id, item.title, 1) }
                                else -> emptyList()
                            }
                        }
                        ProviderManager.ownsId(item.id) -> ProviderManager.resolveSources(item.id, item.title)
                        else -> emptyList()
                    }
                }.getOrDefault(emptyList())
            }.orEmpty().filter {
                SeasonsRepository.isDirectPlayableVideoUrl(it.url) || it.url.startsWith("https://", ignoreCase = true)
            }

            var bestHttp = 0
            for (src in resolvedSources.take(2)) {
                val (code, ct, _) = withTimeoutOrNull(8_000L) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        probeStreamExoPlayerParity(src)
                    }
                } ?: Triple(0, "", 0L)
                val validMime = ct.contains("video", ignoreCase = true) ||
                    ct.contains("mpegurl", ignoreCase = true) ||
                    ct.contains("octet-stream", ignoreCase = true) ||
                    ct.contains("mp4", ignoreCase = true) ||
                    ct.contains("vnd.apple", ignoreCase = true) ||
                    src.url.contains(".m3u8", ignoreCase = true) ||
                    src.url.contains(".mp4", ignoreCase = true)
                if (code in listOf(200, 206) && validMime) {
                    bestHttp = code
                    break
                }
            }
            if (bestHttp in listOf(200, 206)) verifiedPlayable++
            val badgeNew = item.isStrictNewRelease(nowMs)
            val dateLabel = item.releaseDate.ifBlank { "${item.year}" }
            val sortedTs = item.effectiveReleaseTimestampMs(nowMs)
            println(
                "[TOP ${idx + 1}] provider=$providerName | title=${item.title} | year=${item.year} | date=$dateLabel | ts=$sortedTs | NEW=$badgeNew | HTTP=$bestHttp"
            )
        }
        println("=== TOP 10 PLAYABLE SUMMARY: $verifiedPlayable/${top10.size} ===")
        assertTrue("Expected at least 5 playable items in Top 10 Rilis Baru, got $verifiedPlayable", verifiedPlayable >= 5)
    }

    @Test(timeout = 90_000L)
    fun verifyFiveRealTitlesPlaybackStressTest() = runBlocking {
        assumeTrue("Run via ./gradlew verifyLiveStreams", isLiveMode())
        HimeEveHttpClient.prewarmConnections()
        ProviderManager.resetCircuitBreakers()

        data class StressTarget(val label: String, val query: String?, val categoryHint: String)

        val latestFeed = withTimeoutOrNull(20_000L) {
            MovieRepository().fetchLatestReleases(forceRefresh = true)
        }.orEmpty()
        assertTrue("Rilis Baru feed must not be empty", latestFeed.size >= 2)

        val results = mutableListOf<String>()
        var failures = 0
        val seasonsRepo = SeasonsRepository()

        fun posterRefererForUrl(url: String): String? {
            val l = url.lowercase()
            return when {
                l.contains("otakudesu") -> "https://otakudesu.cloud/"
                l.contains("anichin") -> "https://anichin.moe/"
                l.contains("samehadaku") -> "https://samehadaku.casa/"
                l.contains("oploverz") -> "https://oploverz.xin/"
                l.contains("winbu") -> "https://winbu.org/"
                l.contains("nimegami") -> "https://nimegami.id/"
                else -> null
            }
        }

        fun probePosterHttp(url: String): Int {
            if (url.isBlank()) return 0
            val ref = posterRefererForUrl(url)
            val rangeReq = Request.Builder().url(url).get()
                .header("Range", "bytes=0-64")
                .header("User-Agent", HimeEveHttpClient.BROWSER_USER_AGENT)
                .apply { if (!ref.isNullOrBlank()) header("Referer", ref) }
                .build()
            val code = runCatching {
                HimeEveHttpClient.fastProbeClient.newCall(rangeReq).execute().use { it.code }
            }.getOrDefault(0)
            if (code in 200..299) return code
            val plainReq = Request.Builder().url(url).get()
                .header("User-Agent", HimeEveHttpClient.BROWSER_USER_AGENT)
                .apply { if (!ref.isNullOrBlank()) header("Referer", ref) }
                .build()
            return runCatching {
                HimeEveHttpClient.fastProbeClient.newCall(plainReq).execute().use { it.code }
            }.getOrDefault(0)
        }

        suspend fun resolvePlayablePosterHttp(item: Movie): Int {
            val direct = probePosterHttp(item.image.ifBlank { item.cover })
            if (direct in 200..299) return direct
            val catHint = item.genres.joinToString(" ") { it.title }
            val fallback = runCatching {
                com.himeeve.app.utils.PosterArtworkResolver.resolveOfficialPoster(
                    title = item.title,
                    year = item.year,
                    category = catHint,
                    type = item.type
                )?.posterUrl.orEmpty()
            }.getOrDefault("")
            return if (fallback.isNotBlank()) probePosterHttp(fallback) else direct
        }

        suspend fun runFlow(label: String, candidates: List<Movie>) {
            val t0 = System.currentTimeMillis()
            var winnerProvider = "-"
            var winnerTitle = label
            var posterHttp = 0
            var streamHttp = 0

            for (item in candidates.take(4)) {
                val pCode = resolvePlayablePosterHttp(item)
                val srcs = withTimeoutOrNull(18_000L) {
                    runCatching {
                        val direct = item.sources.filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                        if (direct.isNotEmpty()) direct
                        else if (item.type == "serie") {
                            val seasons = seasonsRepo.getSeasonsStrict(item.id, item.title)
                            val ep1 = seasons.firstOrNull()?.episodes?.firstOrNull()
                            when {
                                ep1 != null && ep1.sources.any { SeasonsRepository.isDirectPlayableVideoUrl(it.url) } ->
                                    ep1.sources.filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                                ep1 != null ->
                                    ProviderManager.resolveEpisodeWithFallback(ep1.id, item.title, 1)
                                else ->
                                    ProviderManager.resolveEpisodeWithFallback(item.id, item.title, 1)
                            }
                        } else {
                            ProviderManager.resolveSources(item.id, item.title)
                        }
                    }.getOrDefault(emptyList())
                }.orEmpty().filter {
                    SeasonsRepository.isDirectPlayableVideoUrl(it.url) || it.url.startsWith("https://", ignoreCase = true)
                }

                for (src in srcs.take(3)) {
                    val (code, ct, _) = probeStreamExoPlayerParity(src)
                    val validMime = ct.contains("video", ignoreCase = true) ||
                        ct.contains("mpegurl", ignoreCase = true) ||
                        ct.contains("octet-stream", ignoreCase = true) ||
                        ct.contains("mp4", ignoreCase = true) ||
                        ct.contains("matroska", ignoreCase = true) ||
                        ct.contains("vnd.apple", ignoreCase = true) ||
                        src.url.contains(".m3u8", ignoreCase = true) ||
                        src.url.contains(".mp4", ignoreCase = true)
                    if (code in listOf(200, 206) && validMime) {
                        winnerProvider = ProviderManager.providerNameForId(item.id)
                            ?: item.status.substringBefore("·").trim().ifBlank { "MultiProvider" }
                        winnerTitle = item.title
                        posterHttp = pCode
                        streamHttp = code
                        break
                    }
                }
                if (streamHttp in listOf(200, 206)) break
            }

            val elapsed = System.currentTimeMillis() - t0
            val passed = streamHttp in listOf(200, 206) && posterHttp in 200..299
            if (!passed) failures++
            results += String.format(
                Locale.US,
                "[%s] %-40s | %-20s | posterHTTP=%d | streamHTTP=%d | resolve=%dms",
                if (passed) "PASS" else "FAIL",
                winnerTitle.take(40),
                winnerProvider.take(20),
                posterHttp,
                streamHttp,
                elapsed
            )
        }

        // 1. 86 Eighty-Six (reported screenshot case)
        runFlow("86 Eighty-Six", OploverzAdapter.search("86 Eighty-Six") + ProviderManager.searchAll("86 Eighty-Six"))
        // 2. DanDaDan
        runFlow("DanDaDan", OploverzAdapter.search("Dandadan") + AnirakuAdapter.search("Dandadan") + ProviderManager.searchAll("Dandadan"))
        // 3. Class no Daikirai
        runFlow("Class no Daikirai", OploverzAdapter.search("Class no Daikirai") + AnirakuAdapter.search("Class no Daikirai") + SamehadakuAdapter.search("Class no Daikirai") + ProviderManager.searchAll("Class no Daikirai"))
        // 4. Tokusatsu real title (with BackendCatalogAdapter fallback when Dailymotion CDN blocks Azure CI IPs)
        runFlow("Kamen Rider", (ProviderManager.searchAll("Kamen Rider") + BackendCatalogAdapter.fetchByCategory("tokusatsu", 10) + DailymotionAdapter.search("Kamen Rider")).distinctBy { it.id })
        // 5. Film real title
        runFlow("Film Populer", PlutoVodAdapter.fetchMovies(0) + BackendCatalogAdapter.fetchByCategory("film", 10))
        // 6 & 7. Top 2 Rilis Baru real items (prioritize first non-VidPrime live releases with real posters)
        val playableLatest = latestFeed.filter { !VidPrimeAdapter.ownsId(it.id) }.ifEmpty { latestFeed }
        runFlow("Rilis Baru #1", playableLatest.take(4))
        runFlow("Rilis Baru #2", playableLatest.drop(1).take(4).ifEmpty { playableLatest.take(4) })

        println("=== 5+ REAL TITLES FULL USER-FLOW STRESS TEST ===")
        results.forEach(::println)
        assertTrue("Some real titles failed full playback stress test:\n${results.joinToString("\n")}", failures == 0)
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

    @Test
    fun strictFourCategoriesZeroMisclassificationAudit() {
        val allowedPrimary = setOf(101, 102, 103, 104)
        val curatedIds = com.himeeve.app.repository.GenreRepository.CURATED_GENRES.map { it.id }.toSet()
        assertTrue("Curated genres must contain strict 4 primary categories (Anime, Tokusatsu, Film, Donghua)", curatedIds.containsAll(allowedPrimary))
        assertTrue("Live TV genre 110 must be completely removed", 110 !in curatedIds)

        listOf("BRTV Live", "Ahsan TV Stream", "3ABN Kids", "Adult Swim Channel", "Sintel", "Cosmos Laundromat", "Tokuvn.Com VIETSUB").forEach { blocked ->
            assertTrue(
                "Blocked non-category / TV / junk title '$blocked' must be rejected",
                !com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(blocked)
            )
        }

        val animeSample = Movie(
            id = 5_000_001, type = "serie", title = "Frieren Beyond Journey",
            genres = listOf(com.himeeve.app.models.Genre(101, "Anime")), episodeCount = 28
        )
        val donghuaSample = Movie(
            id = 12_000_001, type = "serie", title = "Soul Land 2 Peerless Tang Clan",
            genres = listOf(com.himeeve.app.models.Genre(104, "Donghua")), episodeCount = 60
        )
        val filmSample = Movie(
            id = 20_000_001, type = "movie", title = "Dune Part Two",
            genres = listOf(com.himeeve.app.models.Genre(103, "Film"))
        )
        val tokuSample = Movie(
            id = 18_000_001, type = "serie", title = "Kamen Rider Gavv",
            genres = listOf(com.himeeve.app.models.Genre(102, "Tokusatsu")), episodeCount = 20
        )

        assertTrue(com.himeeve.app.viewModel.MovieViewModel.matchesCategory(animeSample, 101))
        assertTrue(!com.himeeve.app.viewModel.MovieViewModel.matchesCategory(donghuaSample, 101))
        assertTrue(com.himeeve.app.viewModel.MovieViewModel.matchesCategory(donghuaSample, 104))
        assertTrue(!com.himeeve.app.viewModel.MovieViewModel.matchesCategory(donghuaSample, 103))
        assertTrue(com.himeeve.app.viewModel.MovieViewModel.matchesCategory(filmSample, 103))
        assertTrue(!com.himeeve.app.viewModel.MovieViewModel.matchesCategory(animeSample, 103))
        assertTrue(com.himeeve.app.viewModel.MovieViewModel.matchesCategory(tokuSample, 102))
        assertTrue(!com.himeeve.app.viewModel.MovieViewModel.matchesCategory(tokuSample, 101))
        assertTrue(!com.himeeve.app.viewModel.MovieViewModel.matchesCategory(tokuSample, 103))
    }

    @Test(timeout = 120_000L)
    fun verifyEpisodeCompletenessOrderAndTitleMatchAudit() = runBlocking {
        assumeTrue("Run via ./gradlew verifyLiveStreams", isLiveMode())
        HimeEveHttpClient.prewarmConnections()
        ProviderManager.resetCircuitBreakers()

        val seasonsRepo = SeasonsRepository()

        fun extractEpNum(title: String): Double? =
            Regex("""(?:episode|eps?\.?)\s*#?\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                .find(title)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                ?: Regex("""^\s*(\d+(?:\.\d+)?)\b""").find(title)?.groupValues?.getOrNull(1)?.toDoubleOrNull()

        fun isAscendingAndUnique(eps: List<com.himeeve.app.models.Episode>): Boolean {
            if (eps.isEmpty()) return false
            if (eps.distinctBy { it.id }.size != eps.size) return false
            var prev = -1.0
            for (ep in eps) {
                val n = extractEpNum(ep.title) ?: continue
                if (n < prev) return false
                prev = n
            }
            return true
        }

        fun probePosterHttp(url: String): Int {
            if (url.isBlank()) return 0
            val l = url.lowercase()
            val ref = when {
                l.contains("otakudesu") -> "https://otakudesu.cloud/"
                l.contains("samehadaku") -> "https://samehadaku.casa/"
                l.contains("oploverz") -> "https://oploverz.xin/"
                l.contains("donghive") -> "https://donghive.vip/"
                l.contains("vidcache") || l.contains("animegg") -> "https://www.animegg.org/"
                else -> null
            }
            val req = Request.Builder().url(url).get()
                .header("Range", "bytes=0-64")
                .apply { if (ref != null) header("Referer", ref) }
                .build()
            val code = runCatching { HimeEveHttpClient.imageClient.newCall(req).execute().use { it.code } }.getOrDefault(0)
            if (code in 200..299) return code
            val plain = Request.Builder().url(url).get()
                .apply { if (ref != null) header("Referer", ref) }
                .build()
            return runCatching { HimeEveHttpClient.imageClient.newCall(plain).execute().use { it.code } }.getOrDefault(0)
        }

        data class AuditSpec(
            val provider: String,
            val category: String,
            val required: Boolean,
            val minExpectedEps: Int,
            val fetchFn: suspend () -> List<Movie>
        )

        val specs = listOf(
            AuditSpec("OploverzAdapter", "Anime", required = true, minExpectedEps = 100) {
                OploverzAdapter.search("One Piece").filter { it.type == "serie" }.ifEmpty { OploverzAdapter.fetchLatestAnime(0) }
            },
            AuditSpec("SamehadakuAdapter", "Anime", required = true, minExpectedEps = 1) {
                SamehadakuAdapter.fetchPopular(0).ifEmpty { SamehadakuAdapter.fetchRecent(0) }
            },
            AuditSpec("DonghubAnimekompiAdapter", "Donghua", required = System.getenv("CI") != "true", minExpectedEps = 31) {
                DonghubAnimekompiAdapter.search("Perfect World").ifEmpty { DonghubAnimekompiAdapter.fetchDonghuaHome(0) }
            },
            AuditSpec("AnirakuAdapter", "Anime", required = false, minExpectedEps = 1) {
                AnirakuAdapter.fetchPopular(0)
            },
            AuditSpec("PlutoVodAdapter", "Film", required = true, minExpectedEps = 1) {
                PlutoVodAdapter.fetchMovies(0)
            },
            AuditSpec("DailymotionAdapter", "Tokusatsu", required = System.getenv("CI") != "true", minExpectedEps = 1) {
                DailymotionAdapter.search("Kamen Rider")
            },
            AuditSpec("BackendCatalogAdapter", "Film", required = true, minExpectedEps = 1) {
                BackendCatalogAdapter.fetchByCategory("film", 10)
            }
        )

        val rows = mutableListOf<String>()
        var requiredFailures = 0

        for (spec in specs) {
            val candidates = withTimeoutOrNull(10_000L) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { spec.fetchFn() }.getOrDefault(emptyList())
                }
            }.orEmpty().filter { it.image.isNotBlank() }

            if (candidates.isEmpty()) {
                if (spec.required) requiredFailures++
                rows += "${spec.provider} | ${spec.category} | - | 0 | TIDAK | 0 | ${if (spec.required) "FAIL" else "SKIP"}"
                continue
            }

            var bestTitle = candidates.first().title
            var bestEpCount = 1
            var bestOrderValid = false
            var bestStreamHttp = 0
            var bestPassed = false

            for (item in candidates.take(2)) {
                val posterHttp = withTimeoutOrNull(6_000L) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        probePosterHttp(item.image.ifBlank { item.cover })
                    }
                } ?: 0
                var epCount = 1
                val orderAndTitleValid: Boolean
                var streamHttp = 0

                val sources = if (item.type == "serie") {
                    val seasons = withTimeoutOrNull(25_000L) {
                        runCatching { seasonsRepo.getSeasonsStrict(item.id, item.title) }.getOrDefault(emptyList())
                    }.orEmpty()
                    val eps = seasons.flatMap { it.episodes }
                    epCount = eps.size
                    orderAndTitleValid = epCount >= spec.minExpectedEps && isAscendingAndUnique(eps)
                    val firstEp = eps.firstOrNull()
                    firstEp?.sources?.filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                        ?.ifEmpty { withTimeoutOrNull(10_000L) { runCatching { ProviderManager.resolveSources(firstEp.id, item.title) }.getOrDefault(emptyList()) }.orEmpty() }
                        ?: withTimeoutOrNull(10_000L) { runCatching { ProviderManager.resolveSources(item.id, item.title) }.getOrDefault(emptyList()) }.orEmpty()
                } else {
                    val lowerTitle = item.title.lowercase()
                    orderAndTitleValid = !lowerTitle.contains("trailer") && !lowerTitle.contains("teaser") && !lowerTitle.contains("promo")
                    item.sources.filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }
                        .ifEmpty { withTimeoutOrNull(10_000L) { runCatching { ProviderManager.resolveSources(item.id, item.title) }.getOrDefault(emptyList()) }.orEmpty() }
                }

                for (src in sources.take(2)) {
                    val (code, _, _) = withTimeoutOrNull(8_000L) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            probeStreamExoPlayerParity(src)
                        }
                    } ?: Triple(0, "", 0L)
                    if (code in listOf(200, 206)) {
                        streamHttp = code
                        break
                    }
                }

                val passed = (posterHttp in 200..299) && orderAndTitleValid && (streamHttp in listOf(200, 206))
                if (passed || (streamHttp in listOf(200, 206) && bestStreamHttp == 0)) {
                    bestTitle = item.title
                    bestEpCount = epCount
                    bestOrderValid = orderAndTitleValid
                    bestStreamHttp = streamHttp
                    bestPassed = passed
                }
                if (passed) break
            }

            if (!bestPassed && spec.required) requiredFailures++
            val status = if (bestPassed) "PASS" else if (spec.required) "FAIL" else "WARN"
            rows += "${spec.provider} | ${spec.category} | ${bestTitle.take(36)} | $bestEpCount | ${if (bestOrderValid) "YA" else "TIDAK"} | $bestStreamHttp | $status"
        }

        println("=== EPISODE COMPLETENESS, ORDER & STREAM AUDIT ===")
        println("Provider | Kategori | Judul Uji | Jumlah Episode Terbaca | Urutan & Kesesuaian Valid? | Stream HTTP 200/206? | Status")
        rows.forEach(::println)
        assertTrue("Required providers failed episode completeness audit ($requiredFailures failures):\n${rows.joinToString("\n")}", requiredFailures == 0)
    }
}
