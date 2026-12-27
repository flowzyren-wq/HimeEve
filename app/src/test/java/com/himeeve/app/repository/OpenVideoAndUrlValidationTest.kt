package com.himeeve.app.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenVideoAndUrlValidationTest {

    @Test
    fun directPlayableVideoUrl_acceptsSupportedStreams() {
        assertTrue(SeasonsRepository.isDirectPlayableVideoUrl("https://archive.org/download/item/movie.mp4"))
        assertTrue(SeasonsRepository.isDirectPlayableVideoUrl("https://demo.unified-streaming.com/video/tos.m3u8"))
        assertTrue(SeasonsRepository.isDirectPlayableVideoUrl("https://example.com/stream.mpd?token=abc"))
        assertTrue(SeasonsRepository.isDirectPlayableVideoUrl("https://example.com/clip.webm"))
    }

    @Test
    fun directPlayableVideoUrl_rejectsWebPagesAndInvalidUrls() {
        assertFalse(SeasonsRepository.isDirectPlayableVideoUrl(""))
        assertFalse(SeasonsRepository.isDirectPlayableVideoUrl(null))
        assertFalse(SeasonsRepository.isDirectPlayableVideoUrl("https://www.tvmaze.com/episodes/12345"))
        assertFalse(SeasonsRepository.isDirectPlayableVideoUrl("https://www.crunchyroll.com/watch/abc"))
        assertFalse(SeasonsRepository.isDirectPlayableVideoUrl("ftp://archive.org/download/item/movie.mp4"))
    }

    @Test
    fun idRanges_doNotOverlapAcrossRepositories() {
        val archiveId = ArchiveOrgRepository.registerIdentifier("test-archive-movie")
        assertTrue(ArchiveOrgRepository.isArchiveId(archiveId))
        assertFalse(OpenVideoRepository.isOpenVideoId(archiveId))

        val openId = OpenVideoRepository.OPEN_ID_BASE + 1
        assertTrue(OpenVideoRepository.isOpenVideoId(openId))
        assertFalse(ArchiveOrgRepository.isArchiveId(openId))

        // Metadata-only providers occupy < 5_000_000
        assertFalse(ArchiveOrgRepository.isArchiveId(2_154_587)) // AniList
        assertFalse(OpenVideoRepository.isOpenVideoId(2_154_587))
        assertFalse(ArchiveOrgRepository.isArchiveId(3_008_972)) // TVMaze
        assertFalse(ArchiveOrgRepository.isArchiveId(4_007_442)) // Kitsu
    }

    @Test
    fun curatedGenres_excludeSpecialVirtualIdsFromCinemetaPath() {
        assertTrue(GenreRepository.titleForId(101) == null)
        assertTrue(GenreRepository.titleForId(102) == null)
        assertTrue(GenreRepository.titleForId(103) == null)
        assertTrue(GenreRepository.titleForId(104) == null)
        assertTrue(GenreRepository.titleForId(1) == "Action")
    }
}
