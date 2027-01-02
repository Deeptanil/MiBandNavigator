"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { motion } from "motion/react";
import { CheckCircle2, HelpCircle, Search } from "lucide-react";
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

      <main className="mx-auto max-w-6xl px-4 py-12 sm:px-6">
        <FadeIn>
          <div className="max-w-3xl">
            <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
              Watch Compatibility Matrix
            </p>
            <h1 className="mt-2 text-3xl font-extrabold tracking-tight sm:text-4xl">
              Supported Smart Bands & Watches
            </h1>
            <p className="mt-3 text-sm leading-relaxed text-[#94A3B8]">
              Wrist Navigator detects your Bluetooth watch, sizes arrows and spacing to fit your
              screen without scrolling, and hides settings your watch does not support. Devices are
              listed from fullest support to basic 1-Line alerts.
            </p>
          </div>
        </FadeIn>

        {/* Search & Filter */}
        <div className="mt-8 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div className="relative flex-1 sm:max-w-sm">
            <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#64748B]" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search Mi Band, Huawei, Pebble, Fitbit..."
              className="w-full rounded-xl border border-white/10 bg-[#162033] py-2.5 pl-10 pr-4 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:border-[#22D3EE] focus:outline-none"
            />
          </div>

          <div className="flex flex-wrap gap-1.5">
            {TIERS.map((t) => {
              const active = tier === t;
              return (
                <button
                  key={t}
                  type="button"
                  onClick={() => setTier(t)}
                  className={`relative rounded-lg px-3.5 py-2 text-xs font-semibold transition-colors ${
                    active ? "text-[#0B1120]" : "text-[#94A3B8] hover:text-[#F8FAFC]"
                  }`}
                >
                  {active && (
                    <motion.span
                      layoutId="tier-filter-tab"
                      transition={{ type: "spring", stiffness: 420, damping: 32 }}
                      className="absolute inset-0 rounded-lg bg-[#22D3EE]"
                    />
                  )}
                  <span className="relative z-10">{t}</span>
                </button>
              );
            })}
          </div>
        </div>

        {/* Cards Grid */}
        <div className="mt-8 grid gap-4 md:grid-cols-2">
          {filtered.map((watch, idx) => (
            <InView key={watch.name} delay={Math.min(idx * 0.03, 0.25)}>
              <div className="flex h-full flex-col justify-between rounded-2xl border border-white/[0.06] bg-[#162033] p-5">
                <div>
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <span className="text-[11px] font-semibold uppercase tracking-wider text-[#64748B]">
                        {watch.brand}
                      </span>
                      <h2 className="mt-0.5 text-lg font-bold text-[#F8FAFC]">{watch.name}</h2>
                    </div>
                    <div className="flex items-center gap-3 text-xs font-semibold">
                      {watch.tested ? (
                        <span className="inline-flex items-center gap-1 text-[#10B981]">
                          <CheckCircle2 className="h-3.5 w-3.5" /> Tested
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 text-[#94A3B8]">
                          <HelpCircle className="h-3.5 w-3.5" /> Untested
                        </span>
                      )}
                      <span className={`font-bold ${TIER_TEXT[watch.tier]}`}>
                        {watch.tier}
                      </span>
                    </div>
                  </div>

                  <div className="mt-4 grid grid-cols-2 gap-2 rounded-xl border border-white/[0.06] bg-[#0B1120] p-3 text-xs">
                    <div>
                      <span className="block text-[10px] uppercase text-[#64748B]">Display</span>
                      <span className="font-mono text-[#F8FAFC]">{watch.screen}</span>
                    </div>
                    <div>
                      <span className="block text-[10px] uppercase text-[#64748B]">Auto-Mute</span>
                      <span className="text-[#F8FAFC]">{watch.autoMute}</span>
                    </div>
                    <div className="col-span-2">
                      <span className="block text-[10px] uppercase text-[#64748B]">
                        Companion App
                      </span>
                      <span className="text-[#CBD5E1]">{watch.companionApp}</span>
                    </div>
                  </div>

                  <p className="mt-3 text-xs font-medium text-[#22D3EE]">
                    Modes: {watch.modes.join(" · ")}
                  </p>

                  <p className="mt-2 text-xs leading-relaxed text-[#94A3B8]">{watch.notes}</p>
                </div>
              </div>
            </InView>
          ))}
        </div>

        <InView>
          <div className="mt-12 rounded-2xl border border-white/[0.06] bg-[#162033] p-6">
            <h2 className="text-lg font-bold text-[#F8FAFC]">Not Compatible (and Why)</h2>
            <ul className="mt-3 space-y-2 text-sm text-[#94A3B8]">
              <li>
                <strong className="text-[#F8FAFC]">Mi Band 1 / 1S / 2:</strong> Cannot display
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
                App-Switching & Data-Loss Guide
              </Link>
              .
            </p>
          </div>
        </InView>
      </main>

      <Footer />
    </div>
  );
}
