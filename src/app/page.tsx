"use client";

import Link from "next/link";
import {
  ArrowRight,
  Flame,
  Play,
  Sparkles,
  Star,
  Tv,
} from "lucide-react";
import { AnimeCard } from "@/components/anime-card";
import { ContinueWatching } from "@/components/continue-watching";
import { EpisodeCard } from "@/components/episode-card";
import { FetchError } from "@/components/fetch-error";
import { PageSkeleton } from "@/components/page-skeleton";
import { PersonalRecommendations } from "@/components/personal-recommendations";
import { SectionHeading } from "@/components/section-heading";
import { getAnimeList, getHome } from "@/lib/api";
import { POPULAR_GENRES } from "@/lib/genres";
import { useApiData } from "@/lib/use-api-data";
import {
  cleanTitle,
  episodeSlug,
  groupAnimeBySeason,
  seriesSlug,
  seriesTitleFromEpisode,
} from "@/lib/utils";

async function loadHome() {
  const [home, ongoing, completed] = await Promise.allSettled([
    getHome(),
    getAnimeList({ status: "ongoing", page: 1 }),
    getAnimeList({ status: "completed", page: 1 }),
  ]);

  if (home.status === "rejected") throw home.reason;

  return {
    home: home.value,
    ongoing: ongoing.status === "fulfilled" ? ongoing.value.results : [],
    completed: completed.status === "fulfilled" ? completed.value.results : [],
  };
}

