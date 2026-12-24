import { PageHeader } from "@/components/layout/PageHeader";
import { DownloadCTA } from "@/components/sections/DownloadCTA";
import { DeviceFrame } from "@/components/ui/DeviceFrame";
import { Icon } from "@/components/ui/Icon";
import { Reveal } from "@/components/ui/Reveal";
import { featureGroups } from "@/lib/content/features";
import { buildMetadata } from "@/lib/metadata";
import { screenshots } from "@/lib/site";
import { cn } from "@/lib/utils";

export const metadata = buildMetadata({
  title: "Features",
  description:
    "Everything VISION ships with: a single-surface player, SponsorBlock segments, synced lyrics, offline downloads, on-device recommendations, and a monochrome interface.",
  path: "/features",
  keywords: [
    "VISION features",
    "Android video player",
    "SponsorBlock",
    "offline downloads",
    "synced lyrics",
  ],
});

export default function FeaturesPage() {
  return (
    <>
      <PageHeader
        eyebrow="Features"
        title="Everything it does, and nothing it doesn't."
        description="Each capability below is drawn from the shipped VISION Android app. No roadmap promises, no invented statistics — just what is actually there."
      />

      <div className="container-page py-20 sm:py-24">
        <div className="space-y-28">
          {featureGroups.map((group, index) => {
            const shot = group.screenshot
              ? screenshots.find((s) => s.label === group.screenshot)
              : undefined;
            const reversed = index % 2 === 1;

            return (
              <section
                key={group.id}
                id={group.id}
                className="scroll-mt-24 overflow-x-clip"
              >
                <div
                  className={cn(
                    "grid gap-12 lg:grid-cols-2 lg:items-center lg:gap-20",
                  )}
                >
                  <div className={cn(reversed && "lg:order-2")}>
                    <span className="eyebrow">{group.eyebrow}</span>
                    <h2 className="mt-4 text-balance-tight text-3xl leading-[1.1] sm:text-4xl">
                      {group.title}
                    </h2>
                    <p className="mt-5 max-w-lg text-base leading-relaxed text-muted">
                      {group.summary}
                    </p>

                    <ul className="mt-10 grid gap-x-8 gap-y-7 sm:grid-cols-2">
                      {group.features.map((feature, i) => (
                        <Reveal as="li" key={feature.title} delay={(i % 2) * 0.05}>
                          <span className="grid size-10 place-items-center rounded-xl border border-line bg-surface-2 text-fg">
                            <Icon name={feature.icon} className="size-[18px]" />
                          </span>
                          <h3 className="mt-4 flex flex-wrap items-center gap-2 text-base">
                            {feature.title}
                            {feature.status === "beta" ? (
                              <span className="rounded-full border border-line px-2 py-0.5 text-[0.6rem] font-medium uppercase tracking-wider text-faint">
                                Beta
                              </span>
                            ) : null}
                          </h3>
                          <p className="mt-2 text-sm leading-relaxed text-muted">
                            {feature.description}
                          </p>
                        </Reveal>
                      ))}
                    </ul>
                  </div>

                  {shot ? (
                    <Reveal
                      delay={0.1}
                      className={cn(
                        "mx-auto w-full max-w-[320px]",
                        reversed && "lg:order-1",
                      )}
                    >
                      <div className="relative">
                        <div
                          className="glow left-1/2 top-1/2 h-[320px] w-[320px] -translate-x-1/2 -translate-y-1/2"
                          aria-hidden="true"
                        />
                        <DeviceFrame
                          src={shot.src}
                          alt={shot.alt}
                          width={shot.width}
                          height={shot.height}
                          sizes="(max-width: 1024px) 70vw, 320px"
                          className="relative"
                        />
                      </div>
                    </Reveal>
                  ) : (
                    <div
                      aria-hidden="true"
                      className="hidden lg:block lg:order-1"
                    />
                  )}
                </div>
              </section>
            );
          })}
        </div>
      </div>

      <DownloadCTA />
    </>
  );
}
