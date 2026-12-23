package id.aniverse.app.data

import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class AniListTitle(
    val romaji: String? = null,
    val english: String? = null,
    val native: String? = null,
)

data class AniListCover(
    val large: String? = null,
    val extraLarge: String? = null,
)

data class AniListMedia(
    val id: Int = 0,
    val title: AniListTitle = AniListTitle(),
    val description: String? = null,
    val genres: List<String>? = null,
    val averageScore: Int? = null,
    val episodes: Int? = null,
    val status: String? = null,
    val format: String? = null,
    val coverImage: AniListCover? = null,
    val siteUrl: String = "",
    val seasonYear: Int? = null,
)

private data class AniListPage(val media: List<AniListMedia>? = null)
private data class AniListData(val Page: AniListPage? = null)
private data class AniListError(val message: String? = null)
private data class AniListResponse(
    val data: AniListData? = null,
    val errors: List<AniListError>? = null,
)

object AniListApi {
    private const val ENDPOINT = "https://graphql.anilist.co"
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    private const val QUERY = """
        query (${'$'}search: String, ${'$'}perPage: Int) {
          Page(perPage: ${'$'}perPage) {
            media(type: ANIME, search: ${'$'}search) {
              id
              title { romaji english native }
              description(asHtml: false)
              genres
              averageScore
              episodes
              status
              format
              coverImage { large extraLarge }
              siteUrl
              seasonYear
            }
          }
        }
    """

    private data class Cached(val expiresAt: Long, val media: List<AniListMedia>)
    private val cache = HashMap<String, Cached>()

    suspend fun search(search: String, perPage: Int = 6): List<AniListMedia> {
        val query = search.trim()
        if (query.isEmpty()) return emptyList()
        val key = "${query.lowercase()}|$perPage"
        synchronized(cache) {
            cache[key]?.let { hit ->
                if (hit.expiresAt > System.currentTimeMillis()) return hit.media
            }
        }

        return withContext(Dispatchers.IO) {
            val variables = mapOf("search" to query, "perPage" to perPage)
            val payload = AnimeApi.gson.toJson(mapOf("query" to QUERY, "variables" to variables))
            val request = Request.Builder()
                .url(ENDPOINT)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw ApiException("AniList membalas ${response.code}")
                val body = response.body?.string() ?: "{}"
                val parsed = AnimeApi.gson.fromJson(body, AniListResponse::class.java)
                parsed.errors?.firstOrNull()?.message?.let { throw ApiException(it) }
                val media = parsed.data?.Page?.media.orEmpty().map { item ->
                    item.copy(description = stripHtml(item.description))
                }
                synchronized(cache) { cache[key] = Cached(System.currentTimeMillis() + 10 * 60_000, media) }
                media
            }
        }
    }

    suspend fun getByTitle(title: String): AniListMedia? = search(title, 3).firstOrNull()

    fun statusLabel(status: String?): String = when (status) {
        "RELEASING" -> "Ongoing"
        "FINISHED" -> "Completed"
        "NOT_YET_RELEASED" -> "Belum rilis"
        "CANCELLED" -> "Dibatalkan"
        "HIATUS" -> "Hiatus"
        else -> status ?: "-"
    }
}

data class ExternalSearchItem(
    val source: String,
    val title: String,
    val image: String?,
    val status: String? = null,
    val rating: String? = null,
    val genres: List<String>? = null,
    val url: String = "",
    val episodes: Int? = null,
    /** Bila terisi, item adalah playlist YouTube resmi internal. */
    val playlistIds: String? = null,
)

private data class KallNimeResult(
    val title: String = "",
    val endpoint: String = "",
    val thumb: String = "",
    val genres: List<String>? = null,
    val status: String? = null,
    val rating: String? = null,
)

private data class KallNimeResponse(
    val status: Boolean? = null,
    @SerializedName("search_results") val searchResults: List<KallNimeResult>? = null,
)

private data class Ot7Result(
    val title: String = "",
    val endpoint: String = "",
    val thumb: String = "",
    val genres: List<String>? = null,
    val status: Any? = null,
    val rating: String? = null,
)

private data class Ot7Response(
    val status: Boolean? = null,
    val search: List<Ot7Result>? = null,
)

