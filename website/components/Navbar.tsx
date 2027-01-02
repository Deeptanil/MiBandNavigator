"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Download, Menu, Navigation, X } from "lucide-react";
import { useState } from "react";
import { APK_DOWNLOAD_URL, GITHUB_URL } from "@/lib/data";

const NAV_LINKS = [
  { href: "/", label: "Overview" },
  { href: "/watches", label: "Watches" },
  { href: "/docs", label: "Docs & Guides" },
  { href: "/faq", label: "FAQ" },
];

export function Navbar() {
  const pathname = usePathname();
  const [open, setOpen] = useState(false);

  return (
    <header className="sticky top-0 z-50 border-b border-white/[0.06] bg-[#0B1120]/85 backdrop-blur-md">
      <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-3.5 sm:px-6">
        <Link href="/" className="flex items-center gap-2.5 group">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl border border-[#22D3EE]/35 bg-[#162033] text-[#22D3EE] transition group-hover:border-[#22D3EE]">
            <Navigation className="h-4 w-4" />
          </span>
          <div>
            <span className="block text-sm font-bold tracking-tight text-[#F8FAFC]">
              Wrist Navigator
            </span>
            <span className="block text-[11px] text-[#94A3B8]">
              Turn-by-Turn for Smart Bands
            </span>
          </div>
        </Link>

        <nav className="hidden items-center gap-1 md:flex">
          {NAV_LINKS.map((link) => {
            const active = pathname === link.href;
            return (
              <Link
                key={link.href}
                href={link.href}
                className={`rounded-lg px-3.5 py-2 text-sm font-medium transition ${
                  active
                    ? "bg-[#22D3EE]/15 text-[#22D3EE]"
                    : "text-[#94A3B8] hover:bg-[#162033] hover:text-[#F8FAFC]"
                }`}
              >
                {link.label}
              </Link>
            );
          })}
        </nav>

        <div className="hidden items-center gap-2.5 md:flex">
          <a
            href={GITHUB_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="rounded-lg border border-white/10 bg-[#162033] px-3.5 py-2 text-xs font-semibold text-[#F8FAFC] transition hover:border-white/25"
          >
            GitHub
          </a>
          <a
            href={APK_DOWNLOAD_URL}
            className="inline-flex items-center gap-1.5 rounded-lg bg-[#22D3EE] px-4 py-2 text-xs font-bold text-[#0B1120] transition hover:bg-[#67E8F9]"
          >
            <Download className="h-3.5 w-3.5" />
            Download APK
          </a>
        </div>

        <button
          type="button"
          onClick={() => setOpen((v) => !v)}
          className="rounded-lg border border-white/10 bg-[#162033] p-2 text-[#F8FAFC] md:hidden"
          aria-label="Toggle menu"
        >
          {open ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </div>

      {open && (
        <div className="border-t border-white/[0.06] bg-[#0B1120] px-4 py-4 md:hidden">
          <div className="flex flex-col gap-1.5">
            {NAV_LINKS.map((link) => (
              <Link
                key={link.href}
                href={link.href}
                onClick={() => setOpen(false)}
                className={`rounded-lg px-3 py-2.5 text-sm font-medium ${
                  pathname === link.href
                    ? "bg-[#22D3EE]/15 text-[#22D3EE]"
                    : "text-[#94A3B8] hover:bg-[#162033]"
                }`}
              >
                {link.label}
              </Link>
            ))}
            <div className="mt-2 flex gap-2">
              <a
                href={GITHUB_URL}
                target="_blank"
                rel="noopener noreferrer"
                className="flex-1 rounded-lg border border-white/10 bg-[#162033] py-2.5 text-center text-xs font-semibold text-[#F8FAFC]"
              >
                GitHub
              </a>
              <a
                href={APK_DOWNLOAD_URL}
                className="flex-1 rounded-lg bg-[#22D3EE] py-2.5 text-center text-xs font-bold text-[#0B1120]"
              >
                Download APK
              </a>
            </div>
          </div>
        </div>
      )}
    </header>
  );
}
