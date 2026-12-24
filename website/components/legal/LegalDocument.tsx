import type { LegalDoc } from "@/lib/content/legal";

export function LegalDocument({ doc }: { doc: LegalDoc }) {
  return (
    <div className="container-page py-16 sm:py-20">
      <div className="grid gap-12 lg:grid-cols-[240px_1fr] lg:gap-20">
        {/* Table of contents */}
        <aside className="lg:sticky lg:top-24 lg:max-h-[calc(100vh-8rem)] lg:self-start lg:overflow-auto">
          <p className="eyebrow">Contents</p>
          <nav aria-label="Document sections" className="mt-5">
            <ol className="space-y-3">
              {doc.sections.map((s, i) => (
                <li key={s.id}>
                  <a
                    href={`#${s.id}`}
                    className="flex gap-3 text-sm text-muted transition-colors hover:text-fg"
                  >
                    <span className="tabular-nums text-faint">
                      {String(i + 1).padStart(2, "0")}
                    </span>
                    <span>{s.title}</span>
                  </a>
                </li>
              ))}
            </ol>
          </nav>

          <div className="mt-8 rounded-xl border border-line bg-surface p-4">
            <p className="text-xs leading-relaxed text-faint">
              <span className="block font-medium text-muted">
                {doc.version}
              </span>
              <span className="mt-2 block">Last updated {doc.lastUpdated}</span>
              <span className="mt-1 block">{doc.effective}</span>
            </p>
          </div>
        </aside>

        {/* Body */}
        <div className="max-w-3xl">
          <div className="flex flex-wrap gap-x-8 gap-y-2 border-b border-line pb-8">
            <div>
              <p className="text-xs uppercase tracking-[0.18em] text-faint">
                Document version
              </p>
              <p className="mt-1 text-sm text-fg">{doc.version}</p>
            </div>
            <div>
              <p className="text-xs uppercase tracking-[0.18em] text-faint">
                Effective date
              </p>
              <p className="mt-1 text-sm text-fg">{doc.effective}</p>
            </div>
            <div>
              <p className="text-xs uppercase tracking-[0.18em] text-faint">
                Last updated
              </p>
              <p className="mt-1 text-sm text-fg">{doc.lastUpdated}</p>
            </div>
          </div>

          {doc.intro.length > 0 ? (
            <div className="prose-vision mt-8">
              {doc.intro.map((p, i) => (
                <p key={i}>{p}</p>
              ))}
            </div>
          ) : null}

          <div className="prose-vision mt-4">
            {doc.sections.map((section, i) => (
              <section key={section.id} id={section.id} className="scroll-mt-24">
                <h2 className="flex items-baseline gap-3">
                  <span className="tabular-nums text-faint">
                    {String(i + 1).padStart(2, "0")}
                  </span>
                  <span>{section.title}</span>
                </h2>
                {section.blocks.map((block, j) =>
                  block.type === "p" ? (
                    <p key={j}>{block.text}</p>
                  ) : (
                    <ul key={j}>
                      {block.items.map((item, k) => (
                        <li key={k}>{item}</li>
                      ))}
                    </ul>
                  ),
                )}
              </section>
            ))}
          </div>

          {doc.notice ? (
            <div className="mt-14 rounded-2xl border border-line bg-surface-2 p-5 sm:p-6">
              <h3 className="text-sm font-semibold uppercase tracking-[0.16em] text-muted">
                {doc.notice.title}
              </h3>
              <p className="mt-3 text-sm leading-relaxed text-muted">
                {doc.notice.body}
              </p>
            </div>
          ) : null}
        </div>
      </div>
    </div>
  );
}
