package com.himeeve.app.data

import com.himeeve.app.auth.HimeEveUser
import com.himeeve.app.models.Movie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreSyncHelpersTest {

    @Test
    fun mediaItemDocId_validatesIdAndType() {
        assertEquals("movie_42", FirestoreSyncRepository.mediaItemDocId(42, "movie"))
        assertEquals("serie_9001", FirestoreSyncRepository.mediaItemDocId(9001, "serie"))
        assertNull(FirestoreSyncRepository.mediaItemDocId(0, "movie"))
        assertNull(FirestoreSyncRepository.mediaItemDocId(-5, "serie"))
        assertNull(FirestoreSyncRepository.mediaItemDocId(42, "anime"))
        assertNull(FirestoreSyncRepository.mediaItemDocId(42, ""))
    }

    @Test
    fun sanitizeHttpsUrl_allowsOnlyShortHttpsUrls() {
        assertEquals(
            "https://example.com/poster.jpg",
            FirestoreSyncRepository.sanitizeHttpsUrl("  https://example.com/poster.jpg  ")
        )
        assertEquals("", FirestoreSyncRepository.sanitizeHttpsUrl("http://example.com/poster.jpg"))
        assertEquals("", FirestoreSyncRepository.sanitizeHttpsUrl("https://"))
        assertEquals("", FirestoreSyncRepository.sanitizeHttpsUrl("https://example.com/a b.jpg"))
        assertEquals("", FirestoreSyncRepository.sanitizeHttpsUrl("javascript:alert(1)"))
        assertEquals("", FirestoreSyncRepository.sanitizeHttpsUrl("https://example.com/" + "a".repeat(2050)))
    }

    @Test
    fun sanitizeUserProfile_clampsNameAndNormalizesMethod() {
        val user = HimeEveUser(
            uid = "uid-123",
            displayName = "A".repeat(150),
            identifier = "test@example.com",
            method = "UNKNOWN",
            isEmailVerified = true
        )
        val payload = FirestoreSyncRepository.sanitizeUserProfile(user, nowMs = -10L)
        assertNotNull(payload)
        assertEquals("uid-123", payload!!["uid"])
        assertEquals(100, (payload["displayName"] as String).length)
        assertEquals("email", payload["method"])
        assertEquals(0L, payload["updatedAtMs"])
    }

    @Test
    fun sanitizeUserProfile_rejectsBlankUid() {
        val user = HimeEveUser("   ", "User", "a@b.com", "google", true)
        assertNull(FirestoreSyncRepository.sanitizeUserProfile(user))
    }

    @Test
    fun sanitizeForFirestore_clampsFieldsAndRejectsInvalidItems() {
        val movie = Movie(
            id = 500,
            type = "movie",
            title = "T".repeat(250),
            description = "D".repeat(5200),
            year = 3000,
            imdb = Double.NaN,
            image = "http://insecure.example/a.jpg",
            cover = "https://cdn.example/cover.jpg"
        )
        val payload = FirestoreSyncRepository.sanitizeForFirestore(movie, uid = "u1", nowMs = 1234L)
        assertNotNull(payload)
        assertEquals("u1", payload!!["uid"])
        assertEquals(500L, payload["movieId"])
        assertEquals("movie", payload["type"])
        assertEquals(200, (payload["title"] as String).length)
        assertEquals(5000, (payload["description"] as String).length)
        assertEquals(2100L, payload["year"])
        assertEquals(0.0, payload["imdb"])
        assertEquals("", payload["image"])
        assertEquals("https://cdn.example/cover.jpg", payload["cover"])
        assertEquals(1234L, payload["updatedAtMs"])
        assertTrue(
            payload.keys == setOf(
                "uid", "movieId", "type", "title", "description",
                "year", "imdb", "image", "cover", "updatedAtMs"
            )
        )

        assertNull(FirestoreSyncRepository.sanitizeForFirestore(movie.copy(id = 0), "u1"))
        assertNull(FirestoreSyncRepository.sanitizeForFirestore(movie.copy(title = "   "), "u1"))
        assertNull(FirestoreSyncRepository.sanitizeForFirestore(movie.copy(type = "other"), "u1"))
        assertNull(FirestoreSyncRepository.sanitizeForFirestore(movie, " "))
    }

    @Test
    fun mapToMovie_reconstructsValidDomainObjectAndRejectsCorruptDocs() {
        val movie = FirestoreSyncRepository.mapToMovie(
            movieId = 10,
            type = "serie",
            title = "  Ultraman  ",
            description = "Tokusatsu",
            year = 1966,
            imdb = 12.0,
            image = "https://cdn.example/u.jpg",
            cover = "http://cdn.example/insecure.jpg"
        )
        assertNotNull(movie)
        assertEquals(10, movie!!.id)
        assertEquals("serie", movie.type)
        assertEquals("Ultraman", movie.title)
        assertEquals(10.0, movie.imdb, 0.0001)
        assertEquals("https://cdn.example/u.jpg", movie.image)
        assertEquals("", movie.cover)

        assertNull(FirestoreSyncRepository.mapToMovie(null, "movie", "Title", "", 2020, 7.0, "", ""))
        assertNull(FirestoreSyncRepository.mapToMovie(10, "invalid", "Title", "", 2020, 7.0, "", ""))
        assertNull(FirestoreSyncRepository.mapToMovie(10, "movie", " ", "", 2020, 7.0, "", ""))
    }
}
