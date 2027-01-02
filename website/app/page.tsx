import Link from "next/link";
import {
  Activity,
  ArrowRight,
  BellRing,
  Cpu,
  Download,
  Eye,
  Lock,
  MapPin,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Watch,
} from "lucide-react";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { WatchPreviewSimulator } from "@/components/WatchPreviewSimulator";
import {
  APK_DOWNLOAD_URL,
  APP_VERSION,
  GITHUB_URL,
  MIBAND4_FONT_URL,
  MIBAND5_FONT_URL,
  RELEASES_URL,
  ZEPPOS_ZAB_URL,
} from "@/lib/data";

const UNIQUE_FEATURES = [
  {
    icon: Eye,
    title: "96×96 Pixel Tiles & Adaptive Arrows",
    desc: "Choose 1-Line, Classic ASCII, Solid Arrow, 4×4 Pixel Tiles (.ft font on Mi Band 5), 256×256 Image Alerts, or Companion Watch Apps.",
  },
  {
    icon: Watch,
    title: "Auto-Detects 25+ Watch Families",
    desc: "Detects your connected Bluetooth watch, scales arrow height and line width so nothing scrolls off-screen, and hides unsupported toggles.",
  },
  {
    icon: BellRing,
    title: "Tiered Vibration & Auto-Mute",
    desc: "Silences routine distance countdowns (0x) via Gadgetbridge, keeps WhatsApp/calls vibrating normally (4x), and pulses stronger <= 50m.",
  },
  {
    icon: Lock,
    title: "100% Offline & Privacy-First",
    desc: "Reads notifications locally via Android NotificationListenerService. Zero ads, zero analytics, zero accounts, and zero cloud servers.",
  },
  {
    icon: MapPin,
    title: "8+ Map Apps, 8 Languages & GPX",
    desc: "Works with Google Maps, Waze, OsmAnd, Organic Maps, Mappls, HERE WeGo, Sygic, and TomTom — plus offline .gpx routes and voice prompts.",
  },
  {
    icon: Activity,
    title: "Lane Guidance, Hazards & Home Widget",
    desc: "1-line lane arrows, highway exit tags, speed camera / toll alerts, Quick Settings tiles, Auto-Resume on bike BT, and zero-battery widget.",
  },
];

const MAP_APPS = [
  "Google Maps",
  "Waze",
  "OsmAnd",
  "Organic Maps",
  "Mappls (MapmyIndia)",
  "HERE WeGo",
  "Sygic",
  "TomTom GO",
  "Magic Earth",
  "Offline .GPX",
];

