package com.himeeve.app.providers

import com.himeeve.app.utils.PosterArtworkResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PosterAndProviderTest {

    @Test
    fun rejectsLowQualityVideoFrameThumbnails() {
        assertTrue(PosterArtworkResolver.isLowQualityVideoThumbnail("https://archive.org/services/img/night_of_the_living_dead"))
        assertTrue(PosterArtworkResolver.isLowQualityVideoThumbnail("https://thumb.wikimedia.org/wikipedia/commons/thumb/6/68/Momotaro.webm/330px-Momotaro.webm.jpg"))
        assertTrue(PosterArtworkResolver.isLowQualityVideoThumbnail("https://tile.loc.gov/storage-services/service/mbrs/ntscrm/02757922/02757922.gif"))
        assertTrue(PosterArtworkResolver.isLowQualityVideoThumbnail("https://archive.org/download/foo/__ia_thumb.jpg"))
        assertTrue(PosterArtworkResolver.isLowQualityVideoThumbnail(""))
        assertTrue(PosterArtworkResolver.isLowQualityVideoThumbnail(null))
    }

    @Test
    fun acceptsOfficialPortraitPosters() {
        assertFalse(PosterArtworkResolver.isLowQualityVideoThumbnail("https://images.metahub.space/poster/medium/tt0063350/img"))
        assertFalse(PosterArtworkResolver.isLowQualityVideoThumbnail("https://media.kitsu.app/anime/poster_images/2523/medium.jpg"))
        assertFalse(PosterArtworkResolver.isLowQualityVideoThumbnail("https://thumb.wikimedia.org/wikipedia/commons/thumb/8/8f/Sintel_poster.jpg/330px-Sintel_poster.jpg"))
        assertFalse(PosterArtworkResolver.isLowQualityVideoThumbnail("https://static.tvmaze.com/uploads/images/original_untouched/6/16548.jpg"))
    }

    @Test
    fun cleansSearchTitleNoise() {
        assertEquals("Night of the Living Dead", PosterArtworkResolver.cleanSearchTitle("Night of the Living Dead (1968) [HD] Full Movie"))
        assertEquals("Gorgo", PosterArtworkResolver.cleanSearchTitle("Gorgo (1961) Restored"))
    }

    @Test
    fun parsesCuratedCatalogWithDirectStreamsOnly() {
        val sample = """
            {
              "items": [
                {
                  "id": 900101,
                  "category": "anime",
                  "title": "Kimi no Na wa",
                  "year": 2016,
                  "imdb": 8.4,
                  "image": "https://cdn.myanimelist.net/images/anime/5/87048.jpg",
                  "streamUrl": "https://cdn.example.com/hls/kimi-no-nawa/master.m3u8",
                  "streamType": "m3u8",
                  "quality": "HLS Adaptif HD",
                  "genres": ["Anime", "Fantasi"]
                },
                {
                  "id": 900102,
                  "category": "anime",
                  "title": "Sintel",
                  "year": 2010,
                  "streamUrl": "https://video.blender.org/static/streaming-playlists/hls/abc/master.m3u8"
                },
                {
                  "id": 900103,
                  "category": "film",
                  "title": "Invalid Page",
                  "year": 2020,
                  "streamUrl": "https://example.com/watch-page"
                }
              ]
            }
        """.trimIndent()
        val parsed = CuratedCatalogAdapter.parseCatalogJson(sample)
        assertEquals(1, parsed.size)
        assertEquals("Kimi no Na wa", parsed[0].title)
        assertTrue(parsed[0].sources?.firstOrNull()?.url?.endsWith(".m3u8") == true)
    }

    @Test
    fun ownsDistinctIdRangesWithoutCollision() {
        assertTrue(CuratedCatalogAdapter.ownsId(900101))
        assertTrue(LocScreeningRoomAdapter.ownsId(10_123_456))
        assertTrue(WikimediaCommonsAdapter.ownsId(11_123_456))
        assertTrue(CustomJsonProviderAdapter.ownsId(12_123_456))
        assertTrue(IptvOrgAdapter.ownsId(13_123_456))
        assertFalse(CuratedCatalogAdapter.ownsId(10_123_456))
        assertFalse(LocScreeningRoomAdapter.ownsId(11_123_456))
        assertFalse(IptvOrgAdapter.ownsId(12_123_456))
    }

    @Test
    fun parsesEasyProviderPasteInputs() {
        val manifest = ProviderPasteParser.parse("https://github.com/flowzyren-wq/himeeve-providers/blob/main/manifest.json")
        assertTrue(manifest is ParsedProviderInput.RemoteManifestUrl)
        assertEquals(
            "https://raw.githubusercontent.com/flowzyren-wq/himeeve-providers/main/manifest.json",
            (manifest as ParsedProviderInput.RemoteManifestUrl).url
        )

        val custom = ProviderPasteParser.parse("https://example.com/my-catalog.json", defaultCategory = "film")
        assertTrue(custom is ParsedProviderInput.Entries)
        val cCfg = (custom as ParsedProviderInput.Entries).configs.single()
        assertEquals("custom_json", cCfg.sourceType)
        assertEquals("playable_stream", cCfg.role)
        assertTrue(cCfg.supportsStream)

        val rawObj = ProviderPasteParser.parse(
            """{"display_name":"Feed Saya","baseUrl":"https://example.com/feed.json","type":"anime"}"""
        )
        assertTrue(rawObj is ParsedProviderInput.Entries)
        assertEquals("Feed Saya", (rawObj as ParsedProviderInput.Entries).configs.single().displayName)

        assertTrue(ProviderPasteParser.parse("http://example.com/feed.json") is ParsedProviderInput.Invalid)
        assertTrue(ProviderPasteParser.parse("https://archive.org/services/feed.json") is ParsedProviderInput.Invalid)
        assertTrue(ProviderPasteParser.parse("""{"sourceType":"archive_org","baseUrl":"https://example.com/a.json"}""") is ParsedProviderInput.Invalid)
    }
}
