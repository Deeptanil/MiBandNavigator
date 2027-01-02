import Link from "next/link";
import { ArrowRight, ArrowUpRight, Download } from "lucide-react";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { FadeIn, InView } from "@/components/MotionPrimitives";
import {
  APK_DOWNLOAD_URL,
  APP_VERSION,
  GITHUB_URL,
  MIBAND4_FONT_URL,
  MIBAND5_FONT_URL,
  RELEASES_URL,
  ZEPPOS_ZAB_URL,
} from "@/lib/data";

const HIGHLIGHTS = [
  {
    title: "Real turn arrows instead of walls of text",
    detail:
      "Standard watch notifications wrap long Google Maps sentences across tiny screens. Wrist Navigator extracts the next turn, distance, exit number, and road name into a centered, single-screen card you can read at a glance.",
  },
  {
    title: "Quiet on straight roads, clear before turns",
    detail:
      "When paired with Gadgetbridge on supported Mi Bands, routine distance countdowns stay silent while normal messages like WhatsApp keep buzzing. Vibration ramps up only when a turn is close.",
  },
  {
    title: "Sized automatically for your watch",
    detail:
      "Detects your connected Bluetooth band and adjusts arrow height, text width, and spacing for tiny monochrome trackers up to wide AMOLED watches, hiding any toggle your watch does not support.",
  },
  {
    title: "Runs completely offline on your phone",
    detail:
      "Reads active turn alerts locally with zero accounts, zero analytics, and zero ads. Internet access is only used when checking GitHub for a newer release.",
  },
];

const DOWNLOAD_FILES = [
  {
    file: "Wrist Navigator (Latest Release)",
    target: `Android 8.0+ (v${APP_VERSION})`,
    desc: "Main Android app. Installs cleanly over older MiBand Navigator versions.",
    href: APK_DOWNLOAD_URL,
    primary: true,
  },
  {
    file: "MiBand5_Tiles_v7.ft",
    target: "Mi Band 5 only",
    desc: "Optional custom font that unlocks sharp 96×96 pixel-art arrows and roundabout exit numbers.",
    href: MIBAND5_FONT_URL,
    primary: false,
  },
  {
    file: "MiBand4_Tiles_3x3_UNTESTED.ft",
    target: "Mi Band 4 (experimental)",
    desc: "Community-untested 3×3 arrow font for Mi Band 4.",
    href: MIBAND4_FONT_URL,
    primary: false,
  },
  {
    file: "zepp-os-miniapp-untested.zab",
    target: "Amazfit & Mi Band 7 (Zepp OS)",
    desc: "Optional companion mini-app for vector arrows on Zepp OS watches.",
    href: ZEPPOS_ZAB_URL,
    primary: false,
  },
];

