import type {
  AnimeDetailData,
  AnimeListData,
  GenreData,
  HomeData,
  SearchData,
  WatchData,
} from "./types";

export const API_BASE = (
  process.env.NEXT_PUBLIC_ANIME_API_BASE ||
  "https://apimasterkyyyy-samehadakubykyyyy.hf.space"
).replace(/\/+$/, "");

interface CacheEntry {
  expiresAt: number;
  data: unknown;
}

const cache = new Map<string, CacheEntry>();
const MAX_CACHE_ENTRIES = 200;

async function getJson<T>(path: string, ttlMs: number): Promise<T> {
  const now = Date.now();
  const hit = cache.get(path);
  if (hit && hit.expiresAt > now) return hit.data as T;

  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), 25_000);

  try {
    const response = await fetch(`${API_BASE}${path}`, {
      headers: { accept: "application/json" },
      cache: "no-store",
      signal: controller.signal,
    });

    if (!response.ok) {
      throw new Error(`API anime membalas ${response.status}`);
    }

    const data = (await response.json()) as T;

    if (cache.size >= MAX_CACHE_ENTRIES) {
      const oldestKey = cache.keys().next().value;
      if (oldestKey) cache.delete(oldestKey);
    }
    cache.set(path, { expiresAt: now + ttlMs, data });

    return data;
  } finally {
    window.clearTimeout(timeout);
  }
}

export interface AnimeListParams {
  page?: number;
  status?: string;
  type?: string;
  genre?: string;
  order?: string;
}

export function getHome(): Promise<HomeData> {
  return getJson<HomeData>("/", 2 * 60_000);
}

export function getAnimeList(params: AnimeListParams = {}): Promise<AnimeListData> {
  const search = new URLSearchParams();
  search.set("page", String(params.page ?? 1));
  if (params.status) search.set("status", params.status);
  if (params.type) search.set("type", params.type);
  if (params.order) search.set("order", params.order);
  if (params.genre) search.append("genre[]", params.genre);
  return getJson<AnimeListData>(`/anime?${search.toString()}`, 5 * 60_000);
}

export function getAnimeDetail(slug: string): Promise<AnimeDetailData> {
  return getJson<AnimeDetailData>(`/anime/${encodeURIComponent(slug)}`, 10 * 60_000);
}

export function getWatch(slug: string): Promise<WatchData> {
  return getJson<WatchData>(`/ntn/${encodeURIComponent(slug)}`, 5 * 60_000);
}

export function getSearch(query: string, page = 1): Promise<SearchData> {
  return getJson<SearchData>(`/search/${page}/${encodeURIComponent(query)}`, 60_000);
}

export async function getGenre(slug: string, page = 1): Promise<GenreData> {
  // Pakai filter /anime (50/halaman, pagination lengkap) — endpoint /genres hanya 10/halaman
  // dan /page/1 di-redirect 308 ke HTTP oleh API.
  const data = await getAnimeList({ page, genre: slug });
  return {
    source: data.source,
    genre: slug,
    slug,
    page,
    pagination: data.pagination,
    results: data.results,
  };
}