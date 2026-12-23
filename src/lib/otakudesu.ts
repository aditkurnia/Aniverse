export interface ExternalSearchItem {
  source: "Otakudesu" | "AniList" | "YouTube";
  title: string;
  image: string | null;
  status?: string;
  rating?: string;
  genres?: string[];
  url: string;
  episodes?: number | null;
  internal?: boolean;
}

interface KallNimeResult {
  title: string;
  endpoint: string;
  thumb: string;
  genres?: string[];
  status?: string;
  rating?: string;
}

interface Ot7Result {
  title: string;
  endpoint: string;
  thumb: string;
  genres?: string[];
  status?: string[];
  rating?: string;
}

function normalizeUrl(value: string | undefined | null): string | null {
  if (!value) return null;
  let url = value.trim();
  if (url.startsWith("https:/")) url = url.replace(/^https?:\/+/, "https://");
  if (!/^https?:\/\//i.test(url)) return null;
  return url;
}

async function getJson<T>(url: string): Promise<T> {
  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), 15_000);
  try {
    const response = await fetch(url, {
      headers: { accept: "application/json" },
      signal: controller.signal,
      cache: "no-store",
    });
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    return (await response.json()) as T;
  } finally {
    window.clearTimeout(timeout);
  }
}

async function searchKallNime(query: string): Promise<ExternalSearchItem[]> {
  const data = await getJson<{ status?: boolean; search_results?: KallNimeResult[] }>(
    `https://kallnime-api.vercel.app/api/search/${encodeURIComponent(query)}`,
  );
  if (!data.status) return [];

  const results: ExternalSearchItem[] = [];
  for (const item of data.search_results ?? []) {
    const url = normalizeUrl(item.endpoint);
    if (!url) continue;
    results.push({
      source: "Otakudesu",
      title: item.title,
      image: normalizeUrl(item.thumb),
      status: item.status,
      rating: item.rating,
      genres: item.genres,
      url,
    });
  }
  return results;
}

async function searchOtakudesuSeven(query: string): Promise<ExternalSearchItem[]> {
  const data = await getJson<{ status?: boolean; search?: Ot7Result[] }>(
    `https://api-otakudesu-seven.vercel.app/search/${encodeURIComponent(query)}`,
  );
  if (!data.status) return [];

  const results: ExternalSearchItem[] = [];
  for (const item of data.search ?? []) {
    const url = normalizeUrl(item.endpoint);
    if (!url) continue;
    results.push({
      source: "Otakudesu",
      title: item.title,
      image: normalizeUrl(item.thumb),
      status: Array.isArray(item.status) ? item.status.join(", ") : item.status,
      rating: item.rating,
      genres: item.genres,
      url,
    });
  }
  return results;
}

/** Otakudesu via dua deployment; salah satu bisa mati. */
export async function searchOtakudesu(query: string): Promise<ExternalSearchItem[]> {
  const settled = await Promise.allSettled([searchKallNime(query), searchOtakudesuSeven(query)]);
  const seen = new Set<string>();
  const results: ExternalSearchItem[] = [];

  for (const result of settled) {
    if (result.status !== "fulfilled") continue;
    for (const item of result.value) {
      const key = item.url.toLowerCase();
      if (seen.has(key)) continue;
      seen.add(key);
      results.push(item);
    }
  }

  return results;
}