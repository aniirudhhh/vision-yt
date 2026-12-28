export type MusicFeature = {
  icon: string;
  title: string;
  description: string;
};

export const musicFeatures: MusicFeature[] = [
  {
    icon: "Sparkles",
    title: "AutoMix & song transitions",
    description:
      "Dual-deck engine with silence trim, tempo matching, bass-swap EQ, warm low-pass sweep, and tempo-synced Echo Out tails.",
  },
  {
    icon: "Radio",
    title: "Optional AI beat & vocal models",
    description:
      "Download on-device ONNX models (~30.7 MB, never bundled in the APK) for downbeat-locked, vocal-aware transitions.",
  },
  {
    icon: "Volume2",
    title: "Dual-source 320 kbps audio",
    description:
      "Streams high-bitrate AAC with automatic YouTube Music Opus/AAC fallback, fast seeking, and background controls.",
  },
  {
    icon: "ListVideo",
    title: "Official music videos",
    description:
      "Edge-to-edge video hero synced to the audio clock, selectable 360p–1080p quality, keep-screen-on, and smart no-video caching.",
  },
  {
    icon: "Download",
    title: "Single-copy & Smart Downloads",
    description:
      "Save tracks in-app or to Music/VISION Music, with optional Wi-Fi-only Smart Downloads for liked and recently played songs.",
  },
  {
    icon: "MessageSquare",
    title: "Synced lyrics",
    description:
      "Timed lyrics with smooth auto-scroll, tap-to-seek, and plain YouTube Music fallback when synced lyrics are unavailable.",
  },
  {
    icon: "Palette",
    title: "AMOLED presets & Light mode",
    description:
      "Six dark theme presets alongside a clean Light theme with refracted Liquid Glass navigation and miniplayer surfaces.",
  },
  {
    icon: "Search",
    title: "Videos, infinite scroll & voice",
    description:
      "Live suggestions, a dedicated Videos filter, infinite lazy-loaded search results, and one-tap circular voice search.",
  },
  {
    icon: "Lock",
    title: "Encrypted optional sign-in",
    description:
      "Use locally without an account, or sign in with YouTube Music for your Home feed, saved playlists, and two-way like sync.",
  },
];

export const musicInstallSteps: string[] = [
  "Download the signed APK to your Android device.",
  "Open the file and allow installation from this source if prompted.",
  "Confirm the install and open VISION Music.",
  "Optionally enable music.youtube.com links under App info → Open by default → Add link on Android 12+.",
];
