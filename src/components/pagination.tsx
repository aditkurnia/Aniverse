"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { cn } from "@/lib/utils";

interface PaginationProps {
  currentPage: number;
  prevHref: string | null;
  nextHref: string | null;
  hrefFor?: (page: number) => string;
}

export function Pagination({ currentPage, prevHref, nextHref, hrefFor }: PaginationProps) {
  const router = useRouter();
  const [jump, setJump] = useState("");

  if (!prevHref && !nextHref) return null;

  function goToPage(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!hrefFor) return;
    const target = Number.parseInt(jump, 10);
    if (!Number.isFinite(target) || target < 1) return;
    router.push(hrefFor(target));
  }

  return (
    <nav
      className="mt-10 flex flex-wrap items-center justify-center gap-3"
      aria-label="Pagination"
    >
      {prevHref ? (
        <Link
          href={prevHref}
          className="flex items-center gap-1.5 rounded-xl border border-white/10 bg-white/5 px-4 py-2.5 text-sm font-medium text-zinc-200 transition hover:border-rose-400/40 hover:bg-rose-500/10"
        >
          <ChevronLeft className="size-4" />
          Sebelumnya
        </Link>
      ) : (
        <span
          className={cn(
            "flex cursor-not-allowed items-center gap-1.5 rounded-xl border border-white/5 bg-white/[0.02] px-4 py-2.5 text-sm text-zinc-700",
          )}
        >
          <ChevronLeft className="size-4" />
          Sebelumnya
        </span>
      )}

      <span className="min-w-16 text-center text-sm font-medium text-zinc-400">
        Hal. {currentPage}
      </span>

      {nextHref ? (
        <Link
          href={nextHref}
          className="flex items-center gap-1.5 rounded-xl border border-white/10 bg-white/5 px-4 py-2.5 text-sm font-medium text-zinc-200 transition hover:border-rose-400/40 hover:bg-rose-500/10"
        >
          Berikutnya
          <ChevronRight className="size-4" />
        </Link>
      ) : (
        <span className="flex cursor-not-allowed items-center gap-1.5 rounded-xl border border-white/5 bg-white/[0.02] px-4 py-2.5 text-sm text-zinc-700">
          Berikutnya
          <ChevronRight className="size-4" />
        </span>
      )}

      {hrefFor && (
        <form onSubmit={goToPage} className="flex items-center gap-1.5">
          <input
            type="number"
            min={1}
            value={jump}
            onChange={(event) => setJump(event.target.value)}
            placeholder="Hal."
            aria-label="Lompat ke halaman"
            className="h-10 w-20 rounded-xl border border-white/10 bg-white/5 px-3 text-center text-sm text-white placeholder:text-zinc-600 outline-none focus:border-rose-400/60"
          />
          <button
            type="submit"
            className="h-10 rounded-xl border border-white/10 bg-white/5 px-3 text-sm font-medium text-zinc-300 transition hover:border-white/20 hover:text-white"
          >
            Lompat
          </button>
        </form>
      )}
    </nav>
  );
}
