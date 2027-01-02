"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { motion } from "motion/react";
import { Search } from "lucide-react";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { FadeIn, InView } from "@/components/MotionPrimitives";
import { WATCH_MATRIX, WatchTier } from "@/lib/data";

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

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return WATCH_MATRIX.filter((w) => {
      if (tier !== "All" && w.tier !== tier) return false;
      if (!q) return true;
      return (
        w.name.toLowerCase().includes(q) ||
        w.brand.toLowerCase().includes(q) ||
        w.companionApp.toLowerCase().includes(q) ||
        w.notes.toLowerCase().includes(q)
      );
    });
  }, [query, tier]);

  return (
    <div className="min-h-screen bg-[#0B1120] text-[#F8FAFC]">
      <Navbar />

      <main className="mx-auto max-w-5xl px-5 py-14">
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
          <div className="relative flex-1 sm:max-w-sm">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#64748B]" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Filter by watch, brand, or app..."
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

        {/* Hairline List */}
        <div className="divide-y divide-white/[0.08]">
          {filtered.map((watch) => (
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
                  <div className="mt-2.5 flex flex-wrap gap-x-5 gap-y-1 font-mono text-xs text-[#94A3B8]">
                    <span>Modes: {watch.modes.join(", ")}</span>
                    <span>Auto-Mute: {watch.autoMute}</span>
                  </div>
                </div>
              </div>
            </InView>
          ))}
        </div>

        {/* Not Compatible */}
        <InView>
          <section className="mt-10 border-t border-white/[0.08] pt-10">
            <h2 className="text-xl font-bold text-[#F8FAFC]">Not Compatible (and Why)</h2>
            <ul className="mt-4 space-y-2.5 text-sm text-[#94A3B8]">
              <li>
                <strong className="text-[#F8FAFC]">Mi Band 1, 1S, and 2:</strong> Cannot show
                multi-line text notifications.
              </li>
              <li>
                <strong className="text-[#F8FAFC]">Redmi Band 1:</strong> Locked software prevents
                custom formatted notifications.
              </li>
              <li>
                <strong className="text-[#F8FAFC]">
                  Apple Watch, Galaxy Watch 4+, Fitbit Charge 6 / Versa 4 / Sense 2:
                </strong>{" "}
                Already include built-in Google Maps or Apple Maps navigation. Wear OS watches can
                still use Wrist Navigator for Waze, OsmAnd, Mappls, or offline GPX routes.
              </li>
            </ul>
            <p className="mt-4 text-xs text-[#94A3B8]">
              Need help switching from Zepp Life to Gadgetbridge? Read the{" "}
              <Link href="/docs#switching-apps" className="font-semibold text-[#22D3EE] hover:underline">
                App-Switching and Data-Loss Guide
              </Link>
              .
            </p>
          </section>
        </InView>
      </main>

      <Footer />
    </div>
  );
}
