import type { Metadata, Viewport } from "next";
import localFont from "next/font/local";
import { GoogleAnalytics } from "@/components/analytics/GoogleAnalytics";
import { Footer } from "@/components/layout/Footer";
import { Navbar } from "@/components/layout/Navbar";
import { SITE_URL, site } from "@/lib/site";
import "./globals.css";

const jetbrainsSans = localFont({
  src: [
    { path: "./fonts/JetBrainsSans-Regular.ttf", weight: "400", style: "normal" },
    { path: "./fonts/JetBrainsSans-SemiBold.ttf", weight: "600", style: "normal" },
    { path: "./fonts/JetBrainsSans-Bold.ttf", weight: "700", style: "normal" },
  ],
  variable: "--font-jetbrains-sans",
  display: "swap",
  fallback: ["system-ui", "sans-serif"],
});

const caudexBold = localFont({
  src: [{ path: "./fonts/Caudex-Bold.ttf", weight: "700", style: "normal" }],
  variable: "--font-caudex",
  display: "swap",
  fallback: ["Georgia", "serif"],
});

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title: {
    default: `${site.name} — ${site.tagline}`,
    template: `%s · ${site.name}`,
  },
  description: site.description,
  applicationName: site.name,
  keywords: [
    "VISION",
    "VISION YT",
    "vision-yt",
    "VISION Music",
    "vision-music",
    "aniirudhhh",
    "YouTube client",
    "YouTube Music client",
    "Android",
    "APK",
    "open source",
    "NewPipeExtractor",
    "Media3",
    "monochrome",
    "privacy",
  ],
  alternates: { canonical: "/" },
  openGraph: {
    type: "website",
    url: SITE_URL,
    siteName: site.name,
    title: `${site.name} — ${site.tagline}`,
    description: site.description,
    images: [
      {
        url: "/images/og.png",
        width: 1200,
        height: 630,
        alt: `${site.name} — ${site.tagline}`,
      },
    ],
  },
  twitter: {
    card: "summary_large_image",
    title: `${site.name} — ${site.tagline}`,
    description: site.description,
    images: ["/images/og.png"],
  },
  robots: { index: true, follow: true },
};

export const viewport: Viewport = {
  themeColor: "#050506",
  colorScheme: "dark",
  width: "device-width",
  initialScale: 1,
};

export default function RootLayout({
  children,
}: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en" className={`${jetbrainsSans.variable} ${caudexBold.variable}`}>
      <body className="min-h-dvh">
        <a
          href="#main"
          className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-[100] focus:rounded-full focus:bg-fg-strong focus:px-4 focus:py-2 focus:text-sm focus:font-medium focus:text-ink"
        >
          Skip to content
        </a>
        <Navbar />
        <main id="main" className="min-h-dvh">
          {children}
        </main>
        <Footer />
        <GoogleAnalytics />
      </body>
    </html>
  );
}
