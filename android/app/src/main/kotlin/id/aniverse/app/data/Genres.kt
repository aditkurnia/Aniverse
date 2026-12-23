package id.aniverse.app.data

data class GenreOption(val slug: String, val name: String)

data class LabeledOption(val value: String, val label: String)

/** 77 genre Samehadaku. */
val GENRES: List<GenreOption> = listOf(
    GenreOption("action", "Action"),
    GenreOption("adult-cast", "Adult Cast"),
    GenreOption("adventure", "Adventure"),
    GenreOption("anthropomorphic", "Anthropomorphic"),
    GenreOption("avant-garde", "Avant Garde"),
    GenreOption("boys-love", "Boys Love"),
    GenreOption("cgdct", "CGDCT"),
    GenreOption("childcare", "Childcare"),
    GenreOption("comedy", "Comedy"),
    GenreOption("crossdressing", "Crossdressing"),
    GenreOption("delinquents", "Delinquents"),
    GenreOption("detective", "Detective"),
    GenreOption("drama", "Drama"),
    GenreOption("ecchi", "Ecchi"),
    GenreOption("educational", "Educational"),
    GenreOption("erotica", "Erotica"),
    GenreOption("fantasy", "Fantasy"),
    GenreOption("gag-humor", "Gag Humor"),
    GenreOption("girls-love", "Girls Love"),
    GenreOption("gore", "Gore"),
    GenreOption("gourmet", "Gourmet"),
    GenreOption("harem", "Harem"),
    GenreOption("hentai", "Hentai"),
    GenreOption("high-stakes-game", "High Stakes Game"),
    GenreOption("historical", "Historical"),
    GenreOption("horror", "Horror"),
    GenreOption("idols-female", "Idols (Female)"),
    GenreOption("idols-male", "Idols (Male)"),
    GenreOption("isekai", "Isekai"),
    GenreOption("iyashikei", "Iyashikei"),
    GenreOption("josei", "Josei"),
    GenreOption("kids", "Kids"),
    GenreOption("love-polygon", "Love Polygon"),
    GenreOption("love-status-quo", "Love Status Quo"),
    GenreOption("magical-sex-shift", "Magical Sex Shift"),
    GenreOption("mahou-shoujo", "Mahou Shoujo"),
    GenreOption("martial-arts", "Martial Arts"),
    GenreOption("mecha", "Mecha"),
    GenreOption("medical", "Medical"),
    GenreOption("military", "Military"),
    GenreOption("music", "Music"),
    GenreOption("mystery", "Mystery"),
    GenreOption("mythology", "Mythology"),
    GenreOption("organized-crime", "Organized Crime"),
    GenreOption("otaku-culture", "Otaku Culture"),
    GenreOption("parody", "Parody"),
    GenreOption("performing-arts", "Performing Arts"),
    GenreOption("pets", "Pets"),
    GenreOption("psychological", "Psychological"),
    GenreOption("racing", "Racing"),
    GenreOption("reincarnation", "Reincarnation"),
    GenreOption("reverse-harem", "Reverse Harem"),
    GenreOption("romance", "Romance"),
    GenreOption("romantic-subtext", "Romantic Subtext"),
    GenreOption("samurai", "Samurai"),
    GenreOption("school", "School"),
    GenreOption("sci-fi", "Sci-Fi"),
    GenreOption("seinen", "Seinen"),
    GenreOption("shoujo", "Shoujo"),
    GenreOption("shounen", "Shounen"),
    GenreOption("showbiz", "Showbiz"),
    GenreOption("slice-of-life", "Slice of Life"),
    GenreOption("space", "Space"),
    GenreOption("sports", "Sports"),
    GenreOption("strategy-game", "Strategy Game"),
    GenreOption("super-power", "Super Power"),
    GenreOption("supernatural", "Supernatural"),
    GenreOption("survival", "Survival"),
    GenreOption("suspense", "Suspense"),
    GenreOption("team-sports", "Team Sports"),
    GenreOption("time-travel", "Time Travel"),
    GenreOption("urban-fantasy", "Urban Fantasy"),
    GenreOption("vampire", "Vampire"),
    GenreOption("video-game", "Video Game"),
    GenreOption("villainess", "Villainess"),
    GenreOption("visual-arts", "Visual Arts"),
    GenreOption("workplace", "Workplace"),
)

val POPULAR_GENRE_SLUGS = listOf(
    "action", "adventure", "comedy", "drama", "fantasy", "romance", "isekai", "shounen",
    "school", "slice-of-life", "super-power", "supernatural", "sci-fi", "mecha", "sports", "mystery",
)

val POPULAR_GENRES: List<GenreOption> = POPULAR_GENRE_SLUGS.map { slug ->
    GenreOption(slug, genreName(slug) ?: slug)
}

fun genreName(slug: String): String? = GENRES.firstOrNull { it.slug == slug }?.name

val STATUS_TABS = listOf(
    LabeledOption("", "Semua"),
    LabeledOption("ongoing", "Ongoing"),
    LabeledOption("completed", "Completed"),
    LabeledOption("upcoming", "Upcoming"),
)

val TYPE_OPTIONS = listOf(
    LabeledOption("tv", "TV Series"),
    LabeledOption("movie", "Movie"),
    LabeledOption("ova", "OVA"),
    LabeledOption("ona", "ONA"),
    LabeledOption("special", "Special"),
    LabeledOption("bd", "BD"),
    LabeledOption("music", "Music"),
    LabeledOption("live action", "Live Action"),
)

val ORDER_OPTIONS = listOf(
    LabeledOption("", "Bawaan"),
    LabeledOption("update", "Terakhir Update"),
    LabeledOption("latest", "Terbaru Ditambahkan"),
    LabeledOption("popular", "Populer"),
    LabeledOption("rating", "Rating Tertinggi"),
    LabeledOption("title", "Judul A-Z"),
    LabeledOption("titlereverse", "Judul Z-A"),
)
