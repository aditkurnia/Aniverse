"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import {
  ArrowLeft,
  ChevronLeft,
  ChevronRight,
  ExternalLink,
  Play,
  Search,
} from "lucide-react";
import { YouTubePlayer } from "@/components/youtube-player";
import {
  OFFICIAL_PLAYLISTS,
  cleanOfficialTitle,
  groupOfficialPlaylists,
  normalizeOfficialKey,
  type OfficialPlaylist,
  type OfficialPlaylistGroup,
} from "@/lib/official-youtube";
import { baseSeriesTitle, seasonInfo } from "@/lib/utils";

export function OfficialView() {
  const searchParams = useSearchParams();
  const rawGroup = searchParams.get("playlists") ?? searchParams.get("playlist") ?? "";
  const ids = Array.from(
    new Set(
      rawGroup
        .split(",")
        .map((value) => value.trim())
        .filter(Boolean),
    ),
  );
  const videoParam = searchParams.get("video") ?? undefined;

  if (ids.length === 0) return <OfficialLibrary />;

  const playlists = ids
    .map((id) => OFFICIAL_PLAYLISTS.find((playlist) => playlist.playlistId === id))
    .filter((playlist): playlist is OfficialPlaylist => Boolean(playlist));

  if (playlists.length === 0) return <OfficialNotFound />;

  return (
    <OfficialPlaylistView
      key={playlists.map((playlist) => playlist.playlistId).join(",")}
      playlists={playlists}
      videoParam={videoParam}
    />
  );
}

function seasonLabel(playlist: OfficialPlaylist, index: number, total: number): string {
  const info = seasonInfo(cleanOfficialTitle(playlist.title));
  if (info.season === 99) return "Final Season";
  if (info.season && info.season > 1) return `Season ${info.season}`;
  if (total > 1) return `Season ${info.season ?? index + 1}`;
  return "Playlist";
}

function OfficialLibrary() {
  const groups = useMemo(() => groupOfficialPlaylists(), []);
  const channels = useMemo(
    () => ["Semua", ...Array.from(new Set(OFFICIAL_PLAYLISTS.map((playlist) => playlist.channel)))],
    [],
  );
  const [query, setQuery] = useState("");
  const [channel, setChannel] = useState("Semua");

  const filtered = groups.filter((group) => {
    if (channel !== "Semua" && !group.channels.includes(channel)) return false;
    if (!query.trim()) return true;
    const needle = normalizeOfficialKey(query);
    const haystack = normalizeOfficialKey(
      `${group.baseTitle} ${group.playlists.map((playlist) => playlist.title).join(" ")}`,
    );
    return haystack.includes(needle);
  });

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <span className="h-7 w-1 rounded-full bg-rose-500" />
            <h1 className="text-2xl font-black tracking-tight text-white sm:text-3xl">
              YouTube Resmi
            </h1>
          </div>
          <p className="mt-2 pl-3 text-sm text-zinc-500">
            Playlist resmi subtitle Indonesia dari Ani-One Indonesia &amp; Muse Indonesia.
            Season dari seri yang sama sudah digabung jadi satu judul.
          </p>
        </div>
        <span className="rounded-xl border border-white/10 bg-white/5 px-3 py-1.5 text-xs text-zinc-400">
          {groups.length} judul · {OFFICIAL_PLAYLISTS.reduce((total, playlist) => total + playlist.episodes.length, 0)} episode
        </span>
      </div>

      <div className="mt-6 flex flex-wrap items-center gap-3">
        <div className="relative min-w-56 flex-1 sm:max-w-sm">
          <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-500" />
          <input
            type="search"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            placeholder="Cari judul playlist resmi..."
            className="h-10 w-full rounded-xl border border-white/10 bg-white/5 pl-9 pr-3 text-sm text-white placeholder:text-zinc-500 outline-none focus:border-rose-400/60"
          />
        </div>
        <div className="flex flex-wrap gap-2">
          {channels.map((item) => (
            <button
              key={item}
              type="button"
              onClick={() => setChannel(item)}
              className={
                channel === item
                  ? "rounded-xl border border-rose-400/50 bg-rose-500/15 px-3.5 py-2 text-sm font-medium text-rose-200"
                  : "rounded-xl border border-white/10 bg-white/[0.04] px-3.5 py-2 text-sm text-zinc-400 transition hover:border-white/20 hover:text-white"
              }
            >
              {item}
            </button>
          ))}
        </div>
      </div>

      {filtered.length === 0 ? (
        <div className="mt-10 rounded-3xl border border-dashed border-white/10 bg-white/[0.02] px-6 py-16 text-center text-sm text-zinc-500">
          Tidak ada playlist resmi yang cocok dengan pencarian.
        </div>
      ) : (
        <div className="mt-8 grid grid-cols-1 gap-5 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4">
          {filtered.map((group) => (
            <OfficialGroupCard key={group.key} group={group} />
          ))}
        </div>
      )}
    </div>
  );
}

