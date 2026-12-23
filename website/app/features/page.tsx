import type { Metadata } from "next";
import { ArrowRight } from "lucide-react";
import { PageHeader } from "@/components/layout/PageHeader";
import { DeviceFrame } from "@/components/ui/DeviceFrame";
import { Eyebrow, SectionHeading, StatusBadge } from "@/components/ui/SectionHeading";
import { Reveal, RevealGroup, RevealItem } from "@/components/ui/Reveal";
import { Icon } from "@/components/ui/Icon";
import { Button } from "@/components/ui/Button";
import { DownloadCTA } from "@/components/sections/DownloadCTA";
import { featureGroups } from "@/lib/content/features";
import { getLatestRelease } from "@/lib/github";
import { buildMetadata } from "@/lib/metadata";
import { cn } from "@/lib/utils";

export const metadata: Metadata = buildMetadata({
  title: "Features",
  description:
    "Every capability in VISION — a monochrome interface, a morphing player, playlists, watch history, offline downloads and on-device recommendations. Verified against the app and marked where still in beta.",
  path: "/features",
  keywords: [
    "VISION features",
    "offline downloads",
    "SponsorBlock",
    "background audio",
    "playlists",
    "watch history",
  ],
});

const groupScreenshots: Record<string, string | null> = {
  interface: "/screenshots/home.jpg",
  playback: "/screenshots/player.jpg",
  library: "/screenshots/library.jpg",
  downloads: "/screenshots/library.jpg",
  privacy: null,
};

const screenshotAlts: Record<string, string> = {
  interface:
    "VISION Home screen showing a full-bleed hero banner and dynamic filter chips.",
  playback:
    "VISION player screen showing minimal controls and a bottom-edge progress bar.",
  library:
    "VISION library screen showing history, saved and downloads tabs.",
};

export default async function FeaturesPage() {
  const release = await getLatestRelease();

  return (
    <>
      <PageHeader
        eyebrow="Features"
        title="Everything VISION does, in detail."
        description="Each capability below is implemented in the current release. Screenshots are taken from the real application, and features still in testing are clearly labelled beta."
        meta={
          <div className="flex flex-wrap gap-2 font-mono text-xs text-faint">
            <span className="rounded-full border border-line px-3 py-1">
              {featureGroups.length} groups
            </span>
            <span className="rounded-full border border-line px-3 py-1">
              {featureGroups.reduce((n, g) => n + g.features.length, 0)} features
            </span>
            <span className="rounded-full border border-line px-3 py-1">
              Verified against the app
            </span>
          </div>
        }
      />

      <div className="flex flex-col gap-28 pb-24 md:gap-36">
        {featureGroups.map((group, index) => {
          const screenshot = groupScreenshots[group.id] ?? null;
          const reversed = index % 2 === 1;
          const hasSplit = Boolean(screenshot);

          return (
            <section key={group.id} id={group.id} className="scroll-mt-28">
              <div className="container-page">
                {hasSplit ? (
                  <div className="grid items-start gap-14 lg:grid-cols-[0.85fr_1.15fr] lg:gap-20">
                    <Reveal
                      className={cn(
                        "lg:sticky lg:top-28",
                        reversed && "lg:order-2",
                      )}
                    >
                      <Eyebrow>{group.title}</Eyebrow>
                      <h2 className="mt-5 text-balance text-3xl font-semibold tracking-[-0.02em] text-fg sm:text-4xl">
                        {group.title}
                      </h2>
                      <p className="mt-5 text-pretty text-base leading-relaxed text-muted">
                        {group.summary}
                      </p>
                      <div className="mt-8 flex justify-start">
                        <DeviceFrame
                          src={screenshot!}
                          alt={screenshotAlts[group.id] ?? ""}
                          className="w-[62%] max-w-[280px]"
                          sizes="(max-width: 1024px) 50vw, 280px"
                        />
                      </div>
                    </Reveal>

                    <RevealGroup className="grid gap-px overflow-hidden rounded-2xl border border-line bg-line sm:grid-cols-2">
                      {group.features.map((feature) => (
                        <RevealItem key={feature.title} className="bg-ink">
                          <div className="flex h-full flex-col gap-4 p-7">
                            <span className="inline-flex h-10 w-10 items-center justify-center rounded-full border border-line bg-white/[0.03] text-fg">
                              <Icon name={feature.icon} className="h-4.5 w-4.5" />
                            </span>
                            <div className="flex items-center gap-2">
                              <h3 className="text-[0.9375rem] font-semibold tracking-[-0.01em] text-fg">
                                {feature.title}
                              </h3>
                              {feature.status === "beta" ? (
                                <StatusBadge>Beta</StatusBadge>
                              ) : null}
                            </div>
                            <p className="text-pretty text-sm leading-relaxed text-muted">
                              {feature.description}
                            </p>
                          </div>
                        </RevealItem>
                      ))}
                    </RevealGroup>
                  </div>
                ) : (
                  <>
                    <Reveal>
                      <SectionHeading
                        eyebrow={group.title}
                        title={group.summary}
                        align="center"
                        className="mx-auto max-w-3xl"
                      />
                    </Reveal>
                    <RevealGroup className="mx-auto mt-14 grid max-w-4xl gap-px overflow-hidden rounded-2xl border border-line bg-line sm:grid-cols-2">
                      {group.features.map((feature) => (
                        <RevealItem key={feature.title} className="bg-ink">
                          <div className="flex h-full flex-col gap-4 p-8">
                            <span className="inline-flex h-10 w-10 items-center justify-center rounded-full border border-line bg-white/[0.03] text-fg">
                              <Icon name={feature.icon} className="h-4.5 w-4.5" />
                            </span>
                            <div className="flex items-center gap-2">
                              <h3 className="text-[0.9375rem] font-semibold tracking-[-0.01em] text-fg">
                                {feature.title}
                              </h3>
                              {feature.status === "beta" ? (
                                <StatusBadge>Beta</StatusBadge>
                              ) : null}
                            </div>
                            <p className="text-pretty text-sm leading-relaxed text-muted">
                              {feature.description}
                            </p>
                          </div>
                        </RevealItem>
                      ))}
                    </RevealGroup>
                  </>
                )}
              </div>
            </section>
          );
        })}
      </div>

      <section className="border-t border-line bg-surface/60">
        <div className="container-page py-16 text-center">
          <Eyebrow className="justify-center">Keep exploring</Eyebrow>
          <h2 className="mx-auto mt-5 max-w-2xl text-balance text-2xl font-semibold tracking-[-0.02em] text-fg sm:text-3xl">
            Questions about a specific feature?
          </h2>
          <p className="mx-auto mt-4 max-w-xl text-pretty text-sm leading-relaxed text-muted">
            The FAQ covers installation, playback, downloads, privacy and
            troubleshooting in plain language.
          </p>
          <div className="mt-8 flex flex-wrap justify-center gap-3">
            <Button href="/faq" variant="secondary">
              Read the FAQ
            </Button>
            <Button
              href="/download"
              iconRight={<ArrowRight className="h-4 w-4 transition-transform duration-300 group-hover:translate-x-0.5" />}
            >
              Download VISION
            </Button>
          </div>
        </div>
      </section>

      <DownloadCTA release={release} />
    </>
  );
}
