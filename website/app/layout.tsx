import type { Metadata } from "next";
import { JetBrains_Mono, Plus_Jakarta_Sans, Space_Grotesk } from "next/font/google";
import "./globals.css";
import { APP_VERSION, RELEASES_URL, SITE_URL } from "@/lib/data";

const spaceGrotesk = Space_Grotesk({
  subsets: ["latin"],
  variable: "--font-display",
  weight: ["500", "600", "700"],
});

const plusJakarta = Plus_Jakarta_Sans({
  subsets: ["latin"],
  variable: "--font-sans",
  weight: ["400", "500", "600", "700"],
});

const jetbrainsMono = JetBrains_Mono({
  subsets: ["latin"],
  variable: "--font-mono",
  weight: ["400", "500", "600"],
});

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title: {
    default: "Wrist Navigator: Turn-by-Turn Google Maps for Mi Band, Amazfit, Huawei & Pebble",
    template: "%s | Wrist Navigator",
  },
  description:
    "Free, open-source Android app that sends clear turn-by-turn navigation arrows from Google Maps, Waze, OsmAnd, and Mappls to Mi Band 3 to 10, Amazfit, Huawei Watch Fit, Redmi, Pebble, PineTime, and Fitbit.",
  keywords: [
    "Wrist Navigator",
    "MiBand Navigator",
    "Mi Band 5 navigation",
    "Google Maps on Mi Band",
    "Amazfit turn by turn navigation",
    "Gadgetbridge navigation",
    "Huawei Watch Fit 2 navigation",
    "Pebble Google Maps",
    "PineTime navigation",
    "smartwatch turn by turn Android",
    "Mi Band Pixel Tiles font",
  ],
  authors: [{ name: "Deeptanil Sinha", url: "https://deeptanil.in" }],
  creator: "Deeptanil Sinha",
  alternates: {
    canonical: SITE_URL,
  },
  openGraph: {
    type: "website",
    url: SITE_URL,
    siteName: "Wrist Navigator",
    title: "Wrist Navigator: Turn-by-Turn Navigation for Smart Bands & Watches",
    description:
      "Send Google Maps, Waze, OsmAnd, and Mappls turn arrows, lane guidance, roundabout exits, and hazard alerts straight to your wrist, 100% offline and ad-free.",
    images: [
      {
        url: "/media/social-preview.png",
        width: 1280,
        height: 640,
        alt: "Wrist Navigator Smart Band Turn-by-Turn Navigation",
      },
    ],
  },
  twitter: {
    card: "summary_large_image",
    title: "Wrist Navigator: Google Maps on Mi Band, Amazfit, Huawei & Pebble",
    description:
      "Open-source Android turn-by-turn navigation for smart bands and watches. Offline, ad-free, and built for riding.",
    images: ["/media/social-preview.png"],
  },
  robots: {
    index: true,
    follow: true,
    googleBot: {
      index: true,
      follow: true,
      "max-image-preview": "large",
      "max-snippet": -1,
    },
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  const softwareSchema = {
    "@context": "https://schema.org",
    "@type": "SoftwareApplication",
    name: "Wrist Navigator",
    alternateName: "MiBand Navigator",
    operatingSystem: "Android",
    applicationCategory: "NavigationApplication",
    softwareVersion: APP_VERSION,
    isAccessibleForFree: true,
    license: "https://github.com/Deeptanil/WristNavigator",
    downloadUrl: RELEASES_URL,
    url: SITE_URL,
    description:
      "Open-source Android companion that mirrors Google Maps, Waze, OsmAnd, and Mappls turn-by-turn directions to Mi Band, Amazfit, Huawei, Honor, Redmi, Pebble, PineTime, and Fitbit watches.",
    author: {
      "@type": "Person",
      name: "Deeptanil Sinha",
      url: "https://deeptanil.in",
    },
    offers: {
      "@type": "Offer",
      price: "0",
      priceCurrency: "USD",
    },
  };

  return (
    <html
      lang="en"
      className={`${spaceGrotesk.variable} ${plusJakarta.variable} ${jetbrainsMono.variable}`}
    >
      <body className="min-h-screen bg-[#0B1120] text-[#F8FAFC] font-sans antialiased">
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{ __html: JSON.stringify(softwareSchema) }}
        />
        {children}
      </body>
    </html>
  );
}