function OfficialGroupCard({ group }: { group: OfficialPlaylistGroup }) {
  const ids = group.playlists.map((playlist) => playlist.playlistId).join(",");
  return (
    <Link href={`/official/?playlists=${encodeURIComponent(ids)}`} className="group flex flex-col">
      <div className="relative aspect-video overflow-hidden rounded-2xl bg-zinc-900 ring-1 ring-white/5 transition group-hover:ring-rose-400/40">
        {group.cover ? (
          <img
            src={group.cover}
            alt={group.baseTitle}
            loading="lazy"
            referrerPolicy="no-referrer"
            className="h-full w-full object-cover transition duration-500 group-hover:scale-105"
          />
        ) : (
          <div className="grid h-full place-items-center text-zinc-700">
            <Play className="size-9" />
          </div>
        )}
        <span className="absolute left-2 top-2 rounded-lg bg-black/75 px-2 py-1 text-[10px] font-bold uppercase tracking-wide text-zinc-100 backdrop-blur">
          {group.channels.join(" · ")}
        </span>
        <span className="absolute bottom-2 right-2 rounded-lg bg-rose-500/90 px-2 py-0.5 text-[11px] font-semibold text-white backdrop-blur">
          {group.episodeCount} episode
        </span>
        {group.playlists.length > 1 && (
          <span className="absolute bottom-2 left-2 rounded-lg bg-black/75 px-2 py-0.5 text-[11px] font-semibold text-rose-200 backdrop-blur">
            {group.playlists.length} season
          </span>
        )}
      </div>
      <h3 className="mt-3 line-clamp-2 text-sm font-semibold leading-snug text-zinc-100 group-hover:text-rose-300">
        {group.baseTitle}
      </h3>
    </Link>
  );
}

