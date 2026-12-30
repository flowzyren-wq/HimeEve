package com.himeeve.app.utils

import android.content.Context
import java.util.Locale

data class HimeEveRatingSummary(
    val average: Double = 0.0,
    val count: Int = 0,
    val userRating: Int = 0
)

/**
 * Persists real HimeEve user ratings per title in SharedPreferences.
 * Always starts at 0,0 when no votes have been submitted (never uses dummy scores).
 */
object HimeEveRatingManager {
    private const val PREFS_NAME = "himeeve_user_ratings"

    fun getRatingSummary(context: Context, type: String, id: Int): HimeEveRatingSummary {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "${type}_$id"
        val count = prefs.getInt("${key}_count", 0).coerceAtLeast(0)
        val sum = prefs.getInt("${key}_sum", 0).coerceAtLeast(0)
        val userRating = prefs.getInt("${key}_user", 0).coerceIn(0, 10)
        val avg = if (count > 0) (sum.toDouble() / count.toDouble()).coerceIn(0.0, 10.0) else 0.0
        return HimeEveRatingSummary(average = avg, count = count, userRating = userRating)
    }

    fun submitRating(context: Context, type: String, id: Int, score: Int): HimeEveRatingSummary {
        val clamped = score.coerceIn(1, 10)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "${type}_$id"
        val prevCount = prefs.getInt("${key}_count", 0).coerceAtLeast(0)
        val prevSum = prefs.getInt("${key}_sum", 0).coerceAtLeast(0)
        val prevUser = prefs.getInt("${key}_user", 0).coerceIn(0, 10)

        val newCount = if (prevUser > 0 && prevCount > 0) prevCount else prevCount + 1
        val newSum = if (prevUser > 0 && prevCount > 0) {
            (prevSum - prevUser + clamped).coerceAtLeast(clamped)
        } else {
            prevSum + clamped
        }
        prefs.edit()
            .putInt("${key}_count", newCount)
            .putInt("${key}_sum", newSum)
            .putInt("${key}_user", clamped)
            .apply()
        val avg = (newSum.toDouble() / newCount.toDouble()).coerceIn(0.0, 10.0)
        return HimeEveRatingSummary(average = avg, count = newCount, userRating = clamped)
    }

    fun formatIndonesianScore(score: Double): String {
        val safe = if (score.isFinite() && score >= 0.0) score.coerceAtMost(10.0) else 0.0
        return String.format(Locale("id", "ID"), "%.1f", safe)
    }
}
