import type { AnimeListItem } from "./types";

export function cn(...classes: Array<string | false | null | undefined>): string {
  return classes.filter(Boolean).join(" ");
}

/**
 * Scraper kadang menggabungkan judul dengan dirinya sendiri
 * (contoh: "One PieceOne Piece"). Rapikan kalau dua paruhnya identik.
 */
export function cleanTitle(title: string): string {
  const value = title.trim();
  if (value.length > 1 && value.length % 2 === 0) {
    const half = value.slice(0, value.length / 2);
    if (half === value.slice(value.length / 2)) return half.trim();
  }
  return value;
}

export function seriesSlug(slug: string): string {
  return slug.replace(/^anime\//, "").replace(/^\/+|\/+$/g, "");
}

export function episodeSlug(slug: string): string {
  return slug.replace(/^\/+|\/+$/g, "");
}

export function genreSlug(slug: string): string {
  return slug.replace(/^genres\//, "").replace(/^\/+|\/+$/g, "");
}

/** Kunci pembanding judul antar sumber: buang "Subtitle Indonesia", tanda baca, dan spasi ganda. */
export function normalizeTitleKey(title: string): string {
  return cleanTitle(title)
    .toLowerCase()
    .replace(/subtitle\s+indonesia|sub\s*indo/g, "")
    .replace(/[^a-z0-9]+/g, " ")
    .trim();
}

export function stripHtml(value: string | null | undefined): string {
  if (!value) return "";
  return value
    .replace(/<br\s*\/?>/gi, "\n")
    .replace(/<[^>]+>/g, "")
    .replace(/&quot;/g, '"')
    .replace(/&#039;|&apos;/g, "'")
    .replace(/&amp;/g, "&")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/\n{3,}/g, "\n\n")
    .trim();
}

export function episodeNumber(value: string): number {
  const match = value.match(/\d+/);
  return match ? Number.parseInt(match[0], 10) : Number.MAX_SAFE_INTEGER;
}

const ROMAN_SEASONS: Record<string, number> = {
  ii: 2,
  iii: 3,
  iv: 4,
  v: 5,
  vi: 6,
  vii: 7,
  viii: 8,
  ix: 9,
  x: 10,
};

const NUMBER_WORDS: Record<string, number> = {
  one: 1,
  two: 2,
  three: 3,
  four: 4,
  five: 5,
  six: 6,
  seven: 7,
  eight: 8,
  nine: 9,
  ten: 10,
};

/** Pisahkan judul dasar dan nomor season dari judul seperti "Overlord IV" / "Re:Zero 4th Season". */
export function seasonInfo(input: string): { baseTitle: string; season: number | null } {
  let text = cleanTitle(input).replace(/\s*\[[^\]]*\]\s*$/, "").trim();
  let season: number | null = null;

  for (let pass = 0; pass < 4; pass++) {
    let match: RegExpMatchArray | null = null;

    match = text.match(/\s*[:\-–—]?\s*season\s*(\d+)\s*$/i);
    if (match) {
      season = season ?? Number.parseInt(match[1], 10);
      text = text.slice(0, match.index).trim();
      continue;
    }

    match = text.match(/\s*[:\-–—]?\s*(\d+)(?:st|nd|rd|th)\s*season\s*$/i);
    if (match) {
      season = season ?? Number.parseInt(match[1], 10);
      text = text.slice(0, match.index).trim();
      continue;
    }

    match = text.match(/\s*[:\-–—]?\s*s(\d+)\s*$/i);
    if (match) {
      season = season ?? Number.parseInt(match[1], 10);
      text = text.slice(0, match.index).trim();
      continue;
    }

    match = text.match(
      /\s*[:\-–—]?\s*season\s+(one|two|three|four|five|six|seven|eight|nine|ten)\s*$/i,
    );
    if (match) {
      season = season ?? NUMBER_WORDS[match[1].toLowerCase()];
      text = text.slice(0, match.index).trim();
      continue;
    }

    match = text.match(/\s*[:\-–—]?\s*(?:the\s+)?final\s+season\s*$/i);
    if (match) {
      season = season ?? 99;
      text = text.slice(0, match.index).trim();
      continue;
    }

    match = text.match(/\s*[:\-–—]?\s*(?:part|cour)\s*\d+\s*$/i);
    if (match) {
      text = text.slice(0, match.index).trim();
      continue;
    }

    match = text.match(/\s+(ii|iii|iv|v|vi|vii|viii|ix|x)\s*$/i);
    if (match) {
      season = season ?? ROMAN_SEASONS[match[1].toLowerCase()];
      text = text.slice(0, match.index).trim();
      continue;
    }

    break;
  }

  const baseTitle = text.replace(/[\s:\-–—]+$/, "").trim() || cleanTitle(input);
  return { baseTitle, season };
}

export function baseSeriesTitle(title: string): string {
  return seasonInfo(title).baseTitle;
}

export interface GroupedAnime extends AnimeListItem {
  displayTitle: string;
  seasonSlugs: string[];
  seasonCount: number;
}

/**
 * Gabungkan beberapa season dari seri yang sama menjadi satu kartu.
 * Representative = season paling baru (nomor season terbesar).
 */
export function groupAnimeBySeason(items: AnimeListItem[]): GroupedAnime[] {
  const groups = new Map<
    string,
    { items: Array<{ item: AnimeListItem; season: number }>; baseTitle: string }
  >();

  for (const item of items) {
    const title = cleanTitle(item.title);
    const { baseTitle, season } = seasonInfo(title);
    const key = normalizeTitleKey(baseTitle) || item.slug;
    const existing = groups.get(key);
    const seasonNumber = season ?? 1;
    if (existing) {
      existing.items.push({ item, season: seasonNumber });
    } else {
      groups.set(key, {
        baseTitle,
        items: [{ item, season: seasonNumber }],
      });
    }
  }

  return [...groups.values()].map((group) => {
    const sorted = [...group.items].sort((a, b) => a.season - b.season);
    const primary = sorted[sorted.length - 1].item;
    return {
      ...primary,
      displayTitle: group.baseTitle,
      seasonSlugs: sorted.map((entry) => entry.item.slug),
      seasonCount: sorted.length,
    };
  });
}

/** Ambil nama seri dari judul episode: "Psyren Episode 9 Subtitle Indonesia" -> "Psyren". */
export function seriesTitleFromEpisode(title: string): string {
  return cleanTitle(title)
    .replace(/\s+Episode\s+\d+.*$/i, "")
    .replace(/\s+Sub(title)?\s*Indonesia.*$/i, "")
    .trim();
}

export function parseRating(value: unknown): number | null {
  if (typeof value === "number" && Number.isFinite(value)) return value;
  if (typeof value !== "string") return null;
  const match = value.match(/\d+(?:[.,]\d+)?/);
  if (!match) return null;
  const rating = Number.parseFloat(match[0].replace(",", "."));
  if (!Number.isFinite(rating) || rating <= 0) return null;
  return rating;
}

export function pageNumber(value: string | undefined | null): number {
  const parsed = Number.parseInt(value ?? "1", 10);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : 1;
}

export function buildHref(
  basePath: string,
  params: Record<string, string | number | undefined | null>,
): string {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value === undefined || value === null || value === "") continue;
    search.set(key, String(value));
  }
  const query = search.toString();
  return query ? `${basePath}?${query}` : basePath;
}

export function formatClock(totalSeconds?: number): string {
  const total = Math.max(0, Math.floor(totalSeconds ?? 0));
  const hours = Math.floor(total / 3600);
  const minutes = Math.floor((total % 3600) / 60);
  const seconds = total % 60;
  const two = (value: number) => String(value).padStart(2, "0");
  return hours > 0 ? `${hours}:${two(minutes)}:${two(seconds)}` : `${minutes}:${two(seconds)}`;
}

export function formatRelativeTime(timestamp: number): string {  const diff = Date.now() - timestamp;
  const minutes = Math.floor(diff / 60_000);
  if (minutes < 1) return "baru saja";
  if (minutes < 60) return `${minutes} menit lalu`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours} jam lalu`;
  const days = Math.floor(hours / 24);
  if (days < 30) return `${days} hari lalu`;
  return new Date(timestamp).toLocaleDateString("id-ID", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}