export default function HomePage() {
  return (
    <div className="min-h-screen bg-[#0B1120] text-[#F8FAFC]">
      <Navbar />

      <main>
        {/* Hero */}
        <section className="relative overflow-hidden border-b border-white/[0.06]">
          <div className="pointer-events-none absolute inset-0 bg-[radial-gradient(ellipse_at_top,_rgba(34,211,238,0.14),_transparent_60%)]" />
          <div className="relative mx-auto grid max-w-6xl gap-10 px-4 py-14 sm:px-6 lg:grid-cols-12 lg:items-center lg:py-20">
            <div className="lg:col-span-6">
              <div className="inline-flex items-center gap-2 rounded-full border border-[#22D3EE]/35 bg-[#162033] px-3.5 py-1.5 text-xs font-semibold text-[#22D3EE]">
                <Sparkles className="h-3.5 w-3.5" />
                v{APP_VERSION} • Open Source • Zero Tracking
              </div>

              <h1 className="mt-5 text-4xl font-extrabold tracking-tight text-[#F8FAFC] sm:text-5xl">
                Turn-by-Turn Google Maps on{" "}
                <span className="text-[#22D3EE]">Any Smart Band</span>
              </h1>

              <p className="mt-5 text-base leading-relaxed text-[#94A3B8] sm:text-lg">
                Stop pulling out your phone while riding.{" "}
                <strong className="text-[#F8FAFC]">Wrist Navigator</strong> mirrors live turn arrows,
                distances, lane guidance, roundabout exits, and speed camera alerts from{" "}
                <strong className="text-[#F8FAFC]">Google Maps, Waze, OsmAnd, and Mappls</strong>{" "}
                directly to Mi Band 3–10, Amazfit, Huawei Watch Fit, Redmi, Pebble, PineTime, and Fitbit.
              </p>

              <div className="mt-7 flex flex-wrap gap-3">
                <a
                  href={APK_DOWNLOAD_URL}
                  className="inline-flex items-center gap-2 rounded-xl bg-[#22D3EE] px-5 py-3 text-sm font-bold text-[#0B1120] shadow-lg shadow-cyan-500/20 transition hover:bg-[#67E8F9]"
                >
                  <Download className="h-4 w-4" />
                  Download APK (v{APP_VERSION})
                </a>
                <Link
                  href="/watches"
                  className="inline-flex items-center gap-2 rounded-xl border border-white/10 bg-[#162033] px-5 py-3 text-sm font-semibold text-[#F8FAFC] transition hover:border-[#22D3EE]/50"
                >
                  Check Watch Compatibility
                  <ArrowRight className="h-4 w-4 text-[#22D3EE]" />
                </Link>
              </div>

              <div className="mt-6 flex flex-wrap items-center gap-x-6 gap-y-2 text-xs text-[#94A3B8]">
                <span className="inline-flex items-center gap-1.5">
                  <ShieldCheck className="h-4 w-4 text-[#10B981]" />
                  100% Offline & Ad-Free
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <Smartphone className="h-4 w-4 text-[#22D3EE]" />
                  Android 8.0+
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <Cpu className="h-4 w-4 text-[#22D3EE]" />
                  No Root Required
                </span>
              </div>
            </div>

            <div className="lg:col-span-6">
              <WatchPreviewSimulator />
            </div>
          </div>
        </section>

        {/* Supported Nav Apps Strip */}
        <section className="border-b border-white/[0.06] bg-[#0E1628] py-5">
          <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-center gap-2 px-4 sm:px-6">
            <span className="mr-2 text-xs font-bold uppercase tracking-wider text-[#64748B]">
              Works with:
            </span>
            {MAP_APPS.map((app) => (
              <span
                key={app}
                className="rounded-lg border border-white/[0.06] bg-[#162033] px-3 py-1 text-xs font-medium text-[#CBD5E1]"
              >
                {app}
              </span>
            ))}
          </div>
        </section>

        {/* What Makes It Unique */}
        <section className="mx-auto max-w-6xl px-4 py-16 sm:px-6">
          <div className="max-w-2xl">
            <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
              Why Wrist Navigator
            </p>
            <h2 className="mt-2 text-3xl font-extrabold tracking-tight text-[#F8FAFC]">
              Built for riders, walkers, and budget wearables
            </h2>
            <p className="mt-3 text-sm leading-relaxed text-[#94A3B8]">
              Most notification-mirroring apps dump raw multi-paragraph Maps text onto a tiny band
              screen and buzz your wrist every 10 seconds. Wrist Navigator parses the exact maneuver
              and formats it for glanceable, zero-scroll riding.
            </p>
          </div>

          <div className="mt-10 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {UNIQUE_FEATURES.map((feat) => {
              const Icon = feat.icon;
              return (
                <div
                  key={feat.title}
                  className="rounded-2xl border border-white/[0.06] bg-[#162033] p-6 transition hover:border-[#22D3EE]/35"
                >
                  <div className="flex h-10 w-10 items-center justify-center rounded-xl border border-[#22D3EE]/25 bg-[#0B1120] text-[#22D3EE]">
                    <Icon className="h-5 w-5" />
                  </div>
                  <h3 className="mt-4 text-base font-bold text-[#F8FAFC]">{feat.title}</h3>
                  <p className="mt-2 text-sm leading-relaxed text-[#94A3B8]">{feat.desc}</p>
                </div>
              );
            })}
          </div>
        </section>

        {/* Real Screenshots / Demo */}
        <section className="border-y border-white/[0.06] bg-[#0E1628] py-16">
          <div className="mx-auto max-w-6xl px-4 sm:px-6">
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
              <div>
                <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
                  Real Hardware Showcase
                </p>
                <h2 className="mt-2 text-3xl font-extrabold tracking-tight text-[#F8FAFC]">
                  See it on a real Mi Band 5 & Android phone
                </h2>
              </div>
              <Link
                href="/docs"
                className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#22D3EE] hover:underline"
              >
                Read the Setup Guide <ArrowRight className="h-4 w-4" />
              </Link>
            </div>

            <div className="mt-8 grid gap-6 md:grid-cols-2">
              <div className="overflow-hidden rounded-2xl border border-white/[0.06] bg-[#162033] p-4">
                <img
                  src="/media/demo-band.webp"
                  alt="Wrist Navigator running Pixel Tiles turn-by-turn navigation on a Xiaomi Mi Band 5"
                  className="mx-auto max-h-[460px] w-auto rounded-xl object-contain"
                />
                <p className="mt-4 text-center text-sm font-semibold text-[#F8FAFC]">
                  Mi Band 5 — 96×96 Pixel Tiles Mode
                </p>
                <p className="mt-1 text-center text-xs text-[#94A3B8]">
                  Crisp turn arrows, distance, ETA, and road name centered with zero scrolling.
                </p>
              </div>

              <div className="overflow-hidden rounded-2xl border border-white/[0.06] bg-[#162033] p-4">
                <img
                  src="/media/demo.webp"
                  alt="Wrist Navigator Android app interface with live watch preview simulator and settings"
                  className="mx-auto max-h-[460px] w-auto rounded-xl object-contain"
                />
                <p className="mt-4 text-center text-sm font-semibold text-[#F8FAFC]">
                  OLED Dark UI & Live Preview Bench
                </p>
                <p className="mt-1 text-center text-xs text-[#94A3B8]">
                  Auto-detects your watch, simulates exact screen geometry, and fires 1-tap test alerts.
                </p>
              </div>
            </div>
          </div>
        </section>

        {/* Downloads Hub */}
        <section id="downloads" className="mx-auto max-w-6xl px-4 py-16 sm:px-6">
          <div className="rounded-3xl border border-[#22D3EE]/25 bg-[#162033] p-6 sm:p-10">
            <div className="grid gap-8 lg:grid-cols-12 lg:items-center">
              <div className="lg:col-span-7">
                <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
                  Direct Downloads
                </p>
                <h2 className="mt-2 text-3xl font-extrabold text-[#F8FAFC]">
                  Get Wrist Navigator & Companion Assets
                </h2>
                <p className="mt-3 text-sm leading-relaxed text-[#94A3B8]">
                  All builds are compiled and signed directly by GitHub Actions from open source.
                  Existing MiBand Navigator users can install the APK directly over their current
                  install without losing settings.
                </p>

                <div className="mt-6 flex flex-wrap gap-3">
                  <a
                    href={APK_DOWNLOAD_URL}
                    className="inline-flex items-center gap-2 rounded-xl bg-[#22D3EE] px-5 py-3 text-sm font-bold text-[#0B1120] transition hover:bg-[#67E8F9]"
                  >
                    <Download className="h-4 w-4" />
                    app-release.apk (v{APP_VERSION})
                  </a>
                  <a
                    href={RELEASES_URL}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-2 rounded-xl border border-white/10 bg-[#0B1120] px-5 py-3 text-sm font-semibold text-[#F8FAFC] hover:border-white/25"
                  >
                    All Releases & Watchapps
                  </a>
                </div>
              </div>

              <div className="space-y-3 lg:col-span-5">
                <a
                  href={MIBAND5_FONT_URL}
                  className="flex items-center justify-between rounded-xl border border-white/[0.06] bg-[#0B1120] px-4 py-3 text-sm transition hover:border-[#22D3EE]/50"
                >
                  <div>
                    <p className="font-semibold text-[#F8FAFC]">MiBand5_Tiles_v7.ft</p>
                    <p className="text-xs text-[#94A3B8]">96×96 Pixel Tiles font (Mi Band 5 only)</p>
                  </div>
                  <Download className="h-4 w-4 text-[#22D3EE]" />
                </a>

                <a
                  href={MIBAND4_FONT_URL}
                  className="flex items-center justify-between rounded-xl border border-white/[0.06] bg-[#0B1120] px-4 py-3 text-sm transition hover:border-[#22D3EE]/50"
                >
                  <div>
                    <p className="font-semibold text-[#F8FAFC]">MiBand4_Tiles_3x3_UNTESTED.ft</p>
                    <p className="text-xs text-[#94A3B8]">Experimental 3×3 tile font for Mi Band 4</p>
                  </div>
                  <Download className="h-4 w-4 text-[#22D3EE]" />
                </a>

                <a
                  href={ZEPPOS_ZAB_URL}
                  className="flex items-center justify-between rounded-xl border border-white/[0.06] bg-[#0B1120] px-4 py-3 text-sm transition hover:border-[#22D3EE]/50"
                >
                  <div>
                    <p className="font-semibold text-[#F8FAFC]">zepp-os-miniapp-untested.zab</p>
                    <p className="text-xs text-[#94A3B8]">Zepp OS Mini-App for Amazfit & Mi Band 7</p>
                  </div>
                  <Download className="h-4 w-4 text-[#22D3EE]" />
                </a>
              </div>
            </div>
          </div>
        </section>
      </main>

      <Footer />
    </div>
  );
}
