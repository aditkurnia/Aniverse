package id.aniverse.app.data

import android.content.Context

data class OfficialEpisode(
    val videoId: String = "",
    val title: String = "",
    val episode: Int? = null,
    val published: String = "",
    val thumbnail: String = "",
    val url: String = "",
)

data class OfficialPlaylist(
    val playlistId: String = "",
    val title: String = "",
    val channel: String = "",
    val channelId: String? = null,
    val channelUrl: String? = null,
    val sourceUrl: String = "",
    val playlistUrl: String = "",
    val cover: String? = null,
    val videoCount: Int = 0,
    val aliases: List<String>? = null,
    val episodes: List<OfficialEpisode>? = null,
) {
    val episodeList: List<OfficialEpisode> get() = episodes.orEmpty()
}

private data class OfficialFile(
    val generatedAt: String? = null,
    val playlists: List<OfficialPlaylist>? = null,
)

data class OfficialPlaylistGroup(
    val key: String,
    val baseTitle: String,
    val playlists: List<OfficialPlaylist>,
    val channels: List<String>,
    val cover: String?,
    val episodeCount: Int,
)

object OfficialData {
    private var loaded: List<OfficialPlaylist>? = null

    fun init(context: Context) {
        if (loaded != null) return
        loaded = try {
            context.assets.open("official-youtube.json").bufferedReader().use { reader ->
                AnimeApi.gson.fromJson(reader, OfficialFile::class.java)?.playlists.orEmpty()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    val playlists: List<OfficialPlaylist> get() = loaded.orEmpty()

    fun getOfficialPlaylist(playlistId: String?): OfficialPlaylist? {
        if (playlistId.isNullOrBlank()) return playlists.firstOrNull()
        return playlists.firstOrNull { it.playlistId == playlistId }
    }

    fun cleanOfficialTitle(title: String): String =
        title
            .replace(Regex("【[^】]*】"), "")
            .replace(Regex("^\\s*(?:\\[\\s*(?:lengkap|complete)\\s*]|\\(\\s*(?:lengkap|complete)\\s*\\))\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*[-–|]\\s*(sub\\s*indo|takarir indonesia)\\s*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\[(takarir indonesia|sub indo)]\\s*$", RegexOption.IGNORE_CASE), "")
            .trim()

    fun normalizeOfficialKey(value: String): String =
        cleanOfficialTitle(value)
            .lowercase()
            .replace(Regex("\\[[^\\]]*]|\\([^)]*\\)"), " ")
            .replace(
                Regex("\\b(sub(?:title)?\\s*indo|sub\\s*indo|takarir indonesia|bahasa indonesia)\\b"),
                " ",
            )
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()

    private fun scoreMatch(queryKey: String, playlist: OfficialPlaylist): Int {
        if (queryKey.length < 3) return 0
        val candidates = (listOf(playlist.title) + playlist.aliases.orEmpty())
            .map { normalizeOfficialKey(it) }

        var best = 0
        for (candidate in candidates) {
            if (candidate.isEmpty()) continue
            if (candidate == queryKey) {
                best = maxOf(best, 100)
            } else if (queryKey.length >= 4 && candidate.contains(queryKey)) {
                best = maxOf(best, 70)
            } else if (candidate.length >= 4 && queryKey.contains(candidate)) {
                best = maxOf(best, 65)
            } else {
                val queryTokens = queryKey.split(" ").filter { it.length > 2 }
                if (queryTokens.size >= 2) {
                    val candidateTokens = candidate.split(" ").toSet()
                    val hits = queryTokens.count { it in candidateTokens }
                    val ratio = hits.toDouble() / queryTokens.size
                    if (ratio >= 0.7) best = maxOf(best, Math.round(40 + ratio * 20).toInt())
                }
            }
        }
        return best
    }

    fun findOfficialPlaylists(query: String, limit: Int = 6): List<OfficialPlaylist> {
        val key = normalizeOfficialKey(query)
        if (key.isEmpty()) return emptyList()
        return playlists
            .map { it to scoreMatch(key, it) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    /** Cocokkan anime Samehadaku (slug + judul) ke playlist resmi. */
    fun findOfficialPlaylistForAnime(slug: String, titleHint: String?): OfficialPlaylist? {
        val slugLower = slug.lowercase()
        for (playlist in playlists) {
            for (alias in playlist.aliases.orEmpty()) {
                val aliasKey = alias.lowercase().trim()
                if (aliasKey.isEmpty()) continue
                if (slugLower.contains(aliasKey) || slugLower.replace('-', ' ').contains(aliasKey)) {
                    return playlist
                }
            }
        }
        val queries = listOfNotNull(titleHint, slug.replace(Regex("[-_]+"), " ")).filter { it.isNotBlank() }
        for (query in queries) {
            val matches = findOfficialPlaylists(query, 1)
            if (matches.isNotEmpty()) return matches.first()
        }
        return null
    }

    /** Gabungkan playlist resmi yang hanya berbeda season menjadi satu judul. */
    fun groupOfficialPlaylists(): List<OfficialPlaylistGroup> {
        data class Entry(val playlist: OfficialPlaylist, val season: Int)
        class Bucket(val baseTitle: String, val entries: MutableList<Entry> = mutableListOf())

        val groups = LinkedHashMap<String, Bucket>()
        for (playlist in playlists) {
            val cleaned = cleanOfficialTitle(playlist.title)
            val info = seasonInfo(cleaned)
            val key = normalizeTitleKey(info.baseTitle).ifEmpty { playlist.playlistId }
            val bucket = groups.getOrPut(key) { Bucket(info.baseTitle) }
            bucket.entries.add(Entry(playlist, info.season ?: 1))
        }

        return groups.map { (key, bucket) ->
            val bySeason = LinkedHashMap<Int, Entry>()
            for (entry in bucket.entries) {
                val existing = bySeason[entry.season]
                val entryLen = entry.playlist.episodeList.size
                val existingLen = existing?.playlist?.episodeList?.size ?: -1
                if (existing == null || entryLen > existingLen ||
                    (entryLen == existingLen &&
                        !existing.playlist.title.lowercase().contains("lengkap") &&
                        entry.playlist.title.lowercase().contains("lengkap"))
                ) {
                    bySeason[entry.season] = entry
                }
            }
            val sorted = bySeason.values.sortedBy { it.season }
            val list = sorted.map { it.playlist }
            OfficialPlaylistGroup(
                key = key,
                baseTitle = bucket.baseTitle,
                playlists = list,
                channels = list.map { it.channel }.distinct(),
                cover = list.firstOrNull()?.cover,
                episodeCount = list.sumOf { it.episodeList.size },
            )
        }
    }
}
