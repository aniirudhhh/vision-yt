import type { Metadata } from "next";
import { ArrowUpRight, Calendar, HardDrive, Package, ShieldCheck } from "lucide-react";
import { PageHeader } from "@/components/layout/PageHeader";
import { Button } from "@/components/ui/Button";
import { Eyebrow, StatusBadge } from "@/components/ui/SectionHeading";
import { Reveal } from "@/components/ui/Reveal";
import { CopyButton } from "@/components/ui/CopyButton";
import { GithubIcon } from "@/components/ui/icons";
import { site } from "@/lib/site";
import {
  extractHighlights,
  formatBytes,
  formatReleaseDate,
  getLatestRelease,
  shortVersion,
} from "@/lib/github";
import { buildMetadata } from "@/lib/metadata";

export const metadata: Metadata = buildMetadata({
  title: "Download",
  description:
    "Download the latest signed APK of VISION for Android 8.0+. Version information, file sizes, SHA-256 checksums, installation steps and the release changelog — sourced from GitHub Releases.",
  path: "/download",
  keywords: ["VISION APK", "download VISION", "Android APK", "GitHub releases"],
});

const installSteps = [
  {
    title: "Download the APK",
    body: "Tap the download button below to get the recommended signed APK from GitHub Releases. Keep the file handy in your device's Downloads folder.",
  },
  {
    title: "Allow the install",
    body: "When you open the file, Android will ask you to allow installs from this source the first time. Enable it, then confirm.",
  },
  {
    title: "Install VISION",
    body: "Confirm the install and VISION appears in your app drawer. No account or sign-in is required to start watching.",
  },
  {
    title: "Keep it up to date",
    body: "From v0.1.9 onward, open Settings → About → Check for updates to update in place. New builds share the same signing key, so no uninstall is needed.",
  },
];

