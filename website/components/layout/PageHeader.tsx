import type { ReactNode } from "react";
import { Eyebrow } from "@/components/ui/SectionHeading";

export function PageHeader({
  eyebrow,
  title,
  description,
  meta,
  children,
}: {
  eyebrow: string;
  title: ReactNode;
  description?: ReactNode;
  meta?: ReactNode;
  children?: ReactNode;
}) {
  return (
    <section className="relative overflow-hidden pb-16 pt-32 md:pb-20 md:pt-40">
      <div className="glow" aria-hidden />
      <div
        className="grid-lines pointer-events-none absolute inset-0 opacity-40"
        aria-hidden
      />
      <div className="container-page relative">
        <Eyebrow>{eyebrow}</Eyebrow>
        <h1 className="mt-6 max-w-4xl text-balance text-4xl font-semibold leading-[1.05] tracking-[-0.03em] text-fg sm:text-5xl md:text-[3.5rem]">
          {title}
        </h1>
        {description ? (
          <p className="mt-7 max-w-2xl text-pretty text-lg leading-relaxed text-muted">
            {description}
          </p>
        ) : null}
        {meta ? <div className="mt-8">{meta}</div> : null}
        {children ? <div className="mt-10">{children}</div> : null}
      </div>
    </section>
  );
}
