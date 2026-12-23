import type { Metadata } from "next";
import { Suspense } from "react";
import { PageSkeleton } from "@/components/page-skeleton";
import { CatalogView } from "./catalog-view";

export const metadata: Metadata = {
  title: "Katalog Anime",
  description:
    "Jelajahi katalog anime subtitle Indonesia lengkap dengan filter status, tipe, dan genre.",
};

export default function AnimePage() {
  return (
    <Suspense fallback={<PageSkeleton />}>
      <CatalogView />
    </Suspense>
  );
}
