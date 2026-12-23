import type { Metadata } from "next";
import { PageHeader } from "@/components/layout/PageHeader";
import { FaqExplorer } from "@/components/faq/FaqExplorer";
import { Button } from "@/components/ui/Button";
import { Eyebrow } from "@/components/ui/SectionHeading";
import { GithubIcon } from "@/components/ui/icons";
import { faqCategories, faqItems } from "@/lib/content/faq";
import { site } from "@/lib/site";
import { buildMetadata } from "@/lib/metadata";

export const metadata: Metadata = buildMetadata({
  title: "FAQ",
  description:
    "Answers to common questions about VISION — general, installation, playback, playlists, downloads, library and history, privacy and security, and troubleshooting.",
  path: "/faq",
  keywords: [
    "VISION FAQ",
    "how to install VISION",
    "VISION downloads",
    "VISION privacy",
    "troubleshooting",
  ],
});

export default function FaqPage() {
  return (
    <>
      <PageHeader
        eyebrow="Help centre"
        title="Frequently asked questions."
        description="Search or browse answers grouped by topic. Everything here describes how the current release actually behaves — nothing more."
        meta={
          <div className="flex flex-wrap gap-2 font-mono text-xs text-faint">
            <span className="rounded-full border border-line px-3 py-1">
              {faqItems.length} answers
            </span>
            <span className="rounded-full border border-line px-3 py-1">
              {faqCategories.length} categories
            </span>
          </div>
        }
      />

      <FaqExplorer />

      <section className="border-t border-line bg-surface/60">
        <div className="container-page py-16 text-center">
          <Eyebrow className="justify-center">Still stuck?</Eyebrow>
          <h2 className="mx-auto mt-5 max-w-2xl text-balance text-2xl font-semibold tracking-[-0.02em] text-fg sm:text-3xl">
            Can&apos;t find your answer?
          </h2>
          <p className="mx-auto mt-4 max-w-xl text-pretty text-sm leading-relaxed text-muted">
            Search the issue tracker, or open a new issue describing what you
            ran into. Include your Android version and the VISION version from
            Settings → About.
          </p>
          <div className="mt-8 flex flex-wrap justify-center gap-3">
            <Button
              href={site.github.issues}
              external
              iconLeft={<GithubIcon className="h-4 w-4" />}
            >
              Open the issue tracker
            </Button>
            <Button href={site.github.readme} external variant="secondary">
              Read the README
            </Button>
          </div>
        </div>
      </section>
    </>
  );
}
