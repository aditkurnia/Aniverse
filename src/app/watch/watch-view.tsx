"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import {
  ChevronLeft,
  ChevronRight,
  ExternalLink,
  Play,
  Search as SearchIcon,
  Star,
  Tv,
} from "lucide-react";
import { EpisodeCard } from "@/components/episode-card";
import { EpisodeList } from "@/components/episode-list";
import { EpisodePlayer } from "@/components/episode-player";
import { FetchError } from "@/components/fetch-error";
import { PageSkeleton } from "@/components/page-skeleton";
import { SectionHeading } from "@/components/section-heading";
import { ShareButton } from "@/components/share-button";
import { getWatch } from "@/lib/api";
import type { WatchData } from "@/lib/types";
import { useApiData } from "@/lib/use-api-data";
import {
  cleanTitle,
  episodeSlug,
  genreSlug,
  parseRating,
  seriesTitleFromEpisode,
} from "@/lib/utils";

export function WatchView() {
  const searchParams = useSearchParams();
  const slug = episodeSlug(searchParams.get("slug") ?? "");

  if (!slug) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-24 text-center">
        <Play className="mx-auto size-10 text-zinc-600" />
        <h1 className="mt-4 text-xl font-bold text-white">Pilih episode dulu</h1>
        <p className="mt-2 text-sm text-zinc-500">
          Buka katalog atau halaman detail anime untuk memilih episode.
        </p>
        <Link
          href="/anime/"
          className="mt-6 inline-flex rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
        >
          Ke katalog
        </Link>
      </div>
    );
  }

  return <WatchContent slug={slug} />;
}

function WatchContent({ slug }: { slug: string }) {
  const { data, loading, error, reload } = useApiData(slug, () => getWatch(slug));

  if (loading) return <PageSkeleton cards={6} />;
  if (error || !data) return <FetchError message={error} onRetry={reload} />;
  if (!data.title && !data.iframe && data.episodes.length === 0) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-24 text-center">
        <Play className="mx-auto size-10 text-zinc-600" />
        <h1 className="mt-4 text-xl font-bold text-white">Episode tidak ditemukan</h1>
        <p className="mt-2 text-sm text-zinc-500">
          Episode yang kamu cari tidak tersedia di sumber.
        </p>
        <Link
          href="/anime/"
          className="mt-6 inline-flex rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
        >
          Kembali ke katalog
        </Link>
      </div>
    );
  }

  return <WatchContentBody data={data} slug={slug} />;
}

