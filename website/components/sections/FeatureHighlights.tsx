import { ArrowRight } from "lucide-react";
import { Button } from "@/components/ui/Button";
import { Eyebrow } from "@/components/ui/SectionHeading";
import { Icon } from "@/components/ui/Icon";
import { Reveal, RevealGroup, RevealItem } from "@/components/ui/Reveal";

const highlights = [
  {
    icon: "Moon",
    title: "Minimal monochrome interface",
    body: "An AMOLED black theme with eight accent presets, set in JetBrains Sans. Nothing competes with the video.",
  },
  {
    icon: "Smartphone",
    title: "Thoughtful playback",
    body: "One morphing player across fullscreen, portrait, floating mini-player and Picture-in-Picture, with background audio.",
  },
  {
    icon: "ListMusic",
    title: "Playlists & queue",
    body: "Local playlists with Play all and Shuffle, plus an interactive Up Next queue you can reorder and repeat.",
  },
  {
    icon: "History",
    title: "Watch history & Continue Watching",
    body: "A full history that remembers your position, and unfinished videos that reopen paused where you left off.",
  },
  {
    icon: "Download",
    title: "Offline downloads",
    body: "Save audio only or video up to 4K, transferred in parallel and kept in private app storage for offline playback.",
  },
  {
    icon: "Sparkles",
    title: "Related discovery",
    body: "On-device recommendations, dynamic Watch-Next filters and related videos — all ranked locally, no account needed.",
  },
];

export function FeatureHighlights() {
  return (
    <section className="section relative border-y border-line bg-surface/60">
      <div className="container-page">
        <Reveal>
          <div className="flex flex-col items-start justify-between gap-8 md:flex-row md:items-end">
            <div className="max-w-xl">
              <Eyebrow>What it does</Eyebrow>
              <h2 className="mt-5 text-balance text-3xl font-semibold tracking-[-0.02em] text-fg sm:text-4xl">
                Considered in every corner.
              </h2>
              <p className="mt-5 text-pretty text-base leading-relaxed text-muted">
                Every feature below is implemented and shipped in the current
                release. Explore the full breakdown &mdash; including what&rsquo;s
                still in beta &mdash; on the features page.
              </p>
            </div>
            <Button
              href="/features"
              variant="secondary"
              iconRight={<ArrowRight className="h-4 w-4 transition-transform duration-300 group-hover:translate-x-0.5" />}
            >
              All features
            </Button>
          </div>
        </Reveal>

        <RevealGroup className="mt-14 grid gap-px overflow-hidden rounded-2xl border border-line bg-line sm:grid-cols-2 lg:grid-cols-3">
          {highlights.map((feature) => (
            <RevealItem key={feature.title} className="bg-ink">
              <div className="group flex h-full flex-col gap-4 p-8 transition-colors duration-500 hover:bg-white/[0.02]">
                <span className="inline-flex h-11 w-11 items-center justify-center rounded-full border border-line bg-white/[0.03] text-fg transition-colors duration-500 group-hover:border-line-2">
                  <Icon name={feature.icon} className="h-5 w-5" />
                </span>
                <h3 className="text-base font-semibold tracking-[-0.01em] text-fg">
                  {feature.title}
                </h3>
                <p className="text-pretty text-sm leading-relaxed text-muted">
                  {feature.body}
                </p>
              </div>
            </RevealItem>
          ))}
        </RevealGroup>
      </div>
    </section>
  );
}
