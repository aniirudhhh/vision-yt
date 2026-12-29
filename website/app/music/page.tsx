import { ArrowUpRight } from "lucide-react";
import Image from "next/image";
import { ReleasePanel } from "@/components/download/ReleasePanel";
import { Button } from "@/components/ui/Button";
import { DeviceFrame } from "@/components/ui/DeviceFrame";
import { Icon } from "@/components/ui/Icon";
import { Reveal } from "@/components/ui/Reveal";
import { SectionHeading } from "@/components/ui/SectionHeading";
import { GithubIcon } from "@/components/ui/icons";
import { musicFeatures, musicInstallSteps } from "@/lib/content/music";
import {
  formatBytes,
  getLatestMusicRelease,
  getMusicRepoStats,
  getRecentMusicReleases,
} from "@/lib/github";
import { buildMetadata } from "@/lib/metadata";
import { SITE_URL, musicScreenshots, musicSite, musicThirdParty } from "@/lib/site";

export const metadata = buildMetadata({
  title: "VISION Music",
  description:
    "VISION Music (vision-music) for Android — dual-source audio, DJ-style AutoMix with optional ONNX beat and vocal models, official music videos, synced lyrics, and Smart Downloads.",
  path: "/music",
  keywords: [
    "VISION Music",
    "vision-music",
    "Android music player",
    "YouTube Music client",
    "AutoMix",
    "synced lyrics",
    "aniirudhhh",
    "APK",
  ],
});

const musicJsonLd = {
  "@context": "https://schema.org",
  "@type": "SoftwareApplication",
  name: `${musicSite.name} (vision-music)`,
  alternateName: ["VISION Music", "vision-music"],
  operatingSystem: "Android 8.0+",
  applicationCategory: "MultimediaApplication",
  description: musicSite.description,
  url: `${SITE_URL}/music`,
  downloadUrl: musicSite.github.latestRelease,
  codeRepository: musicSite.github.url,
  sameAs: [musicSite.github.url],
  offers: {
    "@type": "Offer",
    price: "0",
    priceCurrency: "USD",
  },
  author: {
    "@type": "Person",
    name: musicSite.github.owner,
    url: `https://github.com/${musicSite.github.owner}`,
  },
};

