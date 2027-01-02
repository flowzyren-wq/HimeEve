package com.himeeve.app.utils

import com.himeeve.app.models.Movie
import com.himeeve.app.repository.SeasonsRepository

/**
 * Strict domain filter preventing non-streaming junk (AI/tech reviews, tutorials,
 * gaming gameplay, podcasts, music albums, NASA clips, reaction videos) from entering
 * HimeEve's Anime, Film, and Tokusatsu catalog or search results.
 */
object StreamingContentFilter {

    private val BLOCKED_TITLE_REGEX = Regex(
        pattern = listOf(
            "kimi\\s*ai",
            "kimi\\s*k\\d",
            "k3\\.1\\s*pro",
            "chatgpt",
            "openai",
            "claude\\s*(ai|3|4|sonnet|opus)",
            "gemini\\s*(pro|ultra|flash|ai)",
            "\\bllm\\b",
            "benchmark",
            "smartwatch",
            "ring\\s*air",
            "unboxing",
            "toy\\s*review",
            "henshin\\s*belt",
            "\\bdx\\b",
            "nintendo\\s*64",
            "game\\s*boy",
            "gameplay",
            "walkthrough",
            "roblox",
            "minecraft",
            "pen\\s*&\\s*paper",
            "\\bfanfic\\b",
            "full\\s*album",
            "\\bsoundtrack\\b",
            "\\bamv\\b",
            "\\bost\\b",
            "l'analyse",
            "evolution\\s+of",
            "countdown\\s+timer",
            "blender\\s+and\\s+unreal",
            "character\\s+creation\\s+workflow",
            "\\btutorial\\b",
            "\\bpodcast\\b",
            "\\bwebinar\\b",
            "\\breaction\\b",
            "\\bvlog\\b",
            "\\bshorts\\b",
            "\\btiktok\\b",
            "alur\\s+cerita",
            "\\bnasa\\b",
            "voyager:\\s*",
            "\\bspacex\\b",
            "\\barchive\\.org\\b",
            "\\bsintel\\b",
            "\\bcharge\\b",
            "\\bsingularity\\b",
            "tears\\s+of\\s+steel",
            "why\\s+godot",
            "stylized\\s+speed\\s+lines",
            "blender\\s+studio",
            "blender\\s+foundation",
            "blender\\s+open\\s+movie",
            "\\bopen\\s+movie\\b",
            "geometry\\s+nodes",
            "big\\s+buck\\s+bunny",
            "elephants\\s+dream",
            "cosmos\\s+laundromat",
            "sprite\\s+fright",
            "coffee\\s+run",
            "\\bcaminandes\\b",
            "agent\\s*327",
            "\\bwing\\s+it\\b",
            "glass\\s+half",
            "^spring\\s*$",
            "spring\\s*[-–(:].*blender",
            "\\bhero\\b.*\\b(blender|open\\s+movie)\\b",
            "\\b(blender|open\\s+movie)\\b.*\\bhero\\b",
            "unsur\\s+indonesia",
            "lightning\\s+talks",
            "suzanne\\s+awards",
            "bobby\\s+bumps",
            "american\\s+scrapbook",
            "\\bmanchukuo\\b",
            "miku\\s+kaiju",
            "\\b\\d+\\s+to\\s+\\d+\\b",
            "eighty\\s+thousand",
            "eighties\\s+hustle",
            "eighties\\s+superstar",
            "vietsub",
            "tokuvn\\.com",
            "tập\\s*\\d+",
            "\\bdublado\\b",
            "\\bvostfr\\b",
            "\\bsub\\s*esp\\b",
            "\\bita\\b",
            "kamen\\s+rider\\s+kamen\\s+rider",
            "\\biptv\\b",
            "\\bbrtv\\b",
            "\\bbtv\\b",
            "ahsan\\s*tv",
            "al\\s*wafa\\s*tarim",
            "3abn",
            "abn\\s*bible",
            "adult\\s*swim",
            "\\btvri\\b",
            "\\brcti\\b",
            "\\bsctv\\b",
            "\\bindosiar\\b",
            "\\bkompas\\s*tv\\b",
            "\\bmetro\\s*tv\\b",
            "\\blive\\s*tv\\b",
            "breaking\\s*news",
            "berita\\s*terkini"
        ).joinToString("|"),
        option = RegexOption.IGNORE_CASE
    )

