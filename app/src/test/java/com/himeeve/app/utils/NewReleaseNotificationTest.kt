package com.himeeve.app.utils

import androidx.test.core.app.ApplicationProvider
import com.himeeve.app.HimeEveApplication
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.models.isEligibleForRilisBaru
import com.himeeve.app.models.isStrictNewRelease
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = HimeEveApplication::class)
class NewReleaseNotificationTest {

    private lateinit var appContext: HimeEveApplication
    private val fixedNowMs = 1798675200000L // 2026-12-31T00:00:00Z

    @Before
    fun setUp() {
        appContext = ApplicationProvider.getApplicationContext()
        NewReleaseNotificationManager.saveKnownKeys(appContext, emptyList())
        NewReleaseNotificationManager.setEnabled(appContext, true)
    }

    @Test
    fun releaseDateParserParsesIndonesianRelativeAndLocalizedDates() {
        val recentHour = ReleaseDateParser.parseToEpochMs("6 Jam yang lalu", fixedNowMs)
        val today = ReleaseDateParser.parseToEpochMs("Hari ini", fixedNowMs)
        val twoDaysAgo = ReleaseDateParser.parseToEpochMs("2 hari lalu", fixedNowMs)
        val decDate = ReleaseDateParser.parseToEpochMs("30 Desember 2026", fixedNowMs)
        val isoDate = ReleaseDateParser.parseToEpochMs("2026-12-29", fixedNowMs)
        val oldDate = ReleaseDateParser.parseToEpochMs("2024-05-10", fixedNowMs)

        assertTrue("6 Jam yang lalu must be within 1 day", (fixedNowMs - recentHour) in 1L..86_400_000L)
        assertTrue("Hari ini must be within 1 day", (fixedNowMs - today) in 1L..86_400_000L)
        assertTrue("2 hari lalu must be ~2 days", (fixedNowMs - twoDaysAgo) in 170_000_000L..180_000_000L)
        assertTrue("30 Desember 2026 must be recent in Dec 2026", decDate in (fixedNowMs - 200_000_000L)..fixedNowMs)
        assertTrue("ISO date must parse cleanly", isoDate > oldDate)
    }

    @Test
    fun strictRilisBaruAndNewBadgeReject2024AndOldCompletedAnime() {
        val validSource = listOf(Source(1, "1080p", "hls", "https://cdn.example.com/stream.m3u8"))

        val freshAnime = Movie(
            id = 1001,
            type = "serie",
            title = "DanDaDan Season 2 Episode 12",
            year = 2026,
            status = "Ongoing · Episode 12",
            episodeCount = 12,
            image = "https://cdn.example.com/poster1.jpg",
            genres = listOf(Genre(101, "Anime")),
            sources = validSource,
            releaseDate = "6 Jam yang lalu",
            releaseTimestampMs = fixedNowMs - 6L * 3_600_000L
        )
        val freshFilm = Movie(
            id = 2002,
            type = "movie",
            title = "Film Terbaru Desember 2026",
            year = 2026,
            status = "Released",
            image = "https://cdn.example.com/poster2.jpg",
            genres = listOf(Genre(28, "Aksi")),
            sources = validSource,
            releaseDate = "2026-11-15",
            releaseTimestampMs = fixedNowMs - 46L * 86_400_000L
        )
        val freshTokusatsu = Movie(
            id = 3003,
            type = "serie",
            title = "Kamen Rider Zeztz Episode 16",
            year = 2026,
            status = "Ongoing · Episode 16",
            episodeCount = 16,
            image = "https://cdn.example.com/poster3.jpg",
            genres = listOf(Genre(102, "Tokusatsu")),
            sources = validSource,
            releaseDate = "2 hari lalu",
            releaseTimestampMs = fixedNowMs - 2L * 86_400_000L
        )
        val stale2024Movie = Movie(
            id = 4004,
            type = "movie",
            title = "Film Lama 2024",
            year = 2024,
            status = "Released",
            image = "https://cdn.example.com/old.jpg",
            genres = listOf(Genre(28, "Aksi")),
            sources = validSource,
            releaseDate = "2024-06-01",
            releaseTimestampMs = ReleaseDateParser.parseToEpochMs("2024-06-01", fixedNowMs)
        )
        val oldCompletedReupload = Movie(
            id = 5005,
            type = "serie",
            title = "Anohana: The Flower We Saw That Day (2011)",
            year = 2011,
            status = "Completed · Episode 11",
            episodeCount = 11,
            image = "https://cdn.example.com/anohana.jpg",
            genres = listOf(Genre(101, "Anime")),
            sources = validSource,
            // Even if site modifiedAt timestamp is today, historical completed titles must NOT leak into Rilis Baru / NEW
            releaseDate = "2026-12-30",
            releaseTimestampMs = fixedNowMs - 86_400_000L
        )

        assertTrue(freshAnime.isEligibleForRilisBaru(fixedNowMs))
        assertTrue(freshAnime.isStrictNewRelease(fixedNowMs))

        assertTrue(freshFilm.isEligibleForRilisBaru(fixedNowMs))
        assertFalse("Film released 46 days ago must NOT get <=14d NEW badge", freshFilm.isStrictNewRelease(fixedNowMs))

        assertTrue(freshTokusatsu.isEligibleForRilisBaru(fixedNowMs))
        assertTrue(freshTokusatsu.isStrictNewRelease(fixedNowMs))

        assertFalse("2024 movie must be excluded from Rilis Baru", stale2024Movie.isEligibleForRilisBaru(fixedNowMs))
        assertFalse("2024 movie must NOT get NEW badge", stale2024Movie.isStrictNewRelease(fixedNowMs))

        assertFalse("Old completed 2011 anime re-upload must be excluded", oldCompletedReupload.isEligibleForRilisBaru(fixedNowMs))
        assertFalse("Old completed 2011 anime re-upload must NOT get NEW badge", oldCompletedReupload.isStrictNewRelease(fixedNowMs))
    }

