import { DeviceFrame } from "@/components/ui/DeviceFrame";
import { SectionHeading } from "@/components/ui/SectionHeading";
import { Reveal } from "@/components/ui/Reveal";
import { Eyebrow } from "@/components/ui/SectionHeading";
import { cn } from "@/lib/utils";

const showcase = [
  {
    id: "home",
    src: "/screenshots/home.jpg",
    alt: "VISION Home screen showing a full-bleed hero banner, YouTube-style filter chips, and a frosted bottom navigation bar.",
    eyebrow: "Home",
    title: "A cinematic feed that respects your attention.",
    body: "A full-bleed hero leads the feed, with dynamic YouTube filter pills and a frosted-glass navigation bar that stays out of the way. Your recommendations are ranked on the device — no account, no server.",
    points: ["Full-bleed hero banner", "Dynamic filter pills", "On-device recommendations"],
  },
  {
    id: "player",
    src: "/screenshots/player.jpg",
    alt: "VISION player screen showing minimal playback controls, a bottom-edge progress bar, video metadata, and related videos.",
    eyebrow: "Player",
    title: "Playback, without the clutter.",
    body: "A minimal control set, an always-visible bottom-edge progress bar and a focused video surface. Swipe for brightness and volume, hold for 2× speed, or drop into the floating mini-player and Picture-in-Picture.",
    points: ["Morphing single-surface player", "Background audio & PiP", "SponsorBlock with Undo"],
  },
  {
    id: "library",
    src: "/screenshots/library.jpg",
    alt: "VISION library screen showing tabs for history, saved videos and downloads.",
    eyebrow: "Library",
    title: "Everything you've watched, saved or kept.",
    body: "History, Saved, Liked and Downloads live together. Pick up unfinished videos with Continue Watching, and manage playlists, storage and downloads in one place.",
    points: ["History & Continue Watching", "Local playlists", "Downloads & storage"],
  },
  {
    id: "search",
    src: "/screenshots/search.jpg",
    alt: "VISION search screen showing a query field and a list of recent searches.",
    eyebrow: "Search",
    title: "Find it, fast.",
    body: "Live, debounced search with always-visible recent searches and a clean 16:9 discover grid. Your tabs keep their state, so jumping between Home, Search, Subs and Library never reloads a feed.",
    points: ["Live debounced search", "Recent searches", "Preserved tab state"],
  },
];

export function Showcase() {
  return (
    <section className="section relative" id="showcase">
      <div className="container-page">
        <Reveal>
          <div className="mx-auto max-w-2xl text-center">
            <Eyebrow className="justify-center">Product tour</Eyebrow>
            <h2 className="mt-5 text-balance text-3xl font-semibold tracking-[-0.02em] text-fg sm:text-4xl md:text-[2.75rem]">
              The application is the centrepiece.
            </h2>
            <p className="mt-5 text-pretty text-base leading-relaxed text-muted">
              Real screens from the VISION app, shown at size. No mock-ups, no
              placeholders.
            </p>
          </div>
        </Reveal>

        <div className="mt-20 flex flex-col gap-28 md:gap-36">
          {showcase.map((screen, index) => {
            const reversed = index % 2 === 1;
            return (
              <Reveal key={screen.id} y={28}>
                <div className="grid items-center gap-12 lg:grid-cols-2 lg:gap-20">
                  <div className={cn(reversed && "lg:order-2")}>
                    <SectionHeading
                      eyebrow={screen.eyebrow}
                      title={screen.title}
                      description={screen.body}
                    />
                    <ul className="mt-7 flex flex-wrap gap-x-2.5 gap-y-2.5">
                      {screen.points.map((point) => (
                        <li
                          key={point}
                          className="rounded-full border border-line bg-white/[0.03] px-3 py-1.5 text-xs text-muted"
                        >
                          {point}
                        </li>
                      ))}
                    </ul>
                  </div>

                  <div className={cn("flex justify-center", reversed && "lg:order-1")}>
                    <DeviceFrame
                      src={screen.src}
                      alt={screen.alt}
                      className="w-[74%] max-w-[360px] sm:w-[62%] lg:w-full"
                      sizes="(max-width: 1024px) 60vw, 420px"
                    />
                  </div>
                </div>
              </Reveal>
            );
          })}
        </div>
      </div>
    </section>
  );
}