    private val DONGHUA_TITLE_REGEX = Regex(
        pattern = listOf(
            "\\bdonghua\\b",
            "\\banichin\\b",
            "\\bdonghub\\b",
            "battle\\s+through\\s+the\\s+heavens",
            "\\bbtth\\b",
            "soul\\s+land",
            "douluo\\s+dalu",
            "renegade\\s+immortal",
            "xian\\s+ni",
            "perfect\\s+world",
            "wanmei\\s+shijie",
            "swallowed\\s+star",
            "tunshi\\s+xingkong",
            "throne\\s+of\\s+seal",
            "shen\\s+yin\\s+wangzuo",
            "martial\\s+universe",
            "wu\\s+dong\\s+qian\\s+kun",
            "jade\\s+dynasty",
            "zhu\\s+xian",
            "stellar\\s+transformations",
            "xingchen\\s+bian",
            "apotheosis",
            "tales\\s+of\\s+demons\\s+and\\s+gods",
            "a\\s+record\\s+of\\s+a\\s+mortal",
            "fanren\\s+xiuxian",
            "shrouding\\s+the\\s+heavens",
            "zhe\\s+tian",
            "warriors\\s+brisk\\s+in\\s+snow",
            "the\\s+demon\\s+hunter",
            "cang\\s+yuan\\s+tu",
            "big\\s+brother",
            "my\\s+senior\\s+brother\\s+is\\s+too\\s+steady",
            "sword\\s+of\\s+coming",
            "jian\\s+lai",
            "slay\\s+the\\s+gods",
            "fog\\s+hill\\s+of\\s+five\\s+elements",
            "link\\s+click",
            "shiguang\\s+dailiren",
            "heaven\\s+official'?s\\s+blessing",
            "tian\\s+guan\\s+ci\\s+fu",
            "mo\\s+dao\\s+zu\\s+shi",
            "grandmaster\\s+of\\s+demonic\\s+cultivation",
            "king'?s\\s+avatar",
            "quanzhi\\s+gaoshou",
            "against\\s+the\\s+sky\\s+supreme",
            "legend\\s+of\\s+constancy",
            "tales\\s+of\\s+herding\\s+gods",
            "mu\\s+shen\\s+ji",
            "eclipse\\s+of\\s+illusion",
            "lord\\s+of\\s+mysteries"
        ).joinToString("|"),
        option = RegexOption.IGNORE_CASE
    )

    private val TOKUSATSU_TITLE_REGEX = Regex(
        pattern = "\\b(kamen\\s+rider|ultraman|super\\s+sentai|sentai|garo|godzilla|gridman|metal\\s+hero|power\\s+rangers|zeztz|gavv|gozyuger|boonboomger|gotchard|geats)\\b",
        option = RegexOption.IGNORE_CASE
    )

    private val BLOCKED_HOST_TOKENS = listOf(
        "archive.org",
        "video.blender.org",
        "commons.wikimedia.org",
        "loc.gov",
        "exode.me",
        "virtual-girls-are",
        "iptv-org.github.io"
    )

    fun isDonghuaTitle(title: String, status: String = "", description: String = ""): Boolean {
        val combined = "$title $status $description"
        return DONGHUA_TITLE_REGEX.containsMatchIn(combined)
    }

    fun isTokusatsuTitle(title: String): Boolean =
        TOKUSATSU_TITLE_REGEX.containsMatchIn(title)

    fun isValidStreamingEntry(title: String, description: String = ""): Boolean {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2) return false
        if (BLOCKED_TITLE_REGEX.containsMatchIn(cleanTitle)) return false
        if (description.isNotBlank() && (
                description.contains("archive.org", ignoreCase = true) ||
                    description.contains("blender", ignoreCase = true) ||
                    description.contains("godot", ignoreCase = true) ||
                    description.contains("iptv", ignoreCase = true) ||
                    description.contains("free-to-air", ignoreCase = true)
                )
        ) return false
        if (cleanTitle.equals("Spring", ignoreCase = true) && description.isBlank()) return false
        return true
    }

    fun isValidStreamingMovie(movie: Movie): Boolean {
        if (!isValidStreamingEntry(movie.title, movie.description)) return false
        if (movie.genres.orEmpty().any { it.id == 110 || it.title.equals("Live TV", ignoreCase = true) }) return false
        if (!movie.hasPlayableStream) return false
        if (movie.streamHealth.equals("unavailable", ignoreCase = true) ||
            movie.streamHealth.equals("dead", ignoreCase = true)
        ) return false
        val urls = movie.sources.orEmpty().map { it.url.lowercase() }
        if (urls.any { u -> BLOCKED_HOST_TOKENS.any { u.contains(it) } }) return false
        if (movie.sources.orEmpty().any { SeasonsRepository.isDirectPlayableVideoUrl(it.url) }) {
            return true
        }
        return movie.sources.isNullOrEmpty() &&
            com.himeeve.app.providers.ProviderManager.ownsId(movie.id) &&
            !com.himeeve.app.providers.ProviderManager.isMarkedUnavailable(movie.id)
    }
}
