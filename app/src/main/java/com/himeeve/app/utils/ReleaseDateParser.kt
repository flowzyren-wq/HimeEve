package com.himeeve.app.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Parses ISO dates, localized Indonesian/English dates, and relative strings
 * (e.g. "Baru saja", "2 jam lalu", "6 Jam yang lalu", "Hari ini", "1 hari lalu",
 * "Kemarin", "30 Desember 2026") into real UTC epoch milliseconds + normalized `yyyy-MM-dd`.
 */
object ReleaseDateParser {

    data class ParsedReleaseDate(
        val timestampMs: Long,
        val isoDate: String
    )

    private val MONTH_MAP = mapOf(
        "januari" to 1, "jan" to 1, "january" to 1,
        "februari" to 2, "feb" to 2, "february" to 2,
        "maret" to 3, "mar" to 3, "march" to 3,
        "april" to 4, "apr" to 4,
        "mei" to 5, "may" to 5,
        "juni" to 6, "jun" to 6, "june" to 6,
        "juli" to 7, "jul" to 7, "july" to 7,
        "agustus" to 8, "agu" to 8, "agt" to 8, "aug" to 8, "august" to 8,
        "september" to 9, "sep" to 9, "sept" to 9,
        "oktober" to 10, "okt" to 10, "oct" to 10, "october" to 10,
        "november" to 11, "nov" to 11,
        "desember" to 12, "des" to 12, "dec" to 12, "december" to 12
    )

    private val RELATIVE_REGEX = Regex(
        """(\d+)\s+(detik|second|seconds|menit|minute|minutes|jam|hour|hours|hari|day|days|minggu|week|weeks|bulan|month|months|tahun|year|years)\s+(?:yang\s+)?(?:lalu|ago)""",
        RegexOption.IGNORE_CASE
    )

    private val DMY_TEXT_REGEX = Regex(
        """(\d{1,2})\s+([A-Za-z]{3,12})[,\s]+(\d{4})""",
        RegexOption.IGNORE_CASE
    )

    private val MDY_TEXT_REGEX = Regex(
        """([A-Za-z]{3,12})\s+(\d{1,2})[,\s]+(\d{4})""",
        RegexOption.IGNORE_CASE
    )

    fun formatIsoDate(timestampMs: Long): String {
        if (timestampMs <= 0L) return ""
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }
        return sdf.format(java.util.Date(timestampMs))
    }

    fun parseToEpochMs(raw: String?, nowMs: Long = System.currentTimeMillis()): Long {
        val clean = raw?.trim().orEmpty()
        if (clean.isBlank()) return 0L
        val lower = clean.lowercase(Locale.ROOT)

        // 1. Relative Indonesian & English phrases
        if (lower.contains("baru saja") || lower.contains("barusan") || lower.contains("just now")) {
            return (nowMs - 60_000L).coerceAtLeast(1L)
        }
        if (lower == "hari ini" || lower.startsWith("hari ini") || lower == "today" || lower.startsWith("today")) {
            return (nowMs - 3_600_000L).coerceAtLeast(1L)
        }
        if (lower.contains("kemarin") || lower.contains("yesterday")) {
            return (nowMs - 86_400_000L).coerceAtLeast(1L)
        }
        RELATIVE_REGEX.find(lower)?.let { m ->
            val count = m.groupValues[1].toLongOrNull() ?: return@let
            val unit = m.groupValues[2].lowercase(Locale.ROOT)
            val deltaMs = when {
                unit.startsWith("detik") || unit.startsWith("second") -> count * 1_000L
                unit.startsWith("menit") || unit.startsWith("minute") -> count * 60_000L
                unit.startsWith("jam") || unit.startsWith("hour") -> count * 3_600_000L
                unit.startsWith("hari") || unit.startsWith("day") -> count * 86_400_000L
                unit.startsWith("minggu") || unit.startsWith("week") -> count * 7L * 86_400_000L
                unit.startsWith("bulan") || unit.startsWith("month") -> count * 30L * 86_400_000L
                unit.startsWith("tahun") || unit.startsWith("year") -> count * 365L * 86_400_000L
                else -> 0L
            }
            if (deltaMs > 0L) return (nowMs - deltaMs).coerceAtLeast(1L)
        }

        // 2. ISO timestamps with time or date-only (yyyy-MM-ddTHH:mm:ss or yyyy-MM-dd)
        val isoFullPatterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss"
        )
        if (clean.length >= 19) {
            for (pat in isoFullPatterns) {
                runCatching {
                    val sdf = SimpleDateFormat(pat, Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                        isLenient = false
                    }
                    sdf.parse(clean)?.time
                }.getOrNull()?.let { return it }
            }
        }
        Regex("""(\d{4})-(\d{2})-(\d{2})""").find(clean)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: 0
            val mo = m.groupValues[2].toIntOrNull() ?: 0
            val d = m.groupValues[3].toIntOrNull() ?: 0
            toUtcMs(y, mo, d)?.let { return it }
        }

        // 3. Localized text dates ("30 Desember 2026" / "Dec 30, 2026")
        DMY_TEXT_REGEX.find(lower)?.let { m ->
            val day = m.groupValues[1].toIntOrNull() ?: 0
            val mon = MONTH_MAP[m.groupValues[2].lowercase(Locale.ROOT)] ?: 0
            val year = m.groupValues[3].toIntOrNull() ?: 0
            toUtcMs(year, mon, day)?.let { return it }
        }
        MDY_TEXT_REGEX.find(lower)?.let { m ->
            val mon = MONTH_MAP[m.groupValues[1].lowercase(Locale.ROOT)] ?: 0
            val day = m.groupValues[2].toIntOrNull() ?: 0
            val year = m.groupValues[3].toIntOrNull() ?: 0
            toUtcMs(year, mon, day)?.let { return it }
        }

        return 0L
    }

    fun parse(raw: String?, nowMs: Long = System.currentTimeMillis()): ParsedReleaseDate {
        val ts = parseToEpochMs(raw, nowMs)
        return ParsedReleaseDate(
            timestampMs = ts,
            isoDate = if (ts > 0L) formatIsoDate(ts) else ""
        )
    }

    private fun toUtcMs(year: Int, month1Based: Int, day: Int): Long? {
        if (year !in 1950..2035 || month1Based !in 1..12 || day !in 1..31) return null
        return runCatching {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                isLenient = false
                set(year, month1Based - 1, day, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }.getOrNull()
    }
}
