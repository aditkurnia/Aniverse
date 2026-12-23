"use client";

import { useEffect, useRef, useState } from "react";
import { RotateCcw } from "lucide-react";
import {
  HISTORY_KEY,
  readLocalList,
  writeLocalList,
  type HistoryItem,
} from "@/lib/storage";
import { formatClock } from "@/lib/utils";

interface YTPlayer {
  getCurrentTime: () => number;
  getDuration?: () => number;
  seekTo: (seconds: number, allowSeekAhead: boolean) => void;
  destroy: () => void;
}

interface YTNamespace {
  Player: new (
    element: HTMLElement,
    options: {
      videoId: string;
      playerVars?: Record<string, string | number>;
      events?: {
        onReady?: (event: { target: YTPlayer }) => void;
        onStateChange?: (event: { data: number; target: YTPlayer }) => void;
      };
    },
  ) => YTPlayer;
}

declare global {
  interface Window {
    YT?: YTNamespace;
    onYouTubeIframeAPIReady?: () => void;
  }
}

let apiPromise: Promise<YTNamespace> | null = null;

function loadYouTubeApi(): Promise<YTNamespace> {
  if (typeof window === "undefined") return Promise.reject(new Error("Tidak ada window"));
  if (window.YT?.Player) return Promise.resolve(window.YT);

  if (!apiPromise) {
    apiPromise = new Promise<YTNamespace>((resolve, reject) => {
      const previous = window.onYouTubeIframeAPIReady;
      window.onYouTubeIframeAPIReady = () => {
        previous?.();
        if (window.YT) resolve(window.YT);
      };

      const existing = document.querySelector<HTMLScriptElement>(
        'script[src="https://www.youtube.com/iframe_api"]',
      );
      if (!existing) {
        const script = document.createElement("script");
        script.src = "https://www.youtube.com/iframe_api";
        script.async = true;
        script.onerror = () => reject(new Error("Gagal memuat YouTube IFrame API"));
        document.head.appendChild(script);
      }
    });
  }

  return apiPromise;
}

interface YouTubePlayerProps {
  videoId: string;
  title: string;
  playlistId: string;
  playlistTitle: string;
  image: string | null;
}

const RESUME_MIN_SECONDS = 30;
const HEARTBEAT_MS = 4000;

