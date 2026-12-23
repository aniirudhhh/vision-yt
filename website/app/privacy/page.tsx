import type { Metadata } from "next";
import { PageHeader } from "@/components/layout/PageHeader";
import { LegalDocument } from "@/components/legal/LegalDocument";
import { privacyPolicy } from "@/lib/content/legal";
import { buildMetadata } from "@/lib/metadata";

export const metadata: Metadata = buildMetadata({
  title: "Privacy Policy",
  description:
    "How VISION handles information: no account, no analytics, no backend — on-device extraction and recommendations, encrypted optional sign-in, and privacy-first diagnostics.",
  path: "/privacy",
});

export default function PrivacyPage() {
  return (
    <>
      <PageHeader
        eyebrow="Legal"
        title={privacyPolicy.title}
        description="What VISION does — and does not do — with your information. Written to match the application's actual, documented behaviour."
      />
      <LegalDocument doc={privacyPolicy} />
    </>
  );
}
