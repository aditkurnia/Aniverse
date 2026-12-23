package id.aniverse.app.data

import com.google.gson.Gson
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

class ApiException(message: String) : Exception(message)

data class AnimeListParams(
    val page: Int = 1,
    val status: String = "",
    val type: String = "",
    val genre: String = "",
    val order: String = "",
)

object AnimeApi {
    const val API_BASE = "https://apimasterkyyyy-samehadakubykyyyy.hf.space"

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    val gson: Gson = Gson()

    private data class CacheEntry(val expiresAt: Long, val json: String)

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    private suspend fun getJson(pathWithQuery: String, ttlMs: Long): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        cache[pathWithQuery]?.let { hit ->
            if (hit.expiresAt > now) return@withContext hit.json
        }

        val request = Request.Builder()
            .url("$API_BASE$pathWithQuery")
            .header("accept", "application/json")
            .header("cache-control", "no-store")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw ApiException("API anime membalas ${response.code}")
            }
            val body = response.body?.string() ?: "{}"
            if (cache.size >= 200) {
                cache.keys.firstOrNull()?.let { cache.remove(it) }
            }
            cache[pathWithQuery] = CacheEntry(now + ttlMs, body)
            body
        }
    }

    suspend fun getHome(): HomeData {
        val json = getJson("/", 2 * 60_000)
        return gson.fromJson(json, HomeData::class.java)
    }

    suspend fun getAnimeList(params: AnimeListParams = AnimeListParams()): AnimeListData {
        val url = "$API_BASE/anime".toHttpUrl().newBuilder()
            .addQueryParameter("page", params.page.toString())
            .apply {
                if (params.status.isNotBlank()) addQueryParameter("status", params.status)
                if (params.type.isNotBlank()) addQueryParameter("type", params.type)
                if (params.order.isNotBlank()) addQueryParameter("order", params.order)
                if (params.genre.isNotBlank()) addQueryParameter("genre[]", params.genre)
            }
            .build()
        val query = url.encodedQuery ?: ""
        val json = getJson("/anime?$query", 5 * 60_000)
        return gson.fromJson(json, AnimeListData::class.java)
    }

    suspend fun getAnimeDetail(slug: String): AnimeDetailData {
        val path = "/anime/" + java.net.URLEncoder.encode(slug, "UTF-8").replace("+", "%20")
        val json = getJson(path, 10 * 60_000)
        return gson.fromJson(json, AnimeDetailData::class.java)
    }

    suspend fun getWatch(slug: String): WatchData {
        val path = "/ntn/" + java.net.URLEncoder.encode(slug, "UTF-8").replace("+", "%20")
        val json = getJson(path, 5 * 60_000)
        return gson.fromJson(json, WatchData::class.java)
    }

    suspend fun getSearch(query: String, page: Int = 1): AnimeListData {
        val encoded = java.net.URLEncoder.encode(query, "UTF-8").replace("+", "%20")
        val json = getJson("/search/$page/$encoded", 60_000)
        return gson.fromJson(json, AnimeListData::class.java)
    }

    /** Genre memakai filter /anime (50/halaman, pagination lengkap). */
    suspend fun getGenre(slug: String, page: Int = 1): AnimeListData =
        getAnimeList(AnimeListParams(page = page, genre = slug))
}
