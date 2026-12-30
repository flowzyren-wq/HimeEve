package com.himeeve.app.utils

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.himeeve.app.network.HimeEveHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException

data class AppReleaseInfo(
    val latestTag: String,
    val releaseUrl: String,
    val apkDownloadUrl: String = "",
    val notes: String,
    val isNewer: Boolean
)

/**
 * Non-blocking GitHub Releases update checker & in-app APK downloader/installer for HimeEve.
 */
object AppUpdateChecker {
    const val RELEASES_API_URL =
        "https://api.github.com/repos/flowzyren-wq/HimeEve/releases/latest"

    suspend fun checkLatest(
        currentVersionName: String,
        apiUrl: String = RELEASES_API_URL
    ): AppReleaseInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github+json")
                .build()
            HimeEveHttpClient.apiClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val body = res.body?.string().orEmpty()
                val obj = JSONObject(body)
                val tag = obj.optString("tag_name").removePrefix("v").trim()
                if (tag.isBlank()) return@use null
                val apkUrl = findPreferredApkUrl(obj)
                AppReleaseInfo(
                    latestTag = tag,
                    releaseUrl = obj.optString("html_url"),
                    apkDownloadUrl = apkUrl,
                    notes = obj.optString("body"),
                    isNewer = isVersionNewer(tag, currentVersionName)
                )
            }
        }.getOrNull()
    }

    internal fun findPreferredApkUrl(
        releaseJson: JSONObject,
        supportedAbis: List<String> = Build.SUPPORTED_ABIS?.toList().orEmpty()
    ): String {
        val assets = releaseJson.optJSONArray("assets") ?: return ""
        val parsed = buildList {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                add(asset.optString("name") to asset.optString("browser_download_url"))
            }
        }
        return findPreferredApkUrl(parsed, supportedAbis)
    }

    internal fun findPreferredApkUrl(
        assets: List<Pair<String, String>>,
        supportedAbis: List<String>
    ): String {
        val validAssets = assets.mapNotNull { (rawName, rawUrl) ->
            val name = rawName.lowercase()
            val url = rawUrl.trim()
            if (name.endsWith(".apk") && url.startsWith("https://")) name to url else null
        }
        val normalizedAbis = supportedAbis.map { it.lowercase() }.filter { it.isNotBlank() }
        for (abi in normalizedAbis) {
            val matched = validAssets.firstOrNull { (name, _) -> name.contains(abi) }
            if (matched != null) return matched.second
        }
        return validAssets.firstOrNull { (name, _) -> name.contains("universal") }?.second
            ?: validAssets.firstOrNull { (name, _) -> name.contains("signed") }?.second
            ?: validAssets.firstOrNull()?.second
            ?: ""
    }

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        tag: String,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "apk_updates").apply { mkdirs() }
        dir.listFiles()?.forEach { if (it.isFile) it.delete() }
        val safeTag = tag.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val tempFile = File(dir, "HimeEve-$safeTag.apk.tmp")
        val targetFile = File(dir, "HimeEve-$safeTag.apk")

        val req = Request.Builder()
            .url(apkUrl)
            .header("Accept", "application/octet-stream")
            .build()
        HimeEveHttpClient.playerClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("Gagal mengunduh APK (HTTP ${resp.code})")
            val body = resp.body ?: throw IOException("Respons unduhan kosong")
            val totalBytes = body.contentLength()
            var downloaded = 0L
            body.byteStream().use { input ->
                tempFile.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read == -1) break
                        output.write(buf, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
        }
        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.delete()
            throw IOException("Gagal menyimpan file APK pembaruan.")
        }
        onProgress(1f)
        targetFile
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                android.net.Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(settingsIntent) }
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }

    internal fun isVersionNewer(remote: String, local: String): Boolean {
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
