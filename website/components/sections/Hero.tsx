import { ArrowRight } from "lucide-react";
import Image from "next/image";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { DeviceFrame } from "@/components/ui/DeviceFrame";
import { Reveal } from "@/components/ui/Reveal";
import { GithubIcon } from "@/components/ui/icons";
import { screenshots, site } from "@/lib/site";
import { getLatestRelease } from "@/lib/github";

export async function Hero() {
  const hero = screenshots[0];
  const release = await getLatestRelease();

  return (
    <section className="relative overflow-hidden pt-32 pb-20 sm:pt-40 sm:pb-28">
      <div
        className="grid-lines pointer-events-none absolute inset-0 opacity-70"
        aria-hidden="true"
      />
      <div
        className="glow left-1/2 top-0 h-[420px] w-[720px] -translate-x-1/2"
        aria-hidden="true"
      />

      <div className="container-page relative grid items-center gap-16 lg:grid-cols-[1.05fr_0.95fr]">
        <div className="flex flex-col items-center text-center lg:items-start lg:text-left">
          <Reveal>
            <Link
              href="/music"
              className="group mb-5 inline-flex items-center gap-2.5 rounded-full border border-line-strong bg-surface/80 py-1 pl-1 pr-3 text-xs leading-none text-muted backdrop-blur-md transition-colors hover:border-muted hover:text-fg-strong"
            >
              <span className="inline-flex h-5 items-center rounded-full bg-fg-strong px-2.5 text-[0.625rem] font-semibold uppercase leading-none tracking-wider text-ink">
                New
              </span>
              <span className="font-medium leading-none text-fg">
                Introducing VISION Music
              </span>
              <ArrowRight
                className="size-3.5 shrink-0 text-faint transition-transform duration-200 group-hover:translate-x-0.5 group-hover:text-fg"
                aria-hidden="true"
              />
            </Link>
          </Reveal>

          <Reveal delay={0.03}>
            <span className="eyebrow">{site.positioning}</span>
          </Reveal>

          <Reveal delay={0.05} className="mt-7">
            <Image
              src="/images/vision-wordmark-light.png"
              alt="VISION"
              width={257}
              height={113}
              priority
              className="h-11 w-auto sm:h-14"
            />
          </Reveal>

          <Reveal delay={0.1}>
            <h1 className="mt-6 text-balance-tight text-4xl leading-[1.04] sm:text-6xl">
              {site.tagline}
            </h1>
          </Reveal>

          <Reveal delay={0.15}>
            <p className="mt-6 max-w-xl text-lg leading-relaxed text-muted">
              {site.description} Core playback needs no first-party account.
              Optional features use third-party services.
            </p>
          </Reveal>

          <Reveal delay={0.2}>
            <div className="mt-9 flex flex-col items-center gap-3 sm:flex-row sm:justify-center sm:items-center lg:justify-start">
              <Button href="/download" size="lg">
                Download for Android
              </Button>
              <Button
                href={site.github.url}
                variant="secondary"
                size="lg"
              >
                <GithubIcon className="size-4" />
                View on GitHub
              </Button>
            </div>
          </Reveal>

          <Reveal delay={0.25}>
            <p className="mt-6 text-xs text-faint">
              {release.source === "snapshot"
                ? "Last known release"
                : "Latest release"}{" "}
              {release.version} · {site.android.minAndroidLabel} and up ·{" "}
              {site.license.spdx}
            </p>
          </Reveal>
        </div>

        <Reveal delay={0.15} className="relative mx-auto w-full max-w-[320px]">
          <div
            className="glow left-1/2 top-1/2 h-[360px] w-[360px] -translate-x-1/2 -translate-y-1/2"
            aria-hidden="true"
          />
          <div className="relative">
            <DeviceFrame
              src={hero.src}
              alt={hero.alt}
              width={hero.width}
              height={hero.height}
              priority
              sizes="(max-width: 1024px) 70vw, 320px"
            />
            <p className="mt-5 text-center text-xs uppercase tracking-[0.2em] text-faint">
              {hero.label}
            </p>
          </div>
        </Reveal>
      </div>
    </section>
  );
}
