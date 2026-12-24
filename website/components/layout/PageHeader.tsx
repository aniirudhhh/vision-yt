import type { ReactNode } from "react";
import { cn } from "@/lib/utils";

type PageHeaderProps = {
  eyebrow?: string;
  title: string;
  description?: ReactNode;
  className?: string;
};

export function PageHeader({
  eyebrow,
  title,
  description,
  className,
}: PageHeaderProps) {
  return (
    <div className={cn("relative overflow-hidden border-b border-line", className)}>
      <div
        className="grid-lines pointer-events-none absolute inset-0 opacity-60"
        aria-hidden="true"
      />
      <div className="container-page relative py-20 sm:py-28">
        <div className="max-w-3xl">
          {eyebrow ? <span className="eyebrow">{eyebrow}</span> : null}
          <h1 className="mt-4 text-balance-tight text-4xl leading-[1.05] sm:text-5xl">
            {title}
          </h1>
          {description ? (
            <p className="mt-5 max-w-2xl text-balance-tight text-lg leading-relaxed text-muted">
              {description}
            </p>
          ) : null}
        </div>
      </div>
    </div>
  );
}
