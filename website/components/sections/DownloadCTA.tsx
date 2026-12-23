import { ArrowDownToLine, ArrowUpRight } from "lucide-react";
import { Button } from "@/components/ui/Button";
import { Eyebrow } from "@/components/ui/SectionHeading";
import { Reveal } from "@/components/ui/Reveal";
import { site } from "@/lib/site";
import {
  formatBytes,
  formatReleaseDate,
  shortVersion,
  type Release,
} from "@/lib/github";

/** Picks the recommended (R8-optimised) APK from a release. */
export function primaryAsset(release: Release) {
  return (
    release.assets.find((a) => !a.isUnminified) ?? release.assets[0] ?? null
  );
}

export function DownloadCTA({ release }: { release: Release }) {
  const asset = primaryAsset(release);
  const version = shortVersion(release.tag);

  const stats = [
    { label: "Version", value: version },
    { label: "Released", value: formatReleaseDate(release.publishedAt) },
    { label: "Size", value: asset ? formatBytes(asset.sizeBytes) : "—" },
    { label: "Minimum", value: `Android ${site.android.minSdk}+` },
  ];

  return (
    <section className="section relative overflow-hidden">
      <div className="glow" aria-hidden />
      <div className="container-page relative">
        <Reveal>
          <div className="card relative overflow-hidden px-6 py-14 sm:px-12 md:px-16 md:py-20">
            <div className="grid gap-12 lg:grid-cols-[1.1fr_0.9fr] lg:items-center">
              <div>
                <Eyebrow>Download</Eyebrow>
                <h2 className="mt-5 text-balance text-3xl font-semibold tracking-[-0.02em] text-fg sm:text-4xl md:text-[2.75rem] md:leading-[1.1]">
                  Get VISION for Android.
                </h2>
                <p className="mt-6 max-w-lg text-pretty text-base leading-relaxed text-muted">
                  Download the latest signed release directly from GitHub. It
                  installs over any previous VISION build with the same signing
                  key — no uninstall required.
                </p>

                <div className="mt-9 flex flex-wrap items-center gap-3">
                  {asset ? (
                    <Button
                      href={asset.downloadUrl}
                      external
                      size="lg"
                      iconLeft={<ArrowDownToLine className="h-4 w-4" />}
                    >
                      Download {version} APK
                    </Button>
                  ) : null}
                  <Button
                    href={site.github.releases}
                    external
                    variant="secondary"
                    size="lg"
                    iconRight={<ArrowUpRight className="h-4 w-4" />}
                  >
                    All releases
                  </Button>
                </div>

                <p className="mt-6 font-mono text-xs text-faint">
                  {site.license.spdx} &middot; {site.positioning}
                </p>
              </div>

              <dl className="grid grid-cols-2 gap-px overflow-hidden rounded-2xl border border-line bg-line">
                {stats.map((stat) => (
                  <div key={stat.label} className="bg-ink p-6">
                    <dt className="eyebrow">{stat.label}</dt>
                    <dd className="mt-3 text-lg font-medium tracking-[-0.01em] text-fg">
                      {stat.value}
                    </dd>
                  </div>
                ))}
              </dl>
            </div>
          </div>
        </Reveal>
      </div>
    </section>
  );
}
