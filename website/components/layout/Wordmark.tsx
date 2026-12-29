import Link from "next/link";
import { cn } from "@/lib/utils";

export function Wordmark({ className }: { className?: string }) {
  return (
    <Link
      href="/"
      aria-label="Vision — home"
      className={cn(
        "group inline-flex items-center text-fg-strong transition-opacity hover:opacity-85",
        className,
      )}
    >
      <span className="font-serif text-[1.75rem] font-bold leading-none tracking-[-0.04em] text-[#EAE6DF]">
        Vision
      </span>
    </Link>
  );
}