export default function HomePage() {
  return (
    <div className="min-h-screen bg-[#0B1120] text-[#F8FAFC]">
      <Navbar />

      <main className="mx-auto max-w-5xl px-4 sm:px-6 lg:px-8 xl:max-w-6xl 2xl:max-w-7xl">
        {/* Hero */}
        <section className="grid gap-10 border-b border-white/[0.08] py-10 sm:gap-12 sm:py-14 lg:grid-cols-12 lg:items-center lg:py-20 xl:py-24">
          <div className="lg:col-span-7">
            <FadeIn>
              <p className="font-mono text-xs text-[#94A3B8]">
                v{APP_VERSION} / Android / Open source
              </p>

              <h1 className="mt-4 text-3xl font-bold leading-[1.08] tracking-[-0.03em] text-[#F8FAFC] sm:text-4xl lg:text-5xl xl:text-[54px]">
                Google Maps on your wrist, without buying a new watch.
              </h1>

              <p className="mt-5 max-w-xl text-base leading-relaxed text-[#94A3B8]">
                Wrist Navigator sends clear turn arrows, distances, lane guidance, and hazard alerts
                from Google Maps, Waze, OsmAnd, and Mappls straight to Mi Band, Amazfit, Huawei,
                Redmi, Pebble, PineTime, and Fitbit.
              </p>

              <div className="mt-8 flex flex-wrap items-center gap-4">
                <a
                  href={APK_DOWNLOAD_URL}
                  className="inline-flex items-center gap-2 rounded-md bg-[#22D3EE] px-5 py-2.5 text-sm font-bold text-[#0B1120] transition hover:bg-[#67E8F9]"
                >
                  <Download className="h-4 w-4" />
                  Download APK
                </a>
                <Link
                  href="/watches"
                  className="inline-flex items-center gap-1.5 text-sm font-medium text-[#CBD5E1] transition hover:text-[#22D3EE]"
                >
                  Check if your watch works
                  <ArrowRight className="h-4 w-4" />
                </Link>
              </div>

              <dl className="mt-10 grid grid-cols-3 gap-3 border-t border-white/[0.08] pt-6 sm:gap-6">
                <div>
                  <dt className="text-[11px] text-[#64748B] sm:text-xs">Watches</dt>
                  <dd className="mt-1 font-mono text-xs font-semibold text-[#F8FAFC] sm:text-sm">25+ families</dd>
                </div>
                <div>
                  <dt className="text-[11px] text-[#64748B] sm:text-xs">Map apps</dt>
                  <dd className="mt-1 font-mono text-xs font-semibold text-[#F8FAFC] sm:text-sm">8+ & GPX</dd>
                </div>
                <div>
                  <dt className="text-[11px] text-[#64748B] sm:text-xs">Privacy</dt>
                  <dd className="mt-1 font-mono text-xs font-semibold text-[#10B981] sm:text-sm">100% offline</dd>
                </div>
              </dl>
            </FadeIn>
          </div>

          <div className="lg:col-span-5">
            <FadeIn delay={0.08}>
              <figure className="flex flex-col items-center lg:items-end">
                <img
                  src="/media/demo-band.webp"
                  alt="Wrist Navigator running Pixel Tiles turn-by-turn navigation on a Xiaomi Mi Band 5"
                  className="max-h-[380px] w-auto max-w-full rounded-xl border border-white/10 object-contain sm:max-h-[460px] xl:max-h-[520px]"
                />
                <figcaption className="mt-3 font-mono text-[11px] text-[#64748B]">
                  Mi Band 5 running 96×96 Pixel Tiles
                </figcaption>
              </figure>
            </FadeIn>
          </div>
        </section>

        {/* Editorial Feature List */}
        <section className="grid gap-10 border-b border-white/[0.08] py-16 lg:grid-cols-12">
          <div className="lg:col-span-4">
            <InView>
              <h2 className="text-2xl font-bold tracking-[-0.02em] text-[#F8FAFC] sm:text-3xl">
                Made for riding, not scrolling.
              </h2>
              <p className="mt-3 text-sm leading-relaxed text-[#94A3B8]">
                Built around real two-wheeler commutes where you only have half a second to glance
                at your wrist.
              </p>
            </InView>
          </div>

          <div className="divide-y divide-white/[0.08] lg:col-span-8">
            {HIGHLIGHTS.map((item, idx) => (
              <InView key={item.title} delay={idx * 0.04}>
                <div className={idx === 0 ? "pb-6" : "py-6"}>
                  <h3 className="text-base font-semibold text-[#F8FAFC]">{item.title}</h3>
                  <p className="mt-2 text-sm leading-relaxed text-[#94A3B8]">{item.detail}</p>
                </div>
              </InView>
            ))}
          </div>
        </section>

        {/* Android App & Supported Apps */}
        <section className="grid gap-12 border-b border-white/[0.08] py-16 lg:grid-cols-12 lg:items-center">
          <div className="order-2 lg:order-1 lg:col-span-5">
            <InView>
              <figure className="flex flex-col items-center lg:items-start">
                <img
                  src="/media/demo.webp"
                  alt="Wrist Navigator Android app interface and test bench"
                  className="max-h-[380px] w-auto max-w-full rounded-xl border border-white/10 object-contain sm:max-h-[460px] xl:max-h-[520px]"
                />
                <figcaption className="mt-3 font-mono text-[11px] text-[#64748B]">
                  Android companion app and 1-tap test bench
                </figcaption>
              </figure>
            </InView>
          </div>

          <div className="order-1 lg:order-2 lg:col-span-7">
            <InView delay={0.06}>
              <h2 className="text-2xl font-bold tracking-[-0.02em] text-[#F8FAFC] sm:text-3xl">
                Works with the navigation app you already use.
              </h2>
              <p className="mt-4 text-sm leading-relaxed text-[#94A3B8]">
                Start a route in Google Maps, Waze, OsmAnd, Organic Maps, Mappls (MapmyIndia),
                HERE WeGo, Sygic, TomTom GO, or Magic Earth. You can also load an offline GPX file
                directly inside Wrist Navigator and turn on spoken voice prompts.
              </p>
              <p className="mt-4 text-sm leading-relaxed text-[#94A3B8]">
                Supports English, Spanish, German, French, Portuguese, Italian, Russian, and Hindi,
                with automatic switching between kilometers, meters, miles, feet, and yards.
              </p>

              <div className="mt-6 flex flex-wrap gap-6 border-t border-white/[0.08] pt-6 text-sm">
                <Link
                  href="/docs"
                  className="inline-flex items-center gap-1.5 font-semibold text-[#22D3EE] hover:underline"
                >
                  Read setup guide <ArrowRight className="h-4 w-4" />
                </Link>
                <Link
                  href="/faq"
                  className="inline-flex items-center gap-1.5 font-medium text-[#CBD5E1] hover:text-[#F8FAFC]"
                >
                  Common questions <ArrowRight className="h-4 w-4" />
                </Link>
              </div>
            </InView>
          </div>
        </section>

        {/* Clean Download Table */}
        <section id="downloads" className="py-16">
          <InView>
            <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-end">
              <div>
                <h2 className="text-2xl font-bold tracking-[-0.02em] text-[#F8FAFC] sm:text-3xl">
                  Downloads
                </h2>
                <p className="mt-2 text-sm text-[#94A3B8]">
                  Signed directly by GitHub Actions from open source.
                </p>
              </div>
              <a
                href={RELEASES_URL}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1 text-xs font-medium text-[#94A3B8] hover:text-[#22D3EE]"
              >
                View all releases on GitHub <ArrowUpRight className="h-3.5 w-3.5" />
              </a>
            </div>

            <div className="mt-8 divide-y divide-white/[0.08] border-y border-white/[0.08]">
              {DOWNLOAD_FILES.map((item) => (
                <div
                  key={item.file}
                  className="flex flex-col justify-between gap-4 py-5 sm:flex-row sm:items-center"
                >
                  <div className="min-w-0">
                    <div className="flex flex-wrap items-baseline gap-x-3 gap-y-1">
                      <span className="font-mono text-sm font-semibold text-[#F8FAFC]">
                        {item.file}
                      </span>
                      <span className="font-mono text-xs text-[#64748B]">{item.target}</span>
                    </div>
                    <p className="mt-1 text-sm text-[#94A3B8]">{item.desc}</p>
                  </div>
                  <a
                    href={item.href}
                    className={`inline-flex w-full shrink-0 items-center justify-center gap-1.5 rounded-md px-4 py-2.5 text-xs font-bold transition sm:w-auto sm:py-2 ${
                      item.primary
                        ? "bg-[#22D3EE] text-[#0B1120] hover:bg-[#67E8F9]"
                        : "border border-white/10 text-[#F8FAFC] hover:border-white/25"
                    }`}
                  >
                    <Download className="h-3.5 w-3.5" />
                    Download
                  </a>
                </div>
              ))}
            </div>

            <p className="mt-5 text-xs text-[#64748B]">
              Want to inspect the code or report a bug? Visit{" "}
              <a
                href={GITHUB_URL}
                target="_blank"
                rel="noopener noreferrer"
                className="text-[#94A3B8] underline hover:text-[#22D3EE]"
              >
                github.com/Deeptanil/WristNavigator
              </a>
              .
            </p>
          </InView>
        </section>
      </main>

      <Footer />
    </div>
  );
}
