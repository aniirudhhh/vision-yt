import { DownloadTabs } from "@/components/download/DownloadTabs";
import { ReleasePanel } from "@/components/download/ReleasePanel";
import { musicInstallSteps } from "@/lib/content/music";
import { PageHeader } from "@/components/layout/PageHeader";
import {
  getLatestMusicRelease,
  getLatestRelease,
  getMusicRepoStats,
  getRecentMusicReleases,
  getRecentReleases,
} from "@/lib/github";
import { buildMetadata } from "@/lib/metadata";
import { musicSite, site } from "@/lib/site";

export const metadata = buildMetadata({
  title: "Download",
  description:
    "Download VISION and VISION Music for Android. Live release versions, APK links, dates, sizes, and SHA-256 checksums come directly from GitHub Releases.",
  path: "/download",
  keywords: [
    "VISION APK",
    "VISION Music APK",
    "download VISION",
    "Android APK",
    "GitHub releases",
  ],
});

const visionInstallSteps = [
  "Download the APK to your device.",
  "Open the file and allow installation from this source if Android asks.",
  "Confirm the install, then open VISION.",
  "Optionally connect a YouTube session in Settings for extra feed features.",
];

export default async function DownloadPage({
  searchParams,
}: {
  searchParams: Promise<{ app?: string }>;
}) {
  const params = await searchParams;
  const active: "vision" | "music" =
    params.app?.toLowerCase() === "music" ? "music" : "vision";

  if (active === "music") {
    const [release, recent, stats] = await Promise.all([
      getLatestMusicRelease(),
      getRecentMusicReleases(5),
      getMusicRepoStats(),
    ]);

    return (
      <>
        <PageHeader
          eyebrow="Download"
          title="Get VISION Music."
          description="Live release details and APK assets come from GitHub Releases, with a labeled snapshot if GitHub is unavailable."
        />

        <div className="container-page py-12 sm:py-16">
          <div className="mb-10">
            <DownloadTabs active="music" />
          </div>
          <ReleasePanel
            release={release}
            recent={recent}
            latestReleaseUrl={musicSite.github.latestRelease}
            minAndroidLabel={musicSite.android.minAndroidLabel}
            licenseLabel={stats.license}
            installSteps={musicInstallSteps}
            footnote="VISION Music is not available on Google Play and is not affiliated with YouTube, Google, or JioSaavn."
            extraNote="Optional ONNX beat and vocal models (~30.7 MB total) are downloaded on demand from Settings → AutoMix & transitions."
          />
        </div>
      </>
    );
  }

  const [release, recent] = await Promise.all([
    getLatestRelease(),
    getRecentReleases(5),
  ]);

  return (
    <>
      <PageHeader
        eyebrow="Download"
        title="Get VISION for Android."
        description="Live release details and APK assets come from GitHub Releases. If GitHub is unavailable, this page clearly marks its last-known stable release snapshot."
      />

      <div className="container-page py-12 sm:py-16">
        <div className="mb-10">
          <DownloadTabs active="vision" />
        </div>
        <ReleasePanel
          release={release}
          recent={recent}
          latestReleaseUrl={site.github.latestRelease}
          minAndroidLabel={site.android.minAndroidLabel}
          licenseLabel={site.license.spdx}
          installSteps={visionInstallSteps}
          footnote="VISION is distributed as an open-source APK. It is not available on Google Play, and it is not affiliated with YouTube or Google."
        />
      </div>
    </>
  );
}
