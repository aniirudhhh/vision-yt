import type { Metadata } from "next";
import { SITE_URL, site } from "@/lib/site";

interface PageMetadataInput {
  title: string;
  description: string;
  /** Route path beginning with "/" (e.g. "/features"). */
  path: string;
  keywords?: string[];
  /** Use the raw title without the "%s · VISION" template. */
  absoluteTitle?: boolean;
}

/**
 * Builds page-specific metadata with canonical, Open Graph and Twitter/X cards.
 * Titles other than the root are templated as "<title> · VISION".
 */
export function buildMetadata({
  title,
  description,
  path,
  keywords,
  absoluteTitle = false,
}: PageMetadataInput): Metadata {
  const url = `${SITE_URL}${path === "/" ? "" : path}`;
  const ogImage = `${SITE_URL}/images/og.png`;

  return {
    title: absoluteTitle ? { absolute: title } : title,
    description,
    keywords,
    alternates: { canonical: url },
    openGraph: {
      type: "website",
      siteName: site.name,
      title: absoluteTitle ? title : `${title} · ${site.name}`,
      description,
      url,
      images: [
        {
          url: ogImage,
          width: 1200,
          height: 630,
          alt: `${site.name} — ${site.tagline}`,
        },
      ],
    },
    twitter: {
      card: "summary_large_image",
      title: absoluteTitle ? title : `${title} · ${site.name}`,
      description,
      images: [ogImage],
    },
  };
}
