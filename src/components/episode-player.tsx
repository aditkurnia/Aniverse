"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import { ExternalLink, Play, RotateCcw } from "lucide-react";
import {
  HISTORY_KEY,
  readLocalList,
  writeLocalList,
  type HistoryItem,
} from "@/lib/storage";
import { formatClock } from "@/lib/utils";

interface EpisodePlayerProps {
  slug: string;
  iframe: string | null;
  sourceUrl: string;
  title: string;
  seriesTitle?: string;
  image: string | null;
  genres?: string[];
  type?: string;
}

const RESUME_MIN_SECONDS = 30;
const HEARTBEAT_MS = 5000;

function withStartParam(url: string, seconds: number): string {
  try {
    const target = new URL(url);
    target.searchParams.set("start", String(Math.floor(seconds)));
    return target.toString();
  } catch {
    return url;
  }
}

/**
 * Player iframe + pencatat progres "lanjut nonton".
 * Since iframe sumber beda origin, posisi dicatat dari lama halaman ditonton
 * (saat tab terlihat) lalu dikirim sebagai parameter `start` ke player.
 */
export function EpisodePlayer({
  slug,
  iframe,
  sourceUrl,
  title,
  seriesTitle,
  image,
  genres,
  type,
}: EpisodePlayerProps) {
  const genresKey = genres?.join(",") ?? "";
  const [hydrated, setHydrated] = useState(false);
  const [initialProgress, setInitialProgress] = useState(0);
  const [reloadKey, setReloadKey] = useState(0);
  const baseRef = useRef(0);
  const elapsedRef = useRef(0);

  useEffect(() => {
    const list = readLocalList<HistoryItem>(HISTORY_KEY);
    const existing = list.find((entry) => entry.slug === slug);
    const base = Math.max(0, existing?.progressSeconds ?? 0);
    baseRef.current = base;
    elapsedRef.current = 0;
    setInitialProgress(base);

    const nextList = list.filter((entry) => entry.slug !== slug);
    nextList.unshift({
      slug,
      title,
      seriesTitle,
      image,
      genres: genresKey ? genresKey.split(",") : undefined,
      type,
      progressSeconds: base,
      watchedAt: Date.now(),
    });
    writeLocalList(HISTORY_KEY, nextList.slice(0, 60));
    setHydrated(true);
  }, [slug, title, seriesTitle, image, genresKey, type]);

  useEffect(() => {
    if (!hydrated || !iframe) return;

    let lastTick = Date.now();

    const persist = () => {
      const total = Math.max(0, Math.floor(baseRef.current + elapsedRef.current));
      const list = readLocalList<HistoryItem>(HISTORY_KEY);
      const index = list.findIndex((entry) => entry.slug === slug);
      const entry: HistoryItem = {
        slug,
        title,
        seriesTitle,
        image,
        genres: genresKey ? genresKey.split(",") : undefined,
        type,
        progressSeconds: total,
        watchedAt: Date.now(),
      };
      if (index >= 0) list[index] = { ...list[index], ...entry };
      else list.unshift(entry);
      writeLocalList(HISTORY_KEY, list.slice(0, 60));
    };

    const accumulate = () => {
      const now = Date.now();
      if (document.visibilityState === "visible") {
        elapsedRef.current += (now - lastTick) / 1000;
      }
      lastTick = now;
    };

    const interval = window.setInterval(() => {
      accumulate();
      persist();
    }, HEARTBEAT_MS);

    const onVisibilityChange = () => {
      accumulate();
      if (document.visibilityState === "hidden") persist();
    };

    const onPageHide = () => {
      accumulate();
      persist();
    };

    document.addEventListener("visibilitychange", onVisibilityChange);
    window.addEventListener("pagehide", onPageHide);

    return () => {
      window.clearInterval(interval);
      document.removeEventListener("visibilitychange", onVisibilityChange);
      window.removeEventListener("pagehide", onPageHide);
      accumulate();
      persist();
    };
  }, [hydrated, iframe, slug, title, seriesTitle, image, genresKey, type]);

  const iframeSrc = useMemo(() => {
    if (!iframe) return null;
    return initialProgress >= RESUME_MIN_SECONDS
      ? withStartParam(iframe, initialProgress)
      : iframe;
  }, [iframe, initialProgress]);

  function restart() {
    const list = readLocalList<HistoryItem>(HISTORY_KEY).map((entry) =>
      entry.slug === slug ? { ...entry, progressSeconds: 0 } : entry,
    );
    writeLocalList(HISTORY_KEY, list);
    baseRef.current = 0;
    elapsedRef.current = 0;
    setInitialProgress(0);
    setReloadKey((value) => value + 1);
  }

  return (
    <div>
      <div className="player-shell relative aspect-video w-full overflow-hidden rounded-2xl border border-white/10 bg-black">
        {iframeSrc ? (
          <iframe
            key={reloadKey}
            src={iframeSrc}
            title={`Putar ${title}`}
            allow="autoplay; fullscreen; encrypted-media; picture-in-picture"
            allowFullScreen
            className="absolute inset-0 h-full w-full"
          />
        ) : (
          <div className="flex h-full flex-col items-center justify-center gap-3 px-6 text-center">
            <Play className="size-10 text-zinc-700" />
            <p className="text-sm text-zinc-400">
              Sumber video belum tersedia untuk episode ini.
            </p>
            <a
              href={sourceUrl}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-2 rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-zinc-200 transition hover:bg-white/10"
            >
              Buka halaman sumber
              <ExternalLink className="size-4" />
            </a>
          </div>
        )}
      </div>

      {iframe && initialProgress >= RESUME_MIN_SECONDS && (
        <div className="mt-3 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-amber-400/20 bg-amber-400/10 px-4 py-3 text-sm">
          <span className="text-amber-200">
            Melanjutkan dari sekitar <strong>{formatClock(initialProgress)}</strong>
            <span className="ml-1 text-xs text-amber-200/70">
              (dilompati otomatis bila didukung player)
            </span>
          </span>
          <button
            type="button"
            onClick={restart}
            className="inline-flex items-center gap-1.5 rounded-lg border border-amber-400/30 px-3 py-1.5 text-xs font-semibold text-amber-200 transition hover:bg-amber-400/20"
          >
            <RotateCcw className="size-3.5" />
            Mulai dari awal
          </button>
        </div>
      )}
    </div>
  );
}