function WatchContentBody({ data, slug }: { data: WatchData; slug: string }) {
  const title = cleanTitle(data.title) || data.slug;
  const episodes = data.episodes ?? [];
  const detail = data.detail ?? {};
  const seriesTitle =
    detail.series_title ||
    seriesTitleFromEpisode(title) ||
    title.replace(/\s+Episode\s+\d+.*$/i, "").trim();
  const rating = parseRating(detail.rating);
  const currentIndex = episodes.findIndex((episode) => episode.slug === slug);
  // Daftar episode dari sumber biasanya urut dari terbaru ke terlama.
  const olderEpisode =
    currentIndex >= 0 && currentIndex < episodes.length - 1
      ? episodes[currentIndex + 1]
      : null;
  const newerEpisode = currentIndex > 0 ? episodes[currentIndex - 1] : null;

  const searchHref = seriesTitle
    ? `/search/?q=${encodeURIComponent(seriesTitle)}`
    : "/search/";

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <nav className="flex flex-wrap items-center gap-1.5 text-xs text-zinc-500" aria-label="Breadcrumb">
        <Link href="/" className="transition hover:text-rose-300">Beranda</Link>
        <ChevronRight className="size-3.5" />
        <Link href={searchHref} className="transition hover:text-rose-300">
          {seriesTitle || "Anime"}
        </Link>
        <ChevronRight className="size-3.5" />
        <span className="line-clamp-1 text-zinc-300">{title}</span>
      </nav>

      <div className="mt-5 grid gap-6 lg:grid-cols-[minmax(0,1fr)_360px]">
        <div className="min-w-0">
          <EpisodePlayer
            slug={slug}
            iframe={data.iframe}
            sourceUrl={data.source}
            title={title}
            seriesTitle={seriesTitle}
            image={detail.thumbnail ?? null}
            genres={detail.genres?.map((genre) => genreSlug(genre.slug))}
            type={typeof detail.Type === "string" ? detail.Type : undefined}
          />

          <div className="mt-5">
            <div className="flex flex-wrap items-center gap-2 text-xs">
              {detail.series_title && (
                <Link
                  href={searchHref}
                  className="inline-flex items-center gap-1 rounded-lg border border-rose-400/30 bg-rose-500/10 px-2.5 py-1 font-semibold text-rose-300 transition hover:bg-rose-500/20"
                >
                  <Tv className="size-3.5" />
                  {detail.series_title}
                </Link>
              )}
              {rating && (
                <span className="inline-flex items-center gap-1 rounded-lg border border-amber-400/20 bg-amber-400/10 px-2.5 py-1 font-semibold text-amber-300">
                  <Star className="size-3.5 fill-current" />
                  {rating.toFixed(2)}
                </span>
              )}
              {detail.genres?.slice(0, 4).map((genre) => (
                <Link
                  key={genre.slug}
                  href={`/genre/?slug=${encodeURIComponent(genreSlug(genre.slug))}`}
                  className="rounded-lg border border-white/10 bg-white/5 px-2.5 py-1 text-zinc-300 transition hover:border-rose-400/40 hover:text-rose-300"
                >
                  {genre.name}
                </Link>
              ))}
            </div>

            <h1 className="mt-3 text-xl font-black leading-tight tracking-tight text-white sm:text-2xl lg:text-3xl">
              {title}
            </h1>

            <div className="mt-4 flex flex-wrap items-center gap-2">
              {olderEpisode && (
                <Link
                  href={`/watch/?slug=${encodeURIComponent(olderEpisode.slug)}`}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm font-medium text-zinc-200 transition hover:border-white/20 hover:bg-white/10"
                >
                  <ChevronLeft className="size-4" />
                  Episode Sebelumnya
                </Link>
              )}
              {newerEpisode && (
                <Link
                  href={`/watch/?slug=${encodeURIComponent(newerEpisode.slug)}`}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm font-medium text-zinc-200 transition hover:border-white/20 hover:bg-white/10"
                >
                  Episode Berikutnya
                  <ChevronRight className="size-4" />
                </Link>
              )}
              <Link
                href={searchHref}
                className="inline-flex items-center gap-1.5 rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm font-medium text-zinc-200 transition hover:border-white/20 hover:bg-white/10"
              >
                <SearchIcon className="size-4" />
                Cari seri
              </Link>
              <ShareButton title={title} />
              {data.iframe && (
                <a
                  href={data.iframe}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1.5 rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm font-medium text-zinc-200 transition hover:border-white/20 hover:bg-white/10"
                >
                  <ExternalLink className="size-4" />
                  Tab baru
                </a>
              )}
            </div>

            {detail.description && (
              <div className="mt-6 rounded-2xl border border-white/10 bg-white/[0.03] p-4">
                <h2 className="text-sm font-bold text-zinc-300">Deskripsi</h2>
                <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-zinc-400">
                  {detail.description}
                </p>
              </div>
            )}
          </div>

          {data.recommended?.length > 0 && (
            <section className="mt-10">
              <SectionHeading title="Rekomendasi" subtitle="Episode dan seri lain dari sumber" />
              <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
                {data.recommended.slice(0, 8).map((item, index) => (
                  <EpisodeCard key={`${item.slug}-${index}`} item={item} />
                ))}
              </div>
            </section>
          )}
        </div>

        <aside className="min-w-0">
          <div className="rounded-2xl border border-white/10 bg-white/[0.03] p-4 lg:sticky lg:top-20">
            <div className="mb-3 flex items-center justify-between">
              <h2 className="text-sm font-bold text-white">Daftar Episode</h2>
              <span className="text-xs text-zinc-500">{episodes.length} episode</span>
            </div>
            <EpisodeList
              variant="sidebar"
              currentSlug={slug}
              episodes={episodes.map((episode) => ({
                slug: episode.slug,
                title: episode.title,
                episode_info: episode.episode_info,
              }))}
            />
          </div>
        </aside>
      </div>
    </div>
  );
}
