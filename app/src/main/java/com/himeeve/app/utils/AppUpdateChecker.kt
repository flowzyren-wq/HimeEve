package com.himeeve.app.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val latestTag: String,
    val releaseUrl: String,
    val notes: String,
    val isNewer: Boolean
)

/**
 * Non-blocking GitHub Releases update checker for HimeEve.
 * Set [RELEASES_API_URL] once your Android app repository has published releases.
 */
object AppUpdateChecker {
    const val RELEASES_API_URL =
        "https://api.github.com/repos/flowzyren-wq/HimeEve/releases/latest"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    suspend fun checkLatest(
        currentVersionName: String,
        apiUrl: String = RELEASES_API_URL
    ): AppReleaseInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github+json")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val body = res.body?.string().orEmpty()
                val obj = JSONObject(body)
                val tag = obj.optString("tag_name").removePrefix("v").trim()
                if (tag.isBlank()) return@use null
                AppReleaseInfo(
                    latestTag = tag,
                    releaseUrl = obj.optString("html_url"),
                    notes = obj.optString("body"),
                    isNewer = isVersionNewer(tag, currentVersionName)
                )
            }
        }.getOrNull()
    }

    private fun isVersionNewer(remote: String, local: String): Boolean {
        val r = remote.split(".").mapNotNull { it.toIntOrNull() }
        val l = local.split(".").mapNotNull { it.toIntOrNull() }
        val max = maxOf(r.size, l.size)
        for (i in 0 until max) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }
}
