package id.aniverse.app.ui

import android.net.Uri

object Routes {
    private fun enc(value: String): String = Uri.encode(value)

    fun catalog(
        status: String = "",
        type: String = "",
        genre: String = "",
        order: String = "",
        page: Int = 1,
    ): String = "catalog?status=${enc(status)}&type=${enc(type)}&genre=${enc(genre)}&order=${enc(order)}&page=$page"

    fun search(query: String, page: Int = 1): String = "search?q=${enc(query)}&page=$page"

    fun detail(slug: String, title: String = "", seasons: List<String> = emptyList()): String =
        "detail?slug=${enc(slug)}&title=${enc(title)}&seasons=${enc(seasons.joinToString(","))}"

    fun watch(slug: String): String = "watch?slug=${enc(slug)}"

    fun official(playlistIds: List<String> = emptyList(), video: String? = null): String =
        "official?playlists=${enc(playlistIds.joinToString(","))}&video=${enc(video.orEmpty())}"

    fun genre(slug: String? = null, page: Int = 1): String =
        if (slug.isNullOrBlank()) "genre" else "genre?slug=${enc(slug)}&page=$page"

    const val WATCHLIST = "watchlist"
    const val HISTORY = "history"
    const val HOME = "home"
}
