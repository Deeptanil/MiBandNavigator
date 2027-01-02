import type { Metadata } from "next";
import { AlertTriangle, CheckCircle2, Download, ShieldAlert } from "lucide-react";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { FadeIn, InView } from "@/components/MotionPrimitives";
import { APK_DOWNLOAD_URL, MIBAND5_FONT_URL, SITE_URL } from "@/lib/data";

export const metadata: Metadata = {
  title: "Docs & Setup Guides",
  description:
    "Step-by-step setup guides for Wrist Navigator: Gadgetbridge pairing, Mi Band 5 Pixel Tiles font installation, smart vibration, Night Mode, and app-switching warnings.",
  alternates: { canonical: `${SITE_URL}/docs` },
};

export default function DocsPage() {
  const howToSchema = {
    "@context": "https://schema.org",
    "@type": "HowTo",
    name: "How to Set Up Wrist Navigator for Mi Band and Smart Watches",
    description:
      "Install Wrist Navigator on Android, connect Gadgetbridge or your watch companion app, and send Google Maps turn-by-turn arrows to your wrist.",
    step: [
      {
        "@type": "HowToStep",
        name: "Install Wrist Navigator APK",
        text: "Download app-release.apk from GitHub Releases and tap More details then Install anyway if Play Protect prompts.",
      },
      {
        "@type": "HowToStep",
        name: "Grant Notification and Bluetooth Permissions",
        text: "Open the Setup tab and grant Notification Access and Nearby Devices so Wrist Navigator can read Google Maps alerts and detect your watch.",
      },
      {
        "@type": "HowToStep",
        name: "Allow Wrist Navigator in Your Watch App",
        text: "In Gadgetbridge, Zepp Life, Zepp, Mi Fitness, or Huawei Health, turn on notifications for Wrist Navigator.",
      },
      {
        "@type": "HowToStep",
        name: "Optional: Install MiBand5_Tiles_v7.ft (Mi Band 5 Only)",
        text: "Install MiBand5_Tiles_v7.ft via Gadgetbridge and select Pixel Tiles in Settings for sharp 96x96 pixel-art arrows.",
      },
    ],
  };

  return (
    <div className="min-h-screen bg-[#0B1120] text-[#F8FAFC]">
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(howToSchema) }}
      />
      <Navbar />

      <main className="mx-auto max-w-4xl px-4 py-12 sm:px-6">
        <FadeIn>
          <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
            Documentation & User Guides
          </p>
          <h1 className="mt-2 text-3xl font-extrabold tracking-tight sm:text-4xl">
            Setup, Custom Fonts & Riding Guide
          </h1>
          <p className="mt-3 text-sm leading-relaxed text-[#94A3B8]">
            Everything you need to go from zero to clear turn-by-turn arrows on your wrist.
          </p>

          <div className="mt-6 flex flex-wrap gap-2">
            {[
              ["#quick-start", "1. Quick Start"],
              ["#gadgetbridge", "2. Gadgetbridge Setup"],
              ["#arrow-modes", "3. Arrow Modes"],
              ["#flashing-ft", "4. Mi Band 5 Custom Font"],
              ["#vibration", "5. Smart Vibration"],
              ["#switching-apps", "6. Switching Apps & Data Warnings"],
            ].map(([href, label]) => (
              <a
                key={href}
                href={href}
                className="rounded-lg border border-white/10 bg-[#162033] px-3 py-1.5 text-xs font-semibold text-[#CBD5E1] transition hover:border-white/25 hover:text-[#22D3EE]"
              >
                {label}
              </a>
            ))}
          </div>
        </FadeIn>

        <div className="mt-10 space-y-8">
          <InView>
            <section id="quick-start" className="rounded-2xl border border-white/[0.06] bg-[#162033] p-6">
              <h2 className="text-xl font-bold text-[#F8FAFC]">1. Quick Start (All Watches)</h2>
              <ol className="mt-4 list-decimal space-y-2.5 pl-5 text-sm leading-relaxed text-[#CBD5E1]">
                <li>
                  Download{" "}
                  <a href={APK_DOWNLOAD_URL} className="font-semibold text-[#22D3EE] hover:underline">
                    app-release.apk
                  </a>{" "}
                  and install it. If Google Play Protect asks, tap{" "}
                  <strong>More details</strong> then <strong>Install anyway</strong>.
                </li>
                <li>
                  Open <strong>Wrist Navigator</strong>, go to the <strong>Setup</strong> tab, and
                  grant <strong>Notification Access</strong> and <strong>Nearby Devices</strong>.
                </li>
                <li>
                  In your watch companion app (<strong>Gadgetbridge</strong>, <strong>Zepp Life</strong>,{" "}
                  <strong>Zepp</strong>, <strong>Mi Fitness</strong>, or <strong>Huawei Health</strong>),
                  allow notifications from <strong>Wrist Navigator</strong> and turn off Google Maps
                  notifications so you do not get duplicate alerts.
                </li>
                <li>
                  Go to the <strong>Navigate</strong> tab and tap <strong>Send Test Alert</strong> to
                  preview how turns look on your watch before riding.
                </li>
              </ol>
            </section>
          </InView>

          <InView>
            <section id="gadgetbridge" className="rounded-2xl border border-white/[0.06] bg-[#162033] p-6">
              <h2 className="text-xl font-bold text-[#F8FAFC]">
                2. Gadgetbridge Setup (Recommended for Mi Band 4, 5, 6 & 7)
              </h2>
              <ul className="mt-4 space-y-2.5 text-sm leading-relaxed text-[#CBD5E1]">
                <li className="flex gap-2.5">
                  <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[#10B981]" />
                  <span>
                    Pair your band in <strong>Gadgetbridge</strong> (requires your band&apos;s
                    pairing auth key once).
                  </span>
                </li>
                <li className="flex gap-2.5">
                  <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[#10B981]" />
                  <span>
                    In Gadgetbridge, go to <strong>Settings</strong> and turn on{" "}
                    <strong>Allow Intent API</strong> so Wrist Navigator can silence routine updates
                    and control Night Mode automatically.
                  </span>
                </li>
                <li className="flex gap-2.5">
                  <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[#10B981]" />
                  <span>
                    Disable Google Maps notifications in Gadgetbridge&apos;s app list and enable{" "}
                    <strong>Wrist Navigator</strong>.
                  </span>
                </li>
              </ul>
            </section>
          </InView>

          <InView>
            <section id="arrow-modes" className="rounded-2xl border border-white/[0.06] bg-[#162033] p-6">
              <h2 className="text-xl font-bold text-[#F8FAFC]">3. Choosing an Arrow Mode</h2>
              <div className="mt-4 grid gap-3 sm:grid-cols-2">
                <div className="rounded-xl border border-white/[0.06] bg-[#0B1120] p-4">
                  <p className="font-bold text-[#22D3EE]">Classic (Default)</p>
                  <p className="mt-1 text-xs text-[#94A3B8]">
                    Clean 4 to 6 line text arrows that work on every watch with no extra setup.
                  </p>
                </div>
                <div className="rounded-xl border border-white/[0.06] bg-[#0B1120] p-4">
                  <p className="font-bold text-[#22D3EE]">Solid Arrow</p>
                  <p className="mt-1 text-xs text-[#94A3B8]">
                    Thicker solid block arrows supported out of the box on Mi Band 5 and newer watches.
                  </p>
                </div>
                <div className="rounded-xl border border-white/[0.06] bg-[#0B1120] p-4">
                  <p className="font-bold text-[#22D3EE]">Pixel Tiles (Mi Band 5)</p>
                  <p className="mt-1 text-xs text-[#94A3B8]">
                    Sharp 96×96 pixel-art arrows, flyovers, highway ramps, and roundabout exit numbers (1 to 8).
                  </p>
                </div>
                <div className="rounded-xl border border-white/[0.06] bg-[#0B1120] p-4">
                  <p className="font-bold text-[#22D3EE]">1-Line</p>
                  <p className="mt-1 text-xs text-[#94A3B8]">
                    Ultra-short arrows (&lt;--, --&gt;, ^|) for Mi Band 3, Amazfit Neo, and Fitbit trackers.
                  </p>
                </div>
              </div>
            </section>
          </InView>

          <InView>
            <section id="flashing-ft" className="rounded-2xl border border-white/[0.06] bg-[#162033] p-6">
              <h2 className="text-xl font-bold text-[#F8FAFC]">
                4. Installing MiBand5_Tiles_v7.ft (Mi Band 5 Only)
              </h2>
              <p className="mt-2 text-sm text-[#94A3B8]">
                Adds crisp 96×96 pixel-art navigation arrows while keeping normal English text intact.
              </p>
              <div className="mt-4 flex flex-wrap items-center gap-3">
                <a
                  href={MIBAND5_FONT_URL}
                  className="inline-flex items-center gap-2 rounded-xl bg-[#22D3EE] px-4 py-2 text-xs font-bold text-[#0B1120]"
                >
                  <Download className="h-3.5 w-3.5" />
                  Download MiBand5_Tiles_v7.ft
                </a>
              </div>
              <ol className="mt-4 list-decimal space-y-2 pl-5 text-sm text-[#CBD5E1]">
                <li>Keep your phone and Mi Band 5 close together (ideally on the charger).</li>
                <li>Open the downloaded `.ft` file using <strong>Gadgetbridge</strong> and install it.</li>
                <li>Wait until the band finishes rebooting, then select <strong>Pixel Tiles</strong> in Wrist Navigator Settings.</li>
              </ol>
              <div className="mt-4 flex gap-3 rounded-xl border border-amber-400/25 bg-amber-400/10 p-4 text-xs text-amber-200">
                <AlertTriangle className="h-4 w-4 shrink-0 text-amber-400" />
                <span>
                  <strong>Mi Band 5 only:</strong> Never install `MiBand5_Tiles_v7.ft` onto Mi Band 4, 6, 7, 8, or 9.
                  Avoid opening Zepp Life afterwards, because Zepp Life automatically replaces custom fonts with the stock font.
                </span>
              </div>
            </section>
          </InView>

          <InView>
            <section id="vibration" className="rounded-2xl border border-white/[0.06] bg-[#162033] p-6">
              <h2 className="text-xl font-bold text-[#F8FAFC]">5. Smart Vibration & Night Mode</h2>
              <p className="mt-3 text-sm leading-relaxed text-[#CBD5E1]">
                With <strong>Auto-Mute Band (Gadgetbridge)</strong> turned on, Wrist Navigator keeps
                routine distance updates silent (0x buzz), leaves normal messages like WhatsApp at
                4x, and lets you customize buzz counts separately for turns, roundabouts, close
                approaches (within 50m), and arrival.
              </p>
            </section>
          </InView>

          <InView>
            <section id="switching-apps" className="rounded-2xl border border-white/[0.06] bg-[#162033] p-6">
              <h2 className="text-xl font-bold text-[#F8FAFC]">
                6. Switching Companion Apps & Data-Loss Warnings
              </h2>
              <div className="mt-4 flex gap-3 rounded-xl border border-red-400/25 bg-red-400/10 p-4 text-xs text-red-200">
                <ShieldAlert className="h-4 w-4 shrink-0 text-red-400" />
                <span>
                  <strong>Read before switching:</strong> Unpairing or resetting your band to move
                  from Zepp Life or Mi Fitness to Gadgetbridge (or Amazfit Zepp) erases any unsynced
                  steps or sleep on the band. Sync your current app to your account first.
                </span>
              </div>
              <p className="mt-4 text-sm text-[#94A3B8]">
                You only need to switch apps if you want silent Gadgetbridge updates, Night Mode
                override, Mi Band 5 Pixel Tiles, or the experimental Zepp OS Mini-App. Basic
                turn-by-turn notifications work right alongside Zepp Life, Mi Fitness, and Huawei
                Health.
              </p>
            </section>
          </InView>
        </div>
      </main>

      <Footer />
    </div>
  );
}