function OfficialPlaylistView({
  playlists,
  videoParam,
}: {
  playlists: OfficialPlaylist[];
  videoParam?: string;
}) {
  const ordered = useMemo(
    () =>
      [...playlists].sort((a, b) => {
        const seasonA = seasonInfo(cleanOfficialTitle(a.title)).season ?? 1;
        const seasonB = seasonInfo(cleanOfficialTitle(b.title)).season ?? 1;
        return seasonA - seasonB;
      }),
    [playlists],
  );

  const initialPlaylist =
    (videoParam
      ? ordered.find((playlist) =>
          playlist.episodes.some((episode) => episode.videoId === videoParam),
        )
      : null) ?? ordered[ordered.length - 1];
  const initialEpisode =
    initialPlaylist.episodes.find((episode) => episode.videoId === videoParam) ??
    initialPlaylist.episodes[0];

  const [activePlaylistId, setActivePlaylistId] = useState(initialPlaylist.playlistId);
  const [activeVideoId, setActiveVideoId] = useState(initialEpisode?.videoId ?? "");

  const activePlaylist =
    ordered.find((playlist) => playlist.playlistId === activePlaylistId) ?? initialPlaylist;
  const activeEpisode =
    activePlaylist.episodes.find((episode) => episode.videoId === activeVideoId) ??
    activePlaylist.episodes[0];
  const episodeIndex = activePlaylist.episodes.findIndex(
    (episode) => episode.videoId === activeEpisode?.videoId,
  );
  const prevEpisode = episodeIndex > 0 ? activePlaylist.episodes[episodeIndex - 1] : null;
  const nextEpisode =
    episodeIndex >= 0 && episodeIndex < activePlaylist.episodes.length - 1
      ? activePlaylist.episodes[episodeIndex + 1]
      : null;

  if (!activeEpisode) return <OfficialNotFound />;

  const seriesTitle =
    ordered.length > 1
      ? baseSeriesTitle(cleanOfficialTitle(activePlaylist.title))
      : cleanOfficialTitle(activePlaylist.title);
  const episodeTitle = cleanOfficialTitle(activeEpisode.title);
  const episodeLabel = activeEpisode.episode
    ? `Episode ${activeEpisode.episode}`
    : `Episode ${episodeIndex + 1}`;

  function selectPlaylist(playlist: OfficialPlaylist) {
    setActivePlaylistId(playlist.playlistId);
    setActiveVideoId(playlist.episodes[0]?.videoId ?? "");
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <Link
        href="/official/"
        className="inline-flex items-center gap-1.5 text-sm text-zinc-400 transition hover:text-rose-300"
      >
        <ArrowLeft className="size-4" />
        Semua playlist official
      </Link>

      <div className="mt-5 grid gap-6 lg:grid-cols-[minmax(0,1fr)_360px]">
        <div className="min-w-0">
          <YouTubePlayer
            key={activeEpisode.videoId}
            videoId={activeEpisode.videoId}
            title={episodeTitle}
            playlistId={activePlaylist.playlistId}
            playlistTitle={seriesTitle}
            image={activeEpisode.thumbnail}
          />

          {ordered.length > 1 && (
            <div className="mt-5 flex flex-wrap items-center gap-2">
              <span className="text-xs font-semibold uppercase tracking-wider text-zinc-500">
                Season
              </span>
              {ordered.map((playlist, index) => {
                const active = playlist.playlistId === activePlaylist.playlistId;
                return (
                  <button
                    key={playlist.playlistId}
                    type="button"
                    onClick={() => selectPlaylist(playlist)}
                    className={
                      active
                        ? "rounded-xl border border-rose-400/50 bg-rose-500/15 px-3.5 py-1.5 text-sm font-semibold text-rose-200"
                        : "rounded-xl border border-white/10 bg-white/[0.04] px-3.5 py-1.5 text-sm text-zinc-400 transition hover:border-white/20 hover:text-white"
                    }
                  >
                    {seasonLabel(playlist, index, ordered.length)}
                  </button>
                );
              })}
            </div>
          )}

          <div className="mt-5">
            <div className="flex flex-wrap items-center gap-2 text-xs">
              <span className="rounded-lg border border-rose-400/30 bg-rose-500/10 px-2.5 py-1 font-semibold text-rose-300">
                YouTube Resmi · {activePlaylist.channel}
              </span>
              <span className="rounded-lg border border-white/10 bg-white/5 px-2.5 py-1 text-zinc-300">
                {episodeLabel}
              </span>
            </div>

            <h1 className="mt-3 text-xl font-black leading-tight tracking-tight text-white sm:text-2xl lg:text-3xl">
              {episodeTitle}
            </h1>
            <p className="mt-2 text-sm text-zinc-400">{seriesTitle}</p>

            <div className="mt-4 flex flex-wrap items-center gap-2">
              {prevEpisode && (
                <button
                  type="button"
                  onClick={() => setActiveVideoId(prevEpisode.videoId)}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm font-medium text-zinc-200 transition hover:border-white/20 hover:bg-white/10"
                >
                  <ChevronLeft className="size-4" />
                  Episode Sebelumnya
                </button>
              )}
              {nextEpisode && (
                <button
                  type="button"
                  onClick={() => setActiveVideoId(nextEpisode.videoId)}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm font-medium text-zinc-200 transition hover:border-white/20 hover:bg-white/10"
                >
                  Episode Berikutnya
                  <ChevronRight className="size-4" />
                </button>
              )}
              <a
                href={activeEpisode.url}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm font-medium text-zinc-200 transition hover:border-white/20 hover:bg-white/10"
              >
                Buka di YouTube
                <ExternalLink className="size-4" />
              </a>
              <a
                href={activePlaylist.playlistUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm font-medium text-zinc-200 transition hover:border-white/20 hover:bg-white/10"
              >
                Playlist {activePlaylist.channel}
                <ExternalLink className="size-4" />
              </a>
            </div>

            <p className="mt-5 rounded-2xl border border-white/10 bg-white/[0.03] p-4 text-xs leading-relaxed text-zinc-500">
              Episode diputar langsung dari embed YouTube resmi {activePlaylist.channel}.
              Posisi menonton dicatat otomatis dan tersambung ke menu Lanjut Nonton.
            </p>
          </div>
        </div>

        <aside className="min-w-0">
          <div className="rounded-2xl border border-white/10 bg-white/[0.03] p-4 lg:sticky lg:top-20">
            <div className="mb-3 flex items-center justify-between">
              <h2 className="text-sm font-bold text-white">Daftar Episode</h2>
              <span className="text-xs text-zinc-500">
                {activePlaylist.episodes.length} episode
              </span>
            </div>
            <div className="max-h-[560px] space-y-1.5 overflow-y-auto pr-1">
              {activePlaylist.episodes.map((episode, index) => {
                const active = episode.videoId === activeEpisode.videoId;
                return (
                  <button
                    key={episode.videoId}
                    type="button"
                    onClick={() => setActiveVideoId(episode.videoId)}
                    className={
                      active
                        ? "flex w-full items-start gap-2.5 rounded-xl border border-rose-400/40 bg-rose-500/15 px-3 py-2.5 text-left text-sm text-rose-100"
                        : "flex w-full items-start gap-2.5 rounded-xl border border-white/5 bg-white/[0.03] px-3 py-2.5 text-left text-sm text-zinc-300 transition hover:border-white/15 hover:bg-white/[0.06] hover:text-white"
                    }
                  >
                    <span
                      className={
                        active
                          ? "mt-0.5 grid size-7 shrink-0 place-items-center rounded-lg bg-rose-500 text-white"
                          : "mt-0.5 grid size-7 shrink-0 place-items-center rounded-lg bg-white/5 text-zinc-400"
                      }
                    >
                      <Play className="size-3.5" />
                    </span>
                    <span className="min-w-0 flex-1">
                      <span className="block text-xs font-semibold text-zinc-400">
                        Episode {episode.episode ?? index + 1}
                      </span>
                      <span className="mt-0.5 line-clamp-2 block font-medium leading-snug">
                        {cleanOfficialTitle(episode.title)}
                      </span>
                    </span>
                  </button>
                );
              })}
            </div>
          </div>
        </aside>
      </div>
    </div>
  );
}

function OfficialNotFound() {
  return (
    <div className="mx-auto max-w-2xl px-4 py-24 text-center">
      <Play className="mx-auto size-10 text-zinc-600" />
      <h1 className="mt-4 text-xl font-bold text-white">Playlist tidak ditemukan</h1>
      <p className="mt-2 text-sm text-zinc-500">
        Playlist official yang kamu buka tidak ada di daftar sumber YouTube resmi.
      </p>
      <Link
        href="/official/"
        className="mt-6 inline-flex rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
      >
        Lihat semua playlist
      </Link>
    </div>
  );
}