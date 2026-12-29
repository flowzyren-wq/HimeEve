package com.himeeve.app.utils

import com.himeeve.app.data.InboxNotifType
import com.himeeve.app.data.SocialRepository
import com.himeeve.app.providers.AnoboyAdapter
import com.himeeve.app.providers.BackendCatalogAdapter
import com.himeeve.app.providers.ProviderManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchHistoryAndSocialTest {

    @Test
    fun compactBadgeLabel_formatsSeriesAndMoviesCorrectly() {
        val seriesEntry = WatchHistoryEntry(
            key = "serie_10",
            id = 10,
            type = "serie",
            title = "Kamen Rider Gavv",
            posterUrl = "",
            coverUrl = "",
            category = "tokusatsu",
            seasonNumber = 1,
            episodeNumber = 3,
            positionMs = 300_000L,
            durationMs = 1_200_000L,
            updatedAtMs = 1_000L
        )
        assertEquals("S1:E3", seriesEntry.compactBadgeLabel)
        assertEquals(0.25f, seriesEntry.progressFraction, 0.01f)

        val movieEntry = WatchHistoryEntry(
            key = "movie_20",
            id = 20,
            type = "movie",
            title = "Sintel",
            posterUrl = "",
            coverUrl = "",
            category = "anime",
            positionMs = 450_000L,
            durationMs = 900_000L,
            updatedAtMs = 2_000L
        )
        assertEquals("50%", movieEntry.compactBadgeLabel)
        assertEquals(0.5f, movieEntry.progressFraction, 0.01f)
    }

    @Test
    fun newAdapters_ownDistinctNonOverlappingIdRanges() {
        assertTrue(AnoboyAdapter.ownsId(17_000_123))
        assertTrue(BackendCatalogAdapter.ownsId(18_000_456))
        assertTrue(ProviderManager.ownsId(17_000_123))
        assertTrue(ProviderManager.ownsId(18_000_456))
        assertFalse(AnoboyAdapter.ownsId(18_000_456))
        assertFalse(BackendCatalogAdapter.ownsId(17_000_123))
    }

    @Test
    fun socialHelpers_resolveMediaKeyAndNotifTypes() {
        assertEquals("serie_16123456", SocialRepository.mediaKey("serie", 16123456))
        assertEquals(InboxNotifType.COMMENT_LIKE, InboxNotifType.fromKey("comment_like"))
        assertEquals(InboxNotifType.MENTION, InboxNotifType.fromKey("mention"))
        assertEquals(InboxNotifType.NEW_FOLLOWER, InboxNotifType.fromKey("new_follower"))
    }
}
