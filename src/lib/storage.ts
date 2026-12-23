export interface WatchlistItem {
  slug: string;
  title: string;
  image: string | null;
  type?: string;
  status?: string;
  addedAt: number;
}

export interface HistoryItem {
  slug: string;
  title: string;
  seriesTitle?: string;
  image: string | null;
  watchedAt: number;
  /** Genre (slug) & tipe anime saat episode ditonton, untuk algoritma rekomendasi. */
  genres?: string[];
  type?: string;
  /** Perkiraan posisi menonton (detik) untuk fitur lanjut nonton. */
  progressSeconds?: number;
  /** Tujuan lanjut nonton khusus (mis. episode YouTube resmi). */
  href?: string;
}

export const WATCHLIST_KEY = "aniverse:watchlist";
export const HISTORY_KEY = "aniverse:history";

export function readLocalList<T>(key: string): T[] {
  if (typeof window === "undefined") return [];
  try {
    const raw = window.localStorage.getItem(key);
    if (!raw) return [];
    const parsed: unknown = JSON.parse(raw);
    return Array.isArray(parsed) ? (parsed as T[]) : [];
  } catch {
    return [];
  }
}

export function writeLocalList<T>(key: string, items: T[]): void {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.setItem(key, JSON.stringify(items));
  } catch {
    // localStorage bisa penuh/diblokir; abaikan supaya UI tetap jalan.
  }
}
