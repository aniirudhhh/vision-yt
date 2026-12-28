"use client";

import Link from "next/link";
import { cn } from "@/lib/utils";

export function DownloadTabs({ active }: { active: "vision" | "music" }) {
  const tabs: Array<{ id: "vision" | "music"; label: string; href: string }> = [
    { id: "vision", label: "VISION", href: "/download" },
    { id: "music", label: "VISION Music", href: "/download?app=music" },
  ];

  return (
    <div
      role="tablist"
      aria-label="Select app"
      className="inline-flex rounded-full border border-line bg-surface p-1"
    >
      {tabs.map((tab) => {
        const isSelected = active === tab.id;
        return (
          <Link
            key={tab.id}
            href={tab.href}
            role="tab"
            aria-selected={isSelected}
            scroll={false}
            className={cn(
              "rounded-full px-5 py-2 text-sm font-medium transition-colors",
              isSelected
                ? "bg-fg-strong text-ink"
                : "text-muted hover:text-fg",
            )}
          >
            {tab.label}
          </Link>
        );
      })}
    </div>
  );
}
