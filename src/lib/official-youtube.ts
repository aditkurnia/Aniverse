import rawData from "@/data/official-youtube.json";
import { normalizeTitleKey, seasonInfo } from "./utils";

export interface OfficialEpisode {
  videoId: string;
  title: string;
  episode: number | null;
  published: string;
  thumbnail: string;
  url: string;
}

export interface OfficialPlaylist {
  playlistId: string;
  title: string;
  channel: string;
  channelId: string | null;
  channelUrl: string | null;
  sourceUrl: string;
  playlistUrl: string;
  cover: string | null;
  videoCount: number;
  aliases: string[];
  episodes: OfficialEpisode[];
}

const data = rawData as { generatedAt?: string; playlists?: OfficialPlaylist[] };
export const OFFICIAL_PLAYLISTS: OfficialPlaylist[] = data.playlists ?? [];

export function getOfficialPlaylist(playlistId: string | null | undefined): OfficialPlaylist | null {
  if (!playlistId) return OFFICIAL_PLAYLISTS[0] ?? null;
  return OFFICIAL_PLAYLISTS.find((playlist) => playlist.playlistId === playlistId) ?? null;
}

export function getOfficialEpisode(
  playlist: OfficialPlaylist,
  videoId: string | null | undefined,
): OfficialEpisode | null {
  if (!videoId) return playlist.episodes[0] ?? null;
  return playlist.episodes.find((episode) => episode.videoId === videoId) ?? null;
}

export function cleanOfficialTitle(title: string): string {
  return title
    .replace(/【[^】]*】/g, "")
    .replace(/^\s*[\[(]\s*(lengkap|complete)\s*[\])]\s*/i, "")
    .replace(/\s*[-–|]\s*(sub\s*indo|takarir indonesia)\s*$/i, "")
    .replace(/\s*\[(takarir indonesia|sub indo)\]\s*$/i, "")
    .replace(/^\s*[\[(]\s*(lengkap|complete)\s*[\])]\s*/i, "")
    .trim();
}

export function normalizeOfficialKey(value: string): string {
  return cleanOfficialTitle(value)
    .toLowerCase()
    .replace(/\[[^\]]*\]|\([^)]*\)/g, " ")
    .replace(/\b(sub(?:title)?\s*indo|sub\s*indo|takarir indonesia|bahasa indonesia)\b/g, " ")
    .replace(/[^a-z0-9]+/g, " ")
    .trim();
}

function scoreMatch(queryKey: string, playlist: OfficialPlaylist): number {
  if (queryKey.length < 3) return 0;
  const candidates = [playlist.title, ...playlist.aliases].map(normalizeOfficialKey);

  let best = 0;
  for (const candidate of candidates) {
    if (!candidate) continue;
    if (candidate === queryKey) best = Math.max(best, 100);
    else if (queryKey.length >= 4 && candidate.includes(queryKey)) best = Math.max(best, 70);
    else if (candidate.length >= 4 && queryKey.includes(candidate)) best = Math.max(best, 65);
    else {
      const queryTokens = queryKey.split(" ").filter((token) => token.length > 2);
      if (queryTokens.length >= 2) {
        const candidateTokens = new Set(candidate.split(" "));
        const hits = queryTokens.filter((token) => candidateTokens.has(token)).length;
        const ratio = hits / queryTokens.length;
        if (ratio >= 0.7) best = Math.max(best, Math.round(40 + ratio * 20));
      }
    }
  }
  return best;
}

export function findOfficialPlaylists(query: string, limit = 6): OfficialPlaylist[] {
  const key = normalizeOfficialKey(query);
  if (!key) return [];

  return OFFICIAL_PLAYLISTS.map((playlist) => ({
    playlist,
    score: scoreMatch(key, playlist),
  }))
    .filter((entry) => entry.score > 0)
    .sort((a, b) => b.score - a.score)
    .slice(0, limit)
    .map((entry) => entry.playlist);
}

/** Cocokkan anime Samehadaku (slug + judul) ke playlist resmi. */
export function findOfficialPlaylistForAnime(slug: string, titleHint?: string): OfficialPlaylist | null {
  const slugLower = slug.toLowerCase();

  for (const playlist of OFFICIAL_PLAYLISTS) {
    for (const alias of playlist.aliases) {
      const aliasKey = alias.toLowerCase().trim();
      if (!aliasKey) continue;
      if (slugLower.includes(aliasKey) || slugLower.replace(/-/g, " ").includes(aliasKey)) {
        return playlist;
      }
    }
  }

  const queries = [titleHint, slug.replace(/[-_]+/g, " ")].filter(Boolean) as string[];
  for (const query of queries) {
    const matches = findOfficialPlaylists(query, 1);
    if (matches.length > 0) return matches[0];
  }

  return null;
}

export interface OfficialPlaylistGroup {
  key: string;
  baseTitle: string;
  playlists: OfficialPlaylist[];
  channels: string[];
  cover: string | null;
  episodeCount: number;
}

/** Gabungkan playlist official yang hanya berbeda season menjadi satu judul. */
export function groupOfficialPlaylists(): OfficialPlaylistGroup[] {
  const groups = new Map<
    string,
    {
      baseTitle: string;
      entries: Array<{ playlist: OfficialPlaylist; season: number }>;
    }
  >();

  for (const playlist of OFFICIAL_PLAYLISTS) {
    const cleaned = cleanOfficialTitle(playlist.title);
    const { baseTitle, season } = seasonInfo(cleaned);
    const key = normalizeTitleKey(baseTitle) || playlist.playlistId;
    const entry = { playlist, season: season ?? 1 };
    const existing = groups.get(key);
    if (existing) existing.entries.push(entry);
    else groups.set(key, { baseTitle, entries: [entry] });
  }

  return [...groups.entries()].map(([key, group]) => {
    // Buang playlist duplikat untuk season yang sama (mis. versi "[Lengkap]" vs biasa).
    const bySeason = new Map<number, { playlist: OfficialPlaylist; season: number }>();
    for (const entry of group.entries) {
      const existing = bySeason.get(entry.season);
      if (
        !existing ||
        entry.playlist.episodes.length > existing.playlist.episodes.length ||
        (entry.playlist.episodes.length === existing.playlist.episodes.length &&
          !existing.playlist.title.toLowerCase().includes("lengkap") &&
          entry.playlist.title.toLowerCase().includes("lengkap"))
      ) {
        bySeason.set(entry.season, entry);
      }
    }
    const sorted = [...bySeason.values()].sort((a, b) => a.season - b.season);
    const playlists = sorted.map((entry) => entry.playlist);
    const channels = Array.from(new Set(playlists.map((playlist) => playlist.channel)));
    return {
      key,
      baseTitle: group.baseTitle,
      playlists,
      channels,
      cover: playlists[0]?.cover ?? null,
      episodeCount: playlists.reduce((total, playlist) => total + playlist.episodes.length, 0),
    };
  });
}