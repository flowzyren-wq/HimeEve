package com.himeeve.app.providers

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class ProviderConfig(
    @SerializedName("display_name") val displayName: String,
    @SerializedName("value") val value: String,
    @SerializedName("version") val version: String = "1.0.0",
    @SerializedName("icon") val icon: String = "",
    @SerializedName("type") val type: String = "global",
    @SerializedName("priority") val priority: Int = 50,
    @SerializedName("source") val source: String = "custom",
    @SerializedName("baseUrl") val baseUrl: String = "",
    @SerializedName("disabled") val disabled: Boolean = false,
    @SerializedName("supportsSearch") val supportsSearch: Boolean = true,
    @SerializedName("supportsEpisodes") val supportsEpisodes: Boolean = true,
    @SerializedName("supportsStream") val supportsStream: Boolean = false,
    @SerializedName("role") val role: String = "",
    @SerializedName("sourceType") val sourceType: String = "",
    @SerializedName("query") val query: String = "",
    @SerializedName("origin") val origin: String = "",
    @SerializedName("channel") val channel: String = "",
    @SerializedName("notes") val notes: String = ""
)

data class FallbackOutcome<T>(
    val provider: ProviderConfig,
    val data: T,
    val attempted: List<String>,
    val errors: Map<String, String>
)

data class ProviderHealth(
    val value: String,
    val consecutiveFailures: Int = 0,
    val lastSuccessMs: Long = 0L,
    val lastFailureMs: Long = 0L,
    val lastError: String = "",
    val lastLatencyMs: Long = 0L,
    val remoteStatus: String = ""
) {
    fun isInCooldown(nowMs: Long = System.currentTimeMillis(), cooldownMs: Long = 5L * 60 * 1000): Boolean =
        consecutiveFailures >= 3 && (nowMs - lastFailureMs) < cooldownMs
}

/**
 * Dynamic runtime provider registry for HimeEve.
 *
 * Allows switching, adding, enabling/disabling, re-prioritizing, syncing remote
 * manifest.json & health-report.json, and automatic circuit-breaker fallback
 * without rebuilding the APK.
 */
object ProviderRegistry {
    private const val PREFS_NAME = "himeeve_provider_registry"
    private const val KEY_CUSTOM_MANIFEST = "custom_manifest_json"
    private const val KEY_DISABLED_OVERRIDES = "disabled_overrides_json"
    private const val KEY_PRIORITY_OVERRIDES = "priority_overrides_json"
    private const val KEY_HEALTH_MAP = "health_map_json"
    private const val KEY_REMOTE_URL = "remote_manifest_url"
    private const val KEY_LAST_SYNC_MS = "last_sync_ms"
    private const val ASSET_MANIFEST = "providers_manifest.json"
    private const val DEFAULT_SYNC_INTERVAL_MS = 5L * 60 * 1000 // 5 menit (sinkron otomatis ke semua APK user)

    const val DEFAULT_REMOTE_MANIFEST_URL =
        "https://raw.githubusercontent.com/flowzyren-wq/himeeve-providers/main/manifest.json"
    const val DEFAULT_REMOTE_HEALTH_URL =
        "https://raw.githubusercontent.com/flowzyren-wq/himeeve-providers/main/health-report.json"

    private val gson = Gson()
    private val listType = TypeToken.getParameterized(List::class.java, ProviderConfig::class.java).type
    private val boolMapType = TypeToken.getParameterized(
        MutableMap::class.java,
        String::class.java,
        java.lang.Boolean::class.java
    ).type
    private val intMapType = TypeToken.getParameterized(
        MutableMap::class.java,
        String::class.java,
        java.lang.Integer::class.java
    ).type
    private val healthMapType = TypeToken.getParameterized(
        MutableMap::class.java,
        String::class.java,
        ProviderHealth::class.java
    ).type

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedProviders: List<ProviderConfig> = emptyList()
    @Volatile
    private var cachedHealth: Map<String, ProviderHealth> = emptyMap()

