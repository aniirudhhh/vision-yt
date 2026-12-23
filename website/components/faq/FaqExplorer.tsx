"use client";

import { useMemo, useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { ChevronDown, Search, X } from "lucide-react";
import { faqCategories, faqItems, type FaqItem } from "@/lib/content/faq";
import { cn } from "@/lib/utils";

const ALL = "All" as const;

export function FaqExplorer() {
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState<string>(ALL);
  const [openId, setOpenId] = useState<string | null>(null);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return faqItems.filter((item) => {
      const inCategory = category === ALL || item.category === category;
      const inQuery =
        q.length === 0 ||
        item.question.toLowerCase().includes(q) ||
        item.answer.toLowerCase().includes(q);
      return inCategory && inQuery;
    });
  }, [query, category]);

  const grouped = useMemo(() => {
    const map = new Map<string, FaqItem[]>();
    filtered.forEach((item) => {
      const list = map.get(item.category) ?? [];
      list.push(item);
      map.set(item.category, list);
    });
    return faqCategories
      .filter((c) => map.has(c))
      .map((c) => ({ category: c, items: map.get(c)! }));
  }, [filtered]);

  return (
    <div className="container-page pb-24">
      {/* Controls */}
      <div className="sticky top-16 z-30 -mx-6 border-b border-line bg-ink/85 px-6 py-4 backdrop-blur-xl lg:mx-0 lg:rounded-xl lg:border lg:px-4">
        <div className="flex items-center gap-3 rounded-xl border border-line bg-surface px-4">
          <Search className="h-4 w-4 shrink-0 text-faint" />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search the FAQ…"
            aria-label="Search frequently asked questions"
            className="h-12 w-full bg-transparent text-sm text-fg outline-none placeholder:text-faint"
          />
          {query ? (
            <button
              type="button"
              onClick={() => setQuery("")}
              aria-label="Clear search"
              className="shrink-0 rounded-full p-1 text-faint transition-colors hover:text-fg"
            >
              <X className="h-4 w-4" />
            </button>
          ) : null}
        </div>
      </div>

      {/* Category filter */}
      <div className="mt-6 flex flex-wrap gap-2">
        {[ALL, ...faqCategories].map((cat) => (
          <button
            key={cat}
            type="button"
            onClick={() => setCategory(cat)}
            aria-pressed={category === cat}
            className={cn(
              "rounded-full border px-4 py-2 text-[0.8125rem] transition-colors",
              category === cat
                ? "border-white/85 bg-white text-ink"
                : "border-line text-muted hover:border-line-2 hover:text-fg",
            )}
          >
            {cat}
          </button>
        ))}
      </div>

      <p className="mt-6 font-mono text-xs text-faint">
        {filtered.length} {filtered.length === 1 ? "answer" : "answers"}
        {category !== ALL ? ` in ${category}` : ""}
        {query ? ` for “${query}”` : ""}
      </p>

      {/* Results */}
      {grouped.length === 0 ? (
        <div className="mt-12 rounded-2xl border border-line bg-surface p-10 text-center">
          <p className="text-sm text-muted">
            No answers match your search. Try a different term, or browse all
            categories.
          </p>
        </div>
      ) : (
        <div className="mt-10 flex flex-col gap-14">
          {grouped.map((group) => (
            <section key={group.category} aria-labelledby={`faq-${group.category}`}>
              <h2
                id={`faq-${group.category}`}
                className="eyebrow scroll-mt-40"
              >
                {group.category}
              </h2>
              <div className="mt-5 flex flex-col gap-px overflow-hidden rounded-2xl border border-line bg-line">
                {group.items.map((item) => {
                  const open = openId === item.id;
                  return (
                    <div key={item.id} className="bg-ink">
                      <h3>
                        <button
                          type="button"
                          onClick={() => setOpenId(open ? null : item.id)}
                          aria-expanded={open}
                          aria-controls={`panel-${item.id}`}
                          className="flex w-full items-center justify-between gap-6 px-6 py-5 text-left transition-colors hover:bg-white/[0.02]"
                        >
                          <span className="text-[0.9375rem] font-medium text-fg">
                            {item.question}
                          </span>
                          <ChevronDown
                            className={cn(
                              "h-4 w-4 shrink-0 text-faint transition-transform duration-300",
                              open && "rotate-180",
                            )}
                          />
                        </button>
                      </h3>
                      <AnimatePresence initial={false}>
                        {open ? (
                          <motion.div
                            id={`panel-${item.id}`}
                            initial={{ height: 0, opacity: 0 }}
                            animate={{ height: "auto", opacity: 1 }}
                            exit={{ height: 0, opacity: 0 }}
                            transition={{ duration: 0.3, ease: [0.22, 1, 0.36, 1] }}
                            className="overflow-hidden"
                          >
                            <p className="px-6 pb-6 pr-14 text-[0.9375rem] leading-relaxed text-muted">
                              {item.answer}
                            </p>
                          </motion.div>
                        ) : null}
                      </AnimatePresence>
                    </div>
                  );
                })}
              </div>
            </section>
          ))}
        </div>
      )}
    </div>
  );
}
