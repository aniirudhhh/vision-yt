import { PageHeader } from "@/components/layout/PageHeader";
import { LegalDocument } from "@/components/legal/LegalDocument";
import { termsDoc } from "@/lib/content/legal";
import { buildMetadata } from "@/lib/metadata";

export const metadata = buildMetadata({
  title: "Terms & Conditions",
  description:
    "The terms for using VISION: application use, your responsibilities, the GPL-3.0 open-source license, third-party services, downloads, and liability.",
  path: "/terms",
  keywords: ["VISION terms", "terms and conditions", "GPL-3.0"],
});

export default function TermsPage() {
  return (
    <>
      <PageHeader
        eyebrow="Legal"
        title="Terms & Conditions"
        description="The conditions for using VISION, alongside its open-source license. Transcribed from the project's draft Terms & Conditions."
      />
      <LegalDocument doc={termsDoc} />
    </>
  );
}
