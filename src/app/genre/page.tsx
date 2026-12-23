import type { Metadata } from "next";
import { Suspense } from "react";
import { PageSkeleton } from "@/components/page-skeleton";
import { GenreView } from "./genre-view";

export const metadata: Metadata = {
  title: "Genre Anime",
  description: "Jelajahi anime subtitle Indonesia berdasarkan genre.",
};

export default function GenrePage() {
  return (
    <Suspense fallback={<PageSkeleton />}>
      <GenreView />
    </Suspense>
  );
}
