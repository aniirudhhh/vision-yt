export const SITE_URL =
  process.env.NEXT_PUBLIC_SITE_URL ?? "https://vision.aniirudhhh.dev";

export const GITHUB_OWNER = "aniirudhhh";
export const GITHUB_REPO = "vision-yt";

const GH = `https://github.com/${GITHUB_OWNER}/${GITHUB_REPO}`;

export const site = {
  name: "VISION",
  tagline: "A quieter way to watch.",
  shortDescription: "A calm, monochrome YouTube client for Android.",
  description:
    "VISION is an open-source Android video experience designed around simplicity, thoughtful playback, and a clean interface.",
  positioning: "Open source · On-device first · Optional services",
  android: {
    minSdk: 26,
    minAndroidLabel: "Android 8.0 (Oreo)",
    targetSdk: 36,
  },
  github: {
    owner: GITHUB_OWNER,
    repo: GITHUB_REPO,
    url: GH,
    releases: `${GH}/releases`,
    latestRelease: `${GH}/releases/latest`,
    issues: `${GH}/issues`,
    newIssue: `${GH}/issues/new`,
    license: `${GH}/blob/main/LICENSE`,
    clone: `https://github.com/${GITHUB_OWNER}/${GITHUB_REPO}.git`,
  },
  license: {
    spdx: "GPL-3.0",
    name: "GNU General Public License v3.0",
  },
  contact: {
    email: "iaminsanexdev@gmail.com",
  },
  docs: {
    privacy: `${GH}/blob/main/PRIVACY_POLICY.md`,
    terms: `${GH}/blob/main/TERMS_AND_CONDITIONS.md`,
    faq: `${GH}/blob/main/FAQ.md`,
  },
} as const;

export type Screenshot = {
  src: string;
  alt: string;
  label: string;
  description: string;
  width: number;
  height: number;
};

export const screenshots: Screenshot[] = [
  {
    src: "/screenshots/home.jpg",
    alt: "VISION home screen showing a full-bleed hero banner, YouTube filter pills, and a monochrome video grid.",
    label: "Home",
    description:
      "A full-bleed hero banner and a calm, monochrome feed with dynamic filter pills.",
    width: 789,
    height: 1600,
  },
  {
    src: "/screenshots/player.jpg",
    alt: "VISION video player with a single-surface layout, bottom-edge progress bar and playback controls.",
    label: "Player",
    description:
      "One morphing player surface with an always-visible bottom-edge progress bar.",
    width: 789,
    height: 1600,
  },
  {
    src: "/screenshots/search.jpg",
    alt: "VISION search screen showing live debounced results and a 16:9 discover grid.",
    label: "Search",
    description:
      "Live debounced search with recent queries and a wide discover grid.",
    width: 789,
    height: 1600,
  },
  {
    src: "/screenshots/library.jpg",
    alt: "VISION library screen with tabs for history, saved, liked and downloads.",
    label: "Library",
    description:
      "History, Saved, Liked and Downloads organised in one quiet place.",
    width: 789,
    height: 1600,
  },
];

export type NavItem = { href: string; label: string };

export const primaryNav: NavItem[] = [
  { href: "/features", label: "Features" },
  { href: "/download", label: "Download" },
  { href: "/faq", label: "FAQ" },
  { href: "/about", label: "About" },
];

export const footerNav: { title: string; items: NavItem[] }[] = [
  {
    title: "Product",
    items: [
      { href: "/features", label: "Features" },
      { href: "/download", label: "Download" },
      { href: "/faq", label: "FAQ" },
      { href: "/about", label: "About" },
    ],
  },
  {
    title: "Project",
    items: [
      { href: site.github.url, label: "GitHub" },
      { href: site.github.releases, label: "Releases" },
      { href: site.github.issues, label: "Issues" },
      { href: site.github.license, label: "License" },
    ],
  },
  {
    title: "Legal",
    items: [
      { href: "/privacy", label: "Privacy Policy" },
      { href: "/terms", label: "Terms & Conditions" },
    ],
  },
  {
    title: "Support",
    items: [
      { href: `mailto:${site.contact.email}`, label: "Contact" },
      { href: site.github.newIssue, label: "Report an issue" },
    ],
  },
];

export type ThirdParty = {
  name: string;
  role: string;
  url: string;
};

export const thirdParty: ThirdParty[] = [
  {
    name: "NewPipeExtractor",
    role: "On-device stream and metadata extraction",
    url: "https://github.com/TeamNewPipe/NewPipeExtractor",
  },
  {
    name: "AndroidX Media3",
    role: "Playback engine (ExoPlayer, DASH, HLS)",
    url: "https://developer.android.com/media/media3",
  },
  {
    name: "Jetpack Compose & Material 3",
    role: "User interface and theming",
    url: "https://developer.android.com/jetpack/compose",
  },
  {
    name: "Hugeicons",
    role: "Iconography",
    url: "https://hugeicons.com/",
  },
  {
    name: "JetBrains Sans",
    role: "Typography",
    url: "https://www.jetbrains.com/lp/jetbrains-sans/",
  },
  {
    name: "SponsorBlock",
    role: "Crowd-sourced segment skipping",
    url: "https://sponsor.ajay.app/",
  },
  {
    name: "LRCLIB",
    role: "Synced lyrics lookups",
    url: "https://lrclib.net/",
  },
  {
    name: "Flow Android Client",
    role: "Recommendation engine inspiration",
    url: "https://github.com/Flow-Tube/Flow",
  },
  {
    name: "NuvioMobile",
    role: "Interface language inspiration",
    url: "https://github.com/NuvioMedia/NuvioMobile",
  },
];

export const DOC_DATES = {
  privacy: {
    version: "Draft 1.1",
    effective: "Proposed 2026-12-25",
    lastUpdated: "2026-12-25",
  },
  terms: {
    version: "Draft 1.0",
    effective: "Proposed 2026-12-23",
    lastUpdated: "2026-12-23",
  },
} as const;
