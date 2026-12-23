import type { Metadata } from "next";
import { ArrowLeft, Home as HomeIcon } from "lucide-react";
import { Button } from "@/components/ui/Button";
import { primaryNav } from "@/lib/site";

export const metadata: Metadata = {
  title: "Page not found",
  description: "The page you were looking for could not be found.",
  robots: { index: false, follow: false },
};

export default function NotFound() {
  return (
    <section className="relative overflow-hidden pb-28 pt-40 md:pt-48">
      <div className="glow" aria-hidden />
      <div
        className="grid-lines pointer-events-none absolute inset-0 opacity-40"
        aria-hidden
      />
      <div className="container-page relative">
        <p className="eyebrow">404</p>
        <h1 className="mt-6 max-w-3xl text-balance text-4xl font-semibold leading-[1.05] tracking-[-0.03em] text-fg sm:text-5xl md:text-[3.5rem]">
          This frame doesn&rsquo;t exist.
        </h1>
        <p className="mt-7 max-w-xl text-pretty text-lg leading-relaxed text-muted">
          The page you were looking for has moved or never existed. Try one of
          these instead.
        </p>

        <div className="mt-10 flex flex-wrap gap-3">
          <Button href="/" iconLeft={<HomeIcon className="h-4 w-4" />}>
            Back to home
          </Button>
          <Button
            href="/download"
            variant="secondary"
            iconLeft={<ArrowLeft className="h-4 w-4" />}
          >
            Download VISION
          </Button>
        </div>

        <nav
          aria-label="Site sections"
          className="mt-14 flex flex-wrap gap-x-6 gap-y-3 border-t border-line pt-6 text-sm"
        >
          {primaryNav.map((item) => (
            <a
              key={item.href}
              href={item.href}
              className="text-muted transition-colors hover:text-fg"
            >
              {item.label}
            </a>
          ))}
        </nav>
      </div>
    </section>
  );
}
