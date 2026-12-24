import Link from "next/link";
import { AnalyticsSettingsButton } from "@/components/analytics/GoogleAnalytics";
import { Wordmark } from "@/components/layout/Wordmark";
import { footerNav, site } from "@/lib/site";

export function Footer() {
  return (
    <footer className="mt-24 border-t border-line bg-ink-2">
      <div className="container-page py-16">
        <div className="grid gap-12 lg:grid-cols-[1.4fr_repeat(4,1fr)]">
          <div className="max-w-sm">
            <Wordmark />
            <p className="mt-4 text-sm leading-relaxed text-muted">
              {site.shortDescription} {site.positioning}.
            </p>
            <p className="mt-4 text-xs leading-relaxed text-faint">
              Free software licensed under {site.license.spdx}.
            </p>
          </div>

          {footerNav.map((group) => (
            <nav key={group.title} aria-label={group.title}>
              <h3 className="text-xs font-semibold uppercase tracking-[0.18em] text-faint">
                {group.title}
              </h3>
              <ul className="mt-4 space-y-3">
                {group.items.map((item) => {
                  const external = /^https?:|^mailto:/.test(item.href);
                  return (
                    <li key={item.label}>
                      {external ? (
                        <a
                          href={item.href}
                          className="text-sm text-muted transition-colors hover:text-fg"
                          {...(item.href.startsWith("http")
                            ? { target: "_blank", rel: "noopener noreferrer" }
                            : {})}
                        >
                          {item.label}
                        </a>
                      ) : (
                        <Link
                          href={item.href}
                          className="text-sm text-muted transition-colors hover:text-fg"
                        >
                          {item.label}
                        </Link>
                      )}
                    </li>
                  );
                })}
              </ul>
            </nav>
          ))}
        </div>

        <div className="mt-14 flex flex-col gap-4 border-t border-line pt-8 text-xs text-faint sm:flex-row sm:items-center sm:justify-between">
          <p>
            {site.name} · {site.license.name}
          </p>
          <div className="flex flex-wrap items-center gap-4 sm:justify-end">
            <AnalyticsSettingsButton />
            <p className="max-w-xl sm:text-right">
              VISION is not affiliated with, endorsed by, or connected to
              YouTube or Google.
            </p>
          </div>
        </div>
      </div>
    </footer>
  );
}
