"use client";

import { motion, useReducedMotion } from "framer-motion";
import { Minus, Plus, Search, X } from "lucide-react";
import { useMemo, useState } from "react";
import type { FaqCategory } from "@/lib/content/faq";
import { cn } from "@/lib/utils";

export function FaqExplorer({ categories }: { categories: FaqCategory[] }) {
  const reduce = useReducedMotion();
  const [query, setQuery] = useState("");
  const [active, setActive] = useState<string>("all");
  const [open, setOpen] = useState<string | null>(null);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return categories
      .filter((c) => active === "all" || c.id === active)
      .map((c) => ({
        ...c,
        items: q
          ? c.items.filter(
              (i) =>
                i.q.toLowerCase().includes(q) || i.a.toLowerCase().includes(q),
            )
          : c.items,
      }))
      .filter((c) => c.items.length > 0);
  }, [categories, query, active]);

  const total = filtered.reduce((n, c) => n + c.items.length, 0);

  return (
    <div className="grid gap-10 lg:grid-cols-[220px_1fr] lg:gap-16">
      {/* Category rail */}
      <nav
        aria-label="FAQ categories"
        className="lg:sticky lg:top-24 lg:self-start"
      >
        <div className="flex flex-wrap gap-2 lg:flex-col">
          <button
            type="button"
            onClick={() => setActive("all")}
            aria-pressed={active === "all"}
            className={cn(
              "rounded-full border px-4 py-2 text-left text-sm transition-colors",
              active === "all"
                ? "border-line-strong bg-surface-2 text-fg-strong"
                : "border-transparent text-muted hover:text-fg",
            )}
          >
            All categories
          </button>
          {categories.map((c) => (
            <button
              key={c.id}
              type="button"
              onClick={() => setActive(c.id)}
              aria-pressed={active === c.id}
              className={cn(
                "rounded-full border px-4 py-2 text-left text-sm transition-colors",
                active === c.id
                  ? "border-line-strong bg-surface-2 text-fg-strong"
                  : "border-transparent text-muted hover:text-fg",
              )}
            >
              {c.title}
            </button>
          ))}
        </div>
      </nav>

      {/* Search + list */}
      <div>
        <label className="relative block">
          <span className="sr-only">Search the FAQ</span>
          <Search
            className="pointer-events-none absolute left-4 top-1/2 size-4 -translate-y-1/2 text-faint"
            aria-hidden="true"
          />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search questions and answers…"
            className="h-12 w-full rounded-full border border-line bg-surface pl-11 pr-11 text-sm text-fg placeholder:text-faint focus:border-ghost focus:outline-none"
          />
          {query ? (
            <button
              type="button"
              onClick={() => setQuery("")}
              aria-label="Clear search"
              className="absolute right-3 top-1/2 grid size-7 -translate-y-1/2 place-items-center rounded-full text-faint transition-colors hover:text-fg"
            >
              <X className="size-4" />
            </button>
          ) : null}
        </label>

        <p
          aria-live="polite"
          aria-atomic="true"
          className="mt-4 text-xs uppercase tracking-[0.18em] text-faint"
        >
          {total} {total === 1 ? "result" : "results"}
        </p>

        <div className="mt-8 space-y-12">
          {filtered.length === 0 ? (
            <div className="rounded-2xl border border-line bg-surface p-6 text-center sm:p-10">
              <p className="text-sm text-muted">
                No questions match “{query}”. Try a different term or clear the
                search.
              </p>
            </div>
          ) : null}

          {filtered.map((category) => (
            <section key={category.id} aria-label={category.title}>
              <h2 className="text-xs font-semibold uppercase tracking-[0.2em] text-faint">
                {category.title}
              </h2>
              <div className="mt-5 divide-y divide-line border-y border-line">
                {category.items.map((item) => {
                  const itemSlug = item.q
                    .toLowerCase()
                    .replace(/[^a-z0-9]+/g, "-")
                    .replace(/^-+|-+$/g, "");
                  const id = `${category.id}-${itemSlug}`;
                  const isOpen = open === id;
                  return (
                    <div key={item.q}>
                      <h3>
                        <button
                          id={`trigger-${id}`}
                          type="button"
                          onClick={() => setOpen(isOpen ? null : id)}
                          aria-expanded={isOpen}
                          aria-controls={`panel-${id}`}
                          className="flex w-full items-center justify-between gap-6 py-5 text-left"
                        >
                          <span className="text-base font-medium text-fg-strong">
                            {item.q}
                          </span>
                          <span className="grid size-6 shrink-0 place-items-center rounded-full border border-line text-faint">
                            {isOpen ? (
                              <Minus className="size-3.5" />
                            ) : (
                              <Plus className="size-3.5" />
                            )}
                          </span>
                        </button>
                      </h3>
                      <motion.div
                        id={`panel-${id}`}
                        role="region"
                        aria-labelledby={`trigger-${id}`}
                        aria-hidden={!isOpen}
                        inert={!isOpen}
                        initial={false}
                        animate={{
                          height: isOpen ? "auto" : 0,
                          opacity: isOpen ? 1 : 0,
                        }}
                        transition={{
                          duration: reduce ? 0 : 0.25,
                          ease: [0.22, 1, 0.36, 1],
                        }}
                        className="overflow-hidden"
                      >
                        <p className="max-w-2xl pb-6 pr-8 text-sm leading-relaxed text-muted">
                          {item.a}
                        </p>
                      </motion.div>
                    </div>
                  );
                })}
              </div>
            </section>
          ))}
        </div>
      </div>
    </div>
  );
}
