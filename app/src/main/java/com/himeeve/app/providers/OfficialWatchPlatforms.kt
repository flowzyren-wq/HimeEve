package com.himeeve.app.providers

/**
 * Verified worldwide & Indonesia legal streaming platform directory.
 *
 * Strictly separated from direct playable `Movie.sources` so the UI NEVER shows a broken
 * Play button for metadata-only items. When no direct video source exists (e.g., modern
 * commercial Anime, Film, or Tokusatsu), HimeEve can display official platform links.
 */
data class OfficialPlatform(
    val name: String,
    val category: String, // "anime" | "film" | "tokusatsu"
    val region: String,
    val url: String,
    val freeTier: Boolean,
    val note: String
)

object OfficialWatchPlatforms {
    val ALL: List<OfficialPlatform> = listOf(
        // Indonesia & SEA Anime (Official Free & Licensed)
        OfficialPlatform("Muse Indonesia (YouTube)", "anime", "ID", "https://www.youtube.com/channel/UCxxnxya_32jcKj4yN1_kD7A", true, "Gratis · Subtitle Indonesia"),
        OfficialPlatform("Muse Asia (YouTube)", "anime", "SEA", "https://www.youtube.com/channel/UCGbshtvS9t-8CW11W7TooQg", true, "Gratis · Subtitle Inggris/Melayu"),
        OfficialPlatform("Ani-One (YouTube)", "anime", "ID/SEA", "https://www.youtube.com/channel/UC0wNSTMWIL3qaorLx0jie6A", true, "Gratis · Medialink resmi"),
        OfficialPlatform("GundamInfo (YouTube)", "anime", "Global", "https://www.youtube.com/user/GundamInfo", true, "Gratis · Sub Indonesia"),
        OfficialPlatform("AnimeLog (YouTube)", "anime", "Global", "https://www.youtube.com/channel/UCsnDtu-g18tDA4miToMOjXQ", true, "Gratis · Toei/Tezuka/Nippon"),
        OfficialPlatform("Bstation / Bilibili SEA", "anime", "ID/SEA", "https://www.bilibili.tv/", true, "Gratis + VIP · Sub Indonesia"),
        OfficialPlatform("iQIYI International", "anime", "ID/SEA", "https://www.iq.com/anime?lang=id_id", true, "Gratis sebagian · Sub Indonesia"),
        OfficialPlatform("WeTV Indonesia", "anime", "ID/SEA", "https://wetv.vip/", true, "Gratis sebagian · Sub Indonesia"),
        OfficialPlatform("Vidio Anime", "anime", "ID", "https://www.vidio.com/categories/anime", true, "Gratis + langganan"),
        OfficialPlatform("Sushiroll", "anime", "ID", "https://sushiroll.co.id/", true, "Sub Indonesia resmi"),
        OfficialPlatform("TrueID Indonesia", "anime", "ID", "https://trueid.id/", true, "Dub/Sub Indonesia"),
        OfficialPlatform("Japanese Animated Film Classics", "anime", "Global", "https://animation.filmarchives.jp/en/index.html", true, "Arsip Nasional Film Jepang"),
        OfficialPlatform("Crunchyroll", "anime", "Global", "https://www.crunchyroll.com/", true, "Sebagian gratis + langganan"),
        OfficialPlatform("RetroCrush", "anime", "US/Global", "https://www.retrocrush.tv/", true, "Gratis beriklan · Anime klasik"),

        // Tokusatsu Official Channels & Platforms
        OfficialPlatform("Ultraman Official (Tsuburaya)", "tokusatsu", "Global", "https://www.youtube.com/channel/UC5PBnSG7C0WXp5gjd4bzKtw", true, "Gratis · Sub Indonesia/Inggris"),
        OfficialPlatform("Toei Tokusatsu World Official", "tokusatsu", "Global", "https://www.youtube.com/channel/UC7pddu3yyzkzFEiXfQLex3w", true, "Gratis · Kamen Rider/Sentai klasik"),
        OfficialPlatform("Toku", "tokusatsu", "US", "https://www.watchtoku.com/", false, "Khusus Tokusatsu"),
        OfficialPlatform("AsianCrush", "tokusatsu", "Global", "https://www.asiancrush.com/", true, "Gratis beriklan · Drama/Toku Asia"),
        OfficialPlatform("Midnight Pulp", "tokusatsu", "Global", "https://www.midnightpulp.com/", true, "Gratis beriklan · Cult & Kaiju"),

        // Film Legal AVOD / FAST / Global
        OfficialPlatform("Tubi TV", "film", "US/Global", "https://tubitv.com/", true, "Gratis beriklan · Katalog luas"),
        OfficialPlatform("Pluto TV", "film", "US/EU/LATAM", "https://pluto.tv/", true, "Gratis beriklan · Live & VOD"),
        OfficialPlatform("Plex Free Movies", "film", "Global", "https://watch.plex.tv/", true, "Gratis beriklan + media server"),
        OfficialPlatform("The Roku Channel", "film", "US/CA/UK", "https://therokuchannel.roku.com/", true, "Gratis beriklan"),
        OfficialPlatform("Kanopy", "film", "Global", "https://www.kanopy.com/", true, "Gratis via perpustakaan/kampus"),
        OfficialPlatform("Hoopla", "film", "US/CA", "https://www.hoopladigital.com/", true, "Gratis via perpustakaan"),
        OfficialPlatform("FilmRise", "film", "Global", "https://filmrise.com/", true, "Gratis beriklan"),
        OfficialPlatform("Netflix", "film", "Global", "https://www.netflix.com/", false, "Langganan"),
        OfficialPlatform("Prime Video", "film", "Global", "https://www.primevideo.com/", false, "Langganan"),
        OfficialPlatform("Disney+ Hotstar", "film", "ID/SEA", "https://www.hotstar.com/", false, "Langganan")
    )

    fun byCategory(category: String): List<OfficialPlatform> =
        ALL.filter { it.category.equals(category, ignoreCase = true) }
}
