import Link from "next/link";
import { APP_VERSION, GITHUB_URL, RELEASES_URL } from "@/lib/data";

export function Footer() {
  return (
    <footer className="border-t border-white/[0.06] bg-[#0B1120] py-12">
      <div className="mx-auto grid max-w-6xl gap-8 px-4 sm:grid-cols-2 sm:px-6 lg:grid-cols-4">
        <div>
          <p className="text-sm font-bold text-[#F8FAFC]">Wrist Navigator</p>
          <p className="mt-2 text-xs leading-relaxed text-[#94A3B8]">
            Open-source Android turn-by-turn navigation mirror for Mi Band, Amazfit, Huawei, Honor, Redmi, Pebble, PineTime, and Fitbit.
          </p>
          <p className="mt-3 font-mono text-[11px] text-[#22D3EE]">
            v{APP_VERSION} · com.deeptanil.mibandnavigator
          </p>
        </div>

        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-[#94A3B8]">Explore</p>
          <ul className="mt-3 space-y-2 text-sm text-[#CBD5E1]">
            <li><Link href="/" className="hover:text-[#22D3EE]">Overview & Downloads</Link></li>
            <li><Link href="/watches" className="hover:text-[#22D3EE]">Watch Compatibility</Link></li>
            <li><Link href="/docs" className="hover:text-[#22D3EE]">Docs & Setup Guides</Link></li>
            <li><Link href="/faq" className="hover:text-[#22D3EE]">FAQ & Troubleshooting</Link></li>
          </ul>
        </div>

        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-[#94A3B8]">Resources</p>
          <ul className="mt-3 space-y-2 text-sm text-[#CBD5E1]">
            <li><a href={RELEASES_URL} target="_blank" rel="noopener noreferrer" className="hover:text-[#22D3EE]">GitHub Releases</a></li>
            <li><a href={GITHUB_URL} target="_blank" rel="noopener noreferrer" className="hover:text-[#22D3EE]">Source Code</a></li>
            <li><a href={`${GITHUB_URL}/issues`} target="_blank" rel="noopener noreferrer" className="hover:text-[#22D3EE]">Report an Issue / Request Watch</a></li>
            <li><a href="/llms.txt" className="hover:text-[#22D3EE]">llms.txt (AI Index)</a></li>
          </ul>
        </div>

        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-[#94A3B8]">Creator</p>
          <ul className="mt-3 space-y-2 text-sm text-[#CBD5E1]">
            <li><a href="https://deeptanil.in" target="_blank" rel="noopener noreferrer" className="hover:text-[#22D3EE]">Deeptanil Sinha Portfolio</a></li>
            <li><a href="https://blog.deeptanil.in" target="_blank" rel="noopener noreferrer" className="hover:text-[#22D3EE]">Engineering Blog</a></li>
          </ul>
        </div>
      </div>

      <div className="mx-auto mt-10 flex max-w-6xl flex-col items-center justify-between gap-2 border-t border-white/[0.06] px-4 pt-6 text-xs text-[#64748B] sm:flex-row sm:px-6">
        <p>100% offline · Zero ads · Zero telemetry · Forked and expanded from MiBandNavigator</p>
        <p>Built by Deeptanil Sinha</p>
      </div>
    </footer>
  );
}
