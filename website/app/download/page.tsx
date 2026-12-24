import { PageHeader } from "@/components/layout/PageHeader";
import { Button } from "@/components/ui/Button";
import { CopyButton } from "@/components/ui/CopyButton";
import { GithubIcon } from "@/components/ui/icons";
import { Reveal } from "@/components/ui/Reveal";
import {
  extractHighlights,
  formatBytes,
  formatReleaseDate,
  getLatestRelease,
  getRecentReleases,
} from "@/lib/github";
import type { ReleaseAsset } from "@/lib/data/release-snapshot";
import { buildMetadata } from "@/lib/metadata";
import { site } from "@/lib/site";

export const metadata = buildMetadata({
  title: "Download",
  description:
    "Download the latest VISION APK for Android. Version, release date, file size, SHA-256 checksums, and installation steps — sourced from GitHub Releases.",
  path: "/download",
  keywords: ["VISION APK", "download VISION", "Android APK", "GitHub releases"],
});

const installSteps = [
  "Download the APK to your device.",
  "Open the file and allow installation from this source if Android asks.",
  "Confirm the install, then open VISION.",
  "Optionally connect a YouTube session in Settings for extra feed features.",
];

function AssetRow({ asset }: { asset: ReleaseAsset }) {
  return (
    <div className="flex flex-col gap-4 rounded-2xl border border-line bg-surface p-5 sm:flex-row sm:items-center sm:justify-between">
      <div className="min-w-0">
        <div className="flex flex-wrap items-center gap-2">
          <p className="truncate font-mono text-sm text-fg">{asset.name}</p>
          {asset.recommended ? (
            <span className="rounded-full border border-line-strong bg-surface-2 px-2 py-0.5 text-[0.65rem] font-medium uppercase tracking-wider text-muted">
              Recommended
            </span>
          ) : null}
        </div>
        <p className="mt-1 text-xs text-faint">{formatBytes(asset.size)}</p>
      </div>
      <Button
        href={asset.downloadUrl}
        variant={asset.recommended ? "primary" : "secondary"}
        className="shrink-0"
      >
        Download
      </Button>
    </div>
  );
}

