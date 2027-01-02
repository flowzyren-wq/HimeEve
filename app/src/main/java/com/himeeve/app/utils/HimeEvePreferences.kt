package com.himeeve.app.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import coil.Coil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.io.File

private val Context.himeEveDataStore: DataStore<Preferences> by preferencesDataStore(name = "himeeve_preferences_v2")

data class HimeEveSettingsSnapshot(
    val defaultVideoQuality: String = "Otomatis",
    val autoNextEpisode: Boolean = true,
    val autoPipEnabled: Boolean = true,
    val subtitleSize: String = "Sedang",
    val downloadWifiOnly: Boolean = false,
    val newReleaseNotifEnabled: Boolean = true,
    val profileDisplayName: String = "",
    val profileBio: String = "",
    val profileAvatarType: String = "none",
    val profileAvatarValue: String = "",
    val profileBannerPath: String = "",
    val ownedAvatarBorders: Set<String> = emptySet(),
    val equippedAvatarBorderId: String = "",
    val spentCrystalNd: Int = 0,
    val commentCrystalNdEarned: Int = 0,
    val rewardedCommentEpisodes: Set<String> = emptySet()
)

/**
 * Real Jetpack DataStore-backed preferences for HimeEve v2.0+.
 * Shared by SettingsScreen, PlayerScreen, Downloads, ProfileScreen, and DetailsScreen.
 */
object HimeEvePreferences {
    val KEY_DEFAULT_QUALITY = stringPreferencesKey("default_video_quality")
    val KEY_AUTO_NEXT = booleanPreferencesKey("auto_next_episode")
    val KEY_AUTO_PIP = booleanPreferencesKey("auto_pip_enabled")
    val KEY_SUBTITLE_SIZE = stringPreferencesKey("subtitle_size")
    val KEY_DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
    val KEY_NEW_RELEASE_NOTIF = booleanPreferencesKey("new_release_notif_enabled")
    val KEY_PROFILE_DISPLAY_NAME = stringPreferencesKey("profile_display_name")
    val KEY_PROFILE_BIO = stringPreferencesKey("profile_bio")
    val KEY_PROFILE_AVATAR_TYPE = stringPreferencesKey("profile_avatar_type")
    val KEY_PROFILE_AVATAR_VALUE = stringPreferencesKey("profile_avatar_value")
    val KEY_PROFILE_BANNER_PATH = stringPreferencesKey("profile_banner_path")
    val KEY_OWNED_AVATAR_BORDERS = stringSetPreferencesKey("owned_avatar_borders")
    val KEY_EQUIPPED_AVATAR_BORDER = stringPreferencesKey("equipped_avatar_border")
    val KEY_SPENT_CRYSTAL_ND = intPreferencesKey("spent_crystal_nd")
    val KEY_COMMENT_CRYSTAL_ND_EARNED = intPreferencesKey("comment_crystal_nd_earned")
    val KEY_REWARDED_COMMENT_EPISODES = stringSetPreferencesKey("rewarded_comment_episodes")

    val QUALITY_OPTIONS = listOf("Otomatis", "1080p", "720p", "480p")
    val SUBTITLE_SIZE_OPTIONS = listOf("Kecil", "Sedang", "Besar")

    fun observeSettings(context: Context): Flow<HimeEveSettingsSnapshot> {
        return context.applicationContext.himeEveDataStore.data.map { prefs ->
            HimeEveSettingsSnapshot(
                defaultVideoQuality = prefs[KEY_DEFAULT_QUALITY] ?: "Otomatis",
                autoNextEpisode = prefs[KEY_AUTO_NEXT] ?: true,
                autoPipEnabled = prefs[KEY_AUTO_PIP] ?: true,
                subtitleSize = prefs[KEY_SUBTITLE_SIZE] ?: "Sedang",
                downloadWifiOnly = prefs[KEY_DOWNLOAD_WIFI_ONLY] ?: false,
                newReleaseNotifEnabled = prefs[KEY_NEW_RELEASE_NOTIF] ?: NewReleaseNotificationManager.isEnabled(context),
                profileDisplayName = prefs[KEY_PROFILE_DISPLAY_NAME] ?: "",
                profileBio = prefs[KEY_PROFILE_BIO] ?: "",
                profileAvatarType = prefs[KEY_PROFILE_AVATAR_TYPE] ?: "none",
                profileAvatarValue = prefs[KEY_PROFILE_AVATAR_VALUE] ?: "",
                profileBannerPath = prefs[KEY_PROFILE_BANNER_PATH] ?: "",
                ownedAvatarBorders = prefs[KEY_OWNED_AVATAR_BORDERS] ?: emptySet(),
                equippedAvatarBorderId = prefs[KEY_EQUIPPED_AVATAR_BORDER] ?: "",
                spentCrystalNd = (prefs[KEY_SPENT_CRYSTAL_ND] ?: 0).coerceAtLeast(0),
                commentCrystalNdEarned = (prefs[KEY_COMMENT_CRYSTAL_ND_EARNED] ?: 0).coerceAtLeast(0),
                rewardedCommentEpisodes = prefs[KEY_REWARDED_COMMENT_EPISODES] ?: emptySet()
            )
        }
    }

    fun getSnapshotBlocking(context: Context): HimeEveSettingsSnapshot = runBlocking {
        observeSettings(context).first()
    }

    suspend fun setDefaultVideoQuality(context: Context, quality: String) {
        val normalized = if (quality in QUALITY_OPTIONS) quality else "Otomatis"
        context.applicationContext.himeEveDataStore.edit { it[KEY_DEFAULT_QUALITY] = normalized }
    }

