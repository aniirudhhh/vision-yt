import { ArrowUpRight, GitFork, Scale, Star } from "lucide-react";
import { Button } from "@/components/ui/Button";
import { Eyebrow } from "@/components/ui/SectionHeading";
import { GithubIcon } from "@/components/ui/icons";
import { Reveal } from "@/components/ui/Reveal";
import { site } from "@/lib/site";
import type { RepoStats } from "@/lib/github";

export function OpenSource({ stats }: { stats: RepoStats | null }) {
  const tiles = [
    {
      label: "Repository",
      value: `${site.github.owner}/${site.github.repo}`,
      icon: <GithubIcon className="h-4 w-4" />,
      href: site.github.url,
    },
    {
      label: "License",
      value: site.license.spdx,
      icon: <Scale className="h-4 w-4" />,
      href: site.github.license,
    },
    {
      label: "Report an issue",
      value: "Issue tracker",
      icon: <ArrowUpRight className="h-4 w-4" />,
      href: site.github.issues,
    },
  ];

  return (
    <section className="section relative border-y border-line bg-surface/60">
      <div className="container-page">
        <div className="grid gap-16 lg:grid-cols-[1.05fr_0.95fr] lg:items-center">
          <Reveal>
            <div>
              <Eyebrow>Open source</Eyebrow>
              <h2 className="mt-5 text-balance text-3xl font-semibold tracking-[-0.02em] text-fg sm:text-4xl md:text-[2.75rem] md:leading-[1.1]">
                Free, open, and yours to inspect.
              </h2>
              <p className="mt-6 text-pretty text-base leading-relaxed text-muted">
                VISION is released under the GNU General Public License v3.0.
                The complete source — the player, the on-device extraction, and
                the recommendation engine — is public. Read it, build it, fork
                it, or contribute back.
              </p>

              <div className="mt-8 flex flex-wrap gap-3">
                <Button
                  href={site.github.url}
                  external
                  iconLeft={<GithubIcon className="h-4 w-4" />}
                >
                  View source
                </Button>
                <Button href={site.github.issues} external variant="secondary">
                  Report an issue
                </Button>
              </div>

              {stats ? (
                <div className="mt-8 flex items-center gap-6 font-mono text-xs text-faint">
                  <span className="inline-flex items-center gap-2">
                    <Star className="h-3.5 w-3.5" />
                    {stats.stars} stars
                  </span>
                  <span className="inline-flex items-center gap-2">
                    <GitFork className="h-3.5 w-3.5" />
                    {stats.forks} forks
                  </span>
                  <span className="inline-flex items-center gap-2">
                    <Scale className="h-3.5 w-3.5" />
                    {site.license.spdx}
                  </span>
                </div>
              ) : null}
            </div>
          </Reveal>

          <Reveal delay={0.1}>
            <div className="flex flex-col gap-px overflow-hidden rounded-2xl border border-line bg-line">
              {tiles.map((tile) => (
                <a
                  key={tile.label}
                  href={tile.href}
                  target="_blank"
                  rel="noreferrer noopener"
                  className="group flex items-center justify-between gap-6 bg-ink p-6 transition-colors duration-400 hover:bg-white/[0.02]"
                >
                  <span className="flex items-center gap-4">
                    <span className="inline-flex h-9 w-9 items-center justify-center rounded-full border border-line text-muted transition-colors group-hover:text-fg">
                      {tile.icon}
                    </span>
                    <span className="flex flex-col">
                      <span className="eyebrow">{tile.label}</span>
                      <span className="mt-1 text-sm text-fg">{tile.value}</span>
                    </span>
                  </span>
                  <ArrowUpRight className="h-4 w-4 shrink-0 text-faint transition-transform duration-300 group-hover:-translate-y-0.5 group-hover:translate-x-0.5 group-hover:text-fg" />
                </a>
              ))}
            </div>
          </Reveal>
        </div>
      </div>
    </section>
  );
}
