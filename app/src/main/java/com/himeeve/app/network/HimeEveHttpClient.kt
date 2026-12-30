package com.himeeve.app.network

import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Shared high-performance HTTP client pool for HimeEve.
 *
 * All repositories, provider adapters, artwork resolvers, Coil image loader, and Media3
 * playback/download factories share a single [ConnectionPool] and [Dispatcher] so parallel
 * requests to shared hosts (e.g., `sankavollerei.web.id`, `api.themoviedb.org`,
 * `himeeve.kasha.my.id`, `pixeldrain.com`) reuse warm TCP/TLS/HTTP2 sockets instead of
 * opening cold handshakes per adapter.
 */
object HimeEveHttpClient {

    const val APP_USER_AGENT = "HimeEve/1.7 (https://github.com/flowzyren-wq/HimeEve)"
    const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/130.0.0.0 Mobile Safari/537.36"

    private val sharedConnectionPool = ConnectionPool(20, 5, TimeUnit.MINUTES)

    private val sharedDispatcher = Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 12
    }

    private val coreClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(sharedConnectionPool)
        .dispatcher(sharedDispatcher)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(7, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /** Standard API/catalog client with bounded timeouts and default HimeEve User-Agent. */
    val apiClient: OkHttpClient = coreClient.newBuilder()
        .addInterceptor { chain ->
            val orig = chain.request()
            if (orig.header("User-Agent") != null) {
                chain.proceed(orig)
            } else {
                chain.proceed(orig.newBuilder().header("User-Agent", APP_USER_AGENT).build())
            }
        }
        .build()

    /** Fast-fail client for mirror/HEAD probing, redirects, and flaky third-party APIs. */
    val fastProbeClient: OkHttpClient = coreClient.newBuilder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.SECONDS)
        .build()

    /** Image loader client sharing the warm connection pool for Coil poster fetching. */
    val imageClient: OkHttpClient = coreClient.newBuilder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(14, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                .build()
            chain.proceed(req)
        }
        .build()

    /** Long-lived streaming client (no callTimeout) for ExoPlayer HLS/DASH/MP4 segments. */
    val playerClient: OkHttpClient = coreClient.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private data class CacheEntry<T>(val value: T, val expiresAtMs: Long)

    /** Lightweight bounded thread-safe TTL cache for search/catalog/detail responses. */
    class TtlCache<K : Any, V : Any>(
        private val maxEntries: Int = 64,
        private val ttlMs: Long = 180_000L
    ) {
        private val map = ConcurrentHashMap<K, CacheEntry<V>>()

        fun get(key: K): V? {
            val entry = map[key] ?: return null
            if (System.currentTimeMillis() > entry.expiresAtMs) {
                map.remove(key)
                return null
            }
            return entry.value
        }

        fun put(key: K, value: V) {
            if (map.size >= maxEntries) {
                val now = System.currentTimeMillis()
                val it = map.entries.iterator()
                while (it.hasNext()) {
                    val e = it.next()
                    if (now > e.value.expiresAtMs) it.remove()
                }
                if (map.size >= maxEntries) {
                    map.keys.firstOrNull()?.let { map.remove(it) }
                }
            }
            map[key] = CacheEntry(value, System.currentTimeMillis() + ttlMs)
        }

        fun clear() = map.clear()
    }
}
