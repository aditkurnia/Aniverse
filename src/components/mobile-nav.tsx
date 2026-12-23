"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Compass, Heart, History, Home, Search } from "lucide-react";
import { cn } from "@/lib/utils";

const ITEMS = [
  { href: "/", label: "Beranda", icon: Home },
  { href: "/anime/", label: "Anime", icon: Compass },
  { href: "/search/", label: "Cari", icon: Search },
  { href: "/watchlist/", label: "Watchlist", icon: Heart },
  { href: "/history/", label: "Riwayat", icon: History },
];

export function MobileNav() {
  const pathname = usePathname();

  return (
    <nav
      className="fixed inset-x-0 bottom-0 z-50 border-t border-white/10 bg-[#07070b]/95 pb-[env(safe-area-inset-bottom)] backdrop-blur-xl md:hidden"
      aria-label="Navigasi mobile"
    >
      <div className="grid grid-cols-5">
        {ITEMS.map((item) => {
          const active =
            item.href === "/" ? pathname === "/" : pathname.startsWith(item.href);
          const Icon = item.icon;
          return (
            <Link
              key={item.href}
              href={item.href}
              className={cn(
                "flex flex-col items-center gap-1 py-2.5 text-[10px] font-medium transition",
                active ? "text-rose-400" : "text-zinc-500 hover:text-zinc-300",
              )}
            >
              <Icon className={cn("size-5", active && "fill-rose-400/20")} />
              {item.label}
            </Link>
          );
        })}
      </div>
    </nav>
  );
}
