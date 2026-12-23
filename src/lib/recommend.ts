import { getGenre } from "./api";
import { genreName } from "./genres";
import type { AnimeListItem } from "./types";
import type { HistoryItem } from "./storage";
import { cleanTitle, seriesSlug } from "./utils";

export interface RecommendedItem extends AnimeListItem {
  reason?: string;
}

export interface PersonalRecommendationResult {
  items: RecommendedItem[];
  topGenres: Array<{ slug: string; name: string; weight: number }>;
}

const RECENT_HISTORY_LIMIT = 30;
const TOP_GENRE_LIMIT = 3;
const RESULT_LIMIT = 12;
/** Bobot turun seiring umur tontonan (14 hari ~ setengah bobot). */
const RECENCY_HALF_LIFE_DAYS = 14;
/** Bonus kecil kalau tipe anime (TV/Movie/OVA) sama dengan yang biasa ditonton. */
const TYPE_MATCH_BONUS = 0.35;

/**
 * Rekomendasi personal dari riwayat tonton (localStorage):
 * 1. Hitung bobot genre & tipe dari tontonan terakhir, dengan penurunan recency.
 * 2. Ambil kandidat dari halaman genre teratas (paralel).
 * 3. Skor kandidat = jumlah bobot genre yang cocok + bonus tipe; judul yang sudah
 *    ditonton dibuang; urutkan skor lalu ambil 12 teratas.
 */
export async function getPersonalRecommendations(
  history: HistoryItem[],
): Promise<PersonalRecommendationResult> {
  const recent = [...history]
    .filter((entry) => (entry.genres?.length ?? 0) > 0)
    .sort((a, b) => b.watchedAt - a.watchedAt)
    .slice(0, RECENT_HISTORY_LIMIT);

  if (recent.length === 0) return { items: [], topGenres: [] };

  const now = Date.now();
  const genreWeights = new Map<string, number>();
  const typeWeights = new Map<string, number>();

  for (const entry of recent) {
    const ageDays = Math.max(0, (now - entry.watchedAt) / 86_400_000);
    const recency = 1 / (1 + ageDays / RECENCY_HALF_LIFE_DAYS);
    for (const genre of entry.genres ?? []) {
      genreWeights.set(genre, (genreWeights.get(genre) ?? 0) + recency);
    }
    if (entry.type) {
      typeWeights.set(entry.type, (typeWeights.get(entry.type) ?? 0) + recency);
    }
  }

  const topGenres = [...genreWeights.entries()]
    .sort((a, b) => b[1] - a[1])
    .slice(0, TOP_GENRE_LIMIT)
    .map(([slug, weight]) => ({ slug, name: genreName(slug) ?? slug, weight }));

  if (topGenres.length === 0) return { items: [], topGenres: [] };

  const topType = [...typeWeights.entries()].sort((a, b) => b[1] - a[1])[0]?.[0];
  const watchedTitles = new Set(
    recent.map((entry) => cleanTitle(entry.seriesTitle || entry.title).toLowerCase()),
  );

  const settled = await Promise.allSettled(
    topGenres.map((genre) => getGenre(genre.slug, 1)),
  );

  const candidates = new Map<
    string,
    { item: AnimeListItem; score: number; genres: string[] }
  >();

  settled.forEach((result, index) => {
    if (result.status !== "fulfilled") return;
    const genre = topGenres[index];

    for (const item of result.value.results) {
      const slug = seriesSlug(item.slug);
      if (!slug) continue;
      if (watchedTitles.has(cleanTitle(item.title).toLowerCase())) continue;

      const existing = candidates.get(slug) ?? { item, score: 0, genres: [] };
      existing.score += genre.weight;
      if (!existing.genres.includes(genre.slug)) existing.genres.push(genre.slug);
      if (topType && item.type === topType) existing.score += TYPE_MATCH_BONUS;
      candidates.set(slug, existing);
    }
  });

  const items: RecommendedItem[] = [...candidates.values()]
    .sort((a, b) => b.score - a.score)
    .slice(0, RESULT_LIMIT)
    .map((entry) => ({
      ...entry.item,
      reason: `Cocok dengan ${entry.genres
        .map((slug) => genreName(slug) ?? slug)
        .join(", ")}`,
    }));

  return { items, topGenres };
}
