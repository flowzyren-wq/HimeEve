package com.himeeve.app.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Base HTTP repository for HimeEve.
 * Uses verified public metadata APIs (Cinemeta, AniList, Kitsu, TVMaze) with automatic
 * fallback and zero legacy hardcoded third-party servers.
 */
open class BaseRepository {
    protected val client: OkHttpClient
        get() = com.himeeve.app.network.HimeEveHttpClient.apiClient

    protected val fastClient: OkHttpClient
        get() = com.himeeve.app.network.HimeEveHttpClient.fastProbeClient

    protected companion object {
        const val APP_USER_AGENT = "HimeEve/1.4 (https://github.com/flowzyren-wq/HimeEve)"
        const val CINEMETA_BASE = "https://v3-cinemeta.strem.io"
        const val ANILIST_GRAPHQL = "https://graphql.anilist.co"
        const val KITSU_BASE = "https://kitsu.app/api/edge"
        const val TVMAZE_BASE = "https://api.tvmaze.com"
        val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private val SANKA_SEMAPHORE = kotlinx.coroutines.sync.Semaphore(2)
        private val sankaLock = Any()
        @Volatile
        private var lastSankaDispatchMs = 0L
        private val sankaForbiddenByPrefix = java.util.concurrent.ConcurrentHashMap<String, Long>()

        private fun sankaPrefix(url: String): String {
            val after = url.substringAfter("sankavollerei.web.id/", "")
            val segs = after.split('/').filter { it.isNotBlank() }
            return when {
                segs.size >= 2 && segs[0] == "anime" -> segs[1].substringBefore('?').lowercase()
                segs.isNotEmpty() -> segs[0].substringBefore('?').lowercase()
                else -> "root"
            }
        }
    }

    private suspend fun <T> withHostPacing(url: String, block: suspend () -> T): T {
        val isSanka = url.contains("sankavollerei.web.id", ignoreCase = true)
        if (!isSanka) return block()
        val prefix = sankaPrefix(url)
        val nowWall = System.currentTimeMillis()
        val until = sankaForbiddenByPrefix[prefix] ?: 0L
        if (until > nowWall) {
            throw Exception("Sanka gateway ($prefix) temporarily bypassed after HTTP 403 cooldown")
        }
        SANKA_SEMAPHORE.acquire()
        try {
            val waitMs = synchronized(sankaLock) {
                val now = System.nanoTime() / 1_000_000L
                val nextAllowed = lastSankaDispatchMs + 260L
                val delayNeeded = (nextAllowed - now).coerceAtLeast(0L)
                lastSankaDispatchMs = now + delayNeeded
                delayNeeded
            }
            if (waitMs > 0L) kotlinx.coroutines.delay(waitMs)
            return block()
        } finally {
            SANKA_SEMAPHORE.release()
        }
    }

    protected suspend fun executeRequestFast(
        primaryUrl: String,
        requestBuilder: (String) -> Request = { Request.Builder().url(it).build() }
    ): String = withContext(Dispatchers.IO) {
        val isSanka = primaryUrl.contains("sankavollerei.web.id", ignoreCase = true)
        val prefix = if (isSanka) sankaPrefix(primaryUrl) else ""
        withHostPacing(primaryUrl) {
            val request = requestBuilder(primaryUrl)
            fastClient.newCall(request).execute().use { response ->
                if (response.code == 403 && isSanka) {
                    sankaForbiddenByPrefix[prefix] = System.currentTimeMillis() + 5L * 60_000L
                }
                if (response.code == 429) {
                    val retryAfterMs = (response.header("Retry-After")?.toLongOrNull()?.times(1000L) ?: 950L)
                        .coerceIn(450L, 1_800L)
                    response.close()
                    kotlinx.coroutines.delay(retryAfterMs)
                    fastClient.newCall(requestBuilder(primaryUrl)).execute().use { retryRes ->
                        if (retryRes.code == 403 && isSanka) {
                            sankaForbiddenByPrefix[prefix] = System.currentTimeMillis() + 5L * 60_000L
                        }
                        if (!retryRes.isSuccessful) {
                            throw Exception("HTTP ${retryRes.code} for $primaryUrl")
                        }
                        return@withHostPacing retryRes.body?.string()
                            ?: throw Exception("Empty response body from $primaryUrl")
                    }
                }
                if (!response.isSuccessful) {
                    throw Exception("HTTP ${response.code} for $primaryUrl")
                }
                response.body?.string() ?: throw Exception("Empty response body from $primaryUrl")
            }
        }
    }

    protected suspend fun executeRequest(
        primaryUrl: String,
        requestBuilder: (String) -> Request = { Request.Builder().url(it).build() }
    ): String = withContext(Dispatchers.IO) {
        val isSanka = primaryUrl.contains("sankavollerei.web.id", ignoreCase = true)
        val prefix = if (isSanka) sankaPrefix(primaryUrl) else ""
        withHostPacing(primaryUrl) {
            val request = requestBuilder(primaryUrl)
            client.newCall(request).execute().use { response ->
                if (response.code == 403 && isSanka) {
                    sankaForbiddenByPrefix[prefix] = System.currentTimeMillis() + 5L * 60_000L
                }
                if (response.code == 429) {
                    val retryAfterMs = (response.header("Retry-After")?.toLongOrNull()?.times(1000L) ?: 950L)
                        .coerceIn(450L, 1_800L)
                    response.close()
                    kotlinx.coroutines.delay(retryAfterMs)
                    client.newCall(requestBuilder(primaryUrl)).execute().use { retryRes ->
                        if (retryRes.code == 403 && isSanka) {
                            sankaForbiddenByPrefix[prefix] = System.currentTimeMillis() + 5L * 60_000L
                        }
                        if (!retryRes.isSuccessful) {
                            throw Exception("HTTP ${retryRes.code} for $primaryUrl")
                        }
                        return@withHostPacing retryRes.body?.string()
                            ?: throw Exception("Empty response body from $primaryUrl")
                    }
                }
                if (!response.isSuccessful) {
                    throw Exception("HTTP ${response.code} for $primaryUrl")
                }
                response.body?.string() ?: throw Exception("Empty response body from $primaryUrl")
            }
        }
    }

    protected suspend fun postJson(url: String, jsonBody: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .post(jsonBody.toRequestBody(JSON_MEDIA))
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("HTTP ${response.code} for $url")
            }
            response.body?.string() ?: throw Exception("Empty response body from $url")
        }
    }

    protected suspend fun <T> withFallback(vararg blocks: suspend () -> T): T {
        var lastError: Exception? = null
        for (block in blocks) {
            try {
                return block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("All providers failed")
    }
}
