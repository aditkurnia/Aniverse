import type { Metadata } from "next";
import { Suspense } from "react";
import { PageSkeleton } from "@/components/page-skeleton";
import { SearchView } from "./search-view";

export const metadata: Metadata = {
  title: "Cari Anime",
  description: "Cari anime subtitle Indonesia berdasarkan judul.",
  robots: { index: false, follow: true },
};

export default function SearchPage() {
  return (
    <Suspense fallback={<PageSkeleton />}>
      <SearchView />
    </Suspense>
  );
}
