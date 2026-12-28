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
                  "title": "Sintel",
                  "year": 2010,
                  "imdb": 7.5,
                  "image": "https://thumb.wikimedia.org/wikipedia/commons/thumb/8/8f/Sintel_poster.jpg/330px-Sintel_poster.jpg",
                  "streamUrl": "https://video.blender.org/static/streaming-playlists/hls/abc/master.m3u8",
                  "streamType": "m3u8",
                  "quality": "HLS Adaptif HD",
                  "genres": ["Anime", "Fantasi"]
                },
                {
                  "id": 900102,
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
        assertEquals("Sintel", parsed[0].title)
        assertTrue(parsed[0].sources?.firstOrNull()?.url?.endsWith(".m3u8") == true)
    }

    @Test
    fun ownsDistinctIdRangesWithoutCollision() {
        assertTrue(CuratedCatalogAdapter.ownsId(900101))
        assertTrue(LocScreeningRoomAdapter.ownsId(10_123_456))
        assertTrue(WikimediaCommonsAdapter.ownsId(11_123_456))
        assertTrue(CustomJsonProviderAdapter.ownsId(12_123_456))
        assertTrue(IptvOrgAdapter.ownsId(13_123_456))
        assertTrue(YouTubeOfficialRssAdapter.ownsId(14_123_456))
        assertFalse(CuratedCatalogAdapter.ownsId(10_123_456))
        assertFalse(LocScreeningRoomAdapter.ownsId(11_123_456))
        assertFalse(YouTubeOfficialRssAdapter.ownsId(13_123_456))
    }

    @Test
    fun parsesOfficialYouTubeAtomFeedAndRejectsNonYouTubeUrls() {
        assertTrue(YouTubeOfficialRssAdapter.isYouTubeWatchUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(YouTubeOfficialRssAdapter.isYouTubeWatchUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertFalse(YouTubeOfficialRssAdapter.isYouTubeWatchUrl("https://example.com/watch?v=abc123456"))

        val xml = """
            <feed xmlns:yt="http://www.youtube.com/xml/schemas/2015" xmlns:media="http://search.yahoo.com/mrss/">
              <entry>
                <yt:videoId>AbCdEf12345</yt:videoId>
                <title>Ultraman Test &amp; Special</title>
                <published>2026-12-20T10:00:00+00:00</published>
                <media:thumbnail url="https://i.ytimg.com/vi/AbCdEf12345/hqdefault.jpg" />
                <media:description>Episode resmi Tsuburaya</media:description>
              </entry>
            </feed>
        """.trimIndent()
        val cfg = ProviderConfig(
            displayName = "Ultraman Official",
            value = "ytUltramanOfficial",
            type = "tokusatsu",
            role = "official_youtube",
            sourceType = "youtube_rss",
            channel = "UC5PBnSG7C0WXp5gjd4bzKtw"
        )
        val parsed = YouTubeOfficialRssAdapter.parseFeedXml(xml, cfg)
        assertEquals(1, parsed.size)
        assertEquals("Ultraman Test & Special", parsed[0].title)
        assertEquals(2026, parsed[0].year)
        assertEquals("youtube", parsed[0].sources.first().type)
        assertTrue(parsed[0].genres.any { it.id == 102 })
        assertTrue(parsed[0].genres.any { it.id == 111 })
        assertTrue(YouTubeOfficialRssAdapter.ownsId(parsed[0].id))
    }

    @Test
    fun parsesEasyProviderPasteInputs() {
        // 1. GitHub blob manifest URL auto-rewrites to raw.githubusercontent.com
        val manifest = ProviderPasteParser.parse("https://github.com/flowzyren-wq/himeeve-providers/blob/main/manifest.json")
        assertTrue(manifest is ParsedProviderInput.RemoteManifestUrl)
        assertEquals(
            "https://raw.githubusercontent.com/flowzyren-wq/himeeve-providers/main/manifest.json",
            (manifest as ParsedProviderInput.RemoteManifestUrl).url
        )

        // 2. YouTube channel URL -> youtube_rss
        val yt = ProviderPasteParser.parse(
            "https://www.youtube.com/channel/UCxxnxya_32jcKj4yN1_kD7A",
            defaultCategory = "anime",
            customDisplayName = "Muse ID"
        )
        assertTrue(yt is ParsedProviderInput.Entries)
        val ytCfg = (yt as ParsedProviderInput.Entries).configs.single()
        assertEquals("youtube_rss", ytCfg.sourceType)
        assertEquals("official_youtube", ytCfg.role)
        assertEquals("UCxxnxya_32jcKj4yN1_kD7A", ytCfg.channel)
        assertEquals("anime", ytCfg.type)
        assertEquals("Muse ID", ytCfg.displayName)

        // 3. Bare UC... channel ID -> youtube_rss
        val bareYt = ProviderPasteParser.parse("UC5PBnSG7C0WXp5gjd4bzKtw", defaultCategory = "tokusatsu")
        assertTrue(bareYt is ParsedProviderInput.Entries)
        assertEquals("tokusatsu", (bareYt as ParsedProviderInput.Entries).configs.single().type)

        // 4. Direct HTTPS JSON URL -> custom_json
        val custom = ProviderPasteParser.parse("https://example.com/my-catalog.json", defaultCategory = "film")
        assertTrue(custom is ParsedProviderInput.Entries)
        val cCfg = (custom as ParsedProviderInput.Entries).configs.single()
        assertEquals("custom_json", cCfg.sourceType)
        assertEquals("playable_stream", cCfg.role)
        assertTrue(cCfg.supportsStream)

        // 5. Raw JSON object
        val rawObj = ProviderPasteParser.parse(
            """{"display_name":"Feed Saya","baseUrl":"https://example.com/feed.json","type":"anime"}"""
        )
        assertTrue(rawObj is ParsedProviderInput.Entries)
        assertEquals("Feed Saya", (rawObj as ParsedProviderInput.Entries).configs.single().displayName)

        // 6. Rejects HTTP & archive.org
        assertTrue(ProviderPasteParser.parse("http://example.com/feed.json") is ParsedProviderInput.Invalid)
        assertTrue(ProviderPasteParser.parse("https://archive.org/services/feed.json") is ParsedProviderInput.Invalid)
        assertTrue(ProviderPasteParser.parse("""{"sourceType":"archive_org","baseUrl":"https://example.com/a.json"}""") is ParsedProviderInput.Invalid)
    }
}