export default async function DownloadPage() {
  const [release, recent] = await Promise.all([
    getLatestRelease(),
    getRecentReleases(5),
  ]);
  const primary =
    release.assets.find((a) => a.recommended) ?? release.assets[0];
  const others = release.assets.filter((a) => a !== primary);
  const highlights = extractHighlights(release.body);
  const newer = recent.filter((r) => r.tag !== release.tag);

  return (
    <>
      <PageHeader
        eyebrow="Download"
        title="Get VISION for Android."
        description="The latest build, straight from the project's GitHub Releases. Version, date, size, and checksums are read live from the release — never hard-coded."
      />

      <div className="container-page py-16 sm:py-20">
        <div className="grid gap-12 lg:grid-cols-[1.3fr_1fr] lg:gap-16">
          {/* Primary column */}
          <div>
            <div className="card p-8">
              <div className="flex flex-wrap items-center gap-3">
                <span className="eyebrow">Latest release</span>
                {release.prerelease ? (
                  <span className="rounded-full border border-line px-2 py-0.5 text-[0.65rem] uppercase tracking-wider text-faint">
                    Pre-release
                  </span>
                ) : null}
                {release.source === "snapshot" ? (
                  <span className="rounded-full border border-line px-2 py-0.5 text-[0.65rem] uppercase tracking-wider text-faint">
                    Cached
                  </span>
                ) : null}
              </div>

              <h2 className="mt-4 text-3xl">{release.name}</h2>
              <p className="mt-2 text-sm text-muted">
                Released {formatReleaseDate(release.publishedAt)} · Tag{" "}
                <span className="font-mono text-fg">{release.tag}</span>
              </p>

              <div className="mt-8 space-y-3">
                {primary ? <AssetRow asset={primary} /> : null}
                {others.map((asset) => (
                  <AssetRow key={asset.name} asset={asset} />
                ))}
              </div>

              <div className="mt-8 flex flex-wrap gap-3">
                <Button href={site.github.latestRelease} variant="secondary">
                  <GithubIcon className="size-4" />
                  GitHub Releases
                </Button>
                {release.htmlUrl ? (
                  <Button href={release.htmlUrl} variant="ghost">
                    Release notes
                  </Button>
                ) : null}
              </div>

              <p className="mt-6 text-xs leading-relaxed text-faint">
                Requires {site.android.minAndroidLabel} or newer. Verify the
                download against the checksum below before installing.
              </p>
            </div>

            {/* Checksums */}
            <section className="mt-8" aria-labelledby="checksums">
              <h2 id="checksums" className="text-lg">
                SHA-256 checksums
              </h2>
              <p className="mt-2 text-sm text-muted">
                Compare these against the downloaded file to confirm its
                integrity.
              </p>
              <div className="mt-5 space-y-3">
                {release.assets.map((asset) => (
                  <div
                    key={`sum-${asset.name}`}
                    className="rounded-2xl border border-line bg-ink-2 p-4"
                  >
                    <p className="font-mono text-xs text-faint">{asset.name}</p>
                    {asset.sha256 ? (
                      <div className="mt-2 flex items-center gap-3">
                        <code className="min-w-0 flex-1 break-all font-mono text-xs text-muted">
                          {asset.sha256}
                        </code>
                        <CopyButton value={asset.sha256} />
                      </div>
                    ) : (
                      <p className="mt-2 text-xs text-faint">
                        Checksum not published for this asset.
                      </p>
                    )}
                  </div>
                ))}
              </div>
            </section>

            {/* Changelog */}
            <section className="mt-12" aria-labelledby="changelog">
              <h2 id="changelog" className="text-lg">
                What&apos;s new
              </h2>
              {highlights.length > 0 ? (
                <ul className="mt-5 space-y-3">
                  {highlights.map((item, i) => (
                    <li
                      key={i}
                      className="flex gap-3 text-sm leading-relaxed text-muted"
                    >
                      <span className="mt-2 size-1.5 shrink-0 rounded-full bg-ghost" />
                      {item}
                    </li>
                  ))}
                </ul>
              ) : (
                <p className="mt-4 text-sm text-muted">
                  See the release notes on GitHub for the full changelog.
                </p>
              )}

              {newer.length > 0 ? (
                <div className="mt-8">
                  <h3 className="text-xs font-semibold uppercase tracking-[0.2em] text-faint">
                    Earlier releases
                  </h3>
                  <ul className="mt-4 divide-y divide-line border-y border-line">
                    {newer.map((r) => (
                      <li key={r.tag}>
                        <a
                          href={r.htmlUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="flex items-center justify-between gap-4 py-4 text-sm transition-colors hover:text-fg-strong"
                        >
                          <span className="font-mono text-fg">{r.tag}</span>
                          <span className="text-faint">
                            {formatReleaseDate(r.publishedAt)}
                          </span>
                        </a>
                      </li>
                    ))}
                  </ul>
                </div>
              ) : null}
            </section>
          </div>

          {/* Sidebar */}
          <aside className="lg:sticky lg:top-24 lg:self-start">
            <Reveal>
              <div className="card p-7">
                <h2 className="text-base">Installation</h2>
                <ol className="mt-5 space-y-4">
                  {installSteps.map((step, i) => (
                    <li key={i} className="flex gap-4 text-sm text-muted">
                      <span className="grid size-6 shrink-0 place-items-center rounded-full border border-line text-xs tabular-nums text-faint">
                        {i + 1}
                      </span>
                      <span className="leading-relaxed">{step}</span>
                    </li>
                  ))}
                </ol>
              </div>
            </Reveal>

            <Reveal delay={0.05}>
              <dl className="mt-6 divide-y divide-line rounded-2xl border border-line bg-surface">
                <div className="flex items-center justify-between px-6 py-4">
                  <dt className="text-sm text-faint">Version</dt>
                  <dd className="text-sm text-fg">{release.version}</dd>
                </div>
                <div className="flex items-center justify-between px-6 py-4">
                  <dt className="text-sm text-faint">Minimum Android</dt>
                  <dd className="text-sm text-fg">
                    {site.android.minAndroidLabel}
                  </dd>
                </div>
                <div className="flex items-center justify-between px-6 py-4">
                  <dt className="text-sm text-faint">License</dt>
                  <dd className="text-sm text-fg">{site.license.spdx}</dd>
                </div>
                <div className="flex items-center justify-between px-6 py-4">
                  <dt className="text-sm text-faint">Size</dt>
                  <dd className="text-sm text-fg">
                    {primary ? formatBytes(primary.size) : "—"}
                  </dd>
                </div>
              </dl>
            </Reveal>

            <p className="mt-6 text-xs leading-relaxed text-faint">
              VISION is distributed as an open-source APK. It is not available
              on Google Play, and it is not affiliated with YouTube or Google.
            </p>
          </aside>
        </div>
      </div>
    </>
  );
}