    fun warmCache(context: Context): List<ProviderConfig> {
        val loaded = loadAll(context)
        cachedProviders = loaded
        cachedHealth = readHealthMap(context)
        return loaded
    }

    fun getCachedPlayableByCategory(category: String): List<ProviderConfig> =
        cachedProviders.filter { cfg ->
            !cfg.disabled &&
                cfg.supportsStream &&
                cfg.role == "playable_stream" &&
                cfg.type.equals(category, ignoreCase = true) &&
                cachedHealth[cfg.value]?.remoteStatus != "FAILED_OR_DEAD" &&
                cachedHealth[cfg.value]?.isInCooldown() != true
        }.sortedBy { it.priority }

    fun getCachedActiveByCategory(category: String): List<ProviderConfig> =
        cachedProviders.filter { cfg ->
            !cfg.disabled &&
                cfg.role in setOf("playable_stream", "official_youtube") &&
                cfg.type.equals(category, ignoreCase = true) &&
                cachedHealth[cfg.value]?.remoteStatus != "FAILED_OR_DEAD" &&
                cachedHealth[cfg.value]?.isInCooldown() != true
        }.sortedBy { it.priority }

    fun getCachedBySourceType(sourceType: String): List<ProviderConfig> =
        cachedProviders.filter { cfg ->
            !cfg.disabled &&
                cfg.sourceType.equals(sourceType, ignoreCase = true) &&
                cachedHealth[cfg.value]?.remoteStatus != "FAILED_OR_DEAD" &&
                cachedHealth[cfg.value]?.isInCooldown() != true
        }.sortedBy { it.priority }

    fun loadAll(context: Context): List<ProviderConfig> {
        val p = prefs(context)
        val rawJson = p.getString(KEY_CUSTOM_MANIFEST, null)
            ?: context.assets.open(ASSET_MANIFEST).bufferedReader().use { it.readText() }
        val baseList: List<ProviderConfig> = runCatching {
            gson.fromJson<List<ProviderConfig>>(rawJson, listType)
        }.getOrDefault(emptyList())

        val disabledMap = readDisabledOverrides(context)
        val priorityMap = readPriorityOverrides(context)

        val resolved = baseList.map { cfg ->
            cfg.copy(
                disabled = disabledMap[cfg.value] ?: cfg.disabled,
                priority = priorityMap[cfg.value] ?: cfg.priority
            )
        }.sortedBy { it.priority }
        cachedProviders = resolved
        return resolved
    }

    fun getActiveByCategory(context: Context, category: String): List<ProviderConfig> =
        loadAll(context).filter { !it.disabled && it.type.equals(category, ignoreCase = true) }

    fun getHealthyActiveByCategory(context: Context, category: String): List<ProviderConfig> {
        val allActive = getActiveByCategory(context, category)
        val health = readHealthMap(context)
        cachedHealth = health
        val healthy = allActive.filter { cfg ->
            val h = health[cfg.value]
            val remoteDead = h?.remoteStatus == "FAILED_OR_DEAD"
            !remoteDead && (h == null || !h.isInCooldown())
        }
        return healthy.ifEmpty { allActive }
    }

    fun getHealth(context: Context, value: String): ProviderHealth? =
        readHealthMap(context)[value]

    fun getAllHealth(context: Context): Map<String, ProviderHealth> =
        readHealthMap(context).toMap()

    fun recordSuccess(context: Context, value: String, latencyMs: Long = 0L) {
        val map = readHealthMap(context)
        val prev = map[value]
        map[value] = (prev ?: ProviderHealth(value)).copy(
            consecutiveFailures = 0,
            lastSuccessMs = System.currentTimeMillis(),
            lastLatencyMs = latencyMs,
            lastError = ""
        )
        prefs(context).edit().putString(KEY_HEALTH_MAP, gson.toJson(map)).apply()
    }

    fun recordFailure(context: Context, value: String, error: String) {
        val map = readHealthMap(context)
        val prev = map[value]
        map[value] = (prev ?: ProviderHealth(value)).copy(
            consecutiveFailures = (prev?.consecutiveFailures ?: 0) + 1,
            lastFailureMs = System.currentTimeMillis(),
            lastError = error.take(180)
        )
        prefs(context).edit().putString(KEY_HEALTH_MAP, gson.toJson(map)).apply()
    }

