import Link from "next/link";
import { site } from "@/lib/site";
import { Wordmark } from "@/components/layout/Wordmark";
import { GithubIcon } from "@/components/ui/icons";
import { Button } from "@/components/ui/Button";

const productLinks = [
  { label: "Home", href: "/" },
  { label: "Features", href: "/features" },
  { label: "Download", href: "/download" },
  { label: "FAQ", href: "/faq" },
  { label: "About", href: "/about" },
];

const resourceLinks = [
  { label: "GitHub Repository", href: site.github.url, external: true },
  { label: "Releases", href: site.github.releases, external: true },
  { label: "Report an Issue", href: site.github.issues, external: true },
  { label: "Source License", href: site.github.license, external: true },
];

const legalLinks = [
  { label: "Privacy Policy", href: "/privacy" },
  { label: "Terms & Conditions", href: "/terms" },
  { label: "GPL-3.0 License", href: site.license.url, external: true },
];

function FooterColumn({
  title,
  links,
}: {
  title: string;
  links: { label: string; href: string; external?: boolean }[];
}) {
  return (
    <div className="flex flex-col gap-4">
      <h3 className="eyebrow">{title}</h3>
      <ul className="flex flex-col gap-3">
        {links.map((link) => (
          <li key={link.label}>
            {link.external ? (
              <a
                href={link.href}
                target="_blank"
                rel="noreferrer noopener"
                className="text-sm text-muted transition-colors hover:text-fg"
              >
                {link.label}
              </a>
            ) : (
              <Link
                href={link.href}
                className="text-sm text-muted transition-colors hover:text-fg"
              >
                {link.label}
              </Link>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}

export function Footer() {
  const year = new Date().getFullYear();

  return (
    <footer className="border-t border-line bg-ink">
      <div className="container-page py-16 md:py-20">
        <div className="grid gap-12 lg:grid-cols-[1.4fr_1fr_1fr_1fr]">
          <div className="flex flex-col gap-6">
            <Link
              href="/"
              className="w-fit text-xl text-fg transition-opacity hover:opacity-80"
            >
              <Wordmark />
              <span className="sr-only">VISION</span>
            </Link>
            <p className="max-w-xs text-sm leading-relaxed text-muted">
              {site.description}
            </p>
            <div className="flex flex-wrap items-center gap-3">
              <Button
                href={site.github.url}
                external
                variant="secondary"
                size="sm"
                iconLeft={<GithubIcon className="h-4 w-4" />}
              >
                Star on GitHub
              </Button>
            </div>
          </div>

          <FooterColumn title="Product" links={productLinks} />
          <FooterColumn title="Resources" links={resourceLinks} />
          <FooterColumn title="Legal" links={legalLinks} />
        </div>

        <div className="mt-14 flex flex-col gap-4 border-t border-line pt-8">
          <p className="text-xs leading-relaxed text-faint">
            VISION is an independent, open-source project and is not affiliated
            with, endorsed by, or connected to YouTube or Google. YouTube is a
            trademark of Google LLC. All other trademarks belong to their
            respective owners.
          </p>
          <div className="flex flex-col gap-3 text-xs text-faint sm:flex-row sm:items-center sm:justify-between">
            <p>
              &copy; {year} VISION contributors &middot; Licensed under{" "}
              <a
                href={site.license.url}
                target="_blank"
                rel="noreferrer noopener"
                className="text-muted underline-offset-4 hover:text-fg hover:underline"
              >
                {site.license.name}
              </a>
            </p>
            <p className="font-mono text-[0.6875rem] tracking-tight text-faint/80">
              {site.positioning}
            </p>
          </div>
        </div>
      </div>
    </footer>
  );
}