export default async function DownloadPage() {
  const release = await getLatestRelease();
  const version = shortVersion(release.tag);
  const highlights = extractHighlights(release.body);
  const recommended = release.assets.find((a) => !a.isUnminified) ?? release.assets[0] ?? null;

  const summary = [
    { label: "Version", value: version, icon: <Package className="h-4 w-4" /> },
    {
      label: "Released",
      value: formatReleaseDate(release.publishedAt),
      icon: <Calendar className="h-4 w-4" />,
    },
    {
      label: "Size",
      value: recommended ? formatBytes(recommended.sizeBytes) : "—",
      icon: <HardDrive className="h-4 w-4" />,
    },
    {
      label: "Minimum Android",
      value: `${site.android.minSdk} (${site.android.minAndroidLabel})`,
      icon: <ShieldCheck className="h-4 w-4" />,
    },
  ];

  return (
    <>
      <PageHeader
        eyebrow="Download"
        title={`VISION ${version} for Android.`}
        description="Signed, R8-optimised, and installed straight over any previous build. Release metadata below is read live from the project's GitHub Releases."
        meta={
          <div className="flex flex-wrap items-center gap-2">
            <StatusBadge className="border-line-2">Latest stable</StatusBadge>
            <StatusBadge>{site.license.spdx}</StatusBadge>
            <StatusBadge>{site.positioning}</StatusBadge>
          </div>
        }
      >
        <div className="flex flex-wrap items-center gap-3">
          {recommended ? (
            <Button
              href={recommended.downloadUrl}
              external
              size="lg"
              iconLeft={<Package className="h-4 w-4" />}
            >
              Download APK · {formatBytes(recommended.sizeBytes)}
            </Button>
          ) : null}
          <Button
            href={release.htmlUrl}
            external
            variant="secondary"
            size="lg"
            iconRight={<ArrowUpRight className="h-4 w-4" />}
          >
            View release notes
          </Button>
        </div>
      </PageHeader>

      {/* Summary */}
      <section className="container-page pb-20">
        <Reveal>
          <dl className="grid gap-px overflow-hidden rounded-2xl border border-line bg-line sm:grid-cols-2 lg:grid-cols-4">
            {summary.map((item) => (
              <div key={item.label} className="bg-ink p-6">
                <dt className="flex items-center gap-2 text-faint">
                  {item.icon}
                  <span className="eyebrow">{item.label}</span>
                </dt>
                <dd className="mt-3 text-lg font-medium tracking-[-0.01em] text-fg">
                  {item.value}
                </dd>
              </div>
            ))}
          </dl>
        </Reveal>

        {/* Assets */}
        <div className="mt-16">
          <h2 className="text-xl font-semibold tracking-[-0.01em] text-fg sm:text-2xl">
            Download options
          </h2>
          <p className="mt-3 max-w-2xl text-sm leading-relaxed text-muted">
            Both builds are signed with the same key and update over each other.
            The R8-optimised build is smaller and recommended; the unminified
            build is larger and intended for testing and comparison.
          </p>

          <div className="mt-8 flex flex-col gap-px overflow-hidden rounded-2xl border border-line bg-line">
            {release.assets.length === 0 ? (
              <div className="bg-ink p-8 text-sm text-muted">
                No downloadable assets are listed for this release. Browse all
                releases on GitHub.
              </div>
            ) : (
              release.assets.map((asset) => (
                <div
                  key={asset.name}
                  className="flex flex-col gap-5 bg-ink p-6 sm:flex-row sm:items-center sm:justify-between"
                >
                  <div className="flex min-w-0 flex-col gap-2">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="truncate font-mono text-sm text-fg">
                        {asset.name}
                      </span>
                      {!asset.isUnminified ? (
                        <StatusBadge className="border-line-2 text-fg">
                          Recommended
                        </StatusBadge>
                      ) : (
                        <StatusBadge>Testing</StatusBadge>
                      )}
                    </div>
                    <div className="flex flex-wrap items-center gap-x-4 gap-y-1 font-mono text-xs text-faint">
                      <span>{formatBytes(asset.sizeBytes)}</span>
                      <span className="text-line-2">·</span>
                      <span>
                        {asset.isUnminified
                          ? "Unminified / no R8"
                          : "R8-optimised"}
                      </span>
                    </div>
                    {asset.sha256 ? (
                      <div className="mt-1 flex items-center gap-2">
                        <span className="eyebrow shrink-0">SHA-256</span>
                        <code className="min-w-0 break-all font-mono text-[0.6875rem] leading-relaxed text-faint">
                          {asset.sha256}
                        </code>
                        <CopyButton value={asset.sha256} label="Copy checksum" />
                      </div>
                    ) : null}
                  </div>
                  <Button
                    href={asset.downloadUrl}
                    external
                    variant={asset.isUnminified ? "secondary" : "primary"}
                    className="shrink-0"
                  >
                    Download
                  </Button>
                </div>
              ))
            )}
          </div>
        </div>

        {/* Installation */}
        <div className="mt-20 grid gap-14 lg:grid-cols-[0.8fr_1.2fr]">
          <Reveal>
            <div className="lg:sticky lg:top-28">
              <Eyebrow>Installation</Eyebrow>
              <h2 className="mt-5 text-2xl font-semibold tracking-[-0.02em] text-fg sm:text-3xl">
                Install in four steps.
              </h2>
              <p className="mt-5 text-sm leading-relaxed text-muted">
                VISION is distributed directly, outside the Play Store. The
                steps below apply to a clean install on a supported device.
              </p>
            </div>
          </Reveal>

          <ol className="flex flex-col gap-px overflow-hidden rounded-2xl border border-line bg-line">
            {installSteps.map((step, i) => (
              <li key={step.title} className="flex gap-5 bg-ink p-7">
                <span className="font-mono text-xs text-faint">
                  {String(i + 1).padStart(2, "0")}
                </span>
                <div className="flex flex-col gap-2">
                  <h3 className="text-[0.9375rem] font-semibold text-fg">
                    {step.title}
                  </h3>
                  <p className="text-pretty text-sm leading-relaxed text-muted">
                    {step.body}
                  </p>
                </div>
              </li>
            ))}
          </ol>
        </div>

        {/* Changelog */}
        {highlights.length > 0 ? (
          <div className="mt-20">
            <div className="flex flex-wrap items-end justify-between gap-4">
              <div>
                <Eyebrow>Release notes</Eyebrow>
                <h2 className="mt-4 text-2xl font-semibold tracking-[-0.02em] text-fg sm:text-3xl">
                  What&apos;s in {version}
                </h2>
              </div>
              <Button
                href={release.htmlUrl}
                external
                variant="ghost"
                size="sm"
                iconRight={<ArrowUpRight className="h-4 w-4" />}
              >
                Full changelog on GitHub
              </Button>
            </div>

            <ul className="mt-8 grid gap-px overflow-hidden rounded-2xl border border-line bg-line sm:grid-cols-2">
              {highlights.map((item) => (
                <li
                  key={item}
                  className="flex gap-3 bg-ink p-5 text-sm leading-relaxed text-muted"
                >
                  <span
                    aria-hidden
                    className="mt-2 h-1 w-1 shrink-0 rounded-full bg-line-2"
                  />
                  <span>{item}</span>
                </li>
              ))}
            </ul>
          </div>
        ) : null}

        {/* Source note */}
        <div className="mt-16 flex flex-col gap-4 rounded-2xl border border-line bg-surface p-6 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex flex-col gap-1.5">
            <p className="text-sm text-fg">
              Release data is sourced from GitHub Releases.
            </p>
            <p className="text-xs text-faint">
              {release.source === "github"
                ? "Version, sizes and checksums shown here were fetched live from the public repository API."
                : "The live GitHub API could not be reached, so a verified snapshot of the latest published release is shown instead."}
            </p>
          </div>
          <Button
            href={site.github.releases}
            external
            variant="secondary"
            size="sm"
            iconLeft={<GithubIcon className="h-4 w-4" />}
          >
            All releases
          </Button>
        </div>
      </section>
    </>
  );
}
