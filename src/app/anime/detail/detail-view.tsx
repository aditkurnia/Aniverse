"use client";

import { useState } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import {
  ArrowRight,
  Calendar,
  ChevronRight,
  Clock,
  Film,
  ImageOff,
  Play,
  Star,
  Users,
} from "lucide-react";
import { AnimeCard } from "@/components/anime-card";
import { EpisodeList } from "@/components/episode-list";
import { ExternalDetailFallback } from "@/components/external-detail-fallback";
import { FetchError } from "@/components/fetch-error";
import { PageSkeleton } from "@/components/page-skeleton";
import { SectionHeading } from "@/components/section-heading";
import { ShareButton } from "@/components/share-button";
import { WatchlistButton } from "@/components/watchlist-button";
import { getAnimeDetail } from "@/lib/api";
import { findOfficialPlaylistForAnime } from "@/lib/official-youtube";
import type { AnimeDetailData } from "@/lib/types";
import { useApiData } from "@/lib/use-api-data";
import {
  baseSeriesTitle,
  cleanTitle,
  episodeNumber,
  genreSlug,
  groupAnimeBySeason,
  parseRating,
  seasonInfo,
  seriesSlug,
} from "@/lib/utils";

export function DetailView() {
  const searchParams = useSearchParams();
  const slug = seriesSlug(searchParams.get("slug") ?? "");
  const titleHint = searchParams.get("title") ?? undefined;
  const seasonSlugs = (searchParams.get("seasons") ?? "")
    .split(",")
    .map((value) => seriesSlug(value.trim()))
    .filter(Boolean);
  const allSeasons = Array.from(new Set([slug, ...seasonSlugs].filter(Boolean)));

  if (!slug) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-24 text-center">
        <Film className="mx-auto size-10 text-zinc-600" />
        <h1 className="mt-4 text-xl font-bold text-white">Pilih anime dulu</h1>
        <p className="mt-2 text-sm text-zinc-500">
          Tidak ada anime yang dipilih. Buka katalog untuk memilih judul.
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

  if (allSeasons.length > 1) {
    return <SeasonGroupDetail slugs={allSeasons} currentSlug={slug} titleHint={titleHint} />;
  }

  return <DetailContent slug={slug} titleHint={titleHint} />;
}

function SeasonGroupDetail({
  slugs,
  currentSlug,
  titleHint,
}: {
  slugs: string[];
  currentSlug: string;
  titleHint?: string;
}) {
  const key = slugs.join("|");
  const { data, loading, error, reload } = useApiData(key, async () => {
    const results = await Promise.all(
      slugs.map((slug) => getAnimeDetail(slug).catch(() => null)),
    );
    return results.filter((item): item is AnimeDetailData => Boolean(item?.detail?.title));
  });

  const [activeSlug, setActiveSlug] = useState(currentSlug);

  if (loading) return <PageSkeleton />;
  if (error) return <FetchError message={error} onRetry={reload} />;
  if (!data || data.length === 0) {
    return <ExternalDetailFallback slug={currentSlug} titleHint={titleHint} />;
  }

  const ordered = [...data].sort((a, b) => {
    const seasonA = seasonInfo(a.detail.title).season ?? 1;
    const seasonB = seasonInfo(b.detail.title).season ?? 1;
    return seasonA - seasonB;
  });
  const active =
    ordered.find((item) => seriesSlug(item.slug) === seriesSlug(activeSlug)) ??
    ordered[ordered.length - 1];
  const displayTitle = baseSeriesTitle(active.detail.title) || active.detail.title;

  const seasonTabs = (
    <div className="mt-5 flex flex-wrap items-center gap-2">
      <span className="text-xs font-semibold uppercase tracking-wider text-zinc-500">
        Season
      </span>
      {ordered.map((item, index) => {
        const itemSlug = seriesSlug(item.slug);
        const info = seasonInfo(item.detail.title);
        const number = info.season ?? 1;
        const label =
          number === 99
            ? "Final Season"
            : number > 1 || ordered.length > 1
              ? `Season ${number > 1 ? number : index + 1}`
              : "Season 1";
        const isActive = itemSlug === seriesSlug(active.slug);
        return (
          <button
            key={itemSlug}
            type="button"
            onClick={() => setActiveSlug(itemSlug)}
            className={
              isActive
                ? "rounded-xl border border-rose-400/50 bg-rose-500/15 px-3.5 py-1.5 text-sm font-semibold text-rose-200"
                : "rounded-xl border border-white/10 bg-white/[0.04] px-3.5 py-1.5 text-sm text-zinc-400 transition hover:border-white/20 hover:text-white"
            }
          >
            {label}
          </button>
        );
      })}
    </div>
  );

  return <AnimeDetail data={active} seasonTabs={seasonTabs} displayTitle={displayTitle} />;
}

