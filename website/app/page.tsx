import type { Metadata } from "next";
import { Hero } from "@/components/sections/Hero";
import { Showcase } from "@/components/sections/Showcase";
import { FeatureHighlights } from "@/components/sections/FeatureHighlights";
import { Philosophy } from "@/components/sections/Philosophy";
import { OpenSource } from "@/components/sections/OpenSource";
import { DownloadCTA, primaryAsset } from "@/components/sections/DownloadCTA";
import {
  formatBytes,
  getLatestRelease,
  getRepoStats,
  shortVersion,
} from "@/lib/github";
import { SITE_URL, site } from "@/lib/site";
import { buildMetadata } from "@/lib/metadata";

export const metadata: Metadata = {
  ...buildMetadata({
    title: `${site.name} — ${site.tagline}`,
    description: site.description,
    path: "/",
    absoluteTitle: true,
  }),
  other: { "og:url": SITE_URL },
};

export default async function HomePage() {
  const [release, stats] = await Promise.all([
    getLatestRelease(),
    getRepoStats(),
  ]);
  const asset = primaryAsset(release);

  return (
    <>
      <Hero
        version={shortVersion(release.tag)}
        sizeLabel={asset ? formatBytes(asset.sizeBytes) : undefined}
        prerelease={release.prerelease}
      />
      <Showcase />
      <FeatureHighlights />
      <Philosophy />
      <OpenSource stats={stats} />
      <DownloadCTA release={release} />
    </>
  );
}
