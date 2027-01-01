package com.himeeve.app.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.himeeve.app.auth.FirebaseAuthRepository
import com.himeeve.app.auth.HimeEveUser
import com.himeeve.app.models.Movie
import kotlinx.coroutines.tasks.await

/**
 * Cloud persistence for signed-in HimeEve users using the named Firestore database
 * `himeeve-db` on Firebase Starter Tier (`fluid-record-73zd3`).
 *
 * Local SharedPreferences remain the offline-first cache and guest fallback; every
 * call here fails gracefully when Firebase is unconfigured or the user is signed out.
 */
object FirestoreSyncRepository {

    const val DATABASE_ID = "himeeve-db"
    const val LAST_WATCHED_DOC_ID = "last_watched"

    private const val COLLECTION_USERS = "users"
    private const val SUBCOLLECTION_WATCHLIST = "watchlist"
    private const val SUBCOLLECTION_HISTORY = "history"

    private const val MAX_DISPLAY_NAME = 100
    private const val MAX_TITLE = 200
    private const val MAX_DESCRIPTION = 5000
    private const val MAX_URL = 2048
    private const val MAX_YEAR = 2100
    private const val MAX_WATCHLIST_PULL = 200L

    private val ALLOWED_AUTH_METHODS = setOf("email", "phone", "google")
    private val ALLOWED_MEDIA_TYPES = setOf("movie", "serie")

    private fun firestoreOrNull(context: Context): FirebaseFirestore? {
        if (!FirebaseAuthRepository.isConfigured(context)) return null
        return runCatching {
            val app = FirebaseApp.getInstance()
            FirebaseFirestore.getInstance(app, DATABASE_ID)
        }.getOrNull()
    }

    private fun signedInUserOrNull(context: Context): HimeEveUser? =
        FirebaseAuthRepository.currentUser(context)

    /** Pure helper returning the Firestore document ID `(movie|serie)_<id>`, or null if invalid. */
    fun mediaItemDocId(movieId: Int, type: String): String? {
        if (movieId <= 0 || type !in ALLOWED_MEDIA_TYPES) return null
        return "${type}_$movieId"
    }

