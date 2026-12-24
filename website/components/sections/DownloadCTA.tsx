import { Button } from "@/components/ui/Button";
import { GithubIcon } from "@/components/ui/icons";
import { Reveal } from "@/components/ui/Reveal";
import { formatBytes, formatReleaseDate, getLatestRelease } from "@/lib/github";
import { site } from "@/lib/site";

export async function DownloadCTA() {
  const release = await getLatestRelease();
  const apk =
    release.assets.find((a) => a.recommended) ??
    release.assets.find((a) => /\.apk$/i.test(a.name));

  return (
    <section className="section">
      <div className="container-page">
        <Reveal>
          <div className="relative overflow-hidden rounded-3xl border border-line bg-surface px-5 py-12 text-center sm:px-16 sm:py-16">
            <div
              className="glow left-1/2 top-0 h-[320px] w-[560px] -translate-x-1/2"
              aria-hidden="true"
            />
            <div className="relative mx-auto max-w-2xl">
              <span className="eyebrow">Get VISION</span>
              <h2 className="mt-4 text-balance-tight text-3xl leading-[1.1] sm:text-5xl">
                A quieter way to watch.
              </h2>
              <p className="mx-auto mt-5 max-w-xl text-base leading-relaxed text-muted">
                Download the{" "}
                {release.source === "snapshot" ? "last known" : "latest"} build
                for {site.android.minAndroidLabel} and up. Core playback needs
                no account; optional features may use third-party services.
              </p>

              <div className="mt-9 flex flex-col items-center justify-center gap-3 sm:flex-row">
                <Button href="/download" size="lg">
                  Download for Android
                </Button>
                <Button href={site.github.url} variant="secondary" size="lg">
                  <GithubIcon className="size-4" />
                  View on GitHub
                </Button>
              </div>

              <p className="mt-6 text-xs text-faint">
                {release.source === "snapshot"
                  ? "Last known release"
                  : "Latest release"}{" "}
                {release.version}
                {apk ? ` · ${formatBytes(apk.size)}` : ""} ·{" "}
                {formatReleaseDate(release.publishedAt)}
              </p>
            </div>
          </div>
        </Reveal>
      </div>
    </section>
  );
}
