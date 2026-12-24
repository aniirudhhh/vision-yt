import { PageHeader } from "@/components/layout/PageHeader";
import { Button } from "@/components/ui/Button";
import { GithubIcon } from "@/components/ui/icons";
import { Reveal } from "@/components/ui/Reveal";
import { buildMetadata } from "@/lib/metadata";
import { site, thirdParty } from "@/lib/site";

export const metadata = buildMetadata({
  title: "About",
  description:
    "What VISION is, its design philosophy, its open-source commitment under GPL-3.0, third-party attributions, and how to get in touch.",
  path: "/about",
  keywords: ["about VISION", "open source", "GPL-3.0", "credits"],
});

export default function AboutPage() {
  return (
    <>
      <PageHeader
        eyebrow="About"
        title="An independent client, built in the open."
        description={site.description}
      />

      <div className="container-page py-16 sm:py-20">
        <div className="grid gap-16 lg:grid-cols-[2fr_1fr] lg:gap-20">
          <article className="prose-vision max-w-2xl">
            <h2>What VISION is</h2>
            <p>
              VISION is an open-source Android video client built with Jetpack
              Compose, Media3 ExoPlayer, Hugeicons, and on-device
              NewPipeExtractor. It is a viewing surface: a calm, monochrome
              interface for browsing, watching, and keeping a local library.
            </p>
            <p>
              Playback extraction and recommendations run on the device. Core
              use needs no first-party account or backend; optional features
              communicate with third-party services, and Watch Party requires a
              configured Supabase backend.
            </p>

            <h2>Design philosophy</h2>
            <p>
              The interface is deliberately restrained. A single monochrome
              palette, generous spacing, and one morphing player surface keep
              attention on the video rather than the chrome. Motion is used to
              explain transitions, not to decorate them.
            </p>

            <h2>Open source</h2>
            <p>
              VISION&apos;s source code is licensed under the{" "}
              <strong>{site.license.name}</strong> ({site.license.spdx}). The
              license governs the source code and is separate from
              application-use terms and from the rights attached to any
              third-party content. The full license text lives in the{" "}
              <a
                href={site.github.license}
                target="_blank"
                rel="noopener noreferrer"
              >
                LICENSE
              </a>{" "}
              file in the repository.
            </p>

            <h2>Third-party attributions</h2>
            <p>
              VISION builds on the work of others. Full attributions are
              available in the in-app Open Source Licenses screen; a summary is
              listed alongside this page.
            </p>

            <h2>Contact</h2>
            <p>
              You can reach the maintainer at{" "}
              <a href={`mailto:${site.contact.email}`}>{site.contact.email}</a>.
              The project repository is{" "}
              <a
                href={site.github.url}
                target="_blank"
                rel="noopener noreferrer"
              >
                github.com/{site.github.owner}/{site.github.repo}
              </a>
              . Public issues are not a private support channel — do not post
              sensitive information there.
            </p>

            <h2>Disclaimer</h2>
            <p>
              VISION is not affiliated with, endorsed by, or connected to YouTube
              or Google. It does not host or control third-party content or the
              availability of third-party services.
            </p>
          </article>

          <aside className="space-y-6">
            <Reveal>
              <div className="card p-5 sm:p-7">
                <h2 className="text-base">Project</h2>
                <dl className="mt-5 space-y-4 text-sm">
                  <div className="flex items-center justify-between gap-4">
                    <dt className="text-faint">License</dt>
                    <dd className="text-fg">{site.license.spdx}</dd>
                  </div>
                  <div className="flex items-center justify-between gap-4">
                    <dt className="text-faint">Platform</dt>
                    <dd className="text-fg">Android</dd>
                  </div>
                  <div className="flex items-center justify-between gap-4">
                    <dt className="text-faint">Minimum</dt>
                    <dd className="text-fg">{site.android.minAndroidLabel}</dd>
                  </div>
                  <div className="flex items-center justify-between gap-4">
                    <dt className="text-faint">Optional backend</dt>
                    <dd className="text-right text-fg">
                      Supabase for Watch Party
                    </dd>
                  </div>
                </dl>
                <div className="mt-6 flex flex-col gap-3">
                  <Button href={site.github.url}>
                    <GithubIcon className="size-4" />
                    View on GitHub
                  </Button>
                  <Button href="/download" variant="secondary">
                    Download
                  </Button>
                </div>
              </div>
            </Reveal>

            <Reveal delay={0.05}>
              <div className="card p-5 sm:p-7">
                <h2 className="text-base">Built with</h2>
                <ul className="mt-5 space-y-4">
                  {thirdParty.map((item) => (
                    <li key={item.name} className="text-sm">
                      <a
                        href={item.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="font-medium text-fg transition-colors hover:text-fg-strong"
                      >
                        {item.name}
                      </a>
                      <p className="mt-0.5 text-xs leading-relaxed text-faint">
                        {item.role}
                      </p>
                    </li>
                  ))}
                </ul>
              </div>
            </Reveal>
          </aside>
        </div>
      </div>
    </>
  );
}
