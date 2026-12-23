import { stripHtml } from "./utils";

export interface AniListMedia {
  id: number;
  title: {
    romaji: string;
    english: string | null;
    native: string | null;
  };
  description: string | null;
  genres: string[];
  averageScore: number | null;
  episodes: number | null;
  status: string | null;
  format: string | null;
  coverImage: {
    large: string | null;
    extraLarge: string | null;
  } | null;
  siteUrl: string;
  seasonYear: number | null;
}

const ENDPOINT = "https://graphql.anilist.co";
const QUERY = `
  query ($search: String, $perPage: Int) {
    Page(perPage: $perPage) {
      media(type: ANIME, search: $search) {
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
`;

interface AniListResponse {
  data?: {
    Page?: {
      media?: AniListMedia[];
    };
  };
  errors?: Array<{ message: string }>;
}

const cache = new Map<string, { expiresAt: number; media: AniListMedia[] }>();

async function queryAniList(search: string, perPage = 6): Promise<AniListMedia[]> {
  const key = `${search.toLowerCase()}|${perPage}`;
  const hit = cache.get(key);
  if (hit && hit.expiresAt > Date.now()) return hit.media;

  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), 15_000);

  try {
    const response = await fetch(ENDPOINT, {
      method: "POST",
      headers: {
        "content-type": "application/json",
        accept: "application/json",
      },
      body: JSON.stringify({ query: QUERY, variables: { search, perPage } }),
      signal: controller.signal,
      cache: "no-store",
    });

    if (!response.ok) throw new Error(`AniList membalas ${response.status}`);

    const json = (await response.json()) as AniListResponse;
    if (json.errors?.length) throw new Error(json.errors[0].message);

    const media = (json.data?.Page?.media ?? []).map((item) => ({
      ...item,
      description: stripHtml(item.description),
    }));

    cache.set(key, { expiresAt: Date.now() + 10 * 60_000, media });
    return media;
  } finally {
    window.clearTimeout(timeout);
  }
}

export function searchAniList(search: string, perPage = 6): Promise<AniListMedia[]> {
  const query = search.trim();
  if (!query) return Promise.resolve([]);
  return queryAniList(query, perPage);
}

export async function getAniListByTitle(title: string): Promise<AniListMedia | null> {
  const results = await searchAniList(title, 3);
  return results[0] ?? null;
}

/** Ubah slug jadi teks supaya bisa dicari di AniList. */
export function slugToTitle(slug: string): string {
  return slug.replace(/[-_]+/g, " ").replace(/\s+/g, " ").trim();
}

export function anilistStatusLabel(status: string | null): string {
  switch (status) {
    case "RELEASING":
      return "Ongoing";
    case "FINISHED":
      return "Completed";
    case "NOT_YET_RELEASED":
      return "Belum rilis";
    case "CANCELLED":
      return "Dibatalkan";
    case "HIATUS":
      return "Hiatus";
    default:
      return status ?? "-";
  }
}