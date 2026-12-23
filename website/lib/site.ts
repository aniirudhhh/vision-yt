/**
 * Central site configuration for the VISION website.
 *
 * Every value here is derived from the actual VISION application repository
 * (github.com/aniirudhhh/vision-yt) — the Android manifest, Gradle build files,
 * README, LICENSE and published GitHub Releases. Nothing is fabricated.
 */

export const GITHUB_OWNER = "aniirudhhh";
export const GITHUB_REPO = "vision-yt";

const GITHUB_BASE = `https://github.com/${GITHUB_OWNER}/${GITHUB_REPO}`;

/** Canonical production origin. Override with NEXT_PUBLIC_SITE_URL at build time. */
export const SITE_URL = (
  process.env.NEXT_PUBLIC_SITE_URL ?? "https://vision.aniirudhhh.dev"
).replace(/\/$/, "");

export const site = {
  name: "VISION",
  tagline: "A quieter way to watch.",
  shortDescription:
    "An open-source, monochrome YouTube client for Android.",
  description:
    "VISION is an open-source Android video experience designed around simplicity, thoughtful playback, and a clean interface.",
  url: SITE_URL,
  /** Marketing/positioning copy kept intentionally conservative. */
  positioning: "Open source · No backend · On-device",

  android: {
    minSdk: 26,
    minAndroidLabel: "Android 8.0 (Oreo)",
    compileSdk: 37,
    targetSdk: 36,
  },

  github: {
    owner: GITHUB_OWNER,
    repo: GITHUB_REPO,
    url: GITHUB_BASE,
    issues: `${GITHUB_BASE}/issues`,
    releases: `${GITHUB_BASE}/releases`,
    latestRelease: `${GITHUB_BASE}/releases/latest`,
    license: `${GITHUB_BASE}/blob/main/LICENSE`,
    readme: `${GITHUB_BASE}#readme`,
    starsApi: `https://api.github.com/repos/${GITHUB_OWNER}/${GITHUB_REPO}`,
    releasesApi: `https://api.github.com/repos/${GITHUB_OWNER}/${GITHUB_REPO}/releases`,
  },

  license: {
    spdx: "GPL-3.0",
    name: "GNU General Public License v3.0",
    url: "https://www.gnu.org/licenses/gpl-3.0.html",
  },

  /** Verified third-party attributions (from README credits + Gradle dependencies). */
  thirdParty: [
    {
      name: "NewPipeExtractor",
      role: "On-device YouTube stream extraction (libre-tube fork).",
      url: "https://github.com/libre-tube/NewPipeExtractor",
    },
    {
      name: "AndroidX Media3 / ExoPlayer",
      role: "Playback engine, DASH/HLS, media session & background audio.",
      url: "https://developer.android.com/media/media3",
    },
    {
      name: "Jetpack Compose",
      role: "Declarative UI toolkit (Material 3).",
      url: "https://developer.android.com/compose",
    },
    {
      name: "Hugeicons",
      role: "Icon set used throughout the interface.",
      url: "https://hugeicons.com/",
    },
    {
      name: "SponsorBlock",
      role: "Crowd-sourced sponsor segment skipping (hashed-prefix lookup).",
      url: "https://sponsor.ajay.app/",
    },
    {
      name: "LRCLIB",
      role: "Community-sourced synced lyrics.",
      url: "https://lrclib.net/",
    },
    {
      name: "Flow (Android Client)",
      role: "Inspiration for the on-device recommendation approach.",
      url: "https://github.com/Flow-Tube/Flow",
    },
    {
      name: "NuvioMobile",
      role: "Inspiration for the interface language.",
      url: "https://github.com/NuvioMedia/NuvioMobile",
    },
    {
      name: "JetBrains Sans",
      role: "Typeface used across the app and this website.",
      url: "https://www.jetbrains.com/lp/jetbrains-sans/",
    },
  ],
} as const;

/** Primary navigation used by the navbar and footer. */
export const primaryNav = [
  { label: "Features", href: "/features" },
  { label: "Download", href: "/download" },
  { label: "FAQ", href: "/faq" },
  { label: "About", href: "/about" },
] as const;

/** Legal + supporting links used by the footer. */
export const footerNav = [
  { label: "Home", href: "/" },
  { label: "Features", href: "/features" },
  { label: "Download", href: "/download" },
  { label: "FAQ", href: "/faq" },
  { label: "About", href: "/about" },
] as const;

export const legalNav = [
  { label: "Privacy Policy", href: "/privacy" },
  { label: "Terms & Conditions", href: "/terms" },
  { label: "License (GPL-3.0)", href: site.github.license, external: true },
] as const;

/** Screenshots shipped with the repository (assets/*.jpg). */
export const screenshots = [
  {
    id: "home",
    src: "/screenshots/home.jpg",
    label: "Home",
    width: 789,
    height: 1600,
    caption: "A cinematic, full-bleed Home feed.",
    alt: "VISION Home screen showing a full-bleed hero banner, YouTube-style filter chips, and a frosted bottom navigation bar.",
  },
  {
    id: "player",
    src: "/screenshots/player.jpg",
    label: "Player",
    width: 789,
    height: 1600,
    caption: "A focused, distraction-free player.",
    alt: "VISION player screen showing minimal playback controls, a bottom-edge progress bar, video metadata, and related videos.",
  },
  {
    id: "search",
    src: "/screenshots/search.jpg",
    label: "Search",
    width: 789,
    height: 1600,
    caption: "Live search with recent history.",
    alt: "VISION search screen showing a query field and recent searches list.",
  },
  {
    id: "library",
    src: "/screenshots/library.jpg",
    label: "Library",
    width: 789,
    height: 1600,
    caption: "Your history, saved videos and downloads.",
    alt: "VISION library screen showing tabs for history, saved videos and downloads.",
  },
] as const;

export const DOC_DATES = {
  effective: "December 23, 2026",
  updated: "December 23, 2026",
} as const;