    /** Pure helper sanitizing a URL to strict HTTPS without whitespace (<= 2048 chars) or empty string. */
    fun sanitizeHttpsUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (
            trimmed.length in 9..MAX_URL &&
            trimmed.startsWith("https://") &&
            trimmed.none { it.isWhitespace() }
        ) trimmed else ""
    }

    /** Pure helper building a user profile document matching `firestore.rules` `isValidUser`. */
    fun sanitizeUserProfile(user: HimeEveUser, nowMs: Long = System.currentTimeMillis()): Map<String, Any>? {
        val cleanUid = user.uid.trim()
        if (cleanUid.isEmpty()) return null
        val cleanName = user.displayName.trim().ifBlank { "Pengguna HimeEve" }.take(MAX_DISPLAY_NAME)
        val cleanMethod = user.method.trim().lowercase().takeIf { it in ALLOWED_AUTH_METHODS } ?: "email"
        val handle = cleanName.lowercase().replace(Regex("[^a-z0-9_]+"), "").ifBlank { "user_${cleanUid.take(6)}" }
        return mapOf(
            "uid" to cleanUid,
            "displayName" to cleanName,
            "username" to "@$handle",
            "handleLower" to handle,
            "method" to cleanMethod,
            "updatedAtMs" to nowMs.coerceAtLeast(0L)
        )
    }

    /** Pure helper building a media item document matching `firestore.rules` `isValidMediaItem`. */
    fun sanitizeForFirestore(
        movie: Movie,
        uid: String,
        nowMs: Long = System.currentTimeMillis()
    ): Map<String, Any>? {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return null
        if (movie.id <= 0 || movie.type !in ALLOWED_MEDIA_TYPES) return null
        val cleanTitle = movie.title.trim().take(MAX_TITLE)
        if (cleanTitle.isEmpty()) return null

        val cleanImdb = if (movie.imdb.isFinite()) movie.imdb.coerceIn(0.0, 10.0) else 0.0
        return mapOf(
            "uid" to cleanUid,
            "movieId" to movie.id.toLong(),
            "type" to movie.type,
            "title" to cleanTitle,
            "description" to movie.description.trim().take(MAX_DESCRIPTION),
            "year" to movie.year.coerceIn(0, MAX_YEAR).toLong(),
            "imdb" to cleanImdb,
            "image" to sanitizeHttpsUrl(movie.image),
            "cover" to sanitizeHttpsUrl(movie.cover),
            "updatedAtMs" to nowMs.coerceAtLeast(0L)
        )
    }

    suspend fun upsertUserProfile(context: Context, user: HimeEveUser): Result<Unit> {
        val db = firestoreOrNull(context)
            ?: return Result.failure(IllegalStateException("Firestore belum siap."))
        val payload = sanitizeUserProfile(user)
            ?: return Result.failure(IllegalArgumentException("Profil pengguna tidak valid."))
        return runCatching {
            db.collection(COLLECTION_USERS)
                .document(user.uid)
                .set(payload)
                .await()
            Unit
        }
    }

    suspend fun syncWatchlistItem(context: Context, movie: Movie, added: Boolean): Result<Unit> {
        val db = firestoreOrNull(context) ?: return Result.success(Unit)
        val user = signedInUserOrNull(context) ?: return Result.success(Unit)
        val docId = mediaItemDocId(movie.id, movie.type)
            ?: return Result.failure(IllegalArgumentException("Item watchlist tidak valid."))
        val docRef = db.collection(COLLECTION_USERS)
            .document(user.uid)
            .collection(SUBCOLLECTION_WATCHLIST)
            .document(docId)

        return runCatching {
            if (added) {
                val payload = sanitizeForFirestore(movie, user.uid)
                    ?: error("Data watchlist tidak memenuhi validasi.")
                docRef.set(payload).await()
            } else {
                docRef.delete().await()
            }
            Unit
        }
    }

    suspend fun pullWatchlist(context: Context): Result<List<Movie>> {
        val db = firestoreOrNull(context) ?: return Result.success(emptyList())
        val user = signedInUserOrNull(context) ?: return Result.success(emptyList())
        return runCatching {
            val snapshot = db.collection(COLLECTION_USERS)
                .document(user.uid)
                .collection(SUBCOLLECTION_WATCHLIST)
                .orderBy("updatedAtMs", Query.Direction.DESCENDING)
                .limit(MAX_WATCHLIST_PULL)
                .get()
                .await()
            snapshot.documents.mapNotNull { doc ->
                mapToMovie(
                    movieId = doc.getLong("movieId")?.toInt(),
                    type = doc.getString("type"),
                    title = doc.getString("title"),
                    description = doc.getString("description"),
                    year = doc.getLong("year")?.toInt(),
                    imdb = doc.getDouble("imdb"),
                    image = doc.getString("image"),
                    cover = doc.getString("cover")
                )
            }
        }
    }

    suspend fun syncLastWatched(context: Context, movie: Movie): Result<Unit> {
        val db = firestoreOrNull(context) ?: return Result.success(Unit)
        val user = signedInUserOrNull(context) ?: return Result.success(Unit)
        val payload = sanitizeForFirestore(movie, user.uid)
            ?: return Result.failure(IllegalArgumentException("Riwayat tontonan tidak valid."))
        return runCatching {
            db.collection(COLLECTION_USERS)
                .document(user.uid)
                .collection(SUBCOLLECTION_HISTORY)
                .document(LAST_WATCHED_DOC_ID)
                .set(payload)
                .await()
            Unit
        }
    }

    suspend fun pullLastWatched(context: Context): Result<Movie?> {
        val db = firestoreOrNull(context) ?: return Result.success(null)
        val user = signedInUserOrNull(context) ?: return Result.success(null)
        return runCatching {
            val doc = db.collection(COLLECTION_USERS)
                .document(user.uid)
                .collection(SUBCOLLECTION_HISTORY)
                .document(LAST_WATCHED_DOC_ID)
                .get()
                .await()
            if (!doc.exists()) return@runCatching null
            mapToMovie(
                movieId = doc.getLong("movieId")?.toInt(),
                type = doc.getString("type"),
                title = doc.getString("title"),
                description = doc.getString("description"),
                year = doc.getLong("year")?.toInt(),
                imdb = doc.getDouble("imdb"),
                image = doc.getString("image"),
                cover = doc.getString("cover")
            )
        }
    }

    suspend fun syncWatchHistoryEntry(context: Context, entry: com.himeeve.app.utils.WatchHistoryEntry): Result<Unit> {
        val db = firestoreOrNull(context) ?: return Result.success(Unit)
        val user = signedInUserOrNull(context) ?: return Result.success(Unit)
        val docId = mediaItemDocId(entry.id, entry.type)
            ?: return Result.failure(IllegalArgumentException("Entri riwayat tidak valid."))
        val payload = mapOf(
            "uid" to user.uid,
            "movieId" to entry.id.toLong(),
            "type" to entry.type,
            "title" to entry.title.trim().take(MAX_TITLE),
            "posterUrl" to sanitizeHttpsUrl(entry.posterUrl),
            "coverUrl" to sanitizeHttpsUrl(entry.coverUrl),
            "category" to entry.category.take(32),
            "seasonNumber" to entry.seasonNumber.coerceAtLeast(0).toLong(),
            "episodeNumber" to entry.episodeNumber.coerceAtLeast(0).toLong(),
            "episodeTitle" to entry.episodeTitle.take(MAX_TITLE),
            "positionMs" to entry.positionMs.coerceAtLeast(0L),
            "durationMs" to entry.durationMs.coerceAtLeast(0L),
            "updatedAtMs" to entry.updatedAtMs.coerceAtLeast(0L)
        )
        return runCatching {
            db.collection(COLLECTION_USERS)
                .document(user.uid)
                .collection("watch_history")
                .document(docId)
                .set(payload)
                .await()
            Unit
        }
    }

    suspend fun pullWatchHistory(context: Context): Result<List<com.himeeve.app.utils.WatchHistoryEntry>> {
        val db = firestoreOrNull(context) ?: return Result.success(emptyList())
        val user = signedInUserOrNull(context) ?: return Result.success(emptyList())
        return runCatching {
            val snap = db.collection(COLLECTION_USERS)
                .document(user.uid)
                .collection("watch_history")
                .orderBy("updatedAtMs", Query.Direction.DESCENDING)
                .limit(100)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val movieId = (doc.getLong("movieId") ?: 0L).toInt()
                val type = doc.getString("type") ?: return@mapNotNull null
                val title = doc.getString("title")?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                if (movieId <= 0 || type !in ALLOWED_MEDIA_TYPES) return@mapNotNull null
                com.himeeve.app.utils.WatchHistoryEntry(
                    key = "${type}_$movieId",
                    id = movieId,
                    type = type,
                    title = title,
                    posterUrl = sanitizeHttpsUrl(doc.getString("posterUrl").orEmpty()),
                    coverUrl = sanitizeHttpsUrl(doc.getString("coverUrl").orEmpty()),
                    category = doc.getString("category") ?: "film",
                    seasonNumber = (doc.getLong("seasonNumber") ?: 0L).toInt().coerceAtLeast(0),
                    episodeNumber = (doc.getLong("episodeNumber") ?: 0L).toInt().coerceAtLeast(0),
                    episodeTitle = doc.getString("episodeTitle").orEmpty(),
                    positionMs = (doc.getLong("positionMs") ?: 0L).coerceAtLeast(0L),
                    durationMs = (doc.getLong("durationMs") ?: 0L).coerceAtLeast(0L),
                    updatedAtMs = (doc.getLong("updatedAtMs") ?: 0L).coerceAtLeast(0L)
                )
            }
        }
    }

    /** Pure helper mapping Firestore fields back to a domain [Movie], or null if incomplete/invalid. */
    fun mapToMovie(
        movieId: Int?,
        type: String?,
        title: String?,
        description: String?,
        year: Int?,
        imdb: Double?,
        image: String?,
        cover: String?
    ): Movie? {
        val id = movieId ?: return null
        val cleanType = type?.takeIf { it in ALLOWED_MEDIA_TYPES } ?: return null
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (id <= 0) return null
        val safeImdb = imdb?.takeIf { it.isFinite() }?.coerceIn(0.0, 10.0) ?: 0.0
        return Movie(
            id = id,
            type = cleanType,
            title = cleanTitle.take(MAX_TITLE),
            description = description.orEmpty().take(MAX_DESCRIPTION),
            year = (year ?: 0).coerceIn(0, MAX_YEAR),
            imdb = safeImdb,
            image = sanitizeHttpsUrl(image.orEmpty()),
            cover = sanitizeHttpsUrl(cover.orEmpty())
        )
    }
}
