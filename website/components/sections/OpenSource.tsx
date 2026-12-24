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
    <section className="section border-t border-line">
      <div className="container-page">
        <div className="card overflow-hidden p-8 sm:p-12">
          <div className="grid gap-12 lg:grid-cols-2 lg:items-center">
            <div>
              <span className="eyebrow">Open Source</span>
              <h2 className="mt-4 text-balance-tight text-3xl leading-[1.1] sm:text-4xl">
                Free software, in the open.
              </h2>
              <p className="mt-5 max-w-lg text-base leading-relaxed text-muted">
                VISION is developed publicly on GitHub and licensed under the{" "}
                {site.license.name}. Read the source, follow the releases, or
                build it yourself — the whole project is there.
              </p>

              <div className="mt-8 flex flex-wrap gap-3">
                <Button href={site.github.url}>
                  <GithubIcon className="size-4" />
                  View repository
                </Button>
                <Button href={site.github.releases} variant="secondary">
                  Browse releases
                </Button>
              </div>

              <div className="mt-8 flex items-center gap-3 rounded-xl border border-line bg-ink-2 px-4 py-3">
                <code className="min-w-0 flex-1 truncate font-mono text-xs text-muted">
                  git clone {site.github.clone}
                </code>
                <CopyButton value={`git clone ${site.github.clone}`} />
              </div>
            </div>

            <Reveal delay={0.1}>
              <dl className="grid grid-cols-2 gap-px overflow-hidden rounded-2xl border border-line bg-line">
                {statItems.map((item) => (
                  <div key={item.label} className="bg-surface p-6">
                    <dt className="text-xs uppercase tracking-[0.18em] text-faint">
                      {item.label}
                    </dt>
                    <dd className="mt-2 text-2xl font-semibold text-fg-strong">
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