object ExternalSources {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun normalizeUrl(value: String?): String? {
        if (value.isNullOrBlank()) return null
        var url = value.trim()
        if (url.startsWith("https:/")) url = url.replace(Regex("^https?:/+"), "https://")
        if (!Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(url)) return null
        return url
    }

    private suspend fun fetchJson(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).header("accept", "application/json").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw ApiException("HTTP ${response.code}")
            response.body?.string() ?: "{}"
        }
    }

    private suspend fun searchKallNime(query: String): List<ExternalSearchItem> {
        val encoded = java.net.URLEncoder.encode(query, "UTF-8").replace("+", "%20")
        val data = AnimeApi.gson.fromJson(
            fetchJson("https://kallnime-api.vercel.app/api/search/$encoded"),
            KallNimeResponse::class.java,
        )
        if (data.status != true) return emptyList()
        return data.searchResults.orEmpty().mapNotNull { item ->
            val url = normalizeUrl(item.endpoint) ?: return@mapNotNull null
            ExternalSearchItem(
                source = "Otakudesu",
                title = item.title,
                image = normalizeUrl(item.thumb),
                status = item.status,
                rating = item.rating,
                genres = item.genres,
                url = url,
            )
        }
    }

    private suspend fun searchOtakudesuSeven(query: String): List<ExternalSearchItem> {
        val encoded = java.net.URLEncoder.encode(query, "UTF-8").replace("+", "%20")
        val data = AnimeApi.gson.fromJson(
            fetchJson("https://api-otakudesu-seven.vercel.app/search/$encoded"),
            Ot7Response::class.java,
        )
        if (data.status != true) return emptyList()
        return data.search.orEmpty().mapNotNull { item ->
            val url = normalizeUrl(item.endpoint) ?: return@mapNotNull null
            val statusText = when (val s = item.status) {
                is List<*> -> s.joinToString(", ")
                is String -> s
                else -> null
            }
            ExternalSearchItem(
                source = "Otakudesu",
                title = item.title,
                image = normalizeUrl(item.thumb),
                status = statusText,
                rating = item.rating,
                genres = item.genres,
                url = url,
            )
        }
    }

    suspend fun searchOtakudesu(query: String): List<ExternalSearchItem> {
        val results = mutableListOf<ExternalSearchItem>()
        val seen = HashSet<String>()
        for (result in listOf(runCatching { searchKallNime(query) }, runCatching { searchOtakudesuSeven(query) })) {
            for (item in result.getOrNull().orEmpty()) {
                val key = item.url.lowercase()
                if (seen.add(key)) results.add(item)
            }
        }
        return results
    }

    /** Gabungkan hasil dari sumber lain, buang duplikat judul. */
    suspend fun getExternalSearchResults(query: String, existingTitles: List<String>): List<ExternalSearchItem> {
        val items = mutableListOf<ExternalSearchItem>()

        for (playlist in OfficialData.findOfficialPlaylists(query, 3)) {
            items.add(
                ExternalSearchItem(
                    source = "YouTube",
                    title = OfficialData.cleanOfficialTitle(playlist.title),
                    image = playlist.cover,
                    status = "Official • ${playlist.episodeList.size} episode",
                    playlistIds = playlist.playlistId,
                ),
            )
        }

        items.addAll(searchOtakudesu(query))
        runCatching { AniListApi.search(query, 6) }.getOrNull()?.forEach { media ->
            items.add(
                ExternalSearchItem(
                    source = "AniList",
                    title = media.title.romaji ?: media.title.english ?: media.title.native ?: "",
                    image = media.coverImage?.large,
                    status = media.status,
                    rating = media.averageScore?.let { String.format(java.util.Locale.US, "%.2f", it / 10.0) },
                    genres = media.genres,
                    url = media.siteUrl,
                    episodes = media.episodes,
                ),
            )
        }

        val seen = existingTitles.map { normalizeTitleKey(it) }.toMutableSet()
        val results = mutableListOf<ExternalSearchItem>()
        for (item in items) {
            val key = normalizeTitleKey(item.title)
            if (key.isEmpty() || !seen.add(key)) continue
            results.add(item)
        }
        return results.take(9)
    }
}