function DetailContent({ slug, titleHint }: { slug: string; titleHint?: string }) {
  const { data, loading, error, reload } = useApiData(slug, () => getAnimeDetail(slug));

  if (loading) return <PageSkeleton />;
  if (error) {
    if (error.includes("404")) {
      return <ExternalDetailFallback slug={slug} titleHint={titleHint} />;
    }
    return <FetchError message={error} onRetry={reload} />;
  }
  if (!data) return <FetchError message={error} onRetry={reload} />;
  if (!data.detail?.title) {
    return <ExternalDetailFallback slug={slug} titleHint={titleHint} />;
  }

  return <AnimeDetail data={data} />;
}

function AnimeDetail({
  data,
  seasonTabs,
  displayTitle,
}: {
  data: AnimeDetailData;
  seasonTabs?: React.ReactNode;
  displayTitle?: string;
}) {
  const info = data.detail;
  const title = displayTitle ?? cleanTitle(info.title);
  const episodes = data.episodes ?? [];
  const sortedEpisodes = [...episodes].sort(
    (a, b) => episodeNumber(a.episode) - episodeNumber(b.episode),
  );
  const firstEpisode = sortedEpisodes[0];
  const latestEpisode = sortedEpisodes[sortedEpisodes.length - 1];
  const rating = parseRating(info.rating);
  const synopsis = info.synopsis || info.description || "";

  const infoItems: Array<[string, string | undefined]> = [
    ["Studio", info.studio?.map((item) => item.name).join(", ")],
    ["Season", info.season?.map((item) => item.name).join(", ")],
    ["Director", info.director?.map((item) => item.name).join(", ")],
    ["Producers", info.producers?.map((item) => item.name).join(", ")],
    ["Durasi", info.duration],
    ["Dirilis", info.released],
    ["Tipe", info.type],
    ["Status", info.status],
  ];

  const characters = info.characters_voice_actors ?? [];
  const episodeNumbers = episodes
    .map((episode) => episodeNumber(episode.episode))
    .filter((value) => value !== Number.MAX_SAFE_INTEGER);
  const highestEpisode = episodeNumbers.length > 0 ? Math.max(...episodeNumbers) : 0;
  const hasMissingOlderEpisodes = highestEpisode > episodes.length + 5;
  const recommended = groupAnimeBySeason(data.recommended_series ?? []);
  const official = findOfficialPlaylistForAnime(seriesSlug(data.slug || ""), title);

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <nav className="flex flex-wrap items-center gap-1.5 text-xs text-zinc-500" aria-label="Breadcrumb">
        <Link href="/" className="transition hover:text-rose-300">Beranda</Link>
        <ChevronRight className="size-3.5" />
        <Link href="/anime/" className="transition hover:text-rose-300">Anime</Link>
        <ChevronRight className="size-3.5" />
        <span className="line-clamp-1 text-zinc-300">{title}</span>
      </nav>

      {seasonTabs}

      <div className="mt-6 grid gap-8 md:grid-cols-[240px_1fr] lg:grid-cols-[280px_1fr]">
        <div>
          <div className="relative aspect-[3/4] overflow-hidden rounded-2xl bg-zinc-900 ring-1 ring-white/10">
            {info.thumbnail ? (
              <img
                src={info.thumbnail}
                alt={title}
                referrerPolicy="no-referrer"
                className="h-full w-full object-cover"
              />
            ) : (
              <div className="grid h-full place-items-center text-zinc-700">
                <ImageOff className="size-10" />
              </div>
            )}
          </div>

          <div className="mt-4 flex flex-col gap-2">
            <WatchlistButton
              item={{
                slug: seriesSlug(data.slug || ""),
                title,
                image: info.thumbnail,
                type: info.type,
                status: info.status,
              }}
              className="w-full"
            />
            <div className="flex gap-2">
              <ShareButton title={title} className="flex-1" />
              {info.trailer && (
                <a
                  href={info.trailer}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex flex-1 items-center justify-center gap-2 rounded-xl border border-white/10 bg-white/5 px-4 py-2.5 text-sm font-medium text-zinc-200 transition hover:border-white/20 hover:bg-white/10"
                >
                  <Play className="size-4" />
                  Trailer
                </a>
              )}
            </div>
          </div>
        </div>

        <div className="min-w-0">
          <div className="flex flex-wrap items-center gap-2">
            {info.status && (
              <span className="rounded-lg border border-white/10 bg-white/5 px-2.5 py-1 text-xs font-medium text-zinc-300">
                {info.status}
              </span>
            )}
            {info.type && (
              <span className="rounded-lg border border-white/10 bg-white/5 px-2.5 py-1 text-xs font-medium text-zinc-300">
                {info.type}
              </span>
            )}
            {rating && (
              <span className="inline-flex items-center gap-1 rounded-lg border border-amber-400/20 bg-amber-400/10 px-2.5 py-1 text-xs font-semibold text-amber-300">
                <Star className="size-3.5 fill-current" />
                {rating.toFixed(2)}
              </span>
            )}
            {episodes.length > 0 && (
              <span className="inline-flex items-center gap-1 rounded-lg border border-white/10 bg-white/5 px-2.5 py-1 text-xs text-zinc-300">
                <Film className="size-3.5" />
                {episodes.length} episode
              </span>
            )}
          </div>

          <h1 className="mt-4 text-2xl font-black leading-tight tracking-tight text-white sm:text-3xl lg:text-4xl">
            {title}
          </h1>
          {info.alter_title && (
            <p className="mt-2 text-sm text-zinc-500">{info.alter_title}</p>
          )}

          {info.genres?.length > 0 && (
            <div className="mt-4 flex flex-wrap gap-2">
              {info.genres.map((genre) => (
                <Link
                  key={genre.slug}
                  href={`/genre/?slug=${encodeURIComponent(genreSlug(genre.slug))}`}
                  className="rounded-lg border border-white/10 bg-white/[0.04] px-2.5 py-1 text-xs text-zinc-300 transition hover:border-rose-400/40 hover:text-rose-300"
                >
                  {genre.name}
                </Link>
              ))}
            </div>
          )}

          {(firstEpisode || latestEpisode) && (
            <div className="mt-6 flex flex-wrap gap-3">
              {firstEpisode && (
                <Link
                  href={`/watch/?slug=${encodeURIComponent(firstEpisode.slug)}`}
                  className="inline-flex items-center gap-2 rounded-xl bg-rose-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-rose-400"
                >
                  <Play className="size-4 fill-current" />
                  Mulai Episode Awal
                </Link>
              )}
              {latestEpisode && latestEpisode.slug !== firstEpisode?.slug && (
                <Link
                  href={`/watch/?slug=${encodeURIComponent(latestEpisode.slug)}`}
                  className="inline-flex items-center gap-2 rounded-xl border border-white/10 bg-white/5 px-5 py-2.5 text-sm font-semibold text-zinc-200 transition hover:border-white/20 hover:bg-white/10"
                >
                  Episode Terbaru
                  <ArrowRight className="size-4" />
                </Link>
              )}
            </div>
          )}

          {official && (
            <div className="mt-6 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-rose-400/30 bg-rose-500/10 px-4 py-3">
              <div>
                <p className="text-sm font-semibold text-rose-200">
                  Tersedia juga di YouTube resmi {official.channel}
                </p>
                <p className="mt-0.5 text-xs text-zinc-400">
                  {official.episodes.length} episode subtitle Indonesia
                </p>
              </div>
              <Link
                href={`/official/?playlist=${encodeURIComponent(official.playlistId)}`}
                className="inline-flex items-center gap-2 rounded-xl bg-rose-500 px-4 py-2 text-sm font-semibold text-white transition hover:bg-rose-400"
              >
                Tonton di YouTube
                <ArrowRight className="size-4" />
              </Link>
            </div>
          )}

          {synopsis && (
            <div className="mt-8">
              <h2 className="text-sm font-bold uppercase tracking-wider text-zinc-400">
                Sinopsis
              </h2>
              <p className="mt-3 whitespace-pre-line text-sm leading-relaxed text-zinc-300">
                {synopsis}
              </p>
            </div>
          )}

          <div className="mt-8 grid gap-x-8 gap-y-3 rounded-2xl border border-white/10 bg-white/[0.03] p-4 sm:grid-cols-2">
            {infoItems
              .filter(([, value]) => Boolean(value))
              .map(([label, value]) => (
                <div key={label} className="flex items-start justify-between gap-4 text-sm">
                  <span className="shrink-0 text-zinc-500">{label}</span>
                  <span className="text-right font-medium text-zinc-200">{value}</span>
                </div>
              ))}
            <div className="flex items-start justify-between gap-4 text-sm">
              <span className="shrink-0 text-zinc-500">Total Episode</span>
              <span className="text-right font-medium text-zinc-200">
                {episodes.length || "-"}
              </span>
            </div>
            {info.released && (
              <div className="flex items-start gap-2 text-sm text-zinc-500">
                <Calendar className="mt-0.5 size-4 shrink-0" />
                <span>{info.released}</span>
              </div>
            )}
            {info.duration && (
              <div className="flex items-start gap-2 text-sm text-zinc-500">
                <Clock className="mt-0.5 size-4 shrink-0" />
                <span>{info.duration}</span>
              </div>
            )}
          </div>
        </div>
      </div>

      {episodes.length > 0 && (
        <section className="mt-12">
          <SectionHeading
            title="Daftar Episode"
            subtitle={`${episodes.length} episode tersedia dengan subtitle Indonesia`}
          />
          {hasMissingOlderEpisodes && (
            <p className="mb-4 rounded-xl border border-amber-400/20 bg-amber-400/10 px-4 py-3 text-xs leading-relaxed text-amber-200/90">
              Sumber hanya mencantumkan {episodes.length} episode terbaru (sampai Episode{" "}
              {highestEpisode}). Episode lama tidak tersedia di API sumber.
            </p>
          )}
          <EpisodeList
            episodes={episodes.map((episode) => ({
              slug: episode.slug,
              title: episode.title,
              episode: episode.episode,
              date: episode.date,
            }))}
          />
        </section>
      )}

      {characters.length > 0 && (
        <section className="mt-12">
          <div className="mb-5 flex items-center gap-2">
            <span className="h-5 w-1 rounded-full bg-rose-500" />
            <h2 className="flex items-center gap-2 text-xl font-bold text-white">
              <Users className="size-5 text-zinc-400" />
              Karakter &amp; Pengisi Suara
            </h2>
          </div>
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {characters.slice(0, 12).map((pair, index) => (
              <div
                key={`${pair.character.name}-${index}`}
                className="rounded-2xl border border-white/5 bg-white/[0.03] p-3"
              >
                <div className="flex items-center gap-3">
                  <div className="size-11 shrink-0 overflow-hidden rounded-full bg-zinc-800">
                    {pair.character.image ? (
                      <img
                        src={pair.character.image}
                        alt={pair.character.name}
                        referrerPolicy="no-referrer"
                        className="h-full w-full object-cover"
                      />
                    ) : null}
                  </div>
                  <div className="min-w-0">
                    <p className="line-clamp-1 text-sm font-semibold text-zinc-100">
                      {pair.character.name || "-"}
                    </p>
                    <p className="text-xs text-zinc-500">{pair.character.role || "Character"}</p>
                  </div>
                </div>
                {pair.voice_actor?.name && (
                  <div className="mt-3 flex items-center gap-3 border-t border-white/5 pt-3">
                    <div className="size-9 shrink-0 overflow-hidden rounded-full bg-zinc-800">
                      {pair.voice_actor.image ? (
                        <img
                          src={pair.voice_actor.image}
                          alt={pair.voice_actor.name}
                          referrerPolicy="no-referrer"
                          className="h-full w-full object-cover"
                        />
                      ) : null}
                    </div>
                    <div className="min-w-0">
                      <p className="line-clamp-1 text-xs font-medium text-zinc-300">
                        {pair.voice_actor.name}
                      </p>
                      <p className="text-[11px] text-zinc-600">Voice Actor</p>
                    </div>
                  </div>
                )}
              </div>
            ))}
          </div>
        </section>
      )}

      {recommended.length > 0 && (
        <section className="mt-12">
          <SectionHeading title="Rekomendasi Seri" subtitle="Judul lain yang mungkin kamu suka" />
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
            {recommended.slice(0, 12).map((item) => (
              <AnimeCard
                key={`${item.slug}-${item.displayTitle}`}
                item={item}
                displayTitle={item.displayTitle}
                seasonSlugs={item.seasonSlugs}
                seasonCount={item.seasonCount}
              />
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