    fun resetHealth(context: Context) {
        prefs(context).edit().remove(KEY_HEALTH_MAP).apply()
    }

    fun setProviderEnabled(context: Context, value: String, enabled: Boolean) {
        val map = readDisabledOverrides(context)
        map[value] = !enabled
        prefs(context).edit().putString(KEY_DISABLED_OVERRIDES, gson.toJson(map)).apply()
        warmCache(context)
    }

    fun setProviderPriority(context: Context, value: String, priority: Int) {
        val map = readPriorityOverrides(context)
        map[value] = priority
        prefs(context).edit().putString(KEY_PRIORITY_OVERRIDES, gson.toJson(map)).apply()
        warmCache(context)
    }

    fun upsertCustomProvider(context: Context, entry: ProviderConfig) {
        upsertCustomProviders(context, listOf(entry))
    }

    fun upsertCustomProviders(context: Context, entries: List<ProviderConfig>) {
        if (entries.isEmpty()) return
        val current = loadAll(context).toMutableList()
        val disabledMap = readDisabledOverrides(context)
        for (entry in entries) {
            if (entry.sourceType == "archive_org" || entry.baseUrl.contains("archive.org", ignoreCase = true)) {
                continue
            }
            val idx = current.indexOfFirst { it.value == entry.value }
            if (idx >= 0) current[idx] = entry else current.add(entry)
            disabledMap.remove(entry.value)
        }
        prefs(context).edit()
            .putString(KEY_CUSTOM_MANIFEST, gson.toJson(current))
            .putString(KEY_DISABLED_OVERRIDES, gson.toJson(disabledMap))
            .apply()
        warmCache(context)
    }

    fun removeCustomProvider(context: Context, value: String) {
        val filtered = loadAll(context).filterNot { it.value == value }
        prefs(context).edit().putString(KEY_CUSTOM_MANIFEST, gson.toJson(filtered)).apply()
        warmCache(context)
    }

