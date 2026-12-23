import { Eyebrow } from "@/components/ui/SectionHeading";
import { Reveal, RevealGroup, RevealItem } from "@/components/ui/Reveal";

const pillars = [
  {
    index: "01",
    title: "Simplicity",
    body: "Fewer controls, presented clearly. The essential actions — play, seek, save, download — are always within reach, and everything else waits until you ask for it.",
  },
  {
    index: "02",
    title: "Minimalism",
    body: "A monochrome palette, generous spacing and restrained motion. Colour is used deliberately, not decoratively, so the interface stays calm over long sessions.",
  },
  {
    index: "03",
    title: "Distraction-free viewing",
    body: "No ads, no recommendation traps, no autoplaying next-up you didn't ask for. VISION is designed to end when you choose to end it.",
  },
  {
    index: "04",
    title: "Open by default",
    body: "The entire application is open source. Recommendations run on your device, and there is no VISION-operated backend collecting your activity.",
  },
];

export function Philosophy() {
  return (
    <section className="section relative">
      <div className="container-page">
        <Reveal>
          <div className="max-w-2xl">
            <Eyebrow>Design philosophy</Eyebrow>
            <h2 className="mt-5 text-balance text-3xl font-semibold tracking-[-0.02em] text-fg sm:text-4xl md:text-[2.75rem] md:leading-[1.1]">
              Built to disappear into the background.
            </h2>
            <p className="mt-5 text-pretty text-base leading-relaxed text-muted">
              VISION starts from a simple idea: watching should feel quiet. The
              interface recedes, playback is dependable, and the software respects
              both your attention and your data.
            </p>
          </div>
        </Reveal>

        <RevealGroup className="mt-16 grid gap-10 sm:grid-cols-2 lg:grid-cols-4 lg:gap-8">
          {pillars.map((pillar) => (
            <RevealItem key={pillar.index}>
              <div className="flex flex-col gap-4 border-t border-line pt-6">
                <span className="font-mono text-xs text-faint">{pillar.index}</span>
                <h3 className="text-lg font-semibold tracking-[-0.01em] text-fg">
                  {pillar.title}
                </h3>
                <p className="text-pretty text-sm leading-relaxed text-muted">
                  {pillar.body}
                </p>
              </div>
            </RevealItem>
          ))}
        </RevealGroup>
      </div>
    </section>
  );
}
