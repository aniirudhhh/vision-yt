import { DeviceFrame } from "@/components/ui/DeviceFrame";
import { Reveal } from "@/components/ui/Reveal";
import { SectionHeading } from "@/components/ui/SectionHeading";
import { screenshots } from "@/lib/site";

export function Showcase() {
  return (
    <section className="section border-t border-line">
      <div className="container-page">
        <SectionHeading
          eyebrow="Product Showcase"
          title="Every screen, considered."
          description="VISION keeps the interface quiet so the video stays the focus — a full-bleed home, a single morphing player surface, live search, and one calm library."
        />

        <div className="mt-16 grid gap-10 sm:grid-cols-2 lg:grid-cols-4">
          {screenshots.map((shot, i) => (
            <Reveal key={shot.label} delay={i * 0.06} className="flex flex-col">
              <DeviceFrame
                src={shot.src}
                alt={shot.alt}
                width={shot.width}
                height={shot.height}
                sizes="(max-width: 640px) 80vw, (max-width: 1024px) 40vw, 260px"
              />
              <div className="mt-6">
                <p className="text-xs font-semibold uppercase tracking-[0.2em] text-faint">
                  {shot.label}
                </p>
                <p className="mt-2 text-sm leading-relaxed text-muted">
                  {shot.description}
                </p>
              </div>
            </Reveal>
          ))}
        </div>
      </div>
    </section>
  );
}
