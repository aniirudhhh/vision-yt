import Link from "next/link";
import { InfinityMark } from "@/components/ui/icons";
import { cn } from "@/lib/utils";

export function Wordmark({ className }: { className?: string }) {
  return (
    <Link
      href="/"
      aria-label="VISION — home"
      className={cn(
        "group inline-flex items-center gap-2.5 text-fg-strong",
        className,
      )}
    >
      <span className="grid size-7 place-items-center rounded-lg border border-line-strong bg-surface text-fg transition-colors group-hover:border-ghost">
        <InfinityMark className="size-4" />
      </span>
      <span className="text-[0.95rem] font-semibold tracking-[0.22em]">
        VISION
      </span>
    </Link>
  );
}
