"use client";

import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { Sparkles } from "lucide-react";
import { AnimeCard } from "@/components/anime-card";
import { SectionHeading } from "@/components/section-heading";
import { getPersonalRecommendations, type PersonalRecommendationResult } from "@/lib/recommend";
import { HISTORY_KEY, readLocalList, type HistoryItem } from "@/lib/storage";

type Status = "idle" | "loading" | "ready" | "error";

export function PersonalRecommendations() {
  const [history, setHistory] = useState<HistoryItem[]>([]);
  const [ready, setReady] = useState(false);
  const [status, setStatus] = useState<Status>("idle");
  const [result, setResult] = useState<PersonalRecommendationResult | null>(null);

  useEffect(() => {
    setHistory(readLocalList<HistoryItem>(HISTORY_KEY));
    setReady(true);
  }, []);

  const hasGenreHistory = useMemo(
    () => history.some((entry) => (entry.genres?.length ?? 0) > 0),
    [history],
  );

  useEffect(() => {
    if (!ready || !hasGenreHistory) return;
    let cancelled = false;
    setStatus("loading");
    getPersonalRecommendations(history)
      .then((data) => {
        if (!cancelled) {
          setResult(data);
          setStatus("ready");
        }
      })
      .catch(() => {
        if (!cancelled) setStatus("error");
      });
    return () => {
      cancelled = true;
    };
  }, [ready, hasGenreHistory, history]);

  if (!ready) return null;

  return (
    <section className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <SectionHeading
        title="Rekomendasi Untukmu"
        subtitle={
          result?.topGenres.length
            ? `Dipilih dari genre yang kamu tonton: ${result.topGenres
                .map((genre) => genre.name)
                .join(", ")}`
            : "Rekomendasi personal berdasarkan riwayat tontonmu"
        }
      />

      {!hasGenreHistory ? (
        <div className="rounded-2xl border border-dashed border-white/10 bg-white/[0.02] px-6 py-10 text-center">
          <Sparkles className="mx-auto size-7 text-zinc-600" />
          <p className="mt-3 text-sm text-zinc-400">
            Belum ada cukup data untuk rekomendasi personal.
          </p>
          <p className="mt-1 text-xs text-zinc-600">
            Tonton beberapa episode dulu, nanti rekomendasi muncul sesuai genre favoritmu.
          </p>
          <Link
            href="/anime/"
            className="mt-5 inline-flex rounded-xl bg-rose-500 px-4 py-2 text-sm font-semibold text-white transition hover:bg-rose-400"
          >
            Mulai jelajahi anime
          </Link>
        </div>
      ) : status === "loading" || status === "idle" ? (
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
          {Array.from({ length: 6 }).map((_, index) => (
            <div key={index}>
              <div className="aspect-[3/4] animate-pulse rounded-2xl bg-white/[0.05]" />
              <div className="mt-3 h-4 w-4/5 animate-pulse rounded bg-white/[0.05]" />
              <div className="mt-2 h-3 w-2/5 animate-pulse rounded bg-white/[0.04]" />
            </div>
          ))}
        </div>
      ) : status === "error" ? (
        <p className="rounded-2xl border border-white/10 bg-white/[0.02] px-6 py-8 text-center text-sm text-zinc-500">
          Gagal menghitung rekomendasi. Coba muat ulang halaman.
        </p>
      ) : result && result.items.length > 0 ? (
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
          {result.items.map((item) => (
            <AnimeCard key={item.slug} item={item} reason={item.reason} />
          ))}
        </div>
      ) : (
        <p className="rounded-2xl border border-white/10 bg-white/[0.02] px-6 py-8 text-center text-sm text-zinc-500">
          Belum ada judul baru yang cocok dari genre favoritmu. Coba tonton judul lain dulu.
        </p>
      )}
    </section>
  );
}
