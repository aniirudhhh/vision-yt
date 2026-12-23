"use client";

import { useEffect, useState } from "react";
import { List } from "lucide-react";
import type { LegalDoc } from "@/lib/content/legal";
import { cn } from "@/lib/utils";

export function LegalDocument({ doc }: { doc: LegalDoc }) {
  const [active, setActive] = useState(doc.sections[0]?.id ?? "");
  const [tocOpen, setTocOpen] = useState(false);

  useEffect(() => {
    const observer = new IntersectionObserver(
      (entries) => {
        const visible = entries
          .filter((e) => e.isIntersecting)
          .sort((a, b) => a.boundingClientRect.top - b.boundingClientRect.top);
        if (visible[0]) setActive(visible[0].target.id);
      },
      { rootMargin: "-20% 0px -70% 0px", threshold: 0 },
    );
    doc.sections.forEach((s) => {
      const el = document.getElementById(s.id);
      if (el) observer.observe(el);
    });
    return () => observer.disconnect();
  }, [doc.sections]);

  const toc = (
    <nav aria-label="Table of contents" className="flex flex-col gap-1">
      {doc.sections.map((section) => (
        <a
          key={section.id}
          href={`#${section.id}`}
          onClick={() => setTocOpen(false)}
          className={cn(
            "rounded-lg px-3 py-2 text-sm transition-colors",
            active === section.id
              ? "bg-white/[0.06] text-fg"
              : "text-muted hover:bg-white/[0.03] hover:text-fg",
          )}
        >
          {section.heading}
        </a>
      ))}
    </nav>
  );

  return (
    <div className="container-page pb-24">
      {/* Mobile TOC */}
      <div className="mb-10 lg:hidden">
        <button
          type="button"
          onClick={() => setTocOpen((v) => !v)}
          aria-expanded={tocOpen}
          className="flex w-full items-center justify-between rounded-xl border border-line bg-surface px-4 py-3 text-sm text-fg"
        >
          <span className="inline-flex items-center gap-2">
            <List className="h-4 w-4 text-muted" />
            On this page
          </span>
          <span className="font-mono text-xs text-faint">
            {doc.sections.length} sections
          </span>
        </button>
        {tocOpen ? (
          <div className="mt-2 rounded-xl border border-line bg-surface p-2">
            {toc}
          </div>
        ) : null}
      </div>

      <div className="grid gap-14 lg:grid-cols-[260px_1fr]">
        <aside className="hidden lg:block">
          <div className="sticky top-28">
            <p className="eyebrow mb-4">On this page</p>
            {toc}
          </div>
        </aside>

        <article className="max-w-3xl">
          <div className="mb-10 flex flex-wrap gap-x-8 gap-y-2 border-b border-line pb-6 font-mono text-xs text-faint">
            <span>Effective {doc.effective}</span>
            <span>Last updated {doc.updated}</span>
          </div>

          <div className="flex flex-col gap-6">
            {doc.intro.map((paragraph) => (
              <p key={paragraph} className="prose-vision text-pretty">
                {paragraph}
              </p>
            ))}
          </div>

          <div className="mt-14 flex flex-col gap-14">
            {doc.sections.map((section) => (
              <section
                key={section.id}
                id={section.id}
                className="scroll-mt-28"
              >
                <h2 className="text-xl font-semibold tracking-[-0.01em] text-fg sm:text-2xl">
                  {section.heading}
                </h2>
                {section.paragraphs?.length ? (
                  <div className="mt-5 flex flex-col gap-5">
                    {section.paragraphs.map((paragraph) => (
                      <p key={paragraph} className="prose-vision text-pretty">
                        {paragraph}
                      </p>
                    ))}
                  </div>
                ) : null}
                {section.list?.length ? (
                  <ul className="mt-5 flex flex-col gap-3">
                    {section.list.map((entry) => (
                      <li
                        key={entry}
                        className="flex gap-3 text-[0.9375rem] leading-relaxed text-muted"
                      >
                        <span
                          aria-hidden
                          className="mt-2 h-1 w-1 shrink-0 rounded-full bg-line-2"
                        />
                        <span>{entry}</span>
                      </li>
                    ))}
                  </ul>
                ) : null}
              </section>
            ))}
          </div>
        </article>
      </div>
    </div>
  );
}