    suspend fun setAutoNextEpisode(context: Context, enabled: Boolean) {
        context.applicationContext.himeEveDataStore.edit { it[KEY_AUTO_NEXT] = enabled }
    }

    suspend fun setAutoPipEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.himeEveDataStore.edit { it[KEY_AUTO_PIP] = enabled }
    }

    suspend fun setSubtitleSize(context: Context, size: String) {
        val normalized = if (size in SUBTITLE_SIZE_OPTIONS) size else "Sedang"
        context.applicationContext.himeEveDataStore.edit { it[KEY_SUBTITLE_SIZE] = normalized }
    }

    suspend fun setDownloadWifiOnly(context: Context, enabled: Boolean) {
        context.applicationContext.himeEveDataStore.edit { it[KEY_DOWNLOAD_WIFI_ONLY] = enabled }
    }

    suspend fun setNewReleaseNotifEnabled(context: Context, enabled: Boolean) {
        NewReleaseNotificationManager.setEnabled(context, enabled)
        context.applicationContext.himeEveDataStore.edit { it[KEY_NEW_RELEASE_NOTIF] = enabled }
    }

    suspend fun setProfileInfo(
        context: Context,
        displayName: String,
        bio: String,
        avatarType: String,
        avatarValue: String
    ) {
        val normalizedType = when (avatarType) {
            "preset", "file", "none" -> avatarType
            else -> "none"
        }
        context.applicationContext.himeEveDataStore.edit { prefs ->
            prefs[KEY_PROFILE_DISPLAY_NAME] = displayName.trim().take(40)
            prefs[KEY_PROFILE_BIO] = bio.trim().take(120)
            prefs[KEY_PROFILE_AVATAR_TYPE] = normalizedType
            prefs[KEY_PROFILE_AVATAR_VALUE] = avatarValue
        }
    }

    suspend fun setProfileBannerPath(context: Context, bannerPath: String) {
        context.applicationContext.himeEveDataStore.edit { prefs ->
            prefs[KEY_PROFILE_BANNER_PATH] = bannerPath.trim()
        }
    }

    suspend fun purchaseAvatarBorder(context: Context, borderId: String, price: Int) {
        val safePrice = price.coerceAtLeast(0)
        context.applicationContext.himeEveDataStore.edit { prefs ->
            val currentOwned = prefs[KEY_OWNED_AVATAR_BORDERS] ?: emptySet()
            if (borderId !in currentOwned) {
                prefs[KEY_OWNED_AVATAR_BORDERS] = currentOwned + borderId
                val spent = (prefs[KEY_SPENT_CRYSTAL_ND] ?: 0).coerceAtLeast(0)
                prefs[KEY_SPENT_CRYSTAL_ND] = spent + safePrice
            }
            prefs[KEY_EQUIPPED_AVATAR_BORDER] = borderId
        }
    }

    suspend fun equipAvatarBorder(context: Context, borderId: String?) {
        context.applicationContext.himeEveDataStore.edit { prefs ->
            prefs[KEY_EQUIPPED_AVATAR_BORDER] = borderId?.trim().orEmpty()
        }
    }

    suspend fun awardCommentCrystalNd(context: Context, episodeKey: String, amount: Int = 5): Boolean {
        val normalizedKey = episodeKey.trim().lowercase()
        if (normalizedKey.isBlank() || amount <= 0) return false
        var awarded = false
        context.applicationContext.himeEveDataStore.edit { prefs ->
            val rewarded = prefs[KEY_REWARDED_COMMENT_EPISODES] ?: emptySet()
            if (normalizedKey !in rewarded) {
                prefs[KEY_REWARDED_COMMENT_EPISODES] = rewarded + normalizedKey
                val current = (prefs[KEY_COMMENT_CRYSTAL_ND_EARNED] ?: 0).coerceAtLeast(0)
                prefs[KEY_COMMENT_CRYSTAL_ND_EARNED] = current + amount
                awarded = true
            }
        }
        return awarded
    }

    fun subtitleSizeSp(sizeLabel: String): Float = when (sizeLabel) {
        "Kecil" -> 14f
        "Besar" -> 22f
        else -> 18f
    }

    fun computeAppCacheBytes(context: Context): Long {
        val appCtx = context.applicationContext
        var total = 0L
        val dirs = listOfNotNull(appCtx.cacheDir, appCtx.externalCacheDir)
        for (dir in dirs) {
            total += dirSize(dir)
        }
        return total
    }

    fun formatCacheMb(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb < 0.1) "0.1 MB" else String.format(java.util.Locale.US, "%.1f MB", mb)
    }

    fun clearAppCache(context: Context) {
        val appCtx = context.applicationContext
        runCatching {
            val loader = Coil.imageLoader(appCtx)
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        }
        runCatching { appCtx.cacheDir?.deleteRecursively() }
        runCatching { appCtx.externalCacheDir?.deleteRecursively() }
        runCatching { appCtx.cacheDir?.mkdirs() }
    }

    fun clearSearchAndWatchHistory(context: Context) {
        val appCtx = context.applicationContext
        runCatching { WatchHistoryManager.clearAll(appCtx) }
        runCatching {
            appCtx.getSharedPreferences("himeeve_recommendations", Context.MODE_PRIVATE)
                .edit().clear().apply()
        }
        runCatching {
            appCtx.getSharedPreferences("himeeve_search_history", Context.MODE_PRIVATE)
                .edit().clear().apply()
        }
    }

    private fun dirSize(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        if (file.isFile) return file.length()
        val children = file.listFiles() ?: return 0L
        var sum = 0L
        for (c in children) sum += dirSize(c)
        return sum
    }
}
