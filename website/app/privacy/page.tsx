import { PageHeader } from "@/components/layout/PageHeader";
import { LegalDocument } from "@/components/legal/LegalDocument";
import { privacyDoc } from "@/lib/content/legal";
import { buildMetadata } from "@/lib/metadata";

export const metadata = buildMetadata({
  title: "Privacy Policy",
  description:
    "How VISION handles data in the Android app and website, including optional website analytics, local storage, third-party services, and diagnostics.",
  path: "/privacy",
  keywords: ["VISION privacy", "privacy policy", "data handling"],
});

export default function PrivacyPage() {
  return (
    <>
      <PageHeader
        eyebrow="Legal"
        title="Privacy Policy"
        description="What VISION stores on your device, what leaves it, and the choices you control. Transcribed from the project's draft Privacy Policy."
      />
      <LegalDocument doc={privacyDoc} />
    </>
  );
}