export function YouTubePlayer({
  videoId,
  title,
  playlistId,
  playlistTitle,
  image,
}: YouTubePlayerProps) {
  const slug = `yt:${videoId}`;
  const href = `/official/?playlist=${encodeURIComponent(playlistId)}&video=${encodeURIComponent(videoId)}`;

  const containerRef = useRef<HTMLDivElement>(null);
  const playerRef = useRef<YTPlayer | null>(null);
  const readyRef = useRef(false);

  const [initialProgress, setInitialProgress] = useState(0);
  const [status, setStatus] = useState<"loading" | "ready" | "error">("loading");

  function persistProgress(seconds: number) {
    const total = Math.max(0, Math.floor(seconds));
    const list = readLocalList<HistoryItem>(HISTORY_KEY);
    const index = list.findIndex((entry) => entry.slug === slug);
    const entry: HistoryItem = {
      slug,
      title,
      seriesTitle: playlistTitle,
      image,
      progressSeconds: total,
      watchedAt: Date.now(),
      href,
    };
    if (index >= 0) list[index] = { ...list[index], ...entry };
    else list.unshift(entry);
    writeLocalList(HISTORY_KEY, list.slice(0, 60));
  }

  useEffect(() => {
    let cancelled = false;
    const existing = readLocalList<HistoryItem>(HISTORY_KEY).find(
      (entry) => entry.slug === slug,
    );
    const resume = Math.max(0, existing?.progressSeconds ?? 0);
    setInitialProgress(resume);
    setStatus("loading");
    readyRef.current = false;

    const list = readLocalList<HistoryItem>(HISTORY_KEY).filter((entry) => entry.slug !== slug);
    list.unshift({
      slug,
      title,
      seriesTitle: playlistTitle,
      image,
      progressSeconds: resume,
      watchedAt: Date.now(),
      href,
    });
    writeLocalList(HISTORY_KEY, list.slice(0, 60));

    loadYouTubeApi()
      .then((YT) => {
        if (cancelled || !containerRef.current) return;

        playerRef.current = new YT.Player(containerRef.current, {
          videoId,
          playerVars: {
            autoplay: 0,
            rel: 0,
            modestbranding: 1,
            playsinline: 1,
            fs: 1,
            start: resume >= RESUME_MIN_SECONDS ? Math.floor(resume) : 0,
          },
          events: {
            onReady: (event) => {
              if (cancelled) return;
              readyRef.current = true;
              if (resume >= RESUME_MIN_SECONDS) {
                try {
                  event.target.seekTo(resume, true);
                } catch {
                  // Player mungkin belum siap; parameter start tetap dipakai.
                }
              }
              setStatus("ready");
            },
            onStateChange: (event) => {
              if (event.data === 0) {
                persistProgress(0);
              } else if (event.data === 2 && readyRef.current) {
                try {
                  persistProgress(event.target.getCurrentTime());
                } catch {
                  // abaikan
                }
              }
            },
          },
        });
      })
      .catch(() => {
        if (!cancelled) setStatus("error");
      });

    const interval = window.setInterval(() => {
      if (!readyRef.current || !playerRef.current) return;
      try {
        const current = playerRef.current.getCurrentTime();
        if (typeof current === "number" && current > 0) persistProgress(current);
      } catch {
        // player belum siap
      }
    }, HEARTBEAT_MS);

    const onPageHide = () => {
      if (!readyRef.current || !playerRef.current) return;
      try {
        persistProgress(playerRef.current.getCurrentTime());
      } catch {
        // abaikan
      }
    };
    window.addEventListener("pagehide", onPageHide);

    return () => {
      cancelled = true;
      window.clearInterval(interval);
      window.removeEventListener("pagehide", onPageHide);
      if (readyRef.current && playerRef.current) {
        try {
          persistProgress(playerRef.current.getCurrentTime());
        } catch {
          // abaikan
        }
      }
      try {
        playerRef.current?.destroy();
      } catch {
        // abaikan
      }
      playerRef.current = null;
      readyRef.current = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [videoId, title, playlistId, playlistTitle, image]);

  function restart() {
    persistProgress(0);
    setInitialProgress(0);
    try {
      playerRef.current?.seekTo(0, true);
    } catch {
      // abaikan
    }
  }

  return (
    <div>
      <div className="player-shell relative aspect-video w-full overflow-hidden rounded-2xl border border-white/10 bg-black">
        <div ref={containerRef} className="absolute inset-0 h-full w-full [&_iframe]:h-full [&_iframe]:w-full" />

        {status === "loading" && (
          <div className="pointer-events-none absolute inset-0 grid place-items-center bg-black/60 text-sm text-zinc-400">
            Memuat player YouTube...
          </div>
        )}

        {status === "error" && (
          <div className="absolute inset-0 grid place-items-center px-6 text-center">
            <div>
              <p className="text-sm text-zinc-400">Player YouTube gagal dimuat.</p>
              <a
                href={`https://www.youtube.com/watch?v=${encodeURIComponent(videoId)}`}
                target="_blank"
                rel="noreferrer"
                className="mt-3 inline-flex rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-zinc-200 hover:bg-white/10"
              >
                Buka di YouTube
              </a>
            </div>
          </div>
        )}
      </div>

      {initialProgress >= RESUME_MIN_SECONDS && (
        <div className="mt-3 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-amber-400/20 bg-amber-400/10 px-4 py-3 text-sm">
          <span className="text-amber-200">
            Melanjutkan dari <strong>{formatClock(initialProgress)}</strong>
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