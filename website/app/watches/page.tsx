"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { CheckCircle2, HelpCircle, Search } from "lucide-react";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { WATCH_MATRIX, WatchTier } from "@/lib/data";

const TIERS: ("All" | WatchTier)[] = ["All", "Full", "High", "Good", "Basic"];

const TIER_BADGE: Record<WatchTier, string> = {
  Full: "border-[#10B981]/40 bg-[#10B981]/15 text-[#10B981]",
  High: "border-[#22D3EE]/40 bg-[#22D3EE]/15 text-[#22D3EE]",
  Good: "border-sky-400/35 bg-sky-400/10 text-sky-300",
  Basic: "border-amber-400/35 bg-amber-400/10 text-amber-300",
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
        <div className="max-w-3xl">
          <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
            Watch Compatibility Matrix
          </p>
          <h1 className="mt-2 text-3xl font-extrabold tracking-tight sm:text-4xl">
            Supported Smart Bands & Watches
          </h1>
          <p className="mt-3 text-sm leading-relaxed text-[#94A3B8]">
            Wrist Navigator auto-detects your Bluetooth watch, scales arrow lines and centering to
            your display resolution, and hides unsupported settings automatically. Devices are
            ordered from highest compatibility to basic 1-line mirroring.
          </p>
        </div>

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
            {TIERS.map((t) => (
              <button
                key={t}
                type="button"
                onClick={() => setTier(t)}
                className={`rounded-lg px-3.5 py-2 text-xs font-semibold transition ${
                  tier === t
                    ? "bg-[#22D3EE] text-[#0B1120]"
                    : "border border-white/10 bg-[#162033] text-[#94A3B8] hover:text-[#F8FAFC]"
                }`}
              >
                {t}
              </button>
            ))}
          </div>
        </div>

        {/* Cards Grid */}
        <div className="mt-8 grid gap-4 md:grid-cols-2">
          {filtered.map((watch) => (
            <div
              key={watch.name}
              className="flex flex-col justify-between rounded-2xl border border-white/[0.06] bg-[#162033] p-5"
            >
              <div>
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <span className="text-[11px] font-semibold uppercase tracking-wider text-[#64748B]">
                      {watch.brand}
                    </span>
                    <h2 className="mt-0.5 text-lg font-bold text-[#F8FAFC]">{watch.name}</h2>
                  </div>
                  <div className="flex items-center gap-2">
                    {watch.tested ? (
                      <span className="inline-flex items-center gap-1 rounded-full border border-[#10B981]/35 bg-[#10B981]/10 px-2.5 py-0.5 text-[11px] font-semibold text-[#10B981]">
                        <CheckCircle2 className="h-3 w-3" /> Tested
                      </span>
                    ) : (
                      <span className="inline-flex items-center gap-1 rounded-full border border-white/10 bg-[#0B1120] px-2.5 py-0.5 text-[11px] font-medium text-[#94A3B8]">
                        <HelpCircle className="h-3 w-3" /> Community / Untested
                      </span>
                    )}
                    <span
                      className={`rounded-full border px-2.5 py-0.5 text-[11px] font-bold ${TIER_BADGE[watch.tier]}`}
                    >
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

                <div className="mt-3 flex flex-wrap gap-1.5">
                  {watch.modes.map((m) => (
                    <span
                      key={m}
                      className="rounded-md border border-[#22D3EE]/25 bg-[#22D3EE]/10 px-2 py-0.5 text-[11px] font-medium text-[#22D3EE]"
                    >
                      {m}
                    </span>
                  ))}
                </div>

                <p className="mt-3 text-xs leading-relaxed text-[#94A3B8]">{watch.notes}</p>
              </div>
            </div>
          ))}
        </div>

        <div className="mt-12 rounded-2xl border border-white/[0.06] bg-[#162033] p-6">
          <h2 className="text-lg font-bold text-[#F8FAFC]">Not Compatible (and Why)</h2>
          <ul className="mt-3 space-y-2 text-sm text-[#94A3B8]">
            <li>
              <strong className="text-[#F8FAFC]">Mi Band 1 / 1S / 2:</strong> No multi-line text
              notification display (LEDs / tiny icon-only screen).
            </li>
            <li>
              <strong className="text-[#F8FAFC]">Redmi Band 1:</strong> Closed firmware protocol
              with restricted notification formatting.
            </li>
            <li>
              <strong className="text-[#F8FAFC]">
                Apple Watch, Galaxy Watch 4+, Fitbit Charge 6 / Versa 4 / Sense 2:
              </strong>{" "}
              Already include native Google Maps / Apple Maps turn-by-turn apps (though Wear OS
              users can still use Wrist Navigator for Waze, OsmAnd, Mappls, or GPX).
            </li>
          </ul>
          <p className="mt-4 text-xs text-[#94A3B8]">
            Need help pairing or switching from Zepp Life to Gadgetbridge? Read the{" "}
            <Link href="/docs#switching-apps" className="font-semibold text-[#22D3EE] hover:underline">
              App-Switching & Data-Loss Guide
            </Link>
            .
          </p>
        </div>
      </main>

      <Footer />
    </div>
  );
}
