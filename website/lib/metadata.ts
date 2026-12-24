import type { Metadata } from "next";
import { SITE_URL, site } from "./site";

type BuildMetadataArgs = {
  /** Page title without the site suffix; the layout template adds "· VISION". */
  title?: string;
  description?: string;
  /** Route path beginning with "/". Used for the canonical URL. */
  path?: string;
  image?: string;
  keywords?: string[];
};

export function buildMetadata({
  title,
  description,
  path = "/",
  image = "/images/og.png",
  keywords,
}: BuildMetadataArgs = {}): Metadata {
  const canonical = `${SITE_URL}${path === "/" ? "" : path}`;
  const desc = description ?? site.description;
  const ogTitle = title ? `${title} · ${site.name}` : `${site.name} — ${site.tagline}`;

  return {
    ...(title !== undefined ? { title } : {}),
    description: desc,
    keywords,
    alternates: { canonical },
    openGraph: {
      type: "website",
      url: canonical,
      siteName: site.name,
      title: ogTitle,
      description: desc,
      images: [
        {
          url: image,
          width: 1200,
          height: 630,
          alt: `${site.name} — ${site.tagline}`,
        },
      ],
    },
    twitter: {
      card: "summary_large_image",
      title: ogTitle,
      description: desc,
      images: [image],
    },
  };
}
