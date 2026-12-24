import { PageHeader } from "@/components/layout/PageHeader";
import { FaqExplorer } from "@/components/faq/FaqExplorer";
import { faqCategories, faqItemCount } from "@/lib/content/faq";
import { buildMetadata } from "@/lib/metadata";
import { site } from "@/lib/site";

export const metadata = buildMetadata({
  title: "FAQ",
  description:
    "Answers to common questions about VISION — accounts, playback, playlists, downloads, library, Continue Watching, troubleshooting, and privacy.",
  path: "/faq",
  keywords: ["VISION FAQ", "help", "troubleshooting", "privacy"],
});

export default function FaqPage() {
  return (
    <>
      <PageHeader
        eyebrow="Support"
        title="Frequently asked questions."
        description={`${faqItemCount} answers across ${faqCategories.length} categories, covering accounts, playback, downloads, and privacy.`}
      />

      <div className="container-page py-16 sm:py-20">
        <FaqExplorer categories={faqCategories} />

        <p className="mt-16 max-w-2xl text-sm leading-relaxed text-muted">
          Still stuck? Report the issue on the project repository without posting
          cookies, tokens, or other sensitive information. You can also read the{" "}
          <a
            href={site.docs.faq}
            target="_blank"
            rel="noopener noreferrer"
            className="text-fg underline underline-offset-4 decoration-line-strong hover:decoration-muted"
          >
            source FAQ
          </a>{" "}
          or the{" "}
          <a
            href={site.docs.privacy}
            target="_blank"
            rel="noopener noreferrer"
            className="text-fg underline underline-offset-4 decoration-line-strong hover:decoration-muted"
          >
            Privacy Policy
          </a>
          .
        </p>
      </div>
    </>
  );
}
