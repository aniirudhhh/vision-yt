import Image from "next/image";
import { Button } from "@/components/ui/Button";
import { Reveal } from "@/components/ui/Reveal";
import { formatBytes, getLatestMusicRelease } from "@/lib/github";
import { musicSite } from "@/lib/site";

export async function MusicCompanion() {
  const release = await getLatestMusicRelease();
  const apk =
    release.assets.find((a) => a.recommended) ??
    release.assets.find((a) => /\.apk$/i.test(a.name));

  return (
    <section className="section">
      <div className="container-page">
        <Reveal>
          <div className="card relative overflow-hidden p-6 sm:p-10 lg:p-12">
            <div
              className="glow right-0 top-1/2 h-[280px] w-[420px] -translate-y-1/2"
              aria-hidden="true"
            />
            <div className="relative flex flex-col gap-8 lg:flex-row lg:items-center lg:justify-between">
              <div className="flex flex-col gap-5 sm:flex-row sm:items-center">
                <div className="size-16 shrink-0 overflow-hidden rounded-2xl border border-line-strong bg-ink-2 sm:size-20">
                  <Image
                    src={musicSite.logo.src}
                    alt={musicSite.logo.alt}
                    width={musicSite.logo.width}
                    height={musicSite.logo.height}
                    className="size-full object-cover"
                  />
                </div>
                <div className="max-w-xl">
                  <span className="eyebrow">Companion app</span>
                  <h2 className="mt-2 text-2xl sm:text-3xl">
                    Meet {musicSite.name}.
                  </h2>
                  <p className="mt-2 text-sm leading-relaxed text-muted sm:text-base">
                    {musicSite.shortDescription}
                  </p>
                  <p className="mt-2 text-xs text-faint">
                    {release.source === "snapshot"
                      ? "Last known release"
                      : "Latest release"}{" "}
                    {release.version}
                    {apk ? ` · ${formatBytes(apk.size)}` : ""} · Android 8.0+
                  </p>
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-3 lg:shrink-0">
                <Button href="/music" variant="primary" size="md">
                  Explore VISION Music
                </Button>
                <Button href="/download?app=music" variant="secondary" size="md">
                  Download APK
                </Button>
              </div>
            </div>
          </div>
        </Reveal>
      </div>
    </section>
  );
}
