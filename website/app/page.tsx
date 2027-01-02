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
  Watch,
} from "lucide-react";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { FadeIn, InView } from "@/components/MotionPrimitives";
import {
  APK_DOWNLOAD_URL,
  APP_VERSION,
  MIBAND4_FONT_URL,
  MIBAND5_FONT_URL,
  RELEASES_URL,
  ZEPPOS_ZAB_URL,
} from "@/lib/data";

const UNIQUE_FEATURES = [
  {
    icon: Eye,
    title: "Sharp Arrows on Any Screen",
    desc: "Choose 1-Line, Classic text, Solid Arrow, 96×96 Pixel Tiles for Mi Band 5, Picture Alerts, or Companion Watch Apps.",
  },
  {
    icon: Watch,
    title: "Auto-Detects 25+ Watch Families",
    desc: "Finds your connected Bluetooth watch, sizes the arrows so nothing scrolls off screen, and hides settings your watch does not support.",
  },
  {
    icon: BellRing,
    title: "Quiet Straightaways, Clear Turns",
    desc: "Keeps routine distance updates silent via Gadgetbridge, leaves WhatsApp and calls vibrating normally, and pulses stronger right before a turn.",
  },
  {
    icon: Lock,
    title: "100% Offline and Private",
    desc: "Reads your active navigation alert directly on your phone. Zero ads, zero tracking, zero accounts, and zero cloud servers.",
  },
  {
    icon: MapPin,
    title: "8+ Map Apps, 8 Languages & GPX",
    desc: "Works with Google Maps, Waze, OsmAnd, Organic Maps, Mappls, HERE WeGo, Sygic, and TomTom, plus offline GPX routes and voice prompts.",
  },
  {
    icon: Activity,
    title: "Lane Guidance, Hazards & Widget",
    desc: "Single-line lane arrows, highway exit tags, speed camera alerts, Quick Settings toggles, auto-resume on bike Bluetooth, and a simple home widget.",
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
  "Offline GPX",
];

export default function HomePage() {
  return (
    <div className="min-h-screen bg-[#0B1120] text-[#F8FAFC]">
      <Navbar />

      <main>
        {/* Hero */}
        <section className="border-b border-white/[0.06]">
          <div className="mx-auto grid max-w-6xl gap-12 px-4 py-14 sm:px-6 lg:grid-cols-12 lg:items-center lg:py-20">
            <div className="lg:col-span-6">
              <FadeIn>
                <p className="font-mono text-xs font-medium tracking-wide text-[#22D3EE]">
                  v{APP_VERSION} · Open Source · Zero Tracking
                </p>

                <h1 className="mt-4 text-4xl font-extrabold tracking-tight text-[#F8FAFC] sm:text-5xl">
                  Turn-by-Turn Google Maps on{" "}
                  <span className="text-[#22D3EE]">Any Smart Band</span>
                </h1>

                <p className="mt-5 text-base leading-relaxed text-[#94A3B8] sm:text-lg">
                  Stop pulling out your phone while riding.{" "}
                  <strong className="text-[#F8FAFC]">Wrist Navigator</strong> sends live turn arrows,
                  distances, lane guidance, roundabout exits, and speed camera alerts from{" "}
                  <strong className="text-[#F8FAFC]">Google Maps, Waze, OsmAnd, and Mappls</strong>{" "}
                  straight to Mi Band 3 to 10, Amazfit, Huawei Watch Fit, Redmi, Pebble, PineTime, and Fitbit.
                </p>

                <div className="mt-7 flex flex-wrap gap-3">
                  <a
                    href={APK_DOWNLOAD_URL}
                    className="inline-flex items-center gap-2 rounded-xl bg-[#22D3EE] px-5 py-3 text-sm font-bold text-[#0B1120] transition hover:bg-[#67E8F9]"
                  >
                    <Download className="h-4 w-4" />
                    Download APK (v{APP_VERSION})
                  </a>
                  <Link
                    href="/watches"
                    className="inline-flex items-center gap-2 rounded-xl border border-white/10 bg-[#162033] px-5 py-3 text-sm font-semibold text-[#F8FAFC] transition hover:border-white/25"
                  >
                    Check Watch Compatibility
                    <ArrowRight className="h-4 w-4 text-[#22D3EE]" />
                  </Link>
                </div>

                <div className="mt-7 flex flex-wrap items-center gap-x-6 gap-y-2 text-xs text-[#94A3B8]">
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
              </FadeIn>
            </div>

            <div className="lg:col-span-6">
              <FadeIn delay={0.1}>
                <div className="overflow-hidden rounded-2xl border border-white/[0.06] bg-[#162033] p-4">
                  <img
                    src="/media/demo-band.webp"
                    alt="Wrist Navigator running Pixel Tiles turn-by-turn navigation on a Xiaomi Mi Band 5 on wrist"
                    className="mx-auto max-h-[480px] w-auto rounded-xl object-contain"
                  />
                  <p className="mt-3 text-center text-xs font-medium text-[#94A3B8]">
                    Real Mi Band 5 on wrist · 96×96 Pixel Tiles mode
                  </p>
                </div>
              </FadeIn>
            </div>
          </div>
        </section>

        {/* Supported Nav Apps Strip */}
        <section className="border-b border-white/[0.06] bg-[#0D1424] py-4">
          <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-center gap-x-4 gap-y-1.5 px-4 text-xs text-[#94A3B8] sm:px-6">
            <span className="font-semibold uppercase tracking-wider text-[#64748B]">
              Works with:
            </span>
            {MAP_APPS.map((app, i) => (
              <span key={app} className="inline-flex items-center gap-4">
                <span className="text-[#CBD5E1]">{app}</span>
                {i < MAP_APPS.length - 1 && <span className="text-[#334155]">·</span>}
              </span>
            ))}
          </div>
        </section>

        {/* What Makes It Unique */}
        <section className="mx-auto max-w-6xl px-4 py-16 sm:px-6">
          <InView>
            <div className="max-w-2xl">
              <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
                Why Wrist Navigator
              </p>
              <h2 className="mt-2 text-3xl font-extrabold tracking-tight text-[#F8FAFC]">
                Built for riders, walkers, and everyday bands
              </h2>
              <p className="mt-3 text-sm leading-relaxed text-[#94A3B8]">
                Standard phone notifications dump long sentences onto a tiny watch screen and buzz
                every few seconds. Wrist Navigator reads the exact next turn and formats a clean,
                centered card you can read in a fraction of a second without scrolling.
              </p>
            </div>
          </InView>

          <div className="mt-10 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {UNIQUE_FEATURES.map((feat, idx) => {
              const Icon = feat.icon;
              return (
                <InView key={feat.title} delay={idx * 0.05}>
                  <div className="h-full rounded-2xl border border-white/[0.06] bg-[#162033] p-6 transition hover:border-white/15">
                    <div className="flex h-10 w-10 items-center justify-center rounded-xl border border-white/[0.06] bg-[#0B1120] text-[#22D3EE]">
                      <Icon className="h-5 w-5" />
                    </div>
                    <h3 className="mt-4 text-base font-bold text-[#F8FAFC]">{feat.title}</h3>
                    <p className="mt-2 text-sm leading-relaxed text-[#94A3B8]">{feat.desc}</p>
                  </div>
                </InView>
              );
            })}
          </div>
        </section>

        {/* Real Screenshots / Demo */}
        <section className="border-y border-white/[0.06] bg-[#0D1424] py-16">
          <div className="mx-auto max-w-6xl px-4 sm:px-6">
            <InView>
              <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
                <div>
                  <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
                    Real Hardware Showcase
                  </p>
                  <h2 className="mt-2 text-3xl font-extrabold tracking-tight text-[#F8FAFC]">
                    See it on a real Mi Band 5 and Android phone
                  </h2>
                </div>
                <Link
                  href="/docs"
                  className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#22D3EE] hover:underline"
                >
                  Read the Setup Guide <ArrowRight className="h-4 w-4" />
                </Link>
              </div>
            </InView>

            <div className="mt-8 grid gap-6 md:grid-cols-2 md:items-center">
              <InView delay={0.05}>
                <div className="space-y-4">
                  <div className="rounded-2xl border border-white/[0.06] bg-[#162033] p-5">
                    <p className="font-mono text-xs font-bold text-[#22D3EE]">01</p>
                    <h3 className="mt-1 text-base font-bold text-[#F8FAFC]">Start navigation on your phone</h3>
                    <p className="mt-1 text-sm text-[#94A3B8]">
                      Open Google Maps, Waze, OsmAnd, Mappls, or load an offline GPX route as usual.
                    </p>
                  </div>
                  <div className="rounded-2xl border border-white/[0.06] bg-[#162033] p-5">
                    <p className="font-mono text-xs font-bold text-[#22D3EE]">02</p>
                    <h3 className="mt-1 text-base font-bold text-[#F8FAFC]">Automatic sizing for your watch</h3>
                    <p className="mt-1 text-sm text-[#94A3B8]">
                      Wrist Navigator detects your Bluetooth watch, formats centered arrows, and hides unsupported settings.
                    </p>
                  </div>
                  <div className="rounded-2xl border border-white/[0.06] bg-[#162033] p-5">
                    <p className="font-mono text-xs font-bold text-[#22D3EE]">03</p>
                    <h3 className="mt-1 text-base font-bold text-[#F8FAFC]">Glanceable turns without buzzing fatigue</h3>
                    <p className="mt-1 text-sm text-[#94A3B8]">
                      Routine distance updates stay quiet via Gadgetbridge while upcoming turns vibrate clearly.
                    </p>
                  </div>
                </div>
              </InView>

              <InView delay={0.1}>
                <div className="overflow-hidden rounded-2xl border border-white/[0.06] bg-[#162033] p-4">
                  <img
                    src="/media/demo.webp"
                    alt="Wrist Navigator Android app interface with live watch preview simulator and settings"
                    className="mx-auto max-h-[460px] w-auto rounded-xl object-contain"
                  />
                  <p className="mt-4 text-center text-sm font-semibold text-[#F8FAFC]">
                    Android App & Test Bench
                  </p>
                  <p className="mt-1 text-center text-xs text-[#94A3B8]">
                    Auto-detects your watch, simulates exact screen sizing, and sends 1-tap test alerts.
                  </p>
                </div>
              </InView>
            </div>
          </div>
        </section>

        {/* Downloads Hub */}
        <section id="downloads" className="mx-auto max-w-6xl px-4 py-16 sm:px-6">
          <InView>
            <div className="rounded-3xl border border-white/[0.08] bg-[#162033] p-6 sm:p-10">
              <div className="grid gap-8 lg:grid-cols-12 lg:items-center">
                <div className="lg:col-span-7">
                  <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
                    Direct Downloads
                  </p>
                  <h2 className="mt-2 text-3xl font-extrabold text-[#F8FAFC]">
                    Get Wrist Navigator and Watch Files
                  </h2>
                  <p className="mt-3 text-sm leading-relaxed text-[#94A3B8]">
                    Every build is compiled and signed directly from our public GitHub repository.
                    Existing MiBand Navigator users can install the new APK right over their current
                    app without losing any settings.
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
                      className="inline-flex items-center gap-2 rounded-xl border border-white/10 bg-[#0B1120] px-5 py-3 text-sm font-semibold text-[#F8FAFC] transition hover:border-white/25"
                    >
                      All Releases & Watch Apps
                    </a>
                  </div>
                </div>

                <div className="space-y-3 lg:col-span-5">
                  <a
                    href={MIBAND5_FONT_URL}
                    className="flex items-center justify-between rounded-xl border border-white/[0.06] bg-[#0B1120] px-4 py-3 text-sm transition hover:border-white/20"
                  >
                    <div>
                      <p className="font-semibold text-[#F8FAFC]">MiBand5_Tiles_v7.ft</p>
                      <p className="text-xs text-[#94A3B8]">Sharp 96×96 icon font (Mi Band 5 only)</p>
                    </div>
                    <Download className="h-4 w-4 text-[#22D3EE]" />
                  </a>

                  <a
                    href={MIBAND4_FONT_URL}
                    className="flex items-center justify-between rounded-xl border border-white/[0.06] bg-[#0B1120] px-4 py-3 text-sm transition hover:border-white/20"
                  >
                    <div>
                      <p className="font-semibold text-[#F8FAFC]">MiBand4_Tiles_3x3_UNTESTED.ft</p>
                      <p className="text-xs text-[#94A3B8]">Experimental icon font for Mi Band 4</p>
                    </div>
                    <Download className="h-4 w-4 text-[#22D3EE]" />
                  </a>

                  <a
                    href={ZEPPOS_ZAB_URL}
                    className="flex items-center justify-between rounded-xl border border-white/[0.06] bg-[#0B1120] px-4 py-3 text-sm transition hover:border-white/20"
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
          </InView>
        </section>
      </main>

      <Footer />
    </div>
  );
}