export default function HomePage() {
  const { data, loading, error, reload } = useApiData("home", loadHome);

  if (loading) return <PageSkeleton />;
  if (error || !data) return <FetchError message={error} onRetry={reload} />;

  const latest = data.home.latest_release ?? [];
  const updates = data.home.recommendation ?? [];
  const ongoing = data.ongoing;
  const completed = data.completed;
  const ongoingGrouped = groupAnimeBySeason(ongoing);
  const completedGrouped = groupAnimeBySeason(completed);

  const hero = latest[0];
  const heroTitle = hero
    ? seriesTitleFromEpisode(cleanTitle(hero.title_full || hero.title_short)) ||
      cleanTitle(hero.title_full || hero.title_short)
    : "Nonton Anime Sub Indo";
  const heroHref = hero
    ? hero.slug.startsWith("anime/")
      ? `/anime/detail/?slug=${encodeURIComponent(seriesSlug(hero.slug))}&title=${encodeURIComponent(cleanTitle(hero.title_full || hero.title_short))}`
      : `/watch/?slug=${encodeURIComponent(episodeSlug(hero.slug))}`
    : "/anime/";

  return (
    <div>
      <section className="relative overflow-hidden border-b border-white/5">
        {hero?.image && (
          <div className="absolute inset-0">
            <img
              src={hero.image}
              alt=""
              aria-hidden="true"
              referrerPolicy="no-referrer"
              className="h-full w-full scale-110 object-cover opacity-20 blur-2xl"
            />
            <div className="absolute inset-0 bg-black/55" />
          </div>
        )}

        <div className="relative mx-auto grid max-w-7xl items-center gap-10 px-4 py-12 sm:px-6 lg:grid-cols-[1.1fr_0.9fr] lg:px-8 lg:py-16">
          <div className="animate-fade-up">
            <span className="inline-flex items-center gap-1.5 rounded-full border border-rose-400/30 bg-rose-500/10 px-3 py-1 text-xs font-semibold text-rose-300">
              <Flame className="size-3.5" />
              Rilis Terbaru
            </span>
            <h1 className="mt-4 text-3xl font-black leading-tight tracking-tight text-white sm:text-4xl lg:text-5xl">
              {heroTitle}
            </h1>
            <p className="mt-4 max-w-xl text-sm leading-relaxed text-zinc-300 sm:text-base">
              {hero
                ? cleanTitle(hero.title_full || hero.title_short)
                : "Jelajahi katalog anime subtitle Indonesia dengan pengalaman menonton yang bersih dan cepat."}
            </p>

            {hero && (
              <div className="mt-4 flex flex-wrap items-center gap-2 text-xs text-zinc-400">
                {hero.type && (
                  <span className="inline-flex items-center gap-1 rounded-lg border border-white/10 bg-white/5 px-2.5 py-1">
                    <Tv className="size-3.5" />
                    {hero.type}
                  </span>
                )}
                {hero.episode && (
                  <span className="rounded-lg border border-white/10 bg-white/5 px-2.5 py-1 font-medium text-rose-300">
                    {hero.episode}
                  </span>
                )}
                {hero.status && (
                  <span className="rounded-lg border border-white/10 bg-white/5 px-2.5 py-1">
                    {hero.status}
                  </span>
                )}
              </div>
            )}

            <div className="mt-7 flex flex-wrap gap-3">
              <Link
                href={heroHref}
                className="inline-flex items-center gap-2 rounded-xl bg-rose-500 px-5 py-3 text-sm font-bold text-white transition hover:bg-rose-400"
              >
                <Play className="size-4 fill-current" />
                Tonton Sekarang
              </Link>
              <Link
                href="/anime/"
                className="inline-flex items-center gap-2 rounded-xl border border-white/10 bg-white/5 px-5 py-3 text-sm font-semibold text-zinc-200 transition hover:border-white/20 hover:bg-white/10"
              >
                Jelajahi Katalog
                <ArrowRight className="size-4" />
              </Link>
            </div>
          </div>

          <div className="rounded-3xl border border-white/10 bg-black/40 p-4 sm:p-5">
            <div className="mb-4 flex items-center justify-between">
              <h2 className="flex items-center gap-2 text-sm font-bold text-white">
                <Sparkles className="size-4 text-amber-300" />
                Update Terbaru
              </h2>
              <Link href="/anime/" className="text-xs text-zinc-500 transition hover:text-rose-300">
                Semua
              </Link>
            </div>
            <div className="space-y-2">
              {latest.slice(0, 5).map((item, index) => {
                const title = cleanTitle(item.title_full || item.title_short);
                const href = item.slug.startsWith("anime/")
                  ? `/anime/detail/?slug=${encodeURIComponent(seriesSlug(item.slug))}&title=${encodeURIComponent(title)}`
                  : `/watch/?slug=${encodeURIComponent(episodeSlug(item.slug))}`;
                return (
                  <Link
                    key={`${item.slug}-${index}`}
                    href={href}
                    className="group flex items-center gap-3 rounded-2xl border border-transparent p-2 transition hover:border-white/10 hover:bg-white/5"
                  >
                    <span className="w-5 shrink-0 text-center text-sm font-black text-zinc-600 group-hover:text-rose-400">
                      {index + 1}
                    </span>
                    <div className="relative h-16 w-12 shrink-0 overflow-hidden rounded-lg bg-zinc-900">
                      {item.image ? (
                        <img
                          src={item.image}
                          alt={title}
                          loading={index < 2 ? "eager" : "lazy"}
                          referrerPolicy="no-referrer"
                          className="h-full w-full object-cover transition group-hover:scale-105"
                        />
                      ) : null}
                    </div>
                    <div className="min-w-0 flex-1">
                      <p className="line-clamp-1 text-sm font-semibold text-zinc-100 group-hover:text-rose-300">
                        {seriesTitleFromEpisode(title) || title}
                      </p>
                      <p className="mt-0.5 line-clamp-1 text-xs text-zinc-500">{title}</p>
                    </div>
                    {item.episode && (
                      <span className="shrink-0 rounded-md bg-rose-500/15 px-1.5 py-0.5 text-[10px] font-bold text-rose-300">
                        {item.episode}
                      </span>
                    )}
                  </Link>
                );
              })}
            </div>
          </div>
        </div>
      </section>

      {latest.length > 0 && (
        <section className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
          <SectionHeading
            title="Rilis Terbaru"
            subtitle="Episode baru dengan subtitle Indonesia"
            href="/anime/"
            linkLabel="Lihat katalog"
          />
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
            {latest.map((item, index) => (
              <EpisodeCard key={`${item.slug}-${index}`} item={item} priority={index < 6} />
            ))}
          </div>
        </section>
      )}

      {updates.length > 0 && (
        <section className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
          <SectionHeading
            title="Update Lainnya"
            subtitle="Episode terbaru lain dari beranda sumber"
          />
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
            {updates.map((item, index) => (
              <EpisodeCard key={`${item.slug}-${index}`} item={item} />
            ))}
          </div>
        </section>
      )}

      <ContinueWatching />

      <PersonalRecommendations />

      {ongoing.length > 0 && (
        <section className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
          <SectionHeading
            title="Sedang Tayang"
            subtitle="Anime ongoing yang lagi update"
            href="/anime/?status=ongoing&order=update"
          />
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
            {ongoingGrouped.slice(0, 18).map((item) => (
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

      <section className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <SectionHeading
          title="Jelajahi Genre"
          subtitle="Temukan anime sesuai selera"
          href="/genre/"
          linkLabel="Semua genre"
        />
        <div className="flex flex-wrap gap-2">
          {POPULAR_GENRES.map((genre) => (
            <Link
              key={genre.slug}
              href={`/genre/?slug=${genre.slug}`}
              className="rounded-xl border border-white/10 bg-white/[0.04] px-4 py-2 text-sm text-zinc-300 transition hover:border-rose-400/40 hover:bg-rose-500/10 hover:text-rose-200"
            >
              {genre.name}
            </Link>
          ))}
        </div>
      </section>

      {completed.length > 0 && (
        <section className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
          <SectionHeading
            title="Anime Tamat"
            subtitle="Marathon tanpa nunggu episode baru"
            href="/anime/?status=completed&order=update"
          />
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
            {completedGrouped.slice(0, 18).map((item) => (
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

      {latest.length === 0 && ongoing.length === 0 && completed.length === 0 && (
        <div className="mx-auto max-w-2xl px-4 py-20 text-center">
          <Star className="mx-auto size-8 text-zinc-600" />
          <p className="mt-3 text-sm text-zinc-500">
            Belum ada data anime dari API. Coba muat ulang beberapa saat lagi.
          </p>
        </div>
      )}
    </div>
  );
}
