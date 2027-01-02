import type { Metadata } from "next";
import Link from "next/link";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { FAQ_ITEMS, GITHUB_URL, SITE_URL } from "@/lib/data";

export const metadata: Metadata = {
  title: "FAQ & Troubleshooting",
  description:
    "Answers to common Wrist Navigator questions: Play Protect warning, Zepp Life font overwrites, Chinese glyphs in Tiles mode, :warning: hazard symbol, and battery life.",
  alternates: { canonical: `${SITE_URL}/faq` },
};

export default function FaqPage() {
  const faqSchema = {
    "@context": "https://schema.org",
    "@type": "FAQPage",
    mainEntity: FAQ_ITEMS.map((item) => ({
      "@type": "Question",
      name: item.question,
      acceptedAnswer: {
        "@type": "Answer",
        text: item.answer,
      },
    })),
  };

  return (
    <div className="min-h-screen bg-[#0B1120] text-[#F8FAFC]">
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(faqSchema) }}
      />
      <Navbar />

      <main className="mx-auto max-w-4xl px-4 py-12 sm:px-6">
        <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
          Frequently Asked Questions
        </p>
        <h1 className="mt-2 text-3xl font-extrabold tracking-tight sm:text-4xl">
          Troubleshooting & How It Works
        </h1>
        <p className="mt-3 text-sm leading-relaxed text-[#94A3B8]">
          Quick answers for installation, custom fonts, Gadgetbridge setup, and supported watches.
        </p>

        <div className="mt-8 space-y-4">
          {FAQ_ITEMS.map((item) => (
            <article
              key={item.question}
              className="rounded-2xl border border-white/[0.06] bg-[#162033] p-6"
            >
              <span className="inline-block rounded-md border border-[#22D3EE]/30 bg-[#22D3EE]/10 px-2 py-0.5 text-[10px] font-bold uppercase tracking-wider text-[#22D3EE]">
                {item.category}
              </span>
              <h2 className="mt-2.5 text-lg font-bold text-[#F8FAFC]">{item.question}</h2>
              <p className="mt-2 text-sm leading-relaxed text-[#CBD5E1]">{item.answer}</p>
            </article>
          ))}
        </div>

        <div className="mt-10 flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-white/[0.06] bg-[#162033] p-6">
          <div>
            <p className="text-sm font-bold text-[#F8FAFC]">Still stuck or want a new watch added?</p>
            <p className="mt-1 text-xs text-[#94A3B8]">
              Open an issue on GitHub with your watch model and exported debug log.
            </p>
          </div>
          <div className="flex gap-2.5">
            <Link
              href="/docs"
              className="rounded-xl border border-white/10 bg-[#0B1120] px-4 py-2 text-xs font-semibold text-[#F8FAFC]"
            >
              Read Docs
            </Link>
            <a
              href={`${GITHUB_URL}/issues/new/choose`}
              target="_blank"
              rel="noopener noreferrer"
              className="rounded-xl bg-[#22D3EE] px-4 py-2 text-xs font-bold text-[#0B1120]"
            >
              Open GitHub Issue
            </a>
          </div>
        </div>
      </main>

      <Footer />
    </div>
  );
}
