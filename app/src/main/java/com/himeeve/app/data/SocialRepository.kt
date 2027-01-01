package com.himeeve.app.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.himeeve.app.auth.FirebaseAuthRepository
import com.himeeve.app.auth.HimeEveUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CommentItem(
    val id: String,
    val mediaKey: String,
    val mediaTitle: String = "",
    val mediaType: String = "movie",
    val mediaId: Int = 0,
    val authorUid: String,
    val authorName: String,
    val authorAvatar: String = "",
    val body: String,
    val parentId: String = "",
    val replyToName: String = "",
    val likeCount: Int = 0,
    val likedByMe: Boolean = false,
    val createdAtMs: Long = 0L
)

enum class InboxNotifType(val key: String) {
    COMMENT_LIKE("comment_like"),
    COMMENT_REPLY("comment_reply"),
    MENTION("mention"),
    NEW_FOLLOWER("new_follower"),
    ANNOUNCEMENT("announcement"),
    ACCOUNT("account");

    companion object {
        fun fromKey(raw: String): InboxNotifType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: ACCOUNT
    }
}

data class InboxNotification(
    val id: String,
    val type: InboxNotifType,
    val actorUid: String = "",
    val actorName: String,
    val actorAvatar: String = "",
    val message: String,
    val mediaType: String = "",
    val mediaId: Int = 0,
    val mediaTitle: String = "",
    val commentId: String = "",
    val read: Boolean = false,
    val createdAtMs: Long = 0L
)

data class SocialProfileSummary(
    val uid: String,
    val displayName: String,
    val username: String,
    val avatarUrl: String = "",
    val followingCount: Int = 0,
    val fansCount: Int = 0
)

data class NotificationPreferences(
    val likesEnabled: Boolean = true,
    val repliesEnabled: Boolean = true,
    val mentionsEnabled: Boolean = true,
    val followersEnabled: Boolean = true,
    val releasesEnabled: Boolean = true
)

/**
 * Integrated social & inbox repository for HimeEve.
 *
 * Uses named Firestore database `himeeve-db` for authenticated persistence of comments,
 * likes, nested replies, @mentions, follow/fans relationships, content/comment reports,
 * and Inbox notifications, backed by local SharedPreferences cache so UI remains responsive
 * offline and respects user notification preferences.
 */
object SocialRepository {

    private const val DATABASE_ID = FirestoreSyncRepository.DATABASE_ID
    private const val COL_USERS = "users"
    private const val COL_MEDIA_COMMENTS = "media_comments"
    private const val SUB_COMMENTS = "comments"
    private const val SUB_LIKES = "likes"
    private const val SUB_FOLLOWING = "following"
    private const val SUB_FOLLOWERS = "followers"
    private const val SUB_INBOX = "inbox"
    private const val COL_REPORTS = "content_reports"

