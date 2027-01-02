"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Menu, X } from "lucide-react";
import { useState } from "react";
import { APK_DOWNLOAD_URL, GITHUB_URL } from "@/lib/data";

const NAV_LINKS = [
  { href: "/watches", label: "Watches" },
  { href: "/docs", label: "Docs" },
  { href: "/faq", label: "FAQ" },
];

export function Navbar() {
  const pathname = usePathname();
  const [open, setOpen] = useState(false);

  return (
    <header className="sticky top-0 z-50 border-b border-white/[0.08] bg-[#0B1120]/95 backdrop-blur-sm">
      <div className="mx-auto flex max-w-5xl items-center justify-between px-4 py-3.5 sm:px-6 lg:px-8 xl:max-w-6xl 2xl:max-w-7xl">
        <Link href="/" className="font-display text-base font-bold tracking-tight text-[#F8FAFC]">
          Wrist Navigator
        </Link>

        <nav className="hidden items-center gap-7 md:flex">
          {NAV_LINKS.map((link) => {
            const active = pathname === link.href;
            return (
              <Link
                key={link.href}
                href={link.href}
                className={`text-sm transition ${
                  active ? "font-semibold text-[#22D3EE]" : "text-[#94A3B8] hover:text-[#F8FAFC]"
                }`}
              >
                {link.label}
              </Link>
            );
          })}
          <a
            href={GITHUB_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="text-sm text-[#94A3B8] transition hover:text-[#F8FAFC]"
          >
            GitHub
          </a>
          <a
            href={APK_DOWNLOAD_URL}
            className="rounded-md bg-[#22D3EE] px-3.5 py-1.5 text-xs font-bold text-[#0B1120] transition hover:bg-[#67E8F9]"
          >
            Download APK
          </a>
        </nav>

        <button
          type="button"
          onClick={() => setOpen((v) => !v)}
          className="p-1.5 text-[#94A3B8] hover:text-[#F8FAFC] md:hidden"
          aria-label="Toggle menu"
        >
          {open ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </div>

      {open && (
        <div className="border-t border-white/[0.08] bg-[#0B1120] px-4 py-4 sm:px-6 md:hidden">
          <div className="flex flex-col gap-1">
            {NAV_LINKS.map((link) => (
              <Link
                key={link.href}
                href={link.href}
                onClick={() => setOpen(false)}
                className={`py-2 text-sm ${
                  pathname === link.href ? "font-semibold text-[#22D3EE]" : "text-[#94A3B8]"
                }`}
              >
                {link.label}
              </Link>
            ))}
            <a
              href={GITHUB_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="py-2 text-sm text-[#94A3B8]"
            >
              GitHub
            </a>
            <a
              href={APK_DOWNLOAD_URL}
              className="mt-2 inline-flex w-full justify-center rounded-md bg-[#22D3EE] px-4 py-2.5 text-xs font-bold text-[#0B1120] sm:w-fit"
            >
              Download APK
            </a>
          </div>
        </div>
      )}
    </header>
  );
}
