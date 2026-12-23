package id.aniverse.app.data

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

data class RecommendedItem(val item: AnimeListItem, val reason: String)
data class GenreWeight(val slug: String, val name: String, val weight: Double)
data class PersonalRecommendationResult(
    val items: List<RecommendedItem>,
    val topGenres: List<GenreWeight>,
)

private const val RECENT_HISTORY_LIMIT = 30
private const val TOP_GENRE_LIMIT = 3
private const val RESULT_LIMIT = 12
private const val RECENCY_HALF_LIFE_DAYS = 14.0
private const val TYPE_MATCH_BONUS = 0.35

/**
 * Rekomendasi personal dari riwayat tonton:
 * bobot genre & tipe dengan penurunan recency, ambil kandidat dari genre teratas,
 * skor = jumlah bobot genre yang cocok + bonus tipe, buang judul yang sudah ditonton.
 */
suspend fun getPersonalRecommendations(history: List<HistoryItem>): PersonalRecommendationResult {
    val recent = history
        .filter { !it.genres.isNullOrEmpty() }
        .sortedByDescending { it.watchedAt }
        .take(RECENT_HISTORY_LIMIT)

    if (recent.isEmpty()) return PersonalRecommendationResult(emptyList(), emptyList())

    val now = System.currentTimeMillis()
    val genreWeights = LinkedHashMap<String, Double>()
    val typeWeights = LinkedHashMap<String, Double>()

    for (entry in recent) {
        val ageDays = maxOf(0.0, (now - entry.watchedAt) / 86_400_000.0)
        val recency = 1.0 / (1.0 + ageDays / RECENCY_HALF_LIFE_DAYS)
        for (genre in entry.genres.orEmpty()) {
            genreWeights[genre] = (genreWeights[genre] ?: 0.0) + recency
        }
        if (!entry.type.isNullOrBlank()) {
            typeWeights[entry.type] = (typeWeights[entry.type] ?: 0.0) + recency
        }
    }

    val topGenres = genreWeights.entries
        .sortedByDescending { it.value }
        .take(TOP_GENRE_LIMIT)
        .map { GenreWeight(it.key, genreName(it.key) ?: it.key, it.value) }

    if (topGenres.isEmpty()) return PersonalRecommendationResult(emptyList(), emptyList())

    val topType = typeWeights.entries.maxByOrNull { it.value }?.key
    val watchedTitles = recent.map { cleanTitle(it.seriesTitle ?: it.title).lowercase() }.toSet()

    val settled = coroutineScope {
        topGenres.map { genre -> async { runCatching { AnimeApi.getGenre(genre.slug, 1) } } }.awaitAll()
    }

    data class Candidate(val item: AnimeListItem, var score: Double, val genres: MutableList<String>)

    val candidates = LinkedHashMap<String, Candidate>()
    settled.forEachIndexed { index, result ->
        val data = result.getOrNull() ?: return@forEachIndexed
        val genre = topGenres[index]
        for (item in data.results.orEmpty()) {
            val slug = seriesSlug(item.slug)
            if (slug.isEmpty()) continue
            if (cleanTitle(item.title).lowercase() in watchedTitles) continue

            val existing = candidates.getOrPut(slug) { Candidate(item, 0.0, mutableListOf()) }
            existing.score += genre.weight
            if (genre.slug !in existing.genres) existing.genres.add(genre.slug)
            if (topType != null && item.type == topType) existing.score += TYPE_MATCH_BONUS
        }
    }

    val items = candidates.values
        .sortedByDescending { it.score }
        .take(RESULT_LIMIT)
        .map { entry ->
            RecommendedItem(
                item = entry.item,
                reason = "Cocok dengan ${entry.genres.joinToString(", ") { slug -> genreName(slug) ?: slug }}",
            )
        }

    return PersonalRecommendationResult(items, topGenres)
}
