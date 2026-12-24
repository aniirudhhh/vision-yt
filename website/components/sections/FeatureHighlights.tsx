import { Icon } from "@/components/ui/Icon";
import { Reveal } from "@/components/ui/Reveal";
import { SectionHeading } from "@/components/ui/SectionHeading";
import { allFeatures } from "@/lib/content/features";
import { cn } from "@/lib/utils";

const HIGHLIGHTS = [
  "Single-surface player",
  "SponsorBlock segments",
  "Synced lyrics",
  "Flexible downloads",
  "In-app updater",
  "On-device by default",
];

export function FeatureHighlights() {
  const items = HIGHLIGHTS.map((title) =>
    allFeatures.find((f) => f.title === title),
  ).filter((f): f is NonNullable<typeof f> => Boolean(f));

  return (
    <section className="section border-t border-line">
      <div className="container-page">
        <SectionHeading
          eyebrow="Features"
          title="Built around playback, not around chrome."
          description="A focused set of capabilities drawn from the shipped Android app — nothing speculative, nothing promised that isn't there."
        />

        <div className="mt-16 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {items.map((feature, i) => (
            <Reveal key={feature.title} delay={(i % 3) * 0.05}>
              <article className="card h-full p-7 transition-colors duration-300 hover:border-line-strong">
                <span className="grid size-11 place-items-center rounded-xl border border-line bg-surface-2 text-fg">
                  <Icon name={feature.icon} className="size-5" />
                </span>
                <h3 className="mt-5 flex items-center gap-2 text-lg">
                  {feature.title}
                  {feature.status === "beta" ? (
                    <span className={cn("rounded-full border border-line px-2 py-0.5 text-[0.65rem] font-medium uppercase tracking-wider text-faint")}>
                      Beta
                    </span>
                  ) : null}
                </h3>
                <p className="mt-2.5 text-sm leading-relaxed text-muted">
                  {feature.description}
                </p>
              </article>
            </Reveal>
          ))}
        </div>
      </div>
    </section>
  );
}
