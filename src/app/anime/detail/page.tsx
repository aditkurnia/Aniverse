import type { Metadata } from "next";
import { Suspense } from "react";
import { PageSkeleton } from "@/components/page-skeleton";
import { DetailView } from "./detail-view";

export const metadata: Metadata = {
  title: "Detail Anime",
  description: "Sinopsis, informasi, karakter, dan daftar episode anime subtitle Indonesia.",
};

export default function AnimeDetailPage() {
  return (
    <Suspense fallback={<PageSkeleton />}>
      <DetailView />
    </Suspense>
  );
}
