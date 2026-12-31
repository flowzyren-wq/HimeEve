package com.himeeve.app.utils

import com.himeeve.app.providers.ProviderRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseReadinessFixesTest {

    @Test
    fun `streaming content filter blocks AI, tech, NASA, and gaming junk`() {
        assertFalse(StreamingContentFilter.isValidStreamingEntry("Kimi AI K3.1 Pro"))
        assertFalse(StreamingContentFilter.isValidStreamingEntry("Voyager: Neptune Encounter Highlights"))
        assertFalse(StreamingContentFilter.isValidStreamingEntry("O Ultraman Ring Air Rastreia Tudo"))
        assertFalse(StreamingContentFilter.isValidStreamingEntry("[ANA JDG] Power Rangers Lightspeed Rescue - Nintendo 64"))
        assertFalse(StreamingContentFilter.isValidStreamingEntry("Connecting Blender and Unreal Engine: A Full Character Creation Workflow"))
        assertFalse(StreamingContentFilter.isValidStreamingEntry("2 Mello - Sounds Of Tokyo-To Future - Full Album (Official)"))

        assertTrue(StreamingContentFilter.isValidStreamingEntry("Kimi no Na wa. (Your Name / Kimi no Nawa)"))
        assertTrue(StreamingContentFilter.isValidStreamingEntry("Class no Daikirai na Joshi to Kekkon suru Koto ni Natta."))
        assertTrue(StreamingContentFilter.isValidStreamingEntry("Godzilla: King of the Monsters (2019)"))
        assertTrue(StreamingContentFilter.isValidStreamingEntry("Kamen Rider Drive Episode 48"))
    }

    @Test
    fun `poster artwork resolver flags video frame snapshots and extracts multi-title variants`() {
        assertTrue(PosterArtworkResolver.isLowQualityVideoThumbnail("https://clip.place/lazy-static/thumbnails/abc.jpg"))
        assertTrue(PosterArtworkResolver.isLowQualityVideoThumbnail("https://s1.dmcdn.net/v/12345/x720"))
        assertFalse(PosterArtworkResolver.isLowQualityVideoThumbnail("https://nimegami.id/assets/anime-data/images/posters/a6e99303354bc5fd212cc3c9.png"))
        assertFalse(PosterArtworkResolver.isLowQualityVideoThumbnail("https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx21519.jpg"))

        val variants = PosterArtworkResolver.extractTitleVariants("Kimi no Na wa. (Your Name / Kimi no Nawa)")
        assertTrue(variants.any { it.equals("Kimi no Na wa.", ignoreCase = true) })
        assertTrue(variants.any { it.equals("Your Name", ignoreCase = true) })
    }

    @Test
    fun `provider registry safely decodes remote manifest omitting optional fields`() {
        val remoteLikeJson = """
            [
              {
                "display_name": "Curated Film",
                "value": "curatedFilm",
                "type": "film",
                "priority": 1,
                "disabled": false,
                "baseUrl": "https://himeeve.kasha.my.id/curated-catalog.json"
              }
            ]
        """.trimIndent()
        val parsed = ProviderRegistry.safeDecodeConfigList(remoteLikeJson)
        assertEquals(1, parsed.size)
        val copied = parsed.first().copy(disabled = true, priority = 99)
        assertEquals("curatedFilm", copied.value)
        assertEquals("", copied.query)
        assertEquals("", copied.icon)
        assertTrue(copied.disabled)
    }

    @Test
    fun `poster preloader prioritizes hero then rilis baru and skips invalid thumbnails`() {
        val hero = com.himeeve.app.models.Movie(
            id = 1,
            type = "movie",
            title = "Hero Film",
            image = "https://image.tmdb.org/t/p/w500/hero.jpg",
            cover = "https://image.tmdb.org/t/p/w780/hero-backdrop.jpg"
        )
        val junkThumb = com.himeeve.app.models.Movie(
            id = 2,
            type = "movie",
            title = "Valid Title Bad Thumb",
            image = "https://s1.dmcdn.net/v/12345/x720"
        )
        val rilisBaru = com.himeeve.app.models.Movie(
            id = 3,
            type = "serie",
            title = "Anime Baru",
            image = "https://backapi.oploverz.ac/uploads/posters/new.jpg"
        )

        val urls = PosterPreloader.extractPriorityUrls(
            movies = listOf(hero, junkThumb),
            latestReleases = listOf(rilisBaru),
            fallbackCurated = emptyList(),
            maxCount = 10
        )

        assertEquals(
            listOf(
                "https://image.tmdb.org/t/p/w500/hero.jpg",
                "https://image.tmdb.org/t/p/w780/hero-backdrop.jpg",
                "https://backapi.oploverz.ac/uploads/posters/new.jpg"
            ),
            urls
        )
        assertEquals(
            "poster_v1:https://image.tmdb.org/t/p/w500/hero.jpg",
            PosterPreloader.memoryCacheKey("https://image.tmdb.org/t/p/w500/hero.jpg")
        )
        assertEquals(
            "backdrop_v1:https://image.tmdb.org/t/p/w780/hero-backdrop.jpg",
            PosterPreloader.memoryCacheKey("https://image.tmdb.org/t/p/w780/hero-backdrop.jpg", isBackdrop = true)
        )
    }
}
