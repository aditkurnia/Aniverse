import { searchAniList } from "./anilist";
import { findOfficialPlaylists, cleanOfficialTitle } from "./official-youtube";
import { searchOtakudesu, type ExternalSearchItem } from "./otakudesu";
import { normalizeTitleKey } from "./utils";

/** Gabungkan hasil dari API lain, buang duplikat judul. */
export async function getExternalSearchResults(
  query: string,
  existingTitles: string[],
): Promise<ExternalSearchItem[]> {
  const [otaku, aniList] = await Promise.allSettled([
    searchOtakudesu(query),
    searchAniList(query, 6),
  ]);

  const items: ExternalSearchItem[] = [];

  for (const playlist of findOfficialPlaylists(query, 3)) {
    items.push({
      source: "YouTube",
      title: cleanOfficialTitle(playlist.title),
      image: playlist.cover,
      status: `Official • ${playlist.episodes.length} episode`,
      url: `/official/?playlist=${encodeURIComponent(playlist.playlistId)}`,
      episodes: playlist.episodes.length,
      internal: true,
    });
  }

  if (otaku.status === "fulfilled") items.push(...otaku.value);

  if (aniList.status === "fulfilled") {
    items.push(
      ...aniList.value.map((media) => ({
        source: "AniList" as const,
        title: media.title.romaji || media.title.english || media.title.native || "",
        image: media.coverImage?.large ?? null,
        status: media.status ?? undefined,
        rating: media.averageScore ? (media.averageScore / 10).toFixed(2) : undefined,
        genres: media.genres,
        url: media.siteUrl,
        episodes: media.episodes,
      })),
    );
  }

  const seen = new Set(existingTitles.map(normalizeTitleKey));
  const results: ExternalSearchItem[] = [];

  for (const item of items) {
    const key = normalizeTitleKey(item.title);
    if (!key || seen.has(key)) continue;
    seen.add(key);
    results.push(item);
  }

  return results.slice(0, 9);
}