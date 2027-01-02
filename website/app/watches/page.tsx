"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { motion } from "motion/react";
import { ArrowUpRight, Search } from "lucide-react";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { FadeIn, InView } from "@/components/MotionPrimitives";
import {
  getDidYouMeanSuggestion,
  GITHUB_URL,
  INCOMPATIBLE_WATCHES,
  matchesWatchQuery,
  WATCH_MATRIX,
  WatchTier,
} from "@/lib/data";

const TIERS: ("All" | WatchTier)[] = ["All", "Full", "High", "Good", "Basic"];

const TIER_TEXT: Record<WatchTier, string> = {
  Full: "text-[#10B981]",
  High: "text-[#22D3EE]",
  Good: "text-sky-300",
  Basic: "text-amber-300",
};

export default function WatchesPage() {
  const [query, setQuery] = useState("");
  const [tier, setTier] = useState<"All" | WatchTier>("All");
  const trimmedQuery = query.trim();

  const matchedCompatible = useMemo(() => {
    return WATCH_MATRIX.filter((w) => {
      if (tier !== "All" && w.tier !== tier) return false;
      if (!trimmedQuery) return true;
      // Do not match Universal Mode on arbitrary unknown search terms
      if (w.name.startsWith("Other Watches")) return false;
      return matchesWatchQuery(trimmedQuery, [
        w.name,
        w.brand,
        w.companionApp,
        w.notes,
        ...(w.aliases ?? []),
      ]);
    });
  }, [trimmedQuery, tier]);

  const matchedIncompatible = useMemo(() => {
    if (!trimmedQuery) return INCOMPATIBLE_WATCHES;
    return INCOMPATIBLE_WATCHES.filter((w) =>
      matchesWatchQuery(trimmedQuery, [w.name, w.reason, ...w.aliases])
    );
  }, [trimmedQuery]);

  const prefilledIssueUrl = useMemo(() => {
    const watchName = trimmedQuery || "My Watch";
    const params = new URLSearchParams({
      template: "device_request.yml",
      title: `[Device]: ${watchName}`,
      device_name: watchName,
      details: `I searched for "${watchName}" on wristnav.deeptanil.in and it was not listed yet. Please check compatibility or add support for this watch.`,
    });
    return `${GITHUB_URL}/issues/new?${params.toString()}`;
  }, [trimmedQuery]);

  const didYouMean = useMemo(() => {
    if (!trimmedQuery || matchedCompatible.length > 0 || matchedIncompatible.length > 0) {
      return null;
    }
    return getDidYouMeanSuggestion(trimmedQuery);
  }, [trimmedQuery, matchedCompatible.length, matchedIncompatible.length]);

  return (
    <div className="min-h-screen bg-[#0B1120] text-[#F8FAFC]">
      <Navbar />

      <main className="mx-auto max-w-5xl px-4 py-10 sm:px-6 sm:py-14 lg:px-8 xl:max-w-6xl 2xl:max-w-7xl">
        <FadeIn>
          <div className="max-w-2xl">
            <h1 className="text-3xl font-bold tracking-[-0.02em] sm:text-4xl">
              Watch Compatibility
            </h1>
            <p className="mt-3 text-sm leading-relaxed text-[#94A3B8]">
              Wrist Navigator detects your Bluetooth watch, scales arrows and text to fit your
              screen without scrolling, and hides settings your watch does not support.
            </p>
          </div>
        </FadeIn>

        {/* Search & Tier Filter */}
        <div className="mt-8 flex flex-col gap-3 border-b border-white/[0.08] pb-6 sm:flex-row sm:items-center sm:justify-between">
          <div className="relative flex-1 sm:max-w-md">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#64748B]" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search e.g. Mi Band 10, Huawei Fit 2, Apple Watch..."
              className="w-full rounded-md border border-white/10 bg-[#0D1424] py-2 pl-9 pr-3 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:border-[#22D3EE] focus:outline-none"
            />
          </div>

          <div className="flex flex-wrap gap-1">
            {TIERS.map((t) => {
              const active = tier === t;
              return (
                <button
                  key={t}
                  type="button"
                  onClick={() => setTier(t)}
                  className={`relative rounded-md px-3 py-1.5 text-xs font-semibold transition-colors ${
                    active ? "text-[#0B1120]" : "text-[#94A3B8] hover:text-[#F8FAFC]"
                  }`}
                >
                  {active && (
                    <motion.span
                      layoutId="tier-filter-tab"
                      transition={{ type: "spring", stiffness: 420, damping: 32 }}
                      className="absolute inset-0 rounded-md bg-[#22D3EE]"
                    />
                  )}
                  <span className="relative z-10">{t}</span>
                </button>
              );
            })}
          </div>
        </div>

        {/* Google-style Did You Mean */}
        {didYouMean && (
          <div className="border-b border-white/[0.08] py-4 text-sm text-[#94A3B8]">
            Did you mean:{" "}
            <button
              type="button"
              onClick={() => setQuery(didYouMean)}
              className="font-semibold text-[#22D3EE] underline underline-offset-4 hover:text-[#67E8F9]"
            >
              {didYouMean}
            </button>
          </div>
        )}

        {/* Compatible Results */}
        {matchedCompatible.length > 0 && (
          <div className="divide-y divide-white/[0.08]">
            {matchedCompatible.map((watch) => (
              <InView key={watch.name}>
                <div className="grid gap-4 py-6 lg:grid-cols-12 lg:items-start">
                  <div className="lg:col-span-5">
                    <div className="flex items-center gap-3 text-xs">
                      <span className={`font-mono font-bold ${TIER_TEXT[watch.tier]}`}>
                        {watch.tier}
                      </span>
                      <span className="text-[#475569]">/</span>
                      <span className="text-[#94A3B8]">
                        {watch.tested ? "Tested on hardware" : "Community / untested"}
                      </span>
                    </div>
                    <h2 className="mt-1.5 text-lg font-bold text-[#F8FAFC]">{watch.name}</h2>
                    <p className="mt-1 font-mono text-xs text-[#64748B]">
                      {watch.screen} · {watch.companionApp}
                    </p>
                  </div>

                  <div className="lg:col-span-7">
                    <p className="text-sm leading-relaxed text-[#CBD5E1]">{watch.notes}</p>
                    <div className="mt-2.5 flex flex-wrap gap-x-5 gap-y-1 break-words font-mono text-xs text-[#94A3B8]">
                      <span>Modes: {watch.modes.join(", ")}</span>
                      <span>Auto-Mute: {watch.autoMute}</span>
                    </div>
                  </div>
                </div>
              </InView>
            ))}
          </div>
        )}

        {/* Unknown Watch -> Not Sure + Prefilled GitHub Issue */}
        {trimmedQuery.length > 0 &&
          matchedCompatible.length === 0 &&
          matchedIncompatible.length === 0 && (
            <div className="border-b border-white/[0.08] py-12">
              <p className="font-mono text-xs font-semibold text-amber-300">Not sure</p>
              <h2 className="mt-1.5 text-2xl font-bold text-[#F8FAFC]">
                &ldquo;{trimmedQuery}&rdquo; is not in our compatibility list yet.
              </h2>
              <p className="mt-3 max-w-2xl text-sm leading-relaxed text-[#94A3B8]">
                If your watch can receive standard Android notifications, it may still work right
                away using <strong>Other Watches (Universal Mode)</strong> inside Settings. Want us
                to verify and add a dedicated layout for it?
              </p>
              <div className="mt-6 flex flex-wrap items-center gap-4">
                <a
                  href={prefilledIssueUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-1.5 rounded-md bg-[#22D3EE] px-4 py-2 text-xs font-bold text-[#0B1120] transition hover:bg-[#67E8F9]"
                >
                  Contact Developer
                  <ArrowUpRight className="h-3.5 w-3.5" />
                </a>
                <button
                  type="button"
                  onClick={() => {
                    setQuery("");
                    setTier("All");
                  }}
                  className="text-xs font-medium text-[#94A3B8] hover:text-[#F8FAFC]"
                >
                  Clear search
                </button>
              </div>
            </div>
          )}

        {/* Confirmed Not Compatible */}
        {matchedIncompatible.length > 0 && (
          <section className="mt-10 border-t border-white/[0.08] pt-10">
            <h2 className="text-xl font-bold text-[#F8FAFC]">
              {trimmedQuery ? "Confirmed Not Compatible" : "Not Compatible (and Why)"}
            </h2>
            <div className="mt-4 divide-y divide-white/[0.08] border-y border-white/[0.08]">
              {matchedIncompatible.map((item) => (
                <div key={item.name} className="grid gap-3 py-4 lg:grid-cols-12 lg:items-baseline">
                  <div className="lg:col-span-5">
                    <span className="font-mono text-xs font-semibold text-red-400">
                      {item.status}
                    </span>
                    <h3 className="mt-0.5 text-base font-bold text-[#F8FAFC]">{item.name}</h3>
                  </div>
                  <p className="text-sm leading-relaxed text-[#94A3B8] lg:col-span-7">
                    {item.reason}
                  </p>
                </div>
              ))}
            </div>
            <p className="mt-5 text-xs text-[#94A3B8]">
              Need help switching from Zepp Life to Gadgetbridge? Read the{" "}
              <Link href="/docs#switching-apps" className="font-semibold text-[#22D3EE] hover:underline">
                App-Switching and Data-Loss Guide
              </Link>
              .
            </p>
          </section>
        )}
      </main>

      <Footer />
    </div>
  );
}