    private const val PREF_SOCIAL = "himeeve_social_cache_v1"
    private const val KEY_INBOX_PREFS = "notif_prefs"
    private const val MAX_COMMENT_LENGTH = 600
    private const val MAX_COMMENTS_FETCH = 60L
    private const val MAX_INBOX_FETCH = 50L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_SOCIAL, Context.MODE_PRIVATE)

    private fun firestoreOrNull(context: Context): FirebaseFirestore? {
        if (!FirebaseAuthRepository.isConfigured(context)) return null
        return runCatching {
            val app = FirebaseApp.getInstance()
            FirebaseFirestore.getInstance(app, DATABASE_ID)
        }.getOrNull()
    }

    fun mediaKey(type: String, id: Int): String = "${type}_$id"

    fun getNotificationPreferences(context: Context): NotificationPreferences {
        val raw = runCatching { prefs(context).getString(KEY_INBOX_PREFS, null) }.getOrNull()
            ?: return NotificationPreferences()
        return runCatching {
            val o = JSONObject(raw)
            NotificationPreferences(
                likesEnabled = o.optBoolean("likes", true),
                repliesEnabled = o.optBoolean("replies", true),
                mentionsEnabled = o.optBoolean("mentions", true),
                followersEnabled = o.optBoolean("followers", true),
                releasesEnabled = o.optBoolean("releases", true)
            )
        }.getOrDefault(NotificationPreferences())
    }

    fun saveNotificationPreferences(context: Context, np: NotificationPreferences) {
        val json = JSONObject().apply {
            put("likes", np.likesEnabled)
            put("replies", np.repliesEnabled)
            put("mentions", np.mentionsEnabled)
            put("followers", np.followersEnabled)
            put("releases", np.releasesEnabled)
        }.toString()
        runCatching { prefs(context).edit().putString(KEY_INBOX_PREFS, json).apply() }
    }

    suspend fun loadProfileSummary(context: Context, user: HimeEveUser): SocialProfileSummary =
        withContext(Dispatchers.IO) {
            val handle = user.displayName.lowercase()
                .replace(Regex("[^a-z0-9_]+"), "")
                .ifBlank { "user_${user.uid.take(6)}" }
            val fallback = SocialProfileSummary(
                uid = user.uid,
                displayName = user.displayName,
                username = "@$handle",
                followingCount = 0,
                fansCount = 0
            )
            val db = firestoreOrNull(context) ?: return@withContext fallback
            runCatching {
                val doc = db.collection(COL_USERS).document(user.uid).get().await()
                val followingSnap = db.collection(COL_USERS).document(user.uid)
                    .collection(SUB_FOLLOWING).get().await()
                val followersSnap = db.collection(COL_USERS).document(user.uid)
                    .collection(SUB_FOLLOWERS).get().await()
                SocialProfileSummary(
                    uid = user.uid,
                    displayName = doc.getString("displayName")?.takeIf { it.isNotBlank() } ?: user.displayName,
                    username = doc.getString("username")?.takeIf { it.isNotBlank() } ?: "@$handle",
                    avatarUrl = doc.getString("avatarUrl").orEmpty(),
                    followingCount = followingSnap.size(),
                    fansCount = followersSnap.size()
                )
            }.getOrDefault(fallback)
        }

    suspend fun fetchComments(
        context: Context,
        mediaType: String,
        mediaId: Int
    ): List<CommentItem> = withContext(Dispatchers.IO) {
        val mKey = mediaKey(mediaType, mediaId)
        val currentUser = FirebaseAuthRepository.currentUser(context)
        val db = firestoreOrNull(context)
        if (db == null) {
            return@withContext readCachedComments(context, mKey)
        }
        val remote = runCatching {
            val snap = db.collection(COL_MEDIA_COMMENTS)
                .document(mKey)
                .collection(SUB_COMMENTS)
                .orderBy("createdAtMs", Query.Direction.DESCENDING)
                .limit(MAX_COMMENTS_FETCH)
                .get()
                .await()

            snap.documents.mapNotNull { doc ->
                val body = doc.getString("body")?.trim().orEmpty()
                val authorUid = doc.getString("authorUid").orEmpty()
                if (body.isBlank() || authorUid.isBlank()) return@mapNotNull null
                val likedByMe = if (currentUser != null) {
                    runCatching {
                        doc.reference.collection(SUB_LIKES).document(currentUser.uid).get().await().exists()
                    }.getOrDefault(false)
                } else false

                CommentItem(
                    id = doc.id,
                    mediaKey = mKey,
                    mediaTitle = doc.getString("mediaTitle").orEmpty(),
                    mediaType = doc.getString("mediaType") ?: mediaType,
                    mediaId = (doc.getLong("mediaId") ?: mediaId.toLong()).toInt(),
                    authorUid = authorUid,
                    authorName = doc.getString("authorName")?.ifBlank { "Pengguna HimeEve" } ?: "Pengguna HimeEve",
                    authorAvatar = doc.getString("authorAvatar").orEmpty(),
                    body = body,
                    parentId = doc.getString("parentId").orEmpty(),
                    replyToName = doc.getString("replyToName").orEmpty(),
                    likeCount = (doc.getLong("likeCount") ?: 0L).toInt().coerceAtLeast(0),
                    likedByMe = likedByMe,
                    createdAtMs = doc.getLong("createdAtMs") ?: 0L
                )
            }
        }.getOrNull()

        if (remote != null) {
            writeCachedComments(context, mKey, remote)
            remote
        } else {
            readCachedComments(context, mKey)
        }
    }

    suspend fun postComment(
        context: Context,
        mediaType: String,
        mediaId: Int,
        mediaTitle: String,
        rawBody: String,
        parentComment: CommentItem? = null
    ): Result<CommentItem> = withContext(Dispatchers.IO) {
        val cleanBody = rawBody.trim().take(MAX_COMMENT_LENGTH)
        if (cleanBody.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Komentar tidak boleh kosong."))
        }
        val user = FirebaseAuthRepository.currentUser(context)
            ?: return@withContext Result.failure(IllegalStateException("Masuk ke akun HimeEve untuk menulis komentar."))
        val db = firestoreOrNull(context)
            ?: return@withContext Result.failure(IllegalStateException("Layanan komentar cloud belum terkonfigurasi."))

        val mKey = mediaKey(mediaType, mediaId)
        val commentId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val parentId = parentComment?.let { if (it.parentId.isNotBlank()) it.parentId else it.id }.orEmpty()
        val replyToName = parentComment?.authorName.orEmpty()

        val payload = hashMapOf<String, Any>(
            "id" to commentId,
            "mediaKey" to mKey,
            "mediaType" to mediaType,
            "mediaId" to mediaId.toLong(),
            "mediaTitle" to mediaTitle.take(180),
            "authorUid" to user.uid,
            "authorName" to user.displayName.take(100),
            "authorAvatar" to "",
            "body" to cleanBody,
            "parentId" to parentId,
            "replyToName" to replyToName,
            "likeCount" to 0L,
            "createdAtMs" to now
        )

        runCatching {
            db.collection(COL_MEDIA_COMMENTS)
                .document(mKey)
                .collection(SUB_COMMENTS)
                .document(commentId)
                .set(payload)
                .await()

            // Dispatch inbox notification on reply to another user
            if (parentComment != null && parentComment.authorUid != user.uid) {
                pushInboxNotification(
                    db = db,
                    targetUid = parentComment.authorUid,
                    type = InboxNotifType.COMMENT_REPLY,
                    actorUid = user.uid,
                    actorName = user.displayName,
                    message = "membalas komentarmu di $mediaTitle: \"${cleanBody.take(70)}\"",
                    mediaType = mediaType,
                    mediaId = mediaId,
                    mediaTitle = mediaTitle,
                    commentId = commentId
                )
            }

            // Detect @mentions and notify matched users by handle/displayName if found
            val mentions = Regex("@([a-zA-Z0-9_]{2,30})").findAll(cleanBody)
                .map { it.groupValues[1].lowercase() }
                .distinct()
                .take(3)
                .toList()
            for (handle in mentions) {
                runCatching {
                    val userSnap = db.collection(COL_USERS)
                        .whereEqualTo("handleLower", handle)
                        .limit(1)
                        .get()
                        .await()
                    val targetUid = userSnap.documents.firstOrNull()?.id
                    if (!targetUid.isNullOrBlank() && targetUid != user.uid && targetUid != parentComment?.authorUid) {
                        pushInboxNotification(
                            db = db,
                            targetUid = targetUid,
                            type = InboxNotifType.MENTION,
                            actorUid = user.uid,
                            actorName = user.displayName,
                            message = "menyebutmu di $mediaTitle: \"${cleanBody.take(70)}\"",
                            mediaType = mediaType,
                            mediaId = mediaId,
                            mediaTitle = mediaTitle,
                            commentId = commentId
                        )
                    }
                }
            }

            val created = CommentItem(
                id = commentId,
                mediaKey = mKey,
                mediaTitle = mediaTitle,
                mediaType = mediaType,
                mediaId = mediaId,
                authorUid = user.uid,
                authorName = user.displayName,
                body = cleanBody,
                parentId = parentId,
                replyToName = replyToName,
                likeCount = 0,
                likedByMe = false,
                createdAtMs = now
            )
            val cached = readCachedComments(context, mKey)
            writeCachedComments(context, mKey, listOf(created) + cached)
            created
        }
    }

    suspend fun toggleCommentLike(
        context: Context,
        comment: CommentItem
    ): Result<CommentItem> = withContext(Dispatchers.IO) {
        val user = FirebaseAuthRepository.currentUser(context)
            ?: return@withContext Result.failure(IllegalStateException("Masuk untuk menyukai komentar."))
        val db = firestoreOrNull(context)
            ?: return@withContext Result.failure(IllegalStateException("Layanan komentar cloud belum terkonfigurasi."))

        runCatching {
            val commentRef = db.collection(COL_MEDIA_COMMENTS)
                .document(comment.mediaKey)
                .collection(SUB_COMMENTS)
                .document(comment.id)
            val likeRef = commentRef.collection(SUB_LIKES).document(user.uid)
            val exists = likeRef.get().await().exists()
            val newLiked: Boolean
            val delta: Long
            if (exists) {
                newLiked = false
                delta = -1L
                db.runBatch { batch ->
                    batch.delete(likeRef)
                    batch.update(commentRef, "likeCount", FieldValue.increment(delta))
                }.await()
            } else {
                newLiked = true
                delta = 1L
                db.runBatch { batch ->
                    batch.set(likeRef, mapOf("uid" to user.uid, "createdAtMs" to System.currentTimeMillis()))
                    batch.update(commentRef, "likeCount", FieldValue.increment(delta))
                }.await()
                if (comment.authorUid != user.uid) {
                    pushInboxNotification(
                        db = db,
                        targetUid = comment.authorUid,
                        type = InboxNotifType.COMMENT_LIKE,
                        actorUid = user.uid,
                        actorName = user.displayName,
                        message = "menyukai komentarmu: \"${comment.body.take(65)}\"",
                        mediaType = comment.mediaType,
                        mediaId = comment.mediaId,
                        mediaTitle = comment.mediaTitle,
                        commentId = comment.id
                    )
                }
            }
            comment.copy(
                likedByMe = newLiked,
                likeCount = (comment.likeCount + delta.toInt()).coerceAtLeast(0)
            )
        }
    }

    suspend fun deleteComment(context: Context, comment: CommentItem): Result<Unit> =
        withContext(Dispatchers.IO) {
            val user = FirebaseAuthRepository.currentUser(context)
                ?: return@withContext Result.failure(IllegalStateException("Harus login."))
            if (comment.authorUid != user.uid) {
                return@withContext Result.failure(IllegalStateException("Hanya pemilik komentar yang dapat menghapus."))
            }
            val db = firestoreOrNull(context)
                ?: return@withContext Result.failure(IllegalStateException("Cloud belum siap."))
            runCatching {
                db.collection(COL_MEDIA_COMMENTS)
                    .document(comment.mediaKey)
                    .collection(SUB_COMMENTS)
                    .document(comment.id)
                    .delete()
                    .await()
                Unit
            }
        }

    suspend fun toggleFollowUser(
        context: Context,
        targetUid: String,
        targetName: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val user = FirebaseAuthRepository.currentUser(context)
            ?: return@withContext Result.failure(IllegalStateException("Masuk untuk mengikuti pengguna."))
        if (targetUid == user.uid || targetUid.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Tidak bisa mengikuti diri sendiri."))
        }
        val db = firestoreOrNull(context)
            ?: return@withContext Result.failure(IllegalStateException("Cloud belum siap."))
        runCatching {
            val followingRef = db.collection(COL_USERS).document(user.uid)
                .collection(SUB_FOLLOWING).document(targetUid)
            val followerRef = db.collection(COL_USERS).document(targetUid)
                .collection(SUB_FOLLOWERS).document(user.uid)
            val already = followingRef.get().await().exists()
            val cleanTargetName = targetName.trim().ifBlank { "Pengguna HimeEve" }.take(100)
            val cleanMyName = user.displayName.trim().ifBlank { "Pengguna HimeEve" }.take(100)
            if (already) {
                db.runBatch { batch ->
                    batch.delete(followingRef)
                    batch.delete(followerRef)
                }.await()
                false
            } else {
                val now = System.currentTimeMillis()
                db.runBatch { batch ->
                    batch.set(followingRef, mapOf("uid" to targetUid, "displayName" to cleanTargetName, "createdAtMs" to now))
                    batch.set(followerRef, mapOf("uid" to user.uid, "displayName" to cleanMyName, "createdAtMs" to now))
                }.await()
                pushInboxNotification(
                    db = db,
                    targetUid = targetUid,
                    type = InboxNotifType.NEW_FOLLOWER,
                    actorUid = user.uid,
                    actorName = cleanMyName,
                    message = "mulai mengikutimu di HimeEve."
                )
                true
            }
        }
    }

    suspend fun isFollowing(context: Context, targetUid: String): Boolean = withContext(Dispatchers.IO) {
        val user = FirebaseAuthRepository.currentUser(context) ?: return@withContext false
        val db = firestoreOrNull(context) ?: return@withContext false
        runCatching {
            db.collection(COL_USERS).document(user.uid)
                .collection(SUB_FOLLOWING).document(targetUid).get().await().exists()
        }.getOrDefault(false)
    }

    suspend fun listConnections(context: Context, fansMode: Boolean): List<SocialProfileSummary> =
        withContext(Dispatchers.IO) {
            val user = FirebaseAuthRepository.currentUser(context) ?: return@withContext emptyList()
            val db = firestoreOrNull(context) ?: return@withContext emptyList()
            val sub = if (fansMode) SUB_FOLLOWERS else SUB_FOLLOWING
            runCatching {
                val snap = db.collection(COL_USERS).document(user.uid)
                    .collection(sub)
                    .orderBy("createdAtMs", Query.Direction.DESCENDING)
                    .limit(100)
                    .get()
                    .await()
                snap.documents.map { d ->
                    val name = d.getString("displayName")?.ifBlank { "Member" } ?: "Member"
                    SocialProfileSummary(
                        uid = d.id,
                        displayName = name,
                        username = "@${name.lowercase().replace(Regex("[^a-z0-9_]+"), "")}"
                    )
                }
            }.getOrDefault(emptyList())
        }

    suspend fun submitReport(
        context: Context,
        targetType: String, // "stream" | "comment" | "user"
        mediaType: String,
        mediaId: Int,
        mediaTitle: String,
        commentId: String = "",
        reason: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val user = FirebaseAuthRepository.currentUser(context)
            ?: return@withContext Result.failure(IllegalStateException("Masuk ke akun HimeEve untuk mengirim laporan."))
        val db = firestoreOrNull(context)
            ?: return@withContext Result.failure(IllegalStateException("Layanan laporan belum tersedia saat offline."))
        val reportId = UUID.randomUUID().toString()
        val payload = mapOf(
            "id" to reportId,
            "reporterUid" to user.uid,
            "targetType" to targetType.take(24),
            "mediaKey" to mediaKey(mediaType, mediaId),
            "mediaTitle" to mediaTitle.take(180),
            "commentId" to commentId.take(80),
            "reason" to reason.trim().take(400),
            "createdAtMs" to System.currentTimeMillis()
        )
        runCatching {
            db.collection(COL_REPORTS).document(reportId).set(payload).await()
            Unit
        }
    }

    suspend fun fetchInboxNotifications(context: Context): List<InboxNotification> =
        withContext(Dispatchers.IO) {
            val user = FirebaseAuthRepository.currentUser(context) ?: return@withContext emptyList()
            val db = firestoreOrNull(context) ?: return@withContext emptyList()
            val pref = getNotificationPreferences(context)
            runCatching {
                val snap = db.collection(COL_USERS)
                    .document(user.uid)
                    .collection(SUB_INBOX)
                    .orderBy("createdAtMs", Query.Direction.DESCENDING)
                    .limit(MAX_INBOX_FETCH)
                    .get()
                    .await()
                snap.documents.mapNotNull { doc ->
                    val type = InboxNotifType.fromKey(doc.getString("type").orEmpty())
                    val allowed = when (type) {
                        InboxNotifType.COMMENT_LIKE -> pref.likesEnabled
                        InboxNotifType.COMMENT_REPLY -> pref.repliesEnabled
                        InboxNotifType.MENTION -> pref.mentionsEnabled
                        InboxNotifType.NEW_FOLLOWER -> pref.followersEnabled
                        InboxNotifType.ANNOUNCEMENT, InboxNotifType.ACCOUNT -> true
                    }
                    if (!allowed) return@mapNotNull null
                    InboxNotification(
                        id = doc.id,
                        type = type,
                        actorUid = doc.getString("actorUid").orEmpty(),
                        actorName = doc.getString("actorName")?.ifBlank { "HimeEve" } ?: "HimeEve",
                        actorAvatar = doc.getString("actorAvatar").orEmpty(),
                        message = doc.getString("message").orEmpty(),
                        mediaType = doc.getString("mediaType").orEmpty(),
                        mediaId = (doc.getLong("mediaId") ?: 0L).toInt(),
                        mediaTitle = doc.getString("mediaTitle").orEmpty(),
                        commentId = doc.getString("commentId").orEmpty(),
                        read = doc.getBoolean("read") == true,
                        createdAtMs = doc.getLong("createdAtMs") ?: 0L
                    )
                }
            }.getOrDefault(emptyList())
        }

    suspend fun markNotificationRead(context: Context, notifId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val user = FirebaseAuthRepository.currentUser(context) ?: return@withContext Result.success(Unit)
            val db = firestoreOrNull(context) ?: return@withContext Result.success(Unit)
            runCatching {
                db.collection(COL_USERS).document(user.uid)
                    .collection(SUB_INBOX).document(notifId)
                    .update("read", true)
                    .await()
                Unit
            }
        }

    suspend fun markAllNotificationsRead(context: Context): Result<Unit> =
        withContext(Dispatchers.IO) {
            val user = FirebaseAuthRepository.currentUser(context) ?: return@withContext Result.success(Unit)
            val db = firestoreOrNull(context) ?: return@withContext Result.success(Unit)
            runCatching {
                val unread = db.collection(COL_USERS).document(user.uid)
                    .collection(SUB_INBOX)
                    .whereEqualTo("read", false)
                    .limit(50)
                    .get()
                    .await()
                for (doc in unread.documents) {
                    doc.reference.update("read", true).await()
                }
                Unit
            }
        }

    private suspend fun pushInboxNotification(
        db: FirebaseFirestore,
        targetUid: String,
        type: InboxNotifType,
        actorUid: String,
        actorName: String,
        message: String,
        mediaType: String = "",
        mediaId: Int = 0,
        mediaTitle: String = "",
        commentId: String = ""
    ) {
        if (targetUid.isBlank()) return
        val notifId = UUID.randomUUID().toString()
        val payload = mapOf(
            "id" to notifId,
            "type" to type.key,
            "actorUid" to actorUid,
            "actorName" to actorName.take(100),
            "actorAvatar" to "",
            "message" to message.take(240),
            "mediaType" to mediaType,
            "mediaId" to mediaId.toLong(),
            "mediaTitle" to mediaTitle.take(180),
            "commentId" to commentId,
            "read" to false,
            "createdAtMs" to System.currentTimeMillis()
        )
        runCatching {
            db.collection(COL_USERS).document(targetUid)
                .collection(SUB_INBOX).document(notifId)
                .set(payload)
                .await()
        }
    }

    private fun readCachedComments(context: Context, mKey: String): List<CommentItem> {
        val raw = runCatching { prefs(context).getString("comments_$mKey", null) }.getOrNull() ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    CommentItem(
                        id = o.optString("id"),
                        mediaKey = mKey,
                        mediaTitle = o.optString("mediaTitle"),
                        mediaType = o.optString("mediaType"),
                        mediaId = o.optInt("mediaId"),
                        authorUid = o.optString("authorUid"),
                        authorName = o.optString("authorName"),
                        authorAvatar = o.optString("authorAvatar"),
                        body = o.optString("body"),
                        parentId = o.optString("parentId"),
                        replyToName = o.optString("replyToName"),
                        likeCount = o.optInt("likeCount"),
                        likedByMe = o.optBoolean("likedByMe"),
                        createdAtMs = o.optLong("createdAtMs")
                    )
                )
            }
        }
    }

    private fun writeCachedComments(context: Context, mKey: String, items: List<CommentItem>) {
        val arr = JSONArray().apply {
            items.take(40).forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("mediaTitle", c.mediaTitle)
                    put("mediaType", c.mediaType)
                    put("mediaId", c.mediaId)
                    put("authorUid", c.authorUid)
                    put("authorName", c.authorName)
                    put("authorAvatar", c.authorAvatar)
                    put("body", c.body)
                    put("parentId", c.parentId)
                    put("replyToName", c.replyToName)
                    put("likeCount", c.likeCount)
                    put("likedByMe", c.likedByMe)
                    put("createdAtMs", c.createdAtMs)
                })
            }
        }.toString()
        runCatching { prefs(context).edit().putString("comments_$mKey", arr).apply() }
    }
}
