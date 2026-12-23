import type { Metadata } from "next";
import { PageHeader } from "@/components/layout/PageHeader";
import { LegalDocument } from "@/components/legal/LegalDocument";
import { termsAndConditions } from "@/lib/content/legal";
import { buildMetadata } from "@/lib/metadata";

export const metadata: Metadata = buildMetadata({
  title: "Terms & Conditions",
  description:
    "The terms that govern your use of the VISION Android application, kept distinct from the GPL-3.0 license that covers the source code.",
  path: "/terms",
});

export default function TermsPage() {
  return (
    <>
      <PageHeader
        eyebrow="Legal"
        title={termsAndConditions.title}
        description="Usage terms for the VISION application. These are separate from, and do not replace, the project's open-source software license."
      />
      <LegalDocument doc={termsAndConditions} />
    </>
  );
}
