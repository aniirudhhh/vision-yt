import type { Metadata } from "next";
import { ArrowUpRight, Scale } from "lucide-react";
import { PageHeader } from "@/components/layout/PageHeader";
import { Eyebrow, SectionHeading } from "@/components/ui/SectionHeading";
import { Reveal, RevealGroup, RevealItem } from "@/components/ui/Reveal";
import { Button } from "@/components/ui/Button";
import { OpenSource } from "@/components/sections/OpenSource";
import { Philosophy } from "@/components/sections/Philosophy";
import { GithubIcon } from "@/components/ui/icons";
import { Wordmark } from "@/components/layout/Wordmark";
import { site } from "@/lib/site";
import { getRepoStats } from "@/lib/github";
import { buildMetadata } from "@/lib/metadata";

export const metadata: Metadata = buildMetadata({
  title: "About",
  description:
    "About VISION: what it is, its design philosophy, its open-source commitment, the GPL-3.0 license, third-party attribution, and how to get support. VISION is independent and not affiliated with YouTube or Google.",
  path: "/about",
  keywords: ["about VISION", "open source", "GPL-3.0", "attribution"],
});

export default async function AboutPage() {
  const stats = await getRepoStats();

  return (
    <>
      <PageHeader
        eyebrow="About"
        title="A small project with a clear point of view."
        description="VISION is an independent, open-source Android client built around simplicity, dependable playback, and a calm monochrome interface."
        meta={
          <div className="flex flex-wrap items-center gap-2 font-mono text-xs text-faint">
            <span className="rounded-full border border-line px-3 py-1">
              {site.github.owner}/{site.github.repo}
            </span>
            <span className="rounded-full border border-line px-3 py-1">
              {site.license.spdx}
            </span>
          </div>
        }
      >
        <div className="flex flex-wrap gap-3">
          <Button
            href={site.github.url}
            external
            iconLeft={<GithubIcon className="h-4 w-4" />}
          >
            Visit the repository
          </Button>
          <Button href={site.github.issues} external variant="secondary">
            Report an issue
          </Button>
        </div>
      </PageHeader>

      {/* What it is */}
      <section className="container-page pb-8">
        <Reveal>
          <div className="card grid gap-12 p-8 sm:p-12 lg:grid-cols-[1fr_0.8fr] lg:items-center">
            <div>
              <Eyebrow>What VISION is</Eyebrow>
              <h2 className="mt-5 text-balance text-2xl font-semibold tracking-[-0.02em] text-fg sm:text-3xl">
                An open-source YouTube client for Android.
              </h2>
              <div className="mt-6 flex flex-col gap-4 text-pretty text-sm leading-relaxed text-muted">
                <p>
                  VISION is a native Android application built with Kotlin and
                  Jetpack Compose. Video streams are extracted on the device, and
                  recommendations are computed locally — there is no VISION
                  server involved in what you watch.
                </p>
                <p>
                  It supports Android 8.0 (API {site.android.minSdk}) and newer,
                  and is distributed as a signed APK through GitHub Releases. The
                  app is engineered for a quiet, distraction-free session: a
                  single morphing player, an always-visible progress bar, and an
                  interface that stays out of the way.
                </p>
              </div>
            </div>
            <div className="flex items-center justify-center">
              <div className="flex w-full max-w-xs flex-col items-center gap-6 rounded-2xl border border-line bg-ink p-10">
                <Wordmark className="text-3xl text-fg" />
                <p className="text-center text-xs leading-relaxed text-faint">
                  {site.positioning}
                </p>
              </div>
            </div>
          </div>
        </Reveal>
      </section>

      <Philosophy />

      <section className="container-page pb-24">
        <Reveal>
          <div className="card p-8 sm:p-12">
            <div className="flex flex-col gap-6 sm:flex-row sm:items-start sm:justify-between">
              <div className="max-w-2xl">
                <Eyebrow>License</Eyebrow>
                <h2 className="mt-5 text-2xl font-semibold tracking-[-0.02em] text-fg sm:text-3xl">
                  Released under {site.license.name}.
                </h2>
                <p className="mt-5 text-pretty text-sm leading-relaxed text-muted">
                  VISION&apos;s source code is free software licensed under the
                  GNU General Public License v3.0 ({site.license.spdx}). You may
                  run, study, share and modify it under the terms of that license.
                  Third-party components retain their own licenses and
                  attribution requirements.
                </p>
              </div>
              <a
                href={site.github.license}
                target="_blank"
                rel="noreferrer noopener"
                className="group inline-flex shrink-0 items-center gap-3 rounded-2xl border border-line bg-ink px-5 py-4 transition-colors hover:border-line-2"
              >
                <Scale className="h-5 w-5 text-muted transition-colors group-hover:text-fg" />
                <span className="flex flex-col">
                  <span className="eyebrow">Full text</span>
                  <span className="mt-1 text-sm text-fg">
                    LICENSE on GitHub
                  </span>
                </span>
                <ArrowUpRight className="h-4 w-4 text-faint transition-transform duration-300 group-hover:-translate-y-0.5 group-hover:translate-x-0.5 group-hover:text-fg" />
              </a>
            </div>
          </div>
        </Reveal>
      </section>

      <OpenSource stats={stats} />

      {/* Attribution */}
      <section className="section">
        <div className="container-page">
          <Reveal>
            <SectionHeading
              eyebrow="Attribution"
              title="Built on the work of others."
              description="VISION stands on open-source libraries and community services. Their names and marks belong to their respective owners and are used here for identification and attribution."
            />
          </Reveal>

          <RevealGroup className="mt-14 grid gap-px overflow-hidden rounded-2xl border border-line bg-line sm:grid-cols-2 lg:grid-cols-3">
            {site.thirdParty.map((item) => (
              <RevealItem key={item.name} className="bg-ink">
                <a
                  href={item.url}
                  target="_blank"
                  rel="noreferrer noopener"
                  className="group flex h-full flex-col gap-2 p-7 transition-colors duration-400 hover:bg-white/[0.02]"
                >
                  <div className="flex items-center justify-between gap-4">
                    <h3 className="text-[0.9375rem] font-semibold text-fg">
                      {item.name}
                    </h3>
                    <ArrowUpRight className="h-4 w-4 shrink-0 text-faint transition-transform duration-300 group-hover:-translate-y-0.5 group-hover:translate-x-0.5 group-hover:text-fg" />
                  </div>
                  <p className="text-pretty text-sm leading-relaxed text-muted">
                    {item.role}
                  </p>
                </a>
              </RevealItem>
            ))}
          </RevealGroup>
        </div>
      </section>

      {/* Contact */}
      <section className="border-t border-line bg-surface/60">
        <div className="container-page py-16">
          <div className="grid gap-10 md:grid-cols-[1fr_auto] md:items-center">
            <div>
              <Eyebrow>Contact &amp; support</Eyebrow>
              <h2 className="mt-5 text-2xl font-semibold tracking-[-0.02em] text-fg sm:text-3xl">
                Support happens in the open.
              </h2>
              <p className="mt-4 max-w-xl text-pretty text-sm leading-relaxed text-muted">
                Bug reports, feature requests and questions are handled through
                the public issue tracker, so answers are visible to everyone.
              </p>
            </div>
            <div className="flex flex-wrap gap-3">
              <Button
                href={site.github.issues}
                external
                iconLeft={<GithubIcon className="h-4 w-4" />}
              >
                Issue tracker
              </Button>
              <Button href={site.github.url} external variant="secondary">
                Source code
              </Button>
            </div>
          </div>

          <p className="mt-12 max-w-4xl border-t border-line pt-8 text-xs leading-relaxed text-faint">
            VISION is an independent, open-source project and is not affiliated
            with, endorsed by, or connected to YouTube or Google. YouTube is a
            trademark of Google LLC. All other trademarks referenced on this site
            belong to their respective owners.
          </p>
        </div>
      </section>
    </>
  );
}
