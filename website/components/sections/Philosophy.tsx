import { DeviceFrame } from "@/components/ui/DeviceFrame";
import { Reveal } from "@/components/ui/Reveal";
import { SectionHeading } from "@/components/ui/SectionHeading";
import { screenshots } from "@/lib/site";

const principles = [
  {
    title: "Monochrome by conviction",
    body: "A restrained palette keeps colour out of the way, so artwork, video, and type carry the screen.",
  },
  {
    title: "Motion with intent",
    body: "One morphing player surface and guarded transitions — motion that explains, never decorates.",
  },
  {
    title: "On-device first",
    body: "Playback, recommendations, and your library run locally; the optional YouTube session is encrypted on the device.",
  },
];

export function Philosophy() {
  const player = screenshots[1];
  return (
    <section className="section overflow-x-clip">
      <div className="container-page grid gap-16 lg:grid-cols-2 lg:items-center">
        <div>
          <SectionHeading
            eyebrow="Design Philosophy"
            title="Restraint is the feature."
            description="VISION is built for people who want to watch, not to manage an interface. Fewer surfaces, quieter type, and space to breathe."
          />

          <ul className="mt-10 space-y-8">
            {principles.map((p, i) => (
              <Reveal as="li" key={p.title} delay={i * 0.06}>
                <div className="border-l border-line pl-6">
                  <h3 className="text-base text-fg-strong">{p.title}</h3>
                  <p className="mt-1.5 max-w-md text-sm leading-relaxed text-muted">
                    {p.body}
                  </p>
                </div>
              </Reveal>
            ))}
          </ul>
        </div>

        <Reveal delay={0.1} className="mx-auto w-full max-w-[320px] lg:mx-0 lg:justify-self-end">
          <div className="relative">
            <div
              className="glow left-1/2 top-1/2 h-[320px] w-[320px] -translate-x-1/2 -translate-y-1/2"
              aria-hidden="true"
            />
            <DeviceFrame
              src={player.src}
              alt={player.alt}
              width={player.width}
              height={player.height}
              sizes="(max-width: 1024px) 70vw, 320px"
              className="relative"
            />
          </div>
        </Reveal>
      </div>
    </section>
  );
}
