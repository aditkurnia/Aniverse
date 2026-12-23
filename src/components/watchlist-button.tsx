"use client";

import { useEffect, useState } from "react";
import { Check, Heart } from "lucide-react";
import {
  readLocalList,
  writeLocalList,
  WATCHLIST_KEY,
  type WatchlistItem,
} from "@/lib/storage";
import { cn } from "@/lib/utils";

interface WatchlistButtonProps {
  item: Omit<WatchlistItem, "addedAt">;
  className?: string;
}

export function WatchlistButton({ item, className }: WatchlistButtonProps) {
  const [added, setAdded] = useState(false);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    const sync = () => {
      setAdded(readLocalList<WatchlistItem>(WATCHLIST_KEY).some((entry) => entry.slug === item.slug));
    };
    sync();
    setReady(true);
    window.addEventListener("storage", sync);
    return () => window.removeEventListener("storage", sync);
  }, [item.slug]);

  function toggle() {
    const list = readLocalList<WatchlistItem>(WATCHLIST_KEY);
    const exists = list.some((entry) => entry.slug === item.slug);
    const next = exists
      ? list.filter((entry) => entry.slug !== item.slug)
      : [{ ...item, addedAt: Date.now() }, ...list];
    writeLocalList(WATCHLIST_KEY, next);
    setAdded(!exists);
  }

  return (
    <button
      type="button"
      onClick={toggle}
      disabled={!ready}
      aria-pressed={added}
      className={cn(
        "inline-flex items-center justify-center gap-2 rounded-xl px-4 py-2.5 text-sm font-semibold transition disabled:opacity-60",
        added
          ? "border border-rose-400/40 bg-rose-500/15 text-rose-300 hover:bg-rose-500/25"
          : "bg-rose-500 text-white hover:bg-rose-400",
        className,
      )}
    >
      {added ? <Check className="size-4" /> : <Heart className="size-4" />}
      {added ? "Di Watchlist" : "Tambah Watchlist"}
    </button>
  );
}
