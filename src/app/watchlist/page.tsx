import type { Metadata } from "next";
import { WatchlistView } from "@/components/watchlist-view";

export const metadata: Metadata = {
  title: "Watchlist",
  description: "Daftar anime yang kamu simpan untuk ditonton nanti.",
};

export default function WatchlistPage() {
  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex items-center gap-2">
        <span className="h-7 w-1 rounded-full bg-rose-500" />
        <h1 className="text-2xl font-black tracking-tight text-white sm:text-3xl">Watchlist</h1>
      </div>
      <p className="mt-2 pl-3 text-sm text-zinc-500">
        Anime yang kamu simpan tersimpan di perangkat ini.
      </p>
      <div className="mt-8">
        <WatchlistView />
      </div>
    </div>
  );
}
