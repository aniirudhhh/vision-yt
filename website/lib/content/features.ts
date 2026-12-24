export type FeatureStatus = "stable" | "beta";

export type Feature = {
  icon: string;
  title: string;
  description: string;
  status?: FeatureStatus;
};

export type FeatureGroup = {
  id: string;
  eyebrow: string;
  title: string;
  summary: string;
  screenshot?: string;
  features: Feature[];
};

export const featureGroups: FeatureGroup[] = [
  {
    id: "interface",
    eyebrow: "Interface",
    title: "A quieter home",
    summary:
      "A monochrome, distraction-free surface that keeps the video — not the chrome — as the focus.",
    screenshot: "Home",
    features: [
      {
        icon: "Palette",
        title: "Minimal monochrome interface",
        description:
          "A calm, AMOLED-friendly visual language with restrained type and generous spacing.",
      },
      {
        icon: "LayoutGrid",
        title: "Full-bleed hero banner",
        description:
          "A 50% hero banner that falls back from native 1:1 artwork to face-aware framing.",
      },
      {
        icon: "Sparkles",
        title: "On-device recommendations",
        description:
          "A zero-login local taste engine with topic maturity gating, staleness rotation, time-of-day buckets, and impression suppression.",
      },
      {
        icon: "SlidersHorizontal",
        title: "Dynamic filter pills",
        description:
          "Filter chips loaded from YouTube's feed with All pinned first.",
      },
      {
        icon: "Infinity",
        title: "Infinite scroll",
        description:
          "Pull-to-refresh, a collapsing header, and a frosted-glass bottom navigation.",
      },
      {
        icon: "WifiOff",
        title: "Live offline state",
        description:
          "Offline detection with a dedicated home state, a floating offline pill, auto-open downloads, and auto-reload on reconnect.",
      },
    ],
  },
  {
    id: "playback",
    eyebrow: "Playback",
    title: "Thoughtful playback",
    summary:
      "One player surface that adapts to every viewing mode, with recovery that keeps video playing.",
    screenshot: "Player",
    features: [
      {
        icon: "Play",
        title: "Single-surface player",
        description:
          "One GPU-transformed surface morphs across portrait, landscape, floating mini-player, and Android PiP.",
      },
      {
        icon: "Gauge",
        title: "DASH & HLS playback",
        description:
          "Media3 plays adaptive DASH video and audio streams, with HLS playback when a live stream provides a manifest.",
      },
      {
        icon: "Layers",
        title: "Bottom-edge progress bar",
        description:
          "An always-visible progress bar that expands with a thumb and timestamp preview while scrubbing.",
      },
      {
        icon: "SkipForward",
        title: "SponsorBlock segments",
        description:
          "Colour-coded segment markers on the timeline with auto-skip and a floating Undo pill.",
        status: "stable",
      },
      {
        icon: "Timer",
        title: "Sleep timer & resume",
        description:
          "A built-in sleep timer from 10–60 minutes or end of video, with resumable watch positions.",
      },
      {
        icon: "Volume2",
        title: "Ambient mode & gestures",
        description:
          "Ambient glow, edge-swipe brightness and volume, hold-for-2x speed, and a screen lock.",
      },
      {
        icon: "Radio",
        title: "Background audio",
        description:
          "Media3 background audio with Control Panel, Lock Screen, and Samsung One UI Now Bar controls.",
      },
      {
        icon: "Zap",
        title: "Silent stream recovery",
        description:
          "Refused byte-range requests are swapped for byte-identical streams before playback stalls.",
      },
    ],
  },
  {
    id: "discovery",
    eyebrow: "Discovery",
    title: "Watch, channels & search",
    summary:
      "Everything around the video — related content, comments, lyrics, and channels — kept close at hand.",
    screenshot: "Search",
    features: [
      {
        icon: "ListVideo",
        title: "Watch-Next related pills",
        description:
          "Dynamic related filters with crossfading transitions when you switch videos.",
      },
      {
        icon: "MessageSquare",
        title: "Threaded comments",
        description:
          "A comments sheet with replies, pinned and hearted badges, and clickable timestamps.",
      },
      {
        icon: "Music",
        title: "Synced lyrics",
        description:
          "An LRCLIB lyrics panel with smooth line-shift animation and tap-to-seek.",
      },
      {
        icon: "Users",
        title: "Full channel profiles",
        description:
          "Banners, avatars, section tabs, playlists, infinite scroll, and Subscribe feedback.",
      },
      {
        icon: "Search",
        title: "Live debounced search",
        description:
          "Always-visible recent searches and a 16:9 discover grid.",
      },
      {
        icon: "Repeat",
        title: "Preserved tab state",
        description:
          "Home, Search, Subs and Library keep their state with no reload on tab switch.",
      },
    ],
  },
  {
    id: "offline",
    eyebrow: "Offline",
    title: "Downloads & library",
    summary:
      "Private, in-app downloads for the road, and a library that keeps everything in one quiet place.",
    screenshot: "Library",
    features: [
      {
        icon: "Download",
        title: "Flexible downloads",
        description:
          "Audio-only or 360p–4K with codec labels and estimated sizes, stored in private app storage.",
      },
      {
        icon: "HardDrive",
        title: "Parallel chunked downloads",
        description:
          "Four workers using 2 MB range requests with a live MB/s speed readout.",
      },
      {
        icon: "Play",
        title: "Instant offline playback",
        description:
          "Play directly from local disk with resumable watch positions.",
      },
      {
        icon: "Layers",
        title: "Organised library",
        description:
          "History, Saved, Liked and Downloads with a storage usage readout and one-tap delete.",
      },
    ],
  },
  {
    id: "reliability",
    eyebrow: "Reliability",
    title: "Updates, themes & recovery",
    summary:
      "The parts you rarely notice until you need them — updates, theming, and resilient streaming.",
    features: [
      {
        icon: "RefreshCw",
        title: "In-app updater",
        description:
          "GitHub Releases updater with a 12-hour cooldown, manual check, SHA-256 verification, and version skip.",
      },
      {
        icon: "Sun",
        title: "AMOLED theme & accents",
        description:
          "A pure-black AMOLED theme with eight accent presets, JetBrains Sans, and Hugeicons.",
      },
      {
        icon: "Globe",
        title: "Client rotation",
        description:
          "Rotates across multiple YouTube clients to keep extraction resilient.",
      },
      {
        icon: "ShieldCheck",
        title: "Fail-fast recovery",
        description:
          "HTTP 403/410/416 recovery, proactive stream pre-warming, and a mid-playback stall watchdog.",
      },
      {
        icon: "Users",
        title: "Watch Party",
        description:
          "Beta synchronised playback in rooms of up to eight people with six-character invite codes.",
        status: "beta",
      },
    ],
  },
  {
    id: "privacy",
    eyebrow: "Privacy",
    title: "Private by default",
    summary:
      "Core playback and recommendations run on your device. Optional features are clearly separated.",
    features: [
      {
        icon: "Cookies",
        title: "On-device by default",
        description:
          "Playback extraction and recommendations run locally on your phone.",
      },
      {
        icon: "Lock",
        title: "Encrypted optional session",
        description:
          "An optional YouTube sign-in stores cookies encrypted with Android Keystore AES-256-GCM.",
      },
      {
        icon: "EyeOff",
        title: "No cookies to media URLs",
        description:
          "Account cookies are never sent to googlevideo.com playback URLs.",
      },
      {
        icon: "Hash",
        title: "Hashed SponsorBlock",
        description:
          "SponsorBlock lookups send only a four-character SHA-256 hash prefix.",
      },
      {
        icon: "Database",
        title: "Local-first library",
        description:
          "History, playlists, and recommendations are stored in app-private storage.",
      },
    ],
  },
];

export const allFeatures: Feature[] = featureGroups.flatMap((g) => g.features);
