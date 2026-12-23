package id.aniverse.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.max
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

fun cleanTitle(title: String): String {
    val value = title.trim()
    if (value.length > 1 && value.length % 2 == 0) {
        val half = value.substring(0, value.length / 2)
        if (half == value.substring(value.length / 2)) return half.trim()
    }
    return value
}

fun seriesSlug(slug: String): String =
    slug.removePrefix("anime/").trim('/')

fun episodeSlug(slug: String): String = slug.trim('/')

fun genreSlug(slug: String): String = slug.removePrefix("genres/").trim('/')

fun normalizeTitleKey(title: String): String =
    cleanTitle(title)
        .lowercase()
        .replace(Regex("subtitle\\s+indonesia|sub\\s*indo"), "")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()

fun stripHtml(value: String?): String {
    if (value.isNullOrEmpty()) return ""
    return value
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&quot;", "\"")
        .replace(Regex("&#039;|&apos;"), "'")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}

fun episodeNumber(value: String): Int =
    Regex("\\d+").find(value)?.value?.toIntOrNull() ?: Int.MAX_VALUE

private val ROMAN_SEASONS = mapOf(
    "ii" to 2, "iii" to 3, "iv" to 4, "v" to 5, "vi" to 6,
    "vii" to 7, "viii" to 8, "ix" to 9, "x" to 10,
)

private val NUMBER_WORDS = mapOf(
    "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
    "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
)

data class SeasonInfo(val baseTitle: String, val season: Int?)

private val SEASON_PATTERNS: List<Pair<Regex, (MatchResult) -> Int?>> = listOf(
    Regex("\\s*[:\\-–—]?\\s*season\\s*(\\d+)\\s*$", RegexOption.IGNORE_CASE) to { m -> m.groupValues[1].toIntOrNull() },
    Regex("\\s*[:\\-–—]?\\s*(\\d+)(?:st|nd|rd|th)\\s*season\\s*$", RegexOption.IGNORE_CASE) to { m -> m.groupValues[1].toIntOrNull() },
    Regex("\\s*[:\\-–—]?\\s*s(\\d+)\\s*$", RegexOption.IGNORE_CASE) to { m -> m.groupValues[1].toIntOrNull() },
    Regex("\\s*[:\\-–—]?\\s*season\\s+(one|two|three|four|five|six|seven|eight|nine|ten)\\s*$", RegexOption.IGNORE_CASE) to { m ->
        NUMBER_WORDS[m.groupValues[1].lowercase()]
    },
    Regex("\\s*[:\\-–—]?\\s*(?:the\\s+)?final\\s+season\\s*$", RegexOption.IGNORE_CASE) to { _ -> 99 },
    Regex("\\s*[:\\-–—]?\\s*(?:part|cour)\\s*\\d+\\s*$", RegexOption.IGNORE_CASE) to { _ -> null },
    Regex("\\s+(ii|iii|iv|v|vi|vii|viii|ix|x)\\s*$", RegexOption.IGNORE_CASE) to { m ->
        ROMAN_SEASONS[m.groupValues[1].lowercase()]
    },
)

/** Pisahkan judul dasar dan nomor season, mis. "Overlord IV" / "Re:Zero 4th Season". */
fun seasonInfo(input: String): SeasonInfo {
    var text = cleanTitle(input).replace(Regex("\\s*\\[[^\\]]*\\]\\s*$"), "").trim()
    var season: Int? = null

    for (pass in 0 until 4) {
        var matched = false
        for ((regex, extract) in SEASON_PATTERNS) {
            val match = regex.find(text) ?: continue
            val extracted = extract(match)
            if (season == null) season = extracted
            text = text.substring(0, match.range.first).trim()
            matched = true
            break
        }
        if (!matched) break
    }

    val base = text.replace(Regex("[\\s:\\-–—]+$"), "").trim().ifEmpty { cleanTitle(input) }
    return SeasonInfo(base, season)
}

fun baseSeriesTitle(title: String): String = seasonInfo(title).baseTitle

data class GroupedAnime(
    val item: AnimeListItem,
    val displayTitle: String,
    val seasonSlugs: List<String>,
    val seasonCount: Int,
)

/** Gabungkan beberapa season dari seri yang sama menjadi satu kartu. */
fun groupAnimeBySeason(items: List<AnimeListItem>): List<GroupedAnime> {
    data class Entry(val item: AnimeListItem, val season: Int)
    class Bucket(val baseTitle: String, val entries: MutableList<Entry> = mutableListOf())

    val groups = LinkedHashMap<String, Bucket>()
    for (item in items) {
        val title = cleanTitle(item.title)
        val info = seasonInfo(title)
        val key = normalizeTitleKey(info.baseTitle).ifEmpty { item.slug }
        val bucket = groups.getOrPut(key) { Bucket(info.baseTitle) }
        bucket.entries.add(Entry(item, info.season ?: 1))
    }

    return groups.values.map { bucket ->
        val sorted = bucket.entries.sortedBy { it.season }
        val primary = sorted.last().item
        GroupedAnime(
            item = primary,
            displayTitle = bucket.baseTitle,
            seasonSlugs = sorted.map { it.item.slug },
            seasonCount = sorted.size,
        )
    }
}

/** "Psyren Episode 9 Subtitle Indonesia" -> "Psyren". */
fun seriesTitleFromEpisode(title: String): String =
    cleanTitle(title)
        .replace(Regex("\\s+Episode\\s+\\d+.*$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+Sub(title)?\\s*Indonesia.*$", RegexOption.IGNORE_CASE), "")
        .trim()

fun parseRating(value: Any?): Double? {
    if (value is Number) {
        val rating = value.toDouble()
        return if (rating.isFinite() && rating > 0) rating else null
    }
    if (value !is String) return null
    val match = Regex("\\d+(?:[.,]\\d+)?").find(value) ?: return null
    val rating = match.value.replace(',', '.').toDoubleOrNull() ?: return null
    return if (rating.isFinite() && rating > 0) rating else null
}

fun pageNumber(value: String?): Int {
    val parsed = value?.toIntOrNull() ?: 1
    return if (parsed > 0) parsed else 1
}

fun formatClock(totalSeconds: Number?): String {
    val total = max(0, floor((totalSeconds?.toDouble() ?: 0.0)).toInt())
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    val two = { value: Int -> value.toString().padStart(2, '0') }
    return if (hours > 0) "$hours:${two(minutes)}:${two(seconds)}" else "$minutes:${two(seconds)}"
}

fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val minutes = diff / 60_000
    if (minutes < 1) return "baru saja"
    if (minutes < 60) return "$minutes menit lalu"
    val hours = minutes / 60
    if (hours < 24) return "$hours jam lalu"
    val days = hours / 24
    if (days < 30) return "$days hari lalu"
    val format = SimpleDateFormat("d MMM yyyy", Locale("id", "ID"))
    return format.format(Date(timestamp))
}

fun withStartParam(url: String, seconds: Long): String {
    val parsed = url.toHttpUrlOrNull() ?: return url
    return parsed.newBuilder().setQueryParameter("start", seconds.toString()).build().toString()
}

fun formatRating(value: Double?): String? =
    value?.let { String.format(Locale.US, "%.2f", it) }

fun slugToTitle(slug: String): String =
    slug.replace(Regex("[-_]+"), " ").replace(Regex("\\s+"), " ").trim()
