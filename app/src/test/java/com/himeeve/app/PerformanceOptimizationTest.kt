package com.himeeve.app

import com.himeeve.app.network.HimeEveHttpClient
import com.himeeve.app.providers.ProviderManager
import com.himeeve.app.repository.SearchRepository
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformanceOptimizationTest {

    @Test
    fun httpClientsShareSingleConnectionPoolAndDispatcher() {
        val api = HimeEveHttpClient.apiClient
        val fast = HimeEveHttpClient.fastProbeClient
        val image = HimeEveHttpClient.imageClient
        val player = HimeEveHttpClient.playerClient

        assertSame(api.connectionPool, fast.connectionPool)
        assertSame(api.connectionPool, image.connectionPool)
        assertSame(api.connectionPool, player.connectionPool)

        assertSame(api.dispatcher, fast.dispatcher)
        assertSame(api.dispatcher, image.dispatcher)
        assertSame(api.dispatcher, player.dispatcher)

        assertTrue(api.dispatcher.maxRequests >= 64)
        assertTrue(api.dispatcher.maxRequestsPerHost >= 12)
        assertTrue(fast.callTimeoutMillis in 1 until api.callTimeoutMillis)
        assertEquals(0, player.callTimeoutMillis)
    }

    @Test
    fun ttlCacheRespectsExpirationBoundsAndClear() {
        val cache = HimeEveHttpClient.TtlCache<String, String>(maxEntries = 3, ttlMs = 80L)
        cache.put("a", "1")
        cache.put("b", "2")
        assertEquals("1", cache.get("a"))
        assertEquals("2", cache.get("b"))

        Thread.sleep(100L)
        assertNull(cache.get("a"))
        assertNull(cache.get("b"))

        cache.put("k1", "v1")
        cache.put("k2", "v2")
        cache.put("k3", "v3")
        cache.put("k4", "v4")
        assertNotNull(cache.get("k4"))

        cache.remove("k4")
        assertNull(cache.get("k4"))

        cache.clear()
        assertNull(cache.get("k3"))
    }

    @Test
    fun unavailableStreamBlacklistBlocksResolutionAndScraperEngineDelegates() = runBlocking {
        val deadId = 999_999_001
        ProviderManager.markUnavailable(deadId)
        assertTrue(ProviderManager.isMarkedUnavailable(deadId))
        assertTrue(ProviderManager.resolveSources(deadId).isEmpty())

        val engine = com.himeeve.app.providers.engine.KotlinCoroutinesScraperEngine
        assertTrue(engine.engineName.isNotBlank())
        assertTrue(!engine.isNativeAccelerated)
        val engineSearch = engine.searchStreaming(" ").toList()
        assertEquals(1, engineSearch.size)
        assertTrue(engineSearch.first().isEmpty())
    }

    @Test
    fun shortSearchQueriesReturnEmptyImmediatelyWithoutNetwork() = runBlocking {
        SearchRepository.clearSearchCache()
        val repo = SearchRepository()
        assertNull(repo.getCachedSearch("a"))

        val repoEmissions = repo.searchStreaming("a").toList()
        assertEquals(1, repoEmissions.size)
        assertTrue(repoEmissions.first().posters.isEmpty())

        val managerEmissions = ProviderManager.searchStreaming(" ").toList()
        assertEquals(1, managerEmissions.size)
        assertTrue(managerEmissions.first().isEmpty())
    }

    @Test
    fun updateVersionComparatorDetectsNewerReleases() {
        assertTrue(com.himeeve.app.utils.AppUpdateChecker.isVersionNewer("1.8.0", "1.7.2"))
        assertTrue(com.himeeve.app.utils.AppUpdateChecker.isVersionNewer("1.7.10", "1.7.2"))
        assertTrue(!com.himeeve.app.utils.AppUpdateChecker.isVersionNewer("1.7.2", "1.7.2"))
        assertTrue(!com.himeeve.app.utils.AppUpdateChecker.isVersionNewer("1.7.1", "1.7.2"))

        val releaseAssets = listOf(
            "HimeEve-v1.7.3-armeabi-v7a-release-signed.apk" to "https://github.com/flowzyren-wq/HimeEve/releases/download/v1.7.3/HimeEve-v1.7.3-armeabi-v7a-release-signed.apk",
            "HimeEve-v1.7.3-universal-release-signed.apk" to "https://github.com/flowzyren-wq/HimeEve/releases/download/v1.7.3/HimeEve-v1.7.3-universal-release-signed.apk",
            "HimeEve-v1.7.3-arm64-v8a-release-signed.apk" to "https://github.com/flowzyren-wq/HimeEve/releases/download/v1.7.3/HimeEve-v1.7.3-arm64-v8a-release-signed.apk"
        )
        assertEquals(
            "https://github.com/flowzyren-wq/HimeEve/releases/download/v1.7.3/HimeEve-v1.7.3-arm64-v8a-release-signed.apk",
            com.himeeve.app.utils.AppUpdateChecker.findPreferredApkUrl(releaseAssets, listOf("arm64-v8a", "armeabi-v7a"))
        )
        assertEquals(
            "https://github.com/flowzyren-wq/HimeEve/releases/download/v1.7.3/HimeEve-v1.7.3-armeabi-v7a-release-signed.apk",
            com.himeeve.app.utils.AppUpdateChecker.findPreferredApkUrl(releaseAssets, listOf("armeabi-v7a"))
        )
        assertEquals(
            "https://github.com/flowzyren-wq/HimeEve/releases/download/v1.7.3/HimeEve-v1.7.3-universal-release-signed.apk",
            com.himeeve.app.utils.AppUpdateChecker.findPreferredApkUrl(releaseAssets, listOf("x86_64"))
        )
    }

    @Test
    fun homeCatalogDiskCacheStalenessAndKeysWork() {
        val k1 = com.himeeve.app.repository.HomeCatalogDiskCache.key("MOVIES", 101, "DEFAULT")
        val k2 = com.himeeve.app.repository.HomeCatalogDiskCache.key("SERIES", 101, "DEFAULT")
        assertTrue(k1 != k2)

        val now = System.currentTimeMillis()
        val fresh = com.himeeve.app.repository.CachedCatalogSnapshot(items = emptyList(), updatedAtMs = now)
        val stale = com.himeeve.app.repository.CachedCatalogSnapshot(items = emptyList(), updatedAtMs = now - 400_000L)
        assertTrue(!com.himeeve.app.repository.HomeCatalogDiskCache.isStale(fresh))
        assertTrue(com.himeeve.app.repository.HomeCatalogDiskCache.isStale(stale))
    }
}
