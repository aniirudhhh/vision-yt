"use client";

import Image from "next/image";
import { motion, useReducedMotion } from "framer-motion";
import { cn } from "@/lib/utils";

/**
 * A cinematic composition using two real VISION screenshots:
 * the Home feed in front, the player floating behind.
 */
export function ScreenshotMockup({ className }: { className?: string }) {
  const reduce = useReducedMotion();

  return (
    <div className={cn("relative mx-auto w-full max-w-[520px]", className)}>
      {/* Ambient glow */}
      <div
        aria-hidden
        className="absolute left-1/2 top-1/2 h-[70%] w-[70%] -translate-x-1/2 -translate-y-1/2 rounded-full bg-white/[0.05] blur-[90px]"
      />

      {/* Back phone — player */}
      <motion.div
        aria-hidden
        initial={reduce ? undefined : { opacity: 0, x: 20, y: -10 }}
        animate={reduce ? undefined : { opacity: 1, x: 0, y: 0 }}
        transition={{ duration: 1, ease: [0.22, 1, 0.36, 1], delay: 0.35 }}
        className="absolute -right-4 top-6 hidden w-[46%] rotate-[7deg] sm:block"
      >
        <div className="device-frame opacity-90">
          <div className="device-screen">
            <Image
              src="/screenshots/player.jpg"
              alt=""
              width={789}
              height={1600}
              sizes="220px"
              className="h-auto w-full"
            />
          </div>
        </div>
      </motion.div>

      {/* Front phone — home */}
      <motion.div
        animate={reduce ? undefined : { y: [0, -10, 0] }}
        transition={
          reduce
            ? undefined
            : { duration: 9, repeat: Infinity, ease: "easeInOut" }
        }
        className="relative mx-auto w-[76%] sm:w-[74%]"
      >
        <div className="device-frame">
          <div className="device-screen">
            <Image
              src="/screenshots/home.jpg"
              alt="VISION Home screen showing a full-bleed hero banner, YouTube-style filter chips, and a frosted bottom navigation bar."
              width={789}
              height={1600}
              priority
              sizes="(max-width: 640px) 60vw, 340px"
              className="h-auto w-full"
            />
          </div>
        </div>
      </motion.div>

      {/* Reflection */}
      <div
        aria-hidden
        className="pointer-events-none absolute inset-x-[12%] bottom-0 h-24 bg-gradient-to-b from-transparent to-ink"
      />
    </div>
  );
}
