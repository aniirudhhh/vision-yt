/**
 * Feature catalogue for VISION.
 *
 * Every entry below is verified against the VISION application source
 * (app/src/main/...), the README, and the published release notes. Anything
 * still in progress is explicitly marked with `status: "beta"`.
 */

export interface Feature {
  title: string;
  description: string;
  /** lucide-react icon name. */
  icon: string;
  status?: "beta";
}

export interface FeatureGroup {
  id: string;
  title: string;
  summary: string;
  icon: string;
  features: Feature[];
}

export const featureGroups: FeatureGroup[] = [
  {
    id: "interface",
    title: "Interface & Discovery",
    summary:
      "A calm, monochrome surface that keeps the video — not the chrome — in focus.",
    icon: "Moon",
    features: [
      {
        title: "Minimal monochromatic interface",
        description:
          "An AMOLED pure-black theme with eight accent presets, set in JetBrains Sans with Hugeicons throughout. The interface stays out of the way so content leads.",
        icon: "Palette",
      },
      {
        title: "Cinematic Home",
        description:
          "A full-bleed hero banner (with a 1:1 YouTube Music artwork fallback), dynamic YouTube filter pills with All pinned first, and a collapsing header over a frosted-glass navigation bar.",
        icon: "Film",
      },
      {
        title: "On-device recommendations",
        description:
          "A zero-login taste engine that ranks your Home feed on the device using topic maturity gating, staleness rotation, time-of-day buckets and anti-repetition. No account required.",
        icon: "Sparkles",
      },
      {
        title: "Live search with recent history",
        description:
          "Debounced live search, always-visible recent searches, and a 16:9 discover grid for results.",
        icon: "Search",
      },
      {
        title: "Subscriptions & channel profiles",
        description:
          "Full channel profiles with banners, avatars, section tabs, playlists and infinite scroll, plus a dedicated Subscriptions feed.",
        icon: "Users",
      },
      {
        title: "Preserved tab state",
        description:
          "Home, Search, Subscriptions and Library keep their scroll position and content — switching tabs never triggers a reload.",
        icon: "Layers",
      },
      {
        title: "Offline awareness",
        description:
          "A clear offline Home state, a floating offline pill, automatic opening of Downloads when disconnected, and auto-reload once you're back online.",
        icon: "WifiOff",
      },
    ],
  },
  {
    id: "playback",
    title: "Playback",
    summary:
      "A single, fluid player that adapts to how you watch — fullscreen, portrait, floating, or in the background.",
    icon: "Smartphone",
    features: [
      {
        title: "Morphing single-surface player",
        description:
          "One GPU-transformed surface flows between fullscreen, portrait, a floating mini-player and Android Picture-in-Picture, with resumable watch positions.",
        icon: "Smartphone",
      },
      {
        title: "Background & system audio",
        description:
          "Media3 background audio with System Control Panel, Lock Screen and Samsung One UI Now Bar controls. Playback stops cleanly when cleared from Recents.",
        icon: "Headphones",
      },
      {
        title: "Distraction-free controls",
        description:
          "A minimal control set with an always-visible bottom-edge progress bar that expands into a timestamp preview as you scrub.",
        icon: "Activity",
      },
      {
        title: "SponsorBlock",
        description:
          "Colour-coded segment markers on the timeline with automatic skipping and a floating Undo pill. Lookups send only a 4-character SHA-256 hash prefix.",
        icon: "FastForward",
      },
      {
        title: "Synced lyrics",
        description:
          "An LRCLIB lyrics panel with smooth line-shift animation and tap-to-seek.",
        icon: "Music",
      },
      {
        title: "Chapters",
        description:
          "Chapters parsed from video descriptions, drawn as timeline dividers and navigable from a chapter jumper sheet.",
        icon: "ListOrdered",
      },
      {
        title: "Comments & descriptions",
        description:
          "Threaded comments with replies plus pinned and hearted badges, and a description sheet with clickable timestamps and links.",
        icon: "MessageSquare",
      },
      {
        title: "Watch-Next & Up Next queue",
        description:
          "Related videos with dynamic filter pills, crossfading transitions, and an interactive Up Next queue you can reorder, shuffle and repeat.",
        icon: "ListVideo",
      },
      {
        title: "Sleep timer",
        description:
          "Fall asleep on schedule with a 10–60 minute timer or stop playback automatically at the end of the video.",
        icon: "Timer",
      },
      {
        title: "Gestures & ambient mode",
        description:
          "Edge-swipe brightness and volume, hold-for-2× speed, a hold-to-unlock screen lock, and an ambient glow behind the video.",
        icon: "Hand",
      },
      {
        title: "Silent stream recovery",
        description:
          "Refused byte-range requests are swapped in place with byte-identical streams before the player stalls, backed by client rotation, stream pre-warming and a mid-playback watchdog.",
        icon: "RefreshCw",
      },
      {
        title: "Watch Party",
        description:
          "Watch in sync with a small group: host from a video's More menu or join a room with a 6-character code. Rooms cap at eight members and guest playback continues locally if the host leaves.",
        icon: "Radio",
        status: "beta",
      },
    ],
  },
  {
    id: "library",
    title: "Library, Playlists & History",
    summary:
      "Everything you've watched, saved or queued — organised and instantly searchable.",
    icon: "History",
    features: [
      {
        title: "Watch history",
        description:
          "A complete history of what you've watched, with resumable positions, in the Library tab.",
        icon: "History",
      },
      {
        title: "Saved & Liked",
        description:
          "Dedicated tabs for videos you've saved and liked, kept locally on your device.",
        icon: "Bookmark",
      },
      {
        title: "Continue Watching",
        description:
          "Unfinished videos reopen paused in the existing floating mini-player with a Continue Watching badge.",
        icon: "Play",
      },
      {
        title: "Local playlists",
        description:
          "Create playlists in Library with Play all and Shuffle, rename, delete and remove items from a dedicated full-screen playlist view.",
        icon: "ListMusic",
      },
      {
        title: "Video options sheet",
        description:
          "Play next or last, Watch Later, Save to playlist, Download, Share, Interested, Not interested, and Don't recommend channel — all wired into the on-device taste engine.",
        icon: "SlidersHorizontal",
      },
    ],
  },
  {
    id: "downloads",
    title: "Downloads",
    summary:
      "Keep videos for later — fast, private, and fully offline.",
    icon: "Download",
    features: [
      {
        title: "Offline downloads",
        description:
          "Save audio only, or video from 360p up to 4K, with codec labels and estimated sizes so you know exactly what you're storing.",
        icon: "Download",
      },
      {
        title: "Parallel chunked transfers",
        description:
          "Downloads run across four concurrent 2 MB Range workers with a live MB/s speed readout.",
        icon: "Gauge",
      },
      {
        title: "Background downloads",
        description:
          "Transfers continue reliably in the background through a WorkManager worker with a data-sync foreground service.",
        icon: "CloudDownload",
      },
      {
        title: "Instant offline playback",
        description:
          "Downloaded videos play straight from local disk with resumable watch positions — no network required.",
        icon: "HardDrive",
      },
      {
        title: "Storage management",
        description:
          "A storage usage readout and one-tap delete keep your device tidy.",
        icon: "Database",
      },
    ],
  },
  {
    id: "privacy",
    title: "Updates, Privacy & Security",
    summary:
      "No backend, no account required, and privacy-respecting defaults throughout.",
    icon: "ShieldCheck",
    features: [
      {
        title: "In-app updates",
        description:
          "VISION checks GitHub Releases, verifies the download with SHA-256, respects a 12-hour cooldown, and lets you skip a version you'd rather not install.",
        icon: "ArrowUpCircle",
      },
      {
        title: "No backend",
        description:
          "Stream extraction and recommendations run entirely on your device. There is no VISION server between you and the video.",
        icon: "Server",
      },
      {
        title: "Optional, encrypted sign-in",
        description:
          "Signing in with YouTube is optional and uses a WebView; cookies are encrypted with Android Keystore AES-256-GCM strictly for read-only feed curation and are never sent to playback URLs.",
        icon: "KeyRound",
      },
      {
        title: "Privacy-first diagnostics",
        description:
          "Crash and playback monitoring is configured with personally identifiable information disabled, and signed stream URLs are scrubbed before they leave the device.",
        icon: "ShieldCheck",
      },
    ],
  },
];

/** Flat lookups used by the Download and FAQ pages. */
export const allFeatures = featureGroups.flatMap((g) => g.features);
