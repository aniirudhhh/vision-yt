import { Button } from "@/components/ui/Button";
import { CopyButton } from "@/components/ui/CopyButton";
import { Reveal } from "@/components/ui/Reveal";
import { GithubIcon } from "@/components/ui/icons";
import { getRepoStats } from "@/lib/github";
import { site } from "@/lib/site";

export async function OpenSource() {
  const stats = await getRepoStats();
  const statItems = [
    { label: "License", value: stats.license ?? site.license.spdx },
    { label: "Stars", value: stats.source === "github" ? String(stats.stars) : "—" },
    { label: "Forks", value: stats.source === "github" ? String(stats.forks) : "—" },
    { label: "Open issues", value: stats.source === "github" ? String(stats.openIssues) : "—" },
  ];

  return (
    <section className="section">
      <div className="container-page">
        <div className="card overflow-hidden p-4 sm:p-8 lg:p-12">
          <div className="grid min-w-0 gap-4 sm:gap-8 lg:grid-cols-2 lg:gap-12 lg:items-center">
            <div className="min-w-0">
              <span className="eyebrow">Open Source</span>
              <h2 className="mt-4 text-balance-tight text-2xl leading-[1.1] sm:text-3xl lg:text-4xl">
                Free software, in the open.
              </h2>
              <p className="mt-5 max-w-lg text-sm leading-relaxed text-muted sm:text-base">
                VISION is developed publicly on GitHub and licensed under the{" "}
                {site.license.name}. Read the source, follow the releases, or
                build it yourself — the whole project is there.
              </p>

              <div className="mt-6 flex flex-wrap gap-3 sm:mt-8">
                <Button href={site.github.url}>
                  <GithubIcon className="size-4" />
                  View repository
                </Button>
                <Button href={site.github.releases} variant="secondary">
                  Browse releases
                </Button>
              </div>

              <div className="mt-6 flex items-center gap-3 rounded-xl border border-line bg-ink-2 px-3 py-2.5 sm:mt-8 sm:px-4 sm:py-3">
                <code className="min-w-0 flex-1 truncate font-mono text-xs text-muted">
                  git clone {site.github.clone}
                </code>
                <CopyButton value={`git clone ${site.github.clone}`} />
              </div>
            </div>

            <Reveal delay={0.1} className="min-w-0">
              <dl className="grid w-full min-w-0 grid-cols-2 gap-px overflow-hidden rounded-2xl border border-line bg-line">
                {statItems.map((item) => (
                  <div key={item.label} className="min-w-0 bg-surface p-3 sm:p-6">
                    <dt className="text-[0.65rem] uppercase tracking-[0.14em] text-faint sm:text-xs sm:tracking-[0.18em]">
                      {item.label}
                    </dt>
                    <dd className="mt-2 break-words text-lg font-semibold text-fg-strong sm:text-2xl">
                      {item.value}
                    </dd>
                  </div>
                ))}
              </dl>
            </Reveal>
          </div>
        </div>
      </div>
    </section>
  );
}
