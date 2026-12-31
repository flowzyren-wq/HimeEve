package com.himeeve.app.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.himeeve.app.MainActivity
import com.himeeve.app.R
import com.himeeve.app.models.Movie
import com.himeeve.app.models.effectiveReleaseTimestampMs
import com.himeeve.app.models.isEligibleForRilisBaru
import java.util.concurrent.TimeUnit

/**
 * Manages periodic background checking & Android notifications for new Anime, Film,
 * and Tokusatsu releases ("Rilisan Baru HimeEve").
 */
object NewReleaseNotificationManager {

    const val CHANNEL_ID = "himeeve_new_releases"
    const val CHANNEL_NAME = "Rilisan Baru HimeEve"
    const val UNIQUE_WORK = "himeeve_new_release_notifier_work"

    private const val PREFS_NAME = "himeeve_new_release_prefs_v1"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_KNOWN_KEYS = "known_release_keys_ordered"
    private const val MAX_STORED_KEYS = 300
    private const val MAX_NOTIFICATIONS_PER_RUN = 3

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) {
            schedulePeriodicCheck(context)
        } else {
            runCatching { WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK) }
        }
    }

    fun getKnownKeys(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_KNOWN_KEYS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }
    }

    fun saveKnownKeys(context: Context, keys: List<String>) {
        val trimmed = keys.distinct().takeLast(MAX_STORED_KEYS)
        prefs(context).edit().putString(KEY_KNOWN_KEYS, trimmed.joinToString("\n")).apply()
    }

    fun releaseKeyFor(movie: Movie): String =
        "${movie.type}_${movie.id}_${movie.episodeCount}_${movie.releaseDate}"

    /**
     * Compares [latestItems] against previously notified keys in SharedPreferences, dispatches
     * notifications for genuinely new releases without duplicating already-seen keys, and
     * persists updated keys.
     *
     * Exposed with an optional [dispatcher] callback so unit tests can verify exact
     * notification triggers & deduplication deterministically without an Android system tray.
     */
    fun processLatestItems(
        context: Context,
        latestItems: List<Movie>,
        nowMs: Long = System.currentTimeMillis(),
        dispatcher: (Movie) -> Boolean = { movie -> sendReleaseNotification(context, movie) }
    ): List<Movie> {
        if (!isEnabled(context)) return emptyList()
        val known = getKnownKeys(context).toMutableList()
        val knownSet = known.toMutableSet()

        val eligibleSorted = latestItems
            .filter {
                it.id > 0 &&
                    it.title.isNotBlank() &&
                    StreamingContentFilter.isValidStreamingMovie(it) &&
                    it.isEligibleForRilisBaru(nowMs)
            }
            .sortedByDescending { it.effectiveReleaseTimestampMs(nowMs) }

        val newlyDetected = eligibleSorted.filter { movie ->
            releaseKeyFor(movie) !in knownSet
        }
        if (newlyDetected.isEmpty()) return emptyList()

        val notified = mutableListOf<Movie>()
        for (movie in newlyDetected.take(MAX_NOTIFICATIONS_PER_RUN)) {
            if (dispatcher(movie)) {
                notified += movie
            }
        }
        for (movie in newlyDetected) {
            val k = releaseKeyFor(movie)
            if (knownSet.add(k)) known.add(k)
        }
        saveKnownKeys(context, known)
        return notified
    }

    fun buildNotificationContent(movie: Movie): String {
        val genresLower = movie.genres.joinToString(" ") { it.title.lowercase() }
        val isToku = genresLower.contains("tokusatsu") ||
            Regex("\\b(kamen rider|ultraman|super sentai|sentai|garo|zeztz|gavv|gozyuger)\\b", RegexOption.IGNORE_CASE)
                .containsMatchIn(movie.title)
        val isAnime = genresLower.contains("anime") || genresLower.contains("donghua")
        return when {
            isToku -> "Tokusatsu terbaru ${movie.title} baru saja rilis!"
            movie.type == "serie" || isAnime -> {
                val epHint = if (movie.episodeCount > 0) " (Ep ${movie.episodeCount})" else ""
                "Episode terbaru ${movie.title}$epHint baru saja rilis!"
            }
            else -> "Film terbaru ${movie.title} baru saja rilis!"
        }
    }

    fun sendReleaseNotification(context: Context, movie: Movie): Boolean {
        createChannel(context)
        if (!canPostNotifications(context)) return false
        val body = buildNotificationContent(movie)
        val deepLinkUri = Uri.parse(
            "himeeve://details/${movie.type}/${movie.id}?title=${Uri.encode(movie.title)}&poster=${Uri.encode(movie.image.ifBlank { movie.cover })}"
        )
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = deepLinkUri
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val notifId = 3_000_000 + (kotlin.math.abs("${movie.type}_${movie.id}".hashCode()) % 900_000)
        val contentIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_download_notification)
            .setContentTitle("Rilis Baru di HimeEve! 🔥")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        return runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        }.getOrDefault(false)
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
            val ch = manager.getNotificationChannel(CHANNEL_ID)
            if (ch != null && ch.importance == NotificationManager.IMPORTANCE_NONE) return false
        }
        return true
    }

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifikasi otomatis saat anime, film, atau tokusatsu baru rilis di HimeEve."
            }
        )
    }

    fun schedulePeriodicCheck(context: Context): Boolean {
        if (!isEnabled(context)) return false
        createChannel(context)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<NewReleaseNotificationWorker>(4, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        return runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
            true
        }.getOrDefault(false)
    }
}