export default async function MusicPage() {
  const [release, recent, stats] = await Promise.all([
    getLatestMusicRelease(),
    getRecentMusicReleases(5),
    getMusicRepoStats(),
  ]);
  const primary =
    release.assets.find((a) => a.recommended) ?? release.assets[0];

  return (
    <>
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(musicJsonLd) }}
      />
      {/* Hero */}
      <section className="relative overflow-hidden pt-32 pb-20 sm:pt-40 sm:pb-24">
        <div
          className="grid-lines pointer-events-none absolute inset-0 opacity-70"
          aria-hidden="true"
        />
        <div
          className="glow left-1/2 top-0 h-[380px] w-[680px] -translate-x-1/2"
          aria-hidden="true"
        />

        <div className="container-page relative flex flex-col items-center text-center">
          <Reveal>
            <div className="size-24 overflow-hidden rounded-3xl border border-line-strong bg-ink-2 shadow-[var(--shadow-soft)] sm:size-28">
              <Image
                src={musicSite.logo.src}
                alt={musicSite.logo.alt}
                width={musicSite.logo.width}
                height={musicSite.logo.height}
                priority
                className="size-full object-cover"
              />
            </div>
          </Reveal>

          <Reveal delay={0.05} className="mt-7">
            <span className="eyebrow">{musicSite.positioning}</span>
          </Reveal>

          <Reveal delay={0.1}>
            <h1 className="mt-5 text-balance-tight text-4xl leading-[1.05] sm:text-6xl">
              {musicSite.name}
            </h1>
          </Reveal>

          <Reveal delay={0.12}>
            <p className="mt-3 text-lg text-fg sm:text-xl">
              {musicSite.tagline}
            </p>
          </Reveal>

          <Reveal delay={0.15}>
            <p className="mt-5 max-w-2xl text-base leading-relaxed text-muted sm:text-lg">
              {musicSite.description}
            </p>
          </Reveal>

          <Reveal delay={0.2}>
            <div className="mt-9 flex flex-col items-center gap-3 sm:flex-row">
              <Button href="#download-music" size="lg">
                Download for Android
              </Button>
              <Button href={musicSite.github.url} variant="secondary" size="lg">
                <GithubIcon className="size-4" />
                View on GitHub
              </Button>
            </div>
          </Reveal>

          <Reveal delay={0.25}>
            <p className="mt-6 text-xs text-faint">
              {release.source === "snapshot"
                ? "Last known release"
                : "Latest release"}{" "}
              {release.version}
              {primary ? ` · ${formatBytes(primary.size)}` : ""} ·{" "}
              {musicSite.android.minAndroidLabel} and up
              {stats.license ? ` · ${stats.license}` : ""}
            </p>
          </Reveal>
        </div>
      </section>

      {/* Feature grid */}
      <section className="section">
        <div className="container-page">
          <SectionHeading
            eyebrow="Capabilities"
            title="Built for uninterrupted listening."
            description="Everything you need for daily music, kept quiet, fast, and customizable."
          />

          <div className="mt-14 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {musicFeatures.map((feature, i) => (
              <Reveal key={feature.title} delay={(i % 3) * 0.05}>
                <div className="card flex h-full flex-col p-6">
                  <div className="grid size-10 place-items-center rounded-xl border border-line bg-surface-2 text-fg">
                    <Icon name={feature.icon} className="size-5" />
                  </div>
                  <h3 className="mt-5 text-base font-semibold text-fg-strong">
                    {feature.title}
                  </h3>
                  <p className="mt-2 text-sm leading-relaxed text-muted">
                    {feature.description}
                  </p>
                </div>
              </Reveal>
            ))}
          </div>
        </div>
      </section>

      {/* Optional screenshots showcase (renders automatically once screenshots are added) */}
      {musicScreenshots.length > 0 ? (
        <section className="section">
          <div className="container-page">
            <SectionHeading
              eyebrow="Interface"
              title="Dark AMOLED or crisp Light."
              description="Designed to keep artwork and controls front and center."
            />
            <div className="mt-14 grid gap-8 sm:grid-cols-2 lg:grid-cols-4">
              {musicScreenshots.map((shot, i) => (
                <Reveal key={shot.src} delay={i * 0.05}>
                  <figure className="flex flex-col items-center">
                    <DeviceFrame
                      src={shot.src}
                      alt={shot.alt}
                      width={shot.width}
                      height={shot.height}
                      sizes="(max-width: 640px) 80vw, (max-width: 1024px) 42vw, 240px"
                    />
                    <figcaption className="mt-4 text-center">
                      <p className="text-sm font-medium text-fg">{shot.label}</p>
                      <p className="mt-1 text-xs text-faint">
                        {shot.description}
                      </p>
                    </figcaption>
                  </figure>
                </Reveal>
              ))}
            </div>
          </div>
        </section>
      ) : null}

      {/* Download & checksums */}
      <section
        id="download-music"
        className="section scroll-mt-20"
      >
        <div className="container-page">
          <SectionHeading
            eyebrow="Download"
            title="Get VISION Music."
            description="Live release details, APK links, and SHA-256 checksums pulled directly from GitHub Releases."
          />
          <div className="mt-12">
            <ReleasePanel
              release={release}
              recent={recent}
              latestReleaseUrl={musicSite.github.latestRelease}
              minAndroidLabel={musicSite.android.minAndroidLabel}
              licenseLabel={stats.license}
              installSteps={musicInstallSteps}
              footnote="VISION Music is not available on Google Play and is not affiliated with YouTube, Google, or JioSaavn."
              extraNote="Optional ONNX beat and vocal models (~30.7 MB total) are downloaded on demand from Settings → AutoMix & transitions and never bundled inside the APK."
            />
          </div>
        </div>
      </section>

      {/* Credits */}
      <section className="section">
        <div className="container-page">
          <SectionHeading
            eyebrow="Built with"
            title="Credits & libraries"
            description="VISION Music stands on open-source tooling and thoughtful interface inspiration."
          />
          <div className="mt-12 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            {musicThirdParty.map((item) => (
              <a
                key={item.name}
                href={item.url}
                target="_blank"
                rel="noopener noreferrer"
                className="card group flex items-start justify-between gap-3 p-5 transition-colors hover:border-line-strong"
              >
                <div className="min-w-0">
                  <p className="text-sm font-semibold text-fg-strong">
                    {item.name}
                  </p>
                  <p className="mt-1 text-xs leading-relaxed text-muted">
                    {item.role}
                  </p>
                </div>
                <ArrowUpRight className="size-4 shrink-0 text-faint transition-colors group-hover:text-fg" />
              </a>
            ))}
          </div>
        </div>
      </section>
    </>
  );
}
