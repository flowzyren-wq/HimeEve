package com.himeeve.app.repository

import com.himeeve.app.models.Movie
import com.himeeve.app.models.Source
import com.himeeve.app.providers.CuratedCatalogAdapter
import com.himeeve.app.providers.CustomJsonProviderAdapter
import com.himeeve.app.providers.IptvOrgAdapter
import com.himeeve.app.providers.LocScreeningRoomAdapter
import com.himeeve.app.providers.OfficialWatchPlatforms
import com.himeeve.app.providers.WikimediaCommonsAdapter
import com.himeeve.app.utils.ContentDeduplicator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenVideoAndUrlValidationTest {

    @Test
    fun directPlayableVideoUrl_acceptsSupportedStreams() {
        assertTrue(SeasonsRepository.isDirectPlayableVideoUrl("https://video.blender.org/static/streaming-playlists/hls/abc/master.m3u8"))
        assertTrue(SeasonsRepository.isDirectPlayableVideoUrl("https://tile.loc.gov/storage-services/service/mbrs/ntscrm/02757922/02757922.mp4"))
        assertTrue(SeasonsRepository.isDirectPlayableVideoUrl("https://upload.wikimedia.org/wikipedia/commons/a/ab/film.webm"))
        assertTrue(SeasonsRepository.isDirectPlayableVideoUrl("https://example.com/stream.mpd?token=abc"))
        assertTrue(SeasonsRepository.isDirectPlayableVideoUrl("https://pixeldrain.com/api/file/DaUk9Xf8"))
        assertTrue(SeasonsRepository.isDirectPlayableVideoUrl("https://ok6-5.vkuser.net/?expires=1798628136294&type=3&sig=abc"))
    }

    @Test
    fun directPlayableVideoUrl_rejectsWebPagesAndInvalidUrls() {
        assertFalse(SeasonsRepository.isDirectPlayableVideoUrl(""))
        assertFalse(SeasonsRepository.isDirectPlayableVideoUrl(null))
        assertFalse(SeasonsRepository.isDirectPlayableVideoUrl("https://www.tvmaze.com/episodes/12345"))
        assertFalse(SeasonsRepository.isDirectPlayableVideoUrl("https://www.crunchyroll.com/watch/abc"))
        assertFalse(SeasonsRepository.isDirectPlayableVideoUrl("ftp://example.com/movie.mp4"))
    }

    @Test
    fun idRanges_doNotOverlapAcrossModularAdapters() {
        assertTrue(CuratedCatalogAdapter.ownsId(900_101))
        assertTrue(OpenVideoRepository.isOpenVideoId(OpenVideoRepository.OPEN_ID_BASE + 1))
        assertTrue(LocScreeningRoomAdapter.ownsId(10_000_001))
        assertTrue(WikimediaCommonsAdapter.ownsId(11_000_001))
        assertTrue(CustomJsonProviderAdapter.ownsId(12_000_001))
        assertTrue(IptvOrgAdapter.ownsId(13_000_001))
        assertTrue(com.himeeve.app.providers.SamehadakuAdapter.ownsId(16_000_001))
        assertTrue(com.himeeve.app.providers.AnoboyAdapter.ownsId(17_000_001))
        assertTrue(com.himeeve.app.providers.BackendCatalogAdapter.ownsId(18_000_001))
        assertTrue(com.himeeve.app.providers.VidPrimeAdapter.ownsId(19_000_001))
        assertTrue(com.himeeve.app.providers.DonghuaAdapter.ownsId(20_000_001))
        assertTrue(com.himeeve.app.providers.NimegamiWinbuAdapter.ownsId(21_000_001))
        assertTrue(com.himeeve.app.providers.PlutoVodAdapter.ownsId(22_000_001))
        assertTrue(com.himeeve.app.providers.DailymotionAdapter.ownsId(23_000_001))
        assertTrue(com.himeeve.app.providers.PeerTubeFederatedAdapter.ownsId(24_000_001))
        assertTrue(com.himeeve.app.providers.AnirakuAdapter.ownsId(25_000_001))
        assertTrue(com.himeeve.app.providers.DonghubAnimekompiAdapter.ownsId(26_000_001))

        assertFalse(OpenVideoRepository.isOpenVideoId(10_000_001))
        assertFalse(IptvOrgAdapter.ownsId(12_000_001))
        assertFalse(CuratedCatalogAdapter.ownsId(2_154_587))
        assertFalse(com.himeeve.app.providers.SamehadakuAdapter.ownsId(17_000_001))
        assertFalse(com.himeeve.app.providers.AnoboyAdapter.ownsId(18_000_001))
        assertFalse(com.himeeve.app.providers.VidPrimeAdapter.ownsId(25_000_001))
        assertFalse(com.himeeve.app.providers.AnirakuAdapter.ownsId(19_000_001))
        assertFalse(com.himeeve.app.providers.DonghuaAdapter.ownsId(21_000_001))
        assertFalse(com.himeeve.app.providers.NimegamiWinbuAdapter.ownsId(22_000_001))
        assertFalse(com.himeeve.app.providers.PlutoVodAdapter.ownsId(23_000_001))
        assertFalse(com.himeeve.app.providers.DailymotionAdapter.ownsId(24_000_001))
        assertFalse(com.himeeve.app.providers.DonghubAnimekompiAdapter.ownsId(25_000_001))
    }

    @Test
    fun deduplicator_prefersPlayableAndOfficialPosterCopies() {
        val metaOnly = Movie(id = 1, title = "Nosferatu", year = 1922, image = "", sources = emptyList())
        val playable = Movie(
            id = 2,
            title = "Nosferatu (1922)",
            year = 1922,
            image = "https://images.metahub.space/poster/medium/tt0013442/img",
            sources = listOf(Source(1, "1080p WebM", "webm", "https://upload.wikimedia.org/nosferatu.webm"))
        )
        val merged = ContentDeduplicator.deduplicate(listOf(metaOnly, playable))
        assertEquals(1, merged.size)
        assertEquals(2, merged[0].id)
        assertTrue(ContentDeduplicator.hasPlayableSource(merged[0]))
    }

    @Test
    fun officialWatchPlatforms_coversAllThreeCategories() {
        assertTrue(OfficialWatchPlatforms.byCategory("anime").isNotEmpty())
        assertTrue(OfficialWatchPlatforms.byCategory("film").isNotEmpty())
        assertTrue(OfficialWatchPlatforms.byCategory("tokusatsu").isNotEmpty())
    }

    @Test
    fun curatedGenres_includePlayableIndonesianCategories() {
        assertEquals("Anime", GenreRepository.titleForId(101))
        assertEquals("Donghua", GenreRepository.titleForId(104))
        assertEquals("Tokusatsu", GenreRepository.titleForId(102))
        assertEquals("Film", GenreRepository.titleForId(103))
        assertEquals(null, GenreRepository.titleForId(110))
        assertTrue(GenreRepository.CURATED_GENRES.size >= 12)
    }
}