    fun getRemoteManifestUrl(context: Context): String =
        prefs(context).getString(KEY_REMOTE_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_REMOTE_MANIFEST_URL

    /**
     * Silent background sync saat aplikasi dibuka. Tidak memblokir UI dan aman
     * jika offline (tetap memakai manifest cache / bawaan APK).
     */
    suspend fun autoSyncIfStale(
        context: Context,
        maxAgeMs: Long = DEFAULT_SYNC_INTERVAL_MS
    ): Result<Int> {
        val url = getRemoteManifestUrl(context)
        if (url.isBlank()) return Result.success(0)
        val lastSync = prefs(context).getLong(KEY_LAST_SYNC_MS, 0L)
        if (System.currentTimeMillis() - lastSync < maxAgeMs) return Result.success(0)
        val res = syncFromRemoteUrl(context, url)
        runCatching { syncRemoteHealthReport(context) }
        return res
    }

    suspend fun syncFromRemoteUrl(context: Context, rawUrl: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = ProviderPasteParser.normalizeGitHubRawUrl(rawUrl)
                require(url.startsWith("https://", true)) {
                    "Manifest URL must use https://"
                }
                require(!url.contains("archive.org", true)) {
                    "archive.org is excluded"
                }
                val request = Request.Builder().url(url).get().build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code} fetching manifest")
                    }
                    val body = response.body?.string().orEmpty()
                    val parsed: List<ProviderConfig> = gson.fromJson(body, listType)
                    val safe = parsed.filterNot {
                        it.sourceType == "archive_org" || it.baseUrl.contains("archive.org", ignoreCase = true)
                    }
                    if (safe.isEmpty()) throw IllegalStateException("Remote manifest is empty")
                    prefs(context).edit()
                        .putString(KEY_CUSTOM_MANIFEST, gson.toJson(safe))
                        .putString(KEY_REMOTE_URL, url)
                        .putLong(KEY_LAST_SYNC_MS, System.currentTimeMillis())
                        .apply()
                    warmCache(context)
                    safe.size
                }
            }
        }

    suspend fun syncRemoteHealthReport(
        context: Context,
        url: String = DEFAULT_REMOTE_HEALTH_URL
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(url.startsWith("https://", true)) { "Health report URL must use https://" }
            val request = Request.Builder().url(url).get().build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
                val body = response.body?.string().orEmpty()
                val root = org.json.JSONObject(body)
                val providers = root.optJSONArray("providers") ?: return@use 0
                val map = readHealthMap(context)
                for (i in 0 until providers.length()) {
                    val obj = providers.optJSONObject(i) ?: continue
                    val value = obj.optString("value")
                    if (value.isBlank()) continue
                    val prev = map[value] ?: ProviderHealth(value)
                    map[value] = prev.copy(
                        remoteStatus = obj.optString("status", ""),
                        lastLatencyMs = obj.optLong("latencyMs", prev.lastLatencyMs),
                        lastError = obj.optString("error", "").takeUnless { it == "null" }.orEmpty()
                    )
                }
                prefs(context).edit().putString(KEY_HEALTH_MAP, gson.toJson(map)).apply()
                providers.length()
            }
        }
    }

    fun resetToBundled(context: Context) {
        prefs(context).edit()
            .remove(KEY_CUSTOM_MANIFEST)
            .remove(KEY_DISABLED_OVERRIDES)
            .remove(KEY_PRIORITY_OVERRIDES)
            .remove(KEY_HEALTH_MAP)
            .apply()
        warmCache(context)
    }

    /**
     * Executes [block] against each healthy active provider in [category] ordered by priority,
     * automatically recording health outcomes and falling back when an error or empty result occurs.
     */
    suspend fun <T> executeWithFallback(
        context: Context,
        category: String,
        isValid: (T) -> Boolean = { it != null && (it !is Collection<*> || it.isNotEmpty()) },
        block: suspend (ProviderConfig) -> T
    ): FallbackOutcome<T> {
        val candidates = getHealthyActiveByCategory(context, category)
        val attempted = mutableListOf<String>()
        val errors = linkedMapOf<String, String>()

        for (candidate in candidates) {
            attempted.add(candidate.value)
            val start = System.currentTimeMillis()
            try {
                val data = block(candidate)
                if (isValid(data)) {
                    recordSuccess(context, candidate.value, System.currentTimeMillis() - start)
                    return FallbackOutcome(candidate, data, attempted, errors)
                }
                val msg = "Empty result"
                errors[candidate.value] = msg
                recordFailure(context, candidate.value, msg)
            } catch (e: Exception) {
                val msg = e.message ?: e.javaClass.simpleName
                errors[candidate.value] = msg
                recordFailure(context, candidate.value, msg)
            }
        }

        throw IllegalStateException(
            "All providers failed for '$category'. Attempted=$attempted Errors=$errors"
        )
    }

    private fun readDisabledOverrides(context: Context): MutableMap<String, Boolean> {
        val json = prefs(context).getString(KEY_DISABLED_OVERRIDES, null) ?: return mutableMapOf()
        return runCatching { gson.fromJson<MutableMap<String, Boolean>>(json, boolMapType) }
            .getOrDefault(mutableMapOf())
    }

    private fun readPriorityOverrides(context: Context): MutableMap<String, Int> {
        val json = prefs(context).getString(KEY_PRIORITY_OVERRIDES, null) ?: return mutableMapOf()
        return runCatching { gson.fromJson<MutableMap<String, Int>>(json, intMapType) }
            .getOrDefault(mutableMapOf())
    }

    private fun readHealthMap(context: Context): MutableMap<String, ProviderHealth> {
        val json = prefs(context).getString(KEY_HEALTH_MAP, null) ?: return mutableMapOf()
        return runCatching { gson.fromJson<MutableMap<String, ProviderHealth>>(json, healthMapType) }
            .getOrDefault(mutableMapOf())
    }
}
