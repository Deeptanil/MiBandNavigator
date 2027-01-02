import type { Metadata } from "next";
import Link from "next/link";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { FadeIn, InView } from "@/components/MotionPrimitives";
import { FAQ_ITEMS, GITHUB_URL, SITE_URL } from "@/lib/data";

export const metadata: Metadata = {
  title: "FAQ & Troubleshooting",
  description:
    "Answers to common Wrist Navigator questions: Play Protect warning, Zepp Life font overwrites, Chinese letters in Tiles mode, :warning: hazard symbol, and battery life.",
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

      <main className="mx-auto max-w-3xl px-4 py-10 sm:px-6 sm:py-14 lg:px-8 xl:max-w-4xl">
        <FadeIn>
          <h1 className="text-3xl font-bold tracking-[-0.02em] sm:text-4xl">
            Frequently Asked Questions
          </h1>
          <p className="mt-3 text-sm leading-relaxed text-[#94A3B8]">
            Quick answers for installation, custom fonts, Gadgetbridge setup, and supported watches.
          </p>
        </FadeIn>

        <div className="mt-8 divide-y divide-white/[0.08] border-t border-white/[0.08]">
          {FAQ_ITEMS.map((item) => (
            <InView key={item.question}>
              <article className="py-7">
                <span className="font-mono text-[11px] font-medium text-[#22D3EE]">
                  {item.category}
                </span>
                <h2 className="mt-1.5 text-lg font-bold text-[#F8FAFC]">{item.question}</h2>
                <p className="mt-2 text-sm leading-relaxed text-[#94A3B8]">{item.answer}</p>
              </article>
            </InView>
          ))}
        </div>

        <InView>
          <div className="mt-8 flex flex-wrap items-center justify-between gap-4 border-t border-white/[0.08] pt-8">
            <div>
              <p className="text-sm font-bold text-[#F8FAFC]">Still stuck or want a new watch added?</p>
              <p className="mt-1 text-xs text-[#94A3B8]">
                Open an issue on GitHub with your watch model and exported debug log.
              </p>
            </div>
            <div className="flex gap-3">
              <Link
                href="/docs"
                className="rounded-md border border-white/10 px-4 py-2 text-xs font-semibold text-[#F8FAFC] hover:border-white/25"
              >
                Read Docs
              </Link>
              <a
                href={`${GITHUB_URL}/issues/new/choose`}
                target="_blank"
                rel="noopener noreferrer"
                className="rounded-md bg-[#22D3EE] px-4 py-2 text-xs font-bold text-[#0B1120] hover:bg-[#67E8F9]"
              >
                Open GitHub Issue
              </a>
            </div>
          </div>
        </InView>
      </main>

      <Footer />
    </div>
  );
}
