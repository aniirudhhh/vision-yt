/**
 * Frequently asked questions written from VISION's actual, documented behaviour.
 * Answers are intentionally plain-language and avoid exposing internal APIs,
 * schemas, tokens or backend details.
 */

export interface FaqItem {
  id: string;
  category: string;
  question: string;
  answer: string;
}

export const faqCategories = [
  "General",
  "Installation",
  "Playback",
  "Playlists",
  "Downloads",
  "Library and History",
  "Privacy and Security",
  "Troubleshooting",
] as const;

export const faqItems: FaqItem[] = [
  // ---------- General ----------
  {
    id: "what-is-vision",
    category: "General",
    question: "What is VISION?",
    answer:
      "VISION is an open-source YouTube client for Android built around a minimal, monochromatic interface and thoughtful playback. Video streams are extracted directly on your phone, so there is no VISION server sitting between you and what you watch.",
  },
  {
    id: "is-vision-free",
    category: "General",
    question: "Is VISION free?",
    answer:
      "Yes. VISION is free and open source, released under the GNU General Public License v3.0. You can read, build, and modify the full source code on GitHub.",
  },
  {
    id: "affiliation",
    category: "General",
    question: "Is VISION affiliated with YouTube or Google?",
    answer:
      "No. VISION is an independent project and is not affiliated with, endorsed by, or connected to YouTube or Google. YouTube is a trademark of Google LLC.",
  },
  {
    id: "account-required",
    category: "General",
    question: "Do I need an account to use VISION?",
    answer:
      "No account is required. Recommendations run entirely on your device. Signing in with YouTube is optional and only used to help curate your feed.",
  },
  {
    id: "supported-devices",
    category: "General",
    question: "Which Android versions and devices are supported?",
    answer:
      "VISION supports Android 8.0 (Oreo) and newer, which corresponds to API level 26 and above. It is built for phones, with portrait, landscape, floating and Picture-in-Picture playback modes.",
  },
  {
    id: "watch-party",
    category: "General",
    question: "What is Watch Party?",
    answer:
      "Watch Party is an early-access feature that lets a small group watch the same video together. A host starts a party from a video's More menu, and others join with a 6-character code. Rooms are limited to eight members, and if the host ends the party, other viewers continue playing locally.",
  },

  // ---------- Installation ----------
  {
    id: "how-to-install",
    category: "Installation",
    question: "How do I install VISION?",
    answer:
      "Download the latest APK from the Download page or GitHub Releases, then open it on your device. Android will ask you to allow installs from this source the first time — enable it, then confirm the install.",
  },
  {
    id: "unknown-source-warning",
    category: "Installation",
    question: "Why does Android warn me about installing the app?",
    answer:
      "Because VISION is distributed outside the Play Store, Android shows a standard caution for installing apps from an unknown source. The APKs are signed by the project's release key and verified with SHA-256 checksums you can inspect on the Download page.",
  },
  {
    id: "which-apk",
    category: "Installation",
    question: "Which APK should I download?",
    answer:
      "Choose the R8-optimized build — it is the smaller, faster-to-install release and the recommended option. An unminified build is also published for testing and comparison; it behaves the same but is larger.",
  },
  {
    id: "updating",
    category: "Installation",
    question: "How do I update VISION?",
    answer:
      "From v0.1.9 onward, VISION checks for updates in-app under Settings → About → Check for updates. Because every release shares the same signing key, new versions install straight over the previous one — no uninstall needed.",
  },
  {
    id: "app-not-installed",
    category: "Installation",
    question: "Installation failed with “App not installed”.",
    answer:
      "This usually means a different or older copy of the app is already installed. Uninstall the existing VISION app, then install the new APK. Make sure you're using a build signed with the same release key.",
  },

  // ---------- Playback ----------
  {
    id: "background-audio",
    category: "Playback",
    question: "Can VISION keep playing in the background?",
    answer:
      "Yes. Playback continues with system controls on your Control Panel, Lock Screen, and Samsung One UI Now Bar. It stops cleanly when the app is cleared from Recents.",
  },
  {
    id: "pip",
    category: "Playback",
    question: "Does VISION support Picture-in-Picture?",
    answer:
      "Yes. The player can collapse into a floating mini-player or Android Picture-in-Picture while you use other apps.",
  },
  {
    id: "sponsorblock",
    category: "Playback",
    question: "How does SponsorBlock work?",
    answer:
      "SponsorBlock segments are shown as markers on the progress bar and skipped automatically, with an Undo pill if you want to watch the segment anyway. Lookups are privacy-preserving: only a short hash prefix is sent, never the video URL.",
  },
  {
    id: "lyrics",
    category: "Playback",
    question: "Does VISION show lyrics?",
    answer:
      "Yes. For tracks that have them, VISION shows synced lyrics from LRCLIB with a smooth line-shift animation. You can tap a line to seek to that moment.",
  },
  {
    id: "sleep-timer",
    category: "Playback",
    question: "Is there a sleep timer?",
    answer:
      "Yes. Set VISION to stop after 10 to 60 minutes or automatically at the end of the video.",
  },
  {
    id: "quality",
    category: "Playback",
    question: "What playback quality is available?",
    answer:
      "VISION adapts stream quality automatically and can play up to 4K where the source provides it. Downloads let you choose specific qualities from 360p up to 4K.",
  },

  // ---------- Playlists ----------
  {
    id: "create-playlist",
    category: "Playlists",
    question: "How do I create a playlist?",
    answer:
      "Open Library → Playlists and create a new playlist. From any video's options sheet you can save it to a playlist, and the playlist screen offers Play all and Shuffle.",
  },
  {
    id: "edit-playlist",
    category: "Playlists",
    question: "Can I rename, reorder or delete a playlist?",
    answer:
      "Yes. Playlists can be renamed, deleted, and individual items removed. In the player, the Up Next queue can be reordered, shuffled and set to repeat off, all, or one.",
  },

  // ---------- Downloads ----------
  {
    id: "offline-downloads",
    category: "Downloads",
    question: "Can I download videos to watch offline?",
    answer:
      "Yes. You can save audio only, or video from 360p up to 4K. Download the video, and it plays instantly from local storage — even without a connection.",
  },
  {
    id: "download-speed",
    category: "Downloads",
    question: "Why are downloads fast?",
    answer:
      "Downloads use several parallel chunked transfers with a live speed readout, and they continue in the background while you keep using the app.",
  },
  {
    id: "where-downloads",
    category: "Downloads",
    question: "Where are my downloads stored?",
    answer:
      "Downloads are kept in VISION's private app storage rather than a shared folder. You can review storage usage and delete downloads from Library → Downloads.",
  },

  // ---------- Library and History ----------
  {
    id: "history",
    category: "Library and History",
    question: "Where do I find my watch history?",
    answer:
      "Open the Library tab and select History. VISION remembers where you left off so you can resume playback.",
  },
  {
    id: "continue-watching",
    category: "Library and History",
    question: "What is Continue Watching?",
    answer:
      "If you leave a video unfinished, it reopens paused in the floating mini-player with a Continue Watching badge, ready to pick up where you stopped.",
  },
  {
    id: "saved-liked",
    category: "Library and History",
    question: "Where are my saved and liked videos?",
    answer:
      "They live in the Library tab under Saved and Liked, stored locally on your device. You can also use Watch Later from any video's options sheet.",
  },

  // ---------- Privacy and Security ----------
  {
    id: "data-sent",
    category: "Privacy and Security",
    question: "Does VISION send my data to a server?",
    answer:
      "VISION has no backend for streaming or recommendations — extraction and recommendations run on your device. Some optional features talk directly to third-party services (such as SponsorBlock, LRCLIB and GitHub), and you can read the details in the Privacy Policy.",
  },
  {
    id: "sign-in-cookies",
    category: "Privacy and Security",
    question: "Is it safe to sign in with my YouTube account?",
    answer:
      "Signing in is optional. If you do, your cookies are encrypted on the device (Android Keystore, AES-256-GCM) and used only to help curate your feed. They are never attached to playback links or sent to SponsorBlock, LRCLIB or update checks.",
  },
  {
    id: "sponsorblock-privacy",
    category: "Privacy and Security",
    question: "What does SponsorBlock learn about me?",
    answer:
      "Only a short, 4-character hash prefix of the video is ever sent for a segment lookup — never the full video identifier and never your account.",
  },
  {
    id: "crash-reports",
    category: "Privacy and Security",
    question: "Does VISION collect crash reports?",
    answer:
      "Crash and playback diagnostics are configured with personally identifiable information disabled, and signed stream URLs are scrubbed before anything is reported. The Privacy Policy explains what is and isn't collected.",
  },

  // ---------- Troubleshooting ----------
  {
    id: "bot-check",
    category: "Troubleshooting",
    question: "A video won't play and mentions confirming you're not a bot.",
    answer:
      "This is a temporary restriction from the source service. VISION handles it by rotating clients and, when signed in, prioritising an authenticated client. Waiting a short while or signing in usually clears it. If it persists, update to the latest release.",
  },
  {
    id: "stalls",
    category: "Troubleshooting",
    question: "Playback stalls or buffers during a video.",
    answer:
      "VISION actively recovers from refused streams by swapping in an equivalent source before playback stalls. If a stall lasts, retry the video or check your connection; a newer release may include further reliability fixes.",
  },
  {
    id: "missing-videos",
    category: "Troubleshooting",
    question: "Some videos don't appear in my feeds.",
    answer:
      "Members-only videos that can't be played are filtered out of Home, chips, infinite scroll, Subscriptions and Related videos so you only see content that will actually play.",
  },
  {
    id: "60hz",
    category: "Troubleshooting",
    question: "Scrolling feels stuck at 60 Hz on my phone.",
    answer:
      "On some OnePlus / OxygenOS devices the high-refresh-rate mode is applied per app. Set VISION to 120 Hz under Settings → Display → Screen refresh rate → App-specific refresh rate.",
  },
  {
    id: "offline-state",
    category: "Troubleshooting",
    question: "The app says I'm offline.",
    answer:
      "When VISION detects no connection it shows an offline Home state and a floating offline pill, and it opens your Downloads automatically. It reloads your feed as soon as you're back online.",
  },
];
