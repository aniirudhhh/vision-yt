import { DownloadCTA } from "@/components/sections/DownloadCTA";
import { FeatureHighlights } from "@/components/sections/FeatureHighlights";
import { Hero } from "@/components/sections/Hero";
import { MusicCompanion } from "@/components/sections/MusicCompanion";
import { OpenSource } from "@/components/sections/OpenSource";
import { Philosophy } from "@/components/sections/Philosophy";
import { Showcase } from "@/components/sections/Showcase";
import { buildMetadata } from "@/lib/metadata";
import { SITE_URL, site } from "@/lib/site";

export const metadata = buildMetadata({
  description:
    "VISION (vision-yt) is an open-source, monochrome YouTube client for Android built with Jetpack Compose, Media3, and NewPipeExtractor. Download the signed APK from GitHub.",
  path: "/",
  keywords: [
    "VISION",
    "VISION YT",
    "vision-yt",
    "Android YouTube client",
    "YouTube APK",
    "aniirudhhh",
  ],
});

const jsonLd = {
  "@context": "https://schema.org",
  "@type": "SoftwareApplication",
  name: `${site.name} (vision-yt)`,
  alternateName: ["VISION YT", "vision-yt"],
  operatingSystem: "Android 8.0+",
  applicationCategory: "MultimediaApplication",
  description: site.description,
  url: SITE_URL,
  downloadUrl: site.github.latestRelease,
  codeRepository: site.github.url,
  sameAs: [site.github.url],
  license: "https://www.gnu.org/licenses/gpl-3.0.html",
  offers: {
    "@type": "Offer",
    price: "0",
    priceCurrency: "USD",
  },
  author: {
    "@type": "Person",
    name: site.github.owner,
    url: `https://github.com/${site.github.owner}`,
  },
};

export default function HomePage() {
  return (
    <>
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(jsonLd) }}
      />
      <Hero />
      <Showcase />
      <FeatureHighlights />
      <Philosophy />
      <OpenSource />
      <MusicCompanion />
      <DownloadCTA />
    </>
  );
}
