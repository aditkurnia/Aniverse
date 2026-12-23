"use client";

import Link from "next/link";
import { ExternalLink, Film, Star } from "lucide-react";
import { PageSkeleton } from "@/components/page-skeleton";
import {
  anilistStatusLabel,
  getAniListByTitle,
  slugToTitle,
} from "@/lib/anilist";
import {
  cleanOfficialTitle,
  findOfficialPlaylistForAnime,
  type OfficialPlaylist,
} from "@/lib/official-youtube";
import { useApiData } from "@/lib/use-api-data";

interface ExternalDetailFallbackProps {
  slug: string;
  titleHint?: string;
}

export function ExternalDetailFallback({ slug, titleHint }: ExternalDetailFallbackProps) {
  const query = titleHint?.trim() || slugToTitle(slug);
  const official = findOfficialPlaylistForAnime(slug, titleHint);
  const { data, loading } = useApiData(`anilist|${slug}|${query}`, () =>
    getAniListByTitle(query),
  );

  if (loading) return <PageSkeleton cards={6} />;
  if (!data) {
    if (official) return <OfficialOnly official={official} />;
    return <UnavailableState slug={slug} />;
  }

  const title = data.title.romaji || data.title.english || data.title.native || query;
  const cover = data.coverImage?.extraLarge || data.coverImage?.large;
  const score = data.averageScore ? (data.averageScore / 10).toFixed(2) : null;

  return (
    <div className="mx-auto max-w-5xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="grid gap-8 md:grid-cols-[220px_1fr]">
        <div>
          <div className="relative aspect-[3/4] overflow-hidden rounded-2xl bg-zinc-900 ring-1 ring-white/10">
            {cover ? (
              <img
                src={cover}
                alt={title}
                referrerPolicy="no-referrer"
                className="h-full w-full object-cover"
              />
            ) : (
              <div className="grid h-full place-items-center text-zinc-700">
                <Film className="size-10" />
              </div>
            )}
          </div>
        </div>

        <div>
          <p className="text-xs font-semibold uppercase tracking-wider text-amber-300">
            Metadata dari AniList
          </p>
          <h1 className="mt-2 text-2xl font-black leading-tight tracking-tight text-white sm:text-3xl">
            {title}
          </h1>
          {data.title.english && data.title.english !== title && (
            <p className="mt-1 text-sm text-zinc-500">{data.title.english}</p>
          )}

          <div className="mt-4 flex flex-wrap gap-2 text-xs">
            <span className="rounded-lg border border-white/10 bg-white/5 px-2.5 py-1 text-zinc-300">
              {anilistStatusLabel(data.status)}
            </span>
            {data.format && (
              <span className="rounded-lg border border-white/10 bg-white/5 px-2.5 py-1 text-zinc-300">
                {data.format}
              </span>
            )}
            {typeof data.episodes === "number" && (
              <span className="rounded-lg border border-white/10 bg-white/5 px-2.5 py-1 text-zinc-300">
                {data.episodes} episode
              </span>
            )}
            {data.seasonYear && (
              <span className="rounded-lg border border-white/10 bg-white/5 px-2.5 py-1 text-zinc-300">
                {data.seasonYear}
              </span>
            )}
            {score && (
              <span className="inline-flex items-center gap-1 rounded-lg border border-amber-400/20 bg-amber-400/10 px-2.5 py-1 font-semibold text-amber-300">
                <Star className="size-3.5 fill-current" />
                {score}
              </span>
            )}
          </div>

          <div className="mt-6 rounded-2xl border border-amber-400/20 bg-amber-400/10 px-4 py-3 text-sm leading-relaxed text-amber-200/90">
            Anime ini belum punya episode yang bisa diputar di Samehadaku API. Detail di
            atas diambil dari AniList sebagai sumber kedua.
          </div>

          {official && (
            <div className="mt-4 rounded-2xl border border-rose-400/30 bg-rose-500/10 p-4">
              <p className="text-sm font-semibold text-rose-200">
                Tersedia di YouTube resmi {official.channel}
              </p>
              <p className="mt-1 text-xs leading-relaxed text-zinc-400">
                {official.episodes.length} episode subtitle Indonesia —{" "}
                {cleanOfficialTitle(official.title)}
              </p>
              <Link
                href={`/official/?playlist=${encodeURIComponent(official.playlistId)}`}
                className="mt-3 inline-flex items-center gap-2 rounded-xl bg-rose-500 px-4 py-2 text-sm font-semibold text-white transition hover:bg-rose-400"
              >
                Tonton sekarang
                <ExternalLink className="size-4" />
              </Link>
            </div>
          )}

          {data.genres.length > 0 && (
            <div className="mt-4 flex flex-wrap gap-2">
              {data.genres.map((genre) => (
                <span
                  key={genre}
                  className="rounded-lg border border-white/10 bg-white/[0.04] px-2.5 py-1 text-xs text-zinc-300"
                >
                  {genre}
                </span>
              ))}
            </div>
          )}

          {data.description && (
            <div className="mt-6">
              <h2 className="text-sm font-bold uppercase tracking-wider text-zinc-400">
                Sinopsis
              </h2>
              <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-zinc-300">
                {data.description}
              </p>
            </div>
          )}

          <div className="mt-7 flex flex-wrap gap-3">
            <a
              href={data.siteUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-2 rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
            >
              Buka di AniList
              <ExternalLink className="size-4" />
            </a>
            <a
              href={`https://samehadaku.li/anime/${encodeURIComponent(slug)}/`}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-2 rounded-xl border border-white/10 bg-white/5 px-5 py-2.5 text-sm font-medium text-zinc-200 transition hover:bg-white/10"
            >
              Halaman sumber
              <ExternalLink className="size-4" />
            </a>
            <Link
              href="/anime/"
              className="rounded-xl border border-white/10 bg-white/5 px-5 py-2.5 text-sm font-medium text-zinc-200 transition hover:bg-white/10"
            >
              Kembali ke katalog
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}

function OfficialOnly({ official }: { official: OfficialPlaylist }) {
  return (
    <div className="mx-auto max-w-2xl px-4 py-20 text-center">
      <p className="text-xs font-semibold uppercase tracking-wider text-rose-300">
        YouTube Resmi · {official.channel}
      </p>
      <h1 className="mt-3 text-2xl font-black leading-tight tracking-tight text-white">
        {cleanOfficialTitle(official.title)}
      </h1>
      <p className="mt-3 text-sm text-zinc-400">
        {official.episodes.length} episode subtitle Indonesia tersedia di playlist resmi.
      </p>
      <Link
        href={`/official/?playlist=${encodeURIComponent(official.playlistId)}`}
        className="mt-6 inline-flex items-center gap-2 rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
      >
        Tonton sekarang
        <ExternalLink className="size-4" />
      </Link>
    </div>
  );
}

function UnavailableState({ slug }: { slug: string }) {
  return (
    <div className="mx-auto max-w-2xl px-4 py-24 text-center">
      <Film className="mx-auto size-10 text-zinc-600" />
      <h1 className="mt-4 text-xl font-bold text-white">Episode belum tersedia</h1>
      <p className="mt-2 text-sm leading-relaxed text-zinc-500">
        Anime ini terdaftar di sumber, tetapi API belum mengembalikan detail atau episode
        yang bisa diputar. Biasanya karena episode pertamanya belum rilis.
      </p>
      <div className="mt-6 flex flex-wrap items-center justify-center gap-3">
        <a
          href={`https://samehadaku.li/anime/${encodeURIComponent(slug)}/`}
          target="_blank"
          rel="noreferrer"
          className="inline-flex items-center gap-2 rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
        >
          Lihat di sumber
        </a>
        <Link
          href="/anime/"
          className="rounded-xl border border-white/10 bg-white/5 px-5 py-2.5 text-sm font-medium text-zinc-200 transition hover:bg-white/10"
        >
          Kembali ke katalog
        </Link>
      </div>
    </div>
  );
}