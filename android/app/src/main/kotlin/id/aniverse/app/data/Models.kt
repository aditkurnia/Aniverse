package id.aniverse.app.data

import com.google.gson.annotations.SerializedName

data class Pagination(
    @SerializedName("current_page") val currentPage: Int = 1,
    @SerializedName("next_page") val nextPage: String? = null,
    @SerializedName("prev_page") val prevPage: String? = null,
    @SerializedName("total_pages") val totalPages: Int? = null,
)

data class AnimeListItem(
    val title: String = "",
    val episode: String = "",
    val status: String = "",
    val type: String = "",
    val url: String = "",
    val slug: String = "",
    val image: String? = null,
)

data class HomeItem(
    @SerializedName("title_short") val titleShort: String = "",
    @SerializedName("title_full") val titleFull: String = "",
    val episode: String = "",
    val type: String = "",
    val status: String = "",
    val url: String = "",
    val slug: String = "",
    val image: String? = null,
) {
    val title: String get() = titleFull.ifBlank { titleShort }
}

data class HomeData(
    val source: String = "",
    val count: Int = 0,
    @SerializedName("latest_release") val latestRelease: List<HomeItem>? = null,
    val recommendation: List<HomeItem>? = null,
)

data class AnimeListData(
    val source: String = "",
    val count: Int = 0,
    val page: Int = 1,
    val pagination: Pagination? = null,
    val results: List<AnimeListItem>? = null,
)

data class GenreRef(
    val name: String = "",
    val slug: String = "",
    val link: String = "",
)

data class CharacterInfo(
    val name: String = "",
    val role: String = "",
    val image: String? = null,
)

data class VoiceActorInfo(
    val name: String = "",
    val role: String = "",
    val image: String? = null,
)

data class CharacterPair(
    val character: CharacterInfo? = null,
    @SerializedName("voice_actor") val voiceActor: VoiceActorInfo? = null,
)

data class AnimeDetailInfo(
    val title: String = "",
    @SerializedName("alter_title") val alterTitle: String? = null,
    val thumbnail: String? = null,
    val rating: Any? = null,
    val trailer: String? = null,
    val status: String? = null,
    val type: String? = null,
    val duration: String? = null,
    val released: String? = null,
    val season: List<GenreRef>? = null,
    val studio: List<GenreRef>? = null,
    val director: List<GenreRef>? = null,
    val producers: List<GenreRef>? = null,
    val genres: List<GenreRef>? = null,
    val synopsis: String? = null,
    val description: String? = null,
    @SerializedName("characters_voice_actors") val charactersVoiceActors: List<CharacterPair>? = null,
    val tags: List<GenreRef>? = null,
)

data class AnimeEpisode(
    val episode: String = "",
    val title: String = "",
    val sub: String = "",
    val date: String = "",
    val url: String = "",
    val slug: String = "",
)

data class AnimeDetailData(
    val source: String = "",
    val slug: String = "",
    val detail: AnimeDetailInfo? = null,
    val episodes: List<AnimeEpisode>? = null,
    @SerializedName("recommended_series") val recommendedSeries: List<AnimeListItem>? = null,
)

data class WatchDetail(
    val thumbnail: String? = null,
    @SerializedName("series_title") val seriesTitle: String? = null,
    @SerializedName("alter_title") val alterTitle: String? = null,
    val rating: Any? = null,
    val genres: List<GenreRef>? = null,
    val description: String? = null,
    @SerializedName(value = "Type", alternate = ["type"]) val animeType: String? = null,
)

data class WatchEpisode(
    val id: String? = null,
    val title: String = "",
    @SerializedName("episode_info") val episodeInfo: String = "",
    val url: String = "",
    val slug: String = "",
    val image: String? = null,
    val selected: Boolean? = null,
)

data class WatchData(
    val source: String = "",
    val slug: String = "",
    val title: String = "",
    val iframe: String? = null,
    val detail: WatchDetail? = null,
    val episodes: List<WatchEpisode>? = null,
    val recommended: List<HomeItem>? = null,
)
