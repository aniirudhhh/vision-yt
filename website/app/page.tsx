import { DownloadCTA } from "@/components/sections/DownloadCTA";
import { FeatureHighlights } from "@/components/sections/FeatureHighlights";
import { Hero } from "@/components/sections/Hero";
import { MusicCompanion } from "@/components/sections/MusicCompanion";
import { OpenSource } from "@/components/sections/OpenSource";
import { Philosophy } from "@/components/sections/Philosophy";
import { Showcase } from "@/components/sections/Showcase";
import { buildMetadata } from "@/lib/metadata";

export const metadata = buildMetadata({ path: "/" });

export default function HomePage() {
  return (
    <>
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