    @Test
    fun processLatestItemsDispatchesOnceAndDeduplicatesAcrossRuns() {
        val validSource = listOf(Source(1, "1080p", "hls", "https://cdn.example.com/stream.m3u8"))
        val anime = Movie(
            id = 7001,
            type = "serie",
            title = "Class no Daikirai",
            year = 2026,
            status = "Ongoing · Episode 10",
            episodeCount = 10,
            image = "https://cdn.example.com/class.jpg",
            genres = listOf(Genre(101, "Anime")),
            sources = validSource,
            releaseDate = "Baru saja",
            releaseTimestampMs = fixedNowMs - 120_000L
        )
        val toku = Movie(
            id = 7002,
            type = "serie",
            title = "Ultraman Arc New Episode",
            year = 2026,
            status = "Ongoing · Episode 22",
            episodeCount = 22,
            image = "https://cdn.example.com/arc.jpg",
            genres = listOf(Genre(102, "Tokusatsu")),
            sources = validSource,
            releaseDate = "3 jam lalu",
            releaseTimestampMs = fixedNowMs - 3L * 3_600_000L
        )
        val old2024 = Movie(
            id = 7003,
            type = "movie",
            title = "Expired Film 2024",
            year = 2024,
            image = "https://cdn.example.com/expired.jpg",
            sources = validSource,
            releaseDate = "2024-03-01",
            releaseTimestampMs = ReleaseDateParser.parseToEpochMs("2024-03-01", fixedNowMs)
        )

        val dispatchedFirst = mutableListOf<Movie>()
        val firstRun = NewReleaseNotificationManager.processLatestItems(
            context = appContext,
            latestItems = listOf(old2024, toku, anime),
            nowMs = fixedNowMs
        ) { movie ->
            dispatchedFirst += movie
            true
        }

        assertEquals(2, firstRun.size)
        assertEquals(listOf(7001, 7002), dispatchedFirst.map { it.id })
        assertTrue(NewReleaseNotificationManager.buildNotificationContent(anime).contains("Class no Daikirai"))
        assertTrue(NewReleaseNotificationManager.buildNotificationContent(toku).contains("Tokusatsu terbaru"))

        // Second run with identical items must fire zero duplicate notifications
        val dispatchedSecond = mutableListOf<Movie>()
        val secondRun = NewReleaseNotificationManager.processLatestItems(
            context = appContext,
            latestItems = listOf(anime, toku, old2024),
            nowMs = fixedNowMs
        ) { movie ->
            dispatchedSecond += movie
            true
        }
        assertTrue("Second run must not emit duplicate notifications", secondRun.isEmpty() && dispatchedSecond.isEmpty())

        // Respect disabled toggle
        NewReleaseNotificationManager.setEnabled(appContext, false)
        val newEp = anime.copy(episodeCount = 11)
        val whileDisabled = NewReleaseNotificationManager.processLatestItems(
            context = appContext,
            latestItems = listOf(newEp),
            nowMs = fixedNowMs
        ) { true }
        assertTrue("Disabled setting must suppress notifications", whileDisabled.isEmpty())
    }
}
