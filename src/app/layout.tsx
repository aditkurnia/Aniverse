import type { Metadata, Viewport } from "next";
import { Geist, Geist_Mono } from "next/font/google";
import { MobileNav } from "@/components/mobile-nav";
import { SiteFooter } from "@/components/site-footer";
import { SiteHeader } from "@/components/site-header";
import "./globals.css";

const geistSans = Geist({
  variable: "--font-geist-sans",
  subsets: ["latin"],
});

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

const siteUrl = process.env.NEXT_PUBLIC_SITE_URL || "http://localhost:3000";

export const metadata: Metadata = {
  metadataBase: new URL(siteUrl),
  title: {
    default: "AniVerse — Nonton Anime Sub Indo",
    template: "%s | AniVerse",
  },
  description:
    "Nonton anime subtitle Indonesia gratis di AniVerse. Katalog lengkap, rilis terbaru, pencarian, genre, watchlist, dan riwayat tonton.",
  keywords: [
    "nonton anime",
    "anime sub indo",
    "streaming anime",
    "anime indonesia",
    "samehadaku",
    "AniVerse",
  ],
  openGraph: {
    type: "website",
    locale: "id_ID",
    siteName: "AniVerse",
    title: "AniVerse — Nonton Anime Sub Indo",
    description:
      "Nonton anime subtitle Indonesia dengan tampilan modern. Katalog lengkap, watchlist, dan riwayat tonton.",
  },
  twitter: {
    card: "summary_large_image",
    title: "AniVerse — Nonton Anime Sub Indo",
    description: "Nonton anime subtitle Indonesia dengan tampilan modern.",
  },
  robots: {
    index: true,
    follow: true,
  },
};

export const viewport: Viewport = {
  themeColor: "#07070b",
  colorScheme: "dark",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="id" className={`${geistSans.variable} ${geistMono.variable}`}>
      <body className="min-h-screen pb-16 antialiased md:pb-0">
        <div className="flex min-h-screen flex-col">
          <SiteHeader />
          <main className="flex-1">{children}</main>
          <SiteFooter />
          <MobileNav />
        </div>
      </body>
    </html>
  );
}
