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

    private val imageConnectionPool = ConnectionPool(24, 5, TimeUnit.MINUTES)

    private val imageDispatcher = Dispatcher().apply {
        maxRequests = 48
        maxRequestsPerHost = 20
    }

    /** Image loader client with a dedicated high-concurrency pool so poster loading never waits behind catalog scrapers. */
    val imageClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(imageConnectionPool)
        .dispatcher(imageDispatcher)
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .callTimeout(8, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val original = chain.request()
            val host = original.url.host.lowercase()
            val referer = when {
                host.contains("nimegami") || host.contains("berkasdrive") -> "https://nimegami.id/"
                host.contains("samehadaku") -> "https://samehadaku.casa/"
                host.contains("oploverz") || host.contains("filedon") -> "https://oploverz.xin/"
                host.contains("animegg") || host.contains("vidcache") -> "https://www.animegg.org/"
                host.contains("okcdn") || host.contains("ok.ru") || host.contains("vkuser") -> "https://ok.ru/"
                host.contains("dmcdn") || host.contains("dailymotion") -> "https://www.dailymotion.com/"
                host.contains("donghub") || host.contains("donghive") || host.contains("anichin") -> "https://anichin.cafe/"
                host.contains("winbu") -> "https://winbu.org/"
                host.contains("otakudesu") -> "https://otakudesu.cloud/"
                host.contains("anoboy") -> "https://anoboy.boo/"
                host.contains("kuramanime") -> "https://kuramanime.dad/"
                host.isNotBlank() -> "https://$host/"
                else -> null
            }
            val builder = original.newBuilder()
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
            if (referer != null && original.header("Referer") == null) {
                builder.header("Referer", referer)
            }
            chain.proceed(builder.build())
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

        fun remove(key: K) {
            map.remove(key)
        }

        fun clear() = map.clear()
    }

    @Volatile
    private var prewarmed = false

    /**
     * Performs lightweight async HEAD requests against primary provider & metadata hosts so
     * DNS resolution and TLS/HTTP2 handshakes are already pooled before the user searches or plays.
     */
    fun prewarmConnections() {
        if (prewarmed) return
        prewarmed = true
        val apiHosts = listOf(
            "https://api.jikan.moe/",
            "https://api.themoviedb.org/",
            "https://service-api.pluto.tv/",
            "https://api.dailymotion.com/"
        )
        apiHosts.forEach { url ->
            val req = okhttp3.Request.Builder().url(url).head().build()
            fastProbeClient.newCall(req).enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {}
                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    response.close()
                }
            })
        }
        val posterCdns = listOf(
            "https://image.tmdb.org/",
            "https://backapi.oploverz.ac/",
            "https://s4.anilist.co/",
            "https://cdn.myanimelist.net/",
            "https://samehadaku.casa/",
            "https://images.metahub.space/",
            "https://static.tvmaze.com/"
        )
        posterCdns.forEach { url ->
            val req = okhttp3.Request.Builder().url(url).head().build()
            imageClient.newCall(req).enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {}
                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    response.close()
                }
            })
        }
    }
}
