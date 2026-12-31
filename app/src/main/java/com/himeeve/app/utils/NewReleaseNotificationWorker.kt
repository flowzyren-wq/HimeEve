package com.himeeve.app.utils

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.himeeve.app.repository.MovieRepository

/**
 * Background CoroutineWorker checking active providers every 4 hours for newly posted
 * Anime, Film, and Tokusatsu releases and dispatching "Rilis Baru di HimeEve!" notifications.
 */
class NewReleaseNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!NewReleaseNotificationManager.isEnabled(applicationContext)) {
            return Result.success()
        }
        return runCatching {
            val latest = MovieRepository().fetchLatestReleases(forceRefresh = true)
            if (latest.isNotEmpty()) {
                NewReleaseNotificationManager.processLatestItems(
                    context = applicationContext,
                    latestItems = latest
                )
            }
            Result.success()
        }.getOrElse { Result.retry() }
    }
}
