"use client";

import { motion, useReducedMotion } from "framer-motion";
import { ArrowRight } from "lucide-react";
import { Button } from "@/components/ui/Button";
import { GithubIcon } from "@/components/ui/icons";
import { Wordmark } from "@/components/layout/Wordmark";
import { ScreenshotMockup } from "@/components/sections/ScreenshotMockup";
import { site } from "@/lib/site";

const EASE = [0.22, 1, 0.36, 1] as const;

export function Hero({
  version,
  sizeLabel,
  prerelease = false,
}: {
  version?: string;
  sizeLabel?: string;
  prerelease?: boolean;
}) {
  const reduce = useReducedMotion();

  const container = {
    hidden: {},
    show: { transition: { staggerChildren: reduce ? 0 : 0.09, delayChildren: 0.05 } },
  };
  const item = {
    hidden: { opacity: 0, y: reduce ? 0 : 20 },
    show: { opacity: 1, y: 0, transition: { duration: reduce ? 0 : 0.8, ease: EASE } },
  };

  return (
    <section className="relative flex min-h-[100svh] items-center overflow-hidden pb-20 pt-28 md:pt-32">
      <div className="glow" aria-hidden />
      <div
        className="grid-lines pointer-events-none absolute inset-0 opacity-50"
        aria-hidden
      />

      <div className="container-page relative">
        <div className="grid items-center gap-16 lg:grid-cols-[1.02fr_0.98fr] lg:gap-12">
          <motion.div
            variants={container}
            initial="hidden"
            animate="show"
            className="flex flex-col items-start"
          >
            <motion.div variants={item} className="mb-8 text-fg">
              <Wordmark className="text-2xl sm:text-[1.75rem]" />
            </motion.div>

            <motion.h1
              variants={item}
              className="text-balance text-[2.6rem] font-semibold leading-[1.03] tracking-[-0.035em] text-fg sm:text-6xl lg:text-[4.25rem]"
            >
              A quieter way to watch.
            </motion.h1>

            <motion.p
              variants={item}
              className="mt-7 max-w-xl text-pretty text-base leading-relaxed text-muted sm:text-[1.0625rem]"
            >
              {site.description}
            </motion.p>

            <motion.div variants={item} className="mt-9 flex flex-wrap items-center gap-3">
              <Button
                href="/download"
                size="lg"
                iconRight={<ArrowRight className="h-4 w-4 transition-transform duration-300 group-hover:translate-x-0.5" />}
              >
                Download for Android
              </Button>
              <Button
                href={site.github.url}
                external
                variant="secondary"
                size="lg"
                iconLeft={<GithubIcon className="h-4 w-4" />}
              >
                View on GitHub
              </Button>
            </motion.div>

            <motion.div
              variants={item}
              className="mt-8 flex flex-wrap items-center gap-x-3 gap-y-2 font-mono text-xs text-faint"
            >
              <span>
                {version ? `Latest ${prerelease ? "prerelease " : ""}${version}` : "Latest release on GitHub"}
              </span>
              {sizeLabel ? (
                <>
                  <span aria-hidden className="text-line-2">/</span>
                  <span>{sizeLabel}</span>
                </>
              ) : null}
              <span aria-hidden className="text-line-2">/</span>
              <span>Android {site.android.minSdk}+</span>
              <span aria-hidden className="text-line-2">/</span>
              <span>GPL-3.0</span>
            </motion.div>
          </motion.div>

          <motion.div
            initial={{ opacity: 0, y: reduce ? 0 : 40, scale: reduce ? 1 : 0.97 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            transition={{ duration: reduce ? 0 : 1, ease: EASE, delay: 0.15 }}
          >
            <ScreenshotMockup />
          </motion.div>
        </div>
      </div>
    </section>
  );
}
